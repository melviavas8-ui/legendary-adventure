package klodovka.klaifmvp.movement;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import klodovka.klaifmvp.mixin.EntityWebStateAccessor;
import klodovka.klaifmvp.mixin.GameModeBlockAccessor;
import klodovka.klaifmvp.rotation.SentMovementState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import net.minecraft.network.protocol.common.ServerboundPongPacket;
import net.minecraft.network.protocol.game.ClientboundBlockChangedAckPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class WebBreaker {

    private static final double JUMP_BYPASS_RADIUS = 2.0;

    private int lastPruneTick;

    private static final int NO_TICK = Integer.MIN_VALUE;

    private BlockPos abortedPos;

    private int ackedSequence;

    private static final double EPSILON = 1.0E-5;

    private final Set<BlockPos> restoredWebs;

    private LocalPlayer trackedPlayer;

    private final LinkedHashMap<Integer, Integer> pendingPings;

    private int pendingStopSequence;

    private int confirmedSequence;

    private boolean jumpBypassUnsprinted;

    private final Minecraft mc = Minecraft.getInstance();

    private ClientLevel trackedLevel;

    private int lastBreakTick;

    private final Map<BlockPos, WebState> webs;

    private final Object lock = new Object();

    private ServerboundPlayerActionPacket pendingStop;

    public void reset() {
        synchronized (this.lock) {
            this.trackedPlayer = null;
            this.trackedLevel = null;
            this.ackedSequence = -1;
            this.confirmedSequence = -1;
            this.pendingPings.clear();
            this.restoredWebs.clear();
        }
        this.webs.clear();
        this.abortedPos = null;
        this.pendingStop = null;
        this.pendingStopSequence = -1;
        this.lastBreakTick = Integer.MIN_VALUE;
        this.lastPruneTick = Integer.MIN_VALUE;
        this.jumpBypassUnsprinted = false;
    }

    private void syncTarget() {
        synchronized (this.lock) {
            if (this.trackedPlayer == this.mc.player && this.trackedLevel == this.mc.level) {
                return;
            }
            this.trackedPlayer = this.mc.player;
            this.trackedLevel = this.mc.level;
            this.ackedSequence = -1;
            this.confirmedSequence = -1;
            this.pendingPings.clear();
            this.restoredWebs.clear();
        }
        this.abortedPos = null;
        this.lastBreakTick = Integer.MIN_VALUE;
        this.lastPruneTick = Integer.MIN_VALUE;
        this.webs.clear();
    }

    private void tickJumpBypass(LocalPlayer player, boolean var2) {
        boolean var3 = var2 && this.webWithin(player, 2.0);
        if (var3 && this.mc.options.keyJump.isDown()) {
            if (player.isSprinting()) {
                player.setSprinting(false);
                this.jumpBypassUnsprinted = true;
            }
        } else if (this.jumpBypassUnsprinted && player.onGround()) {
            player.setSprinting(true);
            this.jumpBypassUnsprinted = false;
        }
    }

    // $VF: Removed empty exception range
    private boolean isTracked() {
        synchronized (this.lock) {
            return this.trackedPlayer != null && this.trackedPlayer == this.mc.player && this.trackedLevel == this.mc.level;
        }
    }

    public void onTick(boolean var1) {
        LocalPlayer player = this.mc.player;
        if (player != null && this.mc.level != null) {
            this.tickJumpBypass(player, var1);
            if (this.isTracked() && this.mc.gameMode != null && player.connection != null) {
                int lastBreakTick = player.tickCount;
                int var4 = this.drainRestored(lastBreakTick);
                for (Entry entry : this.webs.entrySet()) {
                    BlockPos key = (BlockPos) entry.getKey();
                    WebState webState = (WebState) entry.getValue();
                    if (webState.lastContactTick == lastBreakTick - 1 && 
                        webState.sentSequence <= var4 && 
                        this.mc.level.getBlockState(key)
                        .is(Blocks.COBWEB) && 
                        this.tryBreak(key, webState, lastBreakTick)) {
                        return;
                    }
                }
            }
        } else {
            this.jumpBypassUnsprinted = false;
        }
    }

    public WebBreaker() {
        this.ackedSequence = -1;
        this.confirmedSequence = -1;
        this.pendingPings = new LinkedHashMap<>();
        this.restoredWebs = new HashSet<>();
        this.webs = new HashMap<>();
        this.pendingStopSequence = -1;
        this.lastBreakTick = Integer.MIN_VALUE;
        this.lastPruneTick = Integer.MIN_VALUE;
    }

    public void onPacketReceived(Packet<?> packet) {
        if (packet instanceof ClientboundBlockChangedAckPacket || 
            packet instanceof ClientboundPingPacket || 
            packet instanceof ClientboundBlockUpdatePacket) {
            synchronized (this.lock) {
                if (this.trackedPlayer != null && this.trackedPlayer == this.mc.player && this.trackedLevel == this.mc.level) {
                    if (packet instanceof ClientboundBlockChangedAckPacket clientboundBlockChangedAckPacket) {
                        this.ackedSequence = Math.max(this.ackedSequence, clientboundBlockChangedAckPacket.sequence());
                    } else if (packet instanceof ClientboundBlockUpdatePacket clientboundBlockUpdatePacket) {
                        if (clientboundBlockUpdatePacket.getBlockState().is(Blocks.COBWEB)) {
                            this.restoredWebs.add(clientboundBlockUpdatePacket.getPos().immutable());
                        }
                    } else if (packet instanceof ClientboundPingPacket clientboundPingPacket) {
                        int id = clientboundPingPacket.getId();
                        if (id <= 0 && id >= -32767 && this.ackedSequence > this.confirmedSequence) {
                            this.pendingPings.put(id, this.ackedSequence);
                            if (this.pendingPings.size() > 8) {
                                var iterator = this.pendingPings.keySet().iterator();
                                iterator.next();
                                iterator.remove();
                            }
                        }
                    }
                }
            }
        }
    }

    public boolean shouldForceSneak(LocalPlayer player) {
        return player.tickCount % 2 == 0 && this.webAhead(player);
    }

    private boolean tryBreak(BlockPos pos, WebState webState, int lastBreakTick) {
        if (this.mc.gameMode == null || this.mc.gameMode.isDeklaifmvping()) {
            return false;
        } else if (this.lastBreakTick == lastBreakTick) {
            return false;
        } else {
            Direction direction = this.serverFace(pos);
            if (direction == null) {
                return false;
            } else {
                this.lastBreakTick = lastBreakTick;
                LocalPlayer player = this.mc.player;
                if (!pos.equals(this.abortedPos)) {
                    player.connection.send(new ServerboundPlayerActionPacket(Action.ABORT_DEKLAIFMVP_BLOCK, pos, Direction.DOWN, 0));
                    if (!pos.equals(this.abortedPos)) {
                        return false;
                    }
                }
                this.pendingStopSequence = -1;
                try {
                    ((GameModeBlockAccessor) this.mc.gameMode).daamky$startPrediction(this.mc.level, var3x -> {
                        this.pendingStop = new ServerboundPlayerActionPacket(Action.STOP_DEKLAIFMVP_BLOCK, pos, direction, var3x);
                        return this.pendingStop;
                    });
                } finally {
                    this.pendingStop = null;
                }
                if (this.pendingStopSequence < 0) {
                    return false;
                } else {
                    webState.sentSequence = this.pendingStopSequence;
                    webState.sentTick = lastBreakTick;
                    return true;
                }
            }
        }
    }

    private boolean webAhead(LocalPlayer player) {
        if (this.mc.level == null) {
            return false;
        } else {
            double var2 = player.getDeltaMovement().y;
            if (var2 > 0.0 && this.isTracked() && this.lastPruneTick == player.tickCount - 1) {
                return true;
            } else {
                AABB bounds = player.getBoundingBox().deflate(1.0E-5).expandTowards(0.0, Math.min(0.0, var2), 0.0);
                for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ), BlockPos.containing(bounds.maxX, bounds.maxY, bounds.maxZ))) {
                    if (bounds.intersects(new AABB(pos)) && this.mc.level.getBlockState(pos).is(Blocks.COBWEB)) {
                        return true;
                    }
                }
                return false;
            }
        }
    }

    private int drainRestored(int lastBreakTick) {
        synchronized (this.lock) {
            for (BlockPos pos : this.restoredWebs) {
                WebState webState = this.webs.remove(pos);
                if (webState != null && webState.sentSequence > this.confirmedSequence) {
                    this.lastBreakTick = lastBreakTick;
                }
            }
            this.restoredWebs.clear();
            return this.confirmedSequence;
        }
    }

    private boolean allTouchedWebsConfirmed() {
        LocalPlayer player = this.mc.player;
        if (player != null && this.mc.level != null && this.isTracked()) {
            int var2 = this.drainRestored(player.tickCount);
            AABB bounds = player.getBoundingBox().deflate(1.0E-5);
            boolean var4 = false;
            for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ), BlockPos.containing(bounds.maxX, bounds.maxY, bounds.maxZ))) {
                if (bounds.intersects(new AABB(pos)) && this.mc.level.getBlockState(pos).is(Blocks.COBWEB)) {
                    WebState webState = this.webs.get(pos);
                    if (webState == null || webState.sentSequence <= var2) {
                        return false;
                    }
                    var4 = true;
                }
            }
            return var4;
        } else {
            return false;
        }
    }

    private boolean webWithin(LocalPlayer player, double var2) {
        double var4 = var2 * var2;
        BlockPos pos = player.blockPosition();
        for (BlockPos pos2 : BlockPos.betweenClosed(pos.offset(-2, -2, -2), pos.offset(2, 2, 2))) {
            if (this.mc.level.getBlockState(pos2).is(Blocks.COBWEB)) {
                double var9 = player.getX() - (pos2.getX() + 0.5);
                double var11 = player.getY() - (pos2.getY() + 0.5);
                double var13 = player.getZ() - (pos2.getZ() + 0.5);
                if (var9 * var9 + var11 * var11 + var13 * var13 <= var4) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean onWebContact(BlockPos pos) {
        LocalPlayer player = this.mc.player;
        if (player == null || this.mc.level == null) {
            return false;
        } else if (this.mc.gameMode != null && player.connection != null) {
            this.syncTarget();
            int lastPruneTick = player.tickCount;
            int var4 = this.drainRestored(lastPruneTick);
            if (this.lastPruneTick != lastPruneTick) {
                this.webs.values()
                    .removeIf(webState -> webState.lastContactTick < lastPruneTick - 1 && 
                    (webState.sentSequence <= var4 || 
                    webState.lastContactTick < lastPruneTick - 200));
                this.lastPruneTick = lastPruneTick;
            }
            BlockPos pos2 = pos.immutable();
            WebState webState2 = this.webs.computeIfAbsent(pos2, pos3 -> new WebState());
            webState2.lastContactTick = lastPruneTick;
            return webState2.sentSequence > var4 || this.tryBreak(pos2, webState2, lastPruneTick);
        } else {
            return false;
        }
    }

    public void onMove(LocalPlayer player) {
        if (player instanceof EntityWebStateAccessor entityWebStateAccessor && this.allTouchedWebsConfirmed()) {
            entityWebStateAccessor.daamky$clearWebSlowdown();
        }
    }

    private Direction serverFace(BlockPos pos) {
        LocalPlayer player = this.mc.player;
        SentMovementState sentMovementState = SentMovementState.forConnection(player.connection.getConnection());
        sentMovementState.initializeUnseen(player.position(), player.getYRot(), player.getXRot());
        Vec3 vector = sentMovementState.position();
        if (vector != null && sentMovementState.rotationKnown()) {
            double var5 = player.getDimensions(Pose.STANDING).eyeHeight();
            double var7 = player.getDimensions(Pose.CROUCHING).eyeHeight();
            double var9 = player.getDimensions(Pose.SWIMMING).eyeHeight();
            AABB bounds = new AABB(pos);
            Vec3 vector2 = Vec3.directionFromRotation(sentMovementState.pitch(), sentMovementState.yaw());
            if (vector.x > bounds.minX && 
                vector.x < bounds.maxX && 
                vector.z > bounds.minZ && 
                vector.z < bounds.maxZ && 
                vector.y + var9 < bounds.maxY && 
                vector.y + var5 > bounds.minY) {
                return Direction.getApproximateNearest(vector2).getOpposite();
            } else {
                VoxelShape voxelShape = Shapes.block();
                Vec3 vector3 = vector2.scale(player.blockInteractionRange());
                for (double var18 : new double[] { var5, var7, var9 }) {
                    Vec3 vector4 = new Vec3(vector.x, vector.y + var18, vector.z);
                    BlockHitResult blockHitResult = voxelShape.clip(vector4, vector4.add(vector3), pos);
                    if (blockHitResult != null) {
                        return blockHitResult.getDirection();
                    }
                }
                return null;
            }
        } else {
            return null;
        }
    }

    public void onPacketSent(Packet<?> packet) {
        if (packet instanceof ServerboundPongPacket serverboundPongPacket) {
            synchronized (this.lock) {
                if (this.trackedPlayer == this.mc.player && this.trackedLevel == this.mc.level) {
                    Integer var4 = this.pendingPings.remove(serverboundPongPacket.getId());
                    if (var4 != null) {
                        this.confirmedSequence = Math.max(this.confirmedSequence, var4);
                        int var5 = this.confirmedSequence;
                        this.pendingPings.values().removeIf(var1x -> var1x <= var5);
                    }
                }
            }
        } else if (this.mc.player != null && this.mc.level != null && this.isTracked()) {
            if (packet instanceof ServerboundAcceptTeleportationPacket) {
                this.webs.clear();
                this.lastBreakTick = this.mc.player.tickCount;
            } else if (packet instanceof ServerboundPlayerActionPacket serverboundPlayerActionPacket) {
                switch(serverboundPlayerActionPacket.getAction()) {
                    case START_DEKLAIFMVP_BLOCK:
                        this.abortedPos = null;
                        break;
                    case ABORT_DEKLAIFMVP_BLOCK:
                        this.abortedPos = serverboundPlayerActionPacket.getPos().immutable();
                        break;
                    default:
                        if (serverboundPlayerActionPacket == this.pendingStop) {
                            this.pendingStopSequence = serverboundPlayerActionPacket.getSequence();
                        }
                }
            }
        }
    }

    static final class WebState {

        int lastContactTick;

        int sentSequence;

        int sentTick = Integer.MIN_VALUE;

        private WebState() {
            this.sentSequence = -1;
        }
    }
}
