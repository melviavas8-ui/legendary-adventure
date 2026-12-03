package klodovka.klaifmvp.module.impl.movement;

import java.util.ArrayList;
import java.util.List;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.input.KeyboardMovementEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import klodovka.klaifmvp.event.player.EntityMoveEvent;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.mixin.ClientPredictionAccessor;
import klodovka.klaifmvp.mixin.EntityWebStateAccessor;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.misc.FastBreakModule;
import klodovka.klaifmvp.movement.WebBreaker;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.prediction.BlockStatePredictionHandler;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

public final class NoWebModule extends Module {

    public final NumberSetting grim75AscendSpeed;

    public final ModeSetting mode = this.register(new ModeSetting(
        "Mode", 
        "ReallyWorld 1.16", 
        "ReallyWorld 1.16", 
        "ReallyWorld 1.21", 
        "ReallyWorld New", 
        "Test"));

    private boolean testMining;

    private long nextWebBypassNanos;

    public final NumberSetting grim75Speed;

    public final BooleanSetting grim75Diagnostics;

    private static final long WEB_BYPASS_INTERVAL_NANOS = 2000000000L;

    private static final double SNEAK_Y = -0.95;

    private static final long TEST_BREAK_INTERVAL_NANOS = 2000000000L;

    private static final double HOVER_Y = 0.0;

    private BlockState testMiningState;

    private boolean webBypassAttempted;

    public final NumberSetting grim75SpeedY;

    private static final double HORIZONTAL_SPEED = 0.22;

    private static final double JUMP_Y = 0.95;

    private long nextTestBreakNanos;

    private final WebBreaker grim75;

    private long testBoostUntilNanos;

    public final BooleanSetting breakThroughWeb = this.register(new BooleanSetting("Break Through Web", false));

    public final NumberSetting grim75HorizontalSpeed;

    private int testMiningTicks;

    private Direction testMiningFace;

    public final NumberSetting grim75DescendSpeed;

    private BlockPos testMiningPos;

    @Subscribe
    public void onGrim75Input(KeyboardMovementEvent event) {
        if (this.isGrim75Mode()) {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null && this.grim75.shouldForceSneak(player)) {
                event.setShift(true);
            }
        }
    }

    public static boolean shouldHideLocalSneak(Entity entity) {
        Minecraft client = Minecraft.getInstance();
        if (entity != null && entity == client.player) {
            if (entity.getPose() != Pose.CROUCHING) {
                return false;
            } else {
                NoWebModule enabled = ModuleManager.INSTANCE.getEnabled(NoWebModule.class);
                return enabled != null && enabled.isGrim75Mode() && !client.options.keyShift.isDown();
            }
        } else {
            return false;
        }
    }

    private double[] horizontalInput(LocalPlayer player, double var2) {
        Minecraft client = Minecraft.getInstance();
        double var5 = (client.options.keyUp.isDown() ? 1.0 : 0.0) - (client.options.keyDown.isDown() ? 1.0 : 0.0);
        double var7 = (client.options.keyLeft.isDown() ? 1.0 : 0.0) - (client.options.keyRight.isDown() ? 1.0 : 0.0);
        double var9 = Math.hypot(var5, var7);
        if (var9 < 1.0E-4) {
            return new double[] { 0.0, 0.0 };
        } else {
            var5 /= var9;
            var7 /= var9;
            double var11 = Math.toRadians(player.getYRot());
            return new double[] { (var7 * Math.cos(var11) - var5 * Math.sin(var11)) * var2, (var7 * Math.sin(var11) + var5 * Math.cos(var11)) * var2 };
        }
    }

    private void restoreTestWeb(Minecraft client) {
        if (client.level != null && this.testMiningPos != null && this.testMiningState != null) {
            if (client.level.getBlockState(this.testMiningPos).isAir()) {
                client.level.setBlock(this.testMiningPos, this.testMiningState, 19);
            }
        }
    }

    private void stopTestMining(Minecraft client) {
        if (this.testMining && this.testMiningPos != null && client.gameMode != null) {
            client.gameMode.stopDeklaifmvpBlock();
        }
        this.testMining = false;
        this.testMiningPos = null;
        this.testMiningState = null;
        this.testMiningTicks = 0;
    }

    @Subscribe(priority = -1000)
    public void onGrim75PacketReceive(PacketReceiveEvent event) {
        if (event.getPhase() == klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase.PRE && !event.isCancelled()) {
            if (this.isGrim75Mode()) {
                this.grim75.onPacketReceived(event.getPacket());
            }
        }
    }

    private List<BlockPos> findWebs(Minecraft client, LocalPlayer player) {
        ArrayList<BlockPos> posList = new ArrayList();
        AABB bounds = player.getBoundingBox().deflate(0.01);
        BlockPos pos = BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ);
        BlockPos pos2 = BlockPos.containing(bounds.maxX, bounds.maxY, bounds.maxZ);
        for (BlockPos pos3 : BlockPos.betweenClosed(pos, pos2)) {
            if (client.level.getBlockState(pos3).is(Blocks.COBWEB) && new AABB(pos3).intersects(bounds)) {
                posList.add(pos3.immutable());
            }
        }
        return posList;
    }

    private boolean isInWeb(Minecraft client, LocalPlayer player) {
        return !this.findWebs(client, player).isEmpty();
    }

    @Override
    public void onDisable() {
        this.nextWebBypassNanos = 0L;
        this.webBypassAttempted = false;
        this.stopTestMining(Minecraft.getInstance());
        this.nextTestBreakNanos = 0L;
        this.testBoostUntilNanos = 0L;
        this.grim75.reset();
    }

    @Subscribe
    public void onGrim75PacketSend(PacketSendEvent event) {
        if (event.getPhase() == klodovka.klaifmvp.event.network.PacketSendEvent.Phase.POST) {
            if (this.isGrim75Mode()) {
                this.grim75.onPacketSent(event.getPacket());
            }
        }
    }

    public boolean isGrim75Mode() {
        return this.mode.is("ReallyWorld New");
    }

    public boolean shouldIgnoreWebSlowdown() {
        return !this.isTestMode() || System.nanoTime() < this.testBoostUntilNanos;
    }

    private Direction hitDirection(Minecraft client, LocalPlayer player, BlockPos pos) {
        Vec3 eyePosition = player.getEyePosition();
        Vec3 vector = Vec3.atCenterOf(pos);
        BlockHitResult blockHitResult = client.level.clip(new ClipContext(eyePosition, vector, Block.OUTLINE, Fluid.NONE, player));
        return blockHitResult.getType() == Type.BLOCK && 
            blockHitResult.getBlockPos()
            .equals(pos) ? blockHitResult.getDirection() : Direction.getApproximateNearest(eyePosition.subtract(vector));
    }

    private Vec3 reallyWorld1_16Motion(LocalPlayer player) {
        boolean var2 = player.input != null && player.input.keyPresses.jump();
        boolean var3 = player.input != null && player.input.keyPresses.shift();
        double var4 = 0.0;
        if (var2) {
            var4 = 0.95;
        } else if (var3) {
            var4 = -0.95;
        }
        float var6 = 0.0F;
        float var7 = 0.0F;
        if (player.input != null) {
            if (player.input.keyPresses.forward()) {
                var6++;
            }
            if (player.input.keyPresses.backward()) {
                var6--;
            }
            if (player.input.keyPresses.left()) {
                var7++;
            }
            if (player.input.keyPresses.right()) {
                var7--;
            }
        }
        double var8 = 0.0;
        double var10 = 0.0;
        if (var6 != 0.0F || var7 != 0.0F) {
            double var12 = Math.toRadians(player.getYRot());
            double var14 = Math.sin(var12);
            double var16 = Math.cos(var12);
            var8 = var7 * var16 - var6 * var14;
            var10 = var7 * var14 + var6 * var16;
            double var18 = Math.hypot(var8, var10);
            if (var18 > 1.0E-4) {
                var8 = var8 / var18 * 0.22;
                var10 = var10 / var18 * 0.22;
            }
        }
        return new Vec3(var8, var4, var10);
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        if (!this.usesReallyWorld1211Bypass()) {
            if (this.mode.is("ReallyWorld 1.16")) {
                LocalPlayer player = client.player;
                if (player != null && client.level != null) {
                    if (!player.getAbilities().flying && !player.isFallFlying() && !player.isSpectator()) {
                        if (this.isInWeb(client, player)) {
                            player.setDeltaMovement(this.reallyWorld1_16Motion(player));
                        }
                    }
                }
            }
        } else if (client.player != null && client.level != null) {
            var webs = this.findWebs(client, client.player);
            if (webs.isEmpty()) {
                this.webBypassAttempted = false;
                this.nextWebBypassNanos = 0L;
                this.stopTestMining(client);
                this.testBoostUntilNanos = 0L;
            } else {
                LocalPlayer player2 = client.player;
                if (!player2.getAbilities().flying && 
                    !player2.isFallFlying() && 
                    !player2.isSpectator() && 
                    (!this.isTestMode() || 
                    this.shouldIgnoreWebSlowdown())) {
                    player2.setDeltaMovement(this.reallyWorld1_16Motion(player2));
                }
                if (this.isTestMode()) {
                    this.tickTestMining(client, webs);
                }
            }
        } else {
            this.webBypassAttempted = false;
            this.nextWebBypassNanos = 0L;
            this.stopTestMining(client);
        }
    }

    public boolean usesReallyWorld1211Bypass() {
        return this.mode.is("ReallyWorld 1.21") || this.mode.is("Test");
    }

    private boolean intersectsWeb(Minecraft client, AABB bounds) {
        BlockPos pos = BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ);
        BlockPos pos2 = BlockPos.containing(bounds.maxX, bounds.maxY, bounds.maxZ);
        for (BlockPos pos3 : BlockPos.betweenClosed(pos, pos2)) {
            if (client.level.getBlockState(pos3).is(Blocks.COBWEB) && new AABB(pos3).intersects(bounds)) {
                return true;
            }
        }
        return false;
    }

    private void tickTestMining(Minecraft client, List<BlockPos> posList) {
        if (client.gameMode == null || client.player == null || posList.isEmpty()) {
            this.stopTestMining(client);
        } else if (this.testMining) {
            if (this.testMiningPos != null && client.level.getBlockState(this.testMiningPos).is(Blocks.COBWEB)) {
                double var7 = client.player.blockInteractionRange();
                if (client.player.getEyePosition().distanceToSqr(Vec3.atCenterOf(this.testMiningPos)) > var7 * var7 + 0.25) {
                    this.stopTestMining(client);
                    this.nextTestBreakNanos = System.nanoTime() + 2000000000L;
                } else {
                    this.testMiningTicks++;
                    if (this.testMiningTicks >= 3) {
                        FastBreakModule.applyTestProgress(client.gameMode, this.testMiningPos, true);
                        client.gameMode.continueDeklaifmvpBlock(this.testMiningPos, this.testMiningFace);
                        this.restoreTestWeb(client);
                        this.testMining = false;
                        this.testMiningPos = null;
                        this.testMiningState = null;
                        this.testMiningTicks = 0;
                        this.testBoostUntilNanos = System.nanoTime() + 1000000000L;
                        this.nextTestBreakNanos = System.nanoTime() + 2000000000L;
                    } else {
                        FastBreakModule.applyTestProgress(client.gameMode, this.testMiningPos, false);
                        client.gameMode.continueDeklaifmvpBlock(this.testMiningPos, this.testMiningFace);
                    }
                }
            } else {
                if (this.testMiningPos != null && client.gameMode != null) {
                    client.gameMode.stopDeklaifmvpBlock();
                }
                this.testMining = false;
                this.testMiningPos = null;
                this.nextTestBreakNanos = System.nanoTime() + 2000000000L;
            }
        } else {
            long var3 = System.nanoTime();
            if (var3 >= this.nextTestBreakNanos) {
                BlockPos pos = this.nearestWeb(client, posList);
                if (pos != null) {
                    Direction testMiningFace = this.hitDirection(client, client.player, pos);
                    if (!client.gameMode.startDeklaifmvpBlock(pos, testMiningFace)) {
                        this.nextTestBreakNanos = var3 + 2000000000L;
                    } else {
                        this.testMining = true;
                        this.testMiningPos = pos.immutable();
                        this.testMiningState = client.level.getBlockState(pos);
                        this.testMiningFace = testMiningFace;
                        this.testMiningTicks = 0;
                    }
                }
            }
        }
    }

    private BlockPos nearestWeb(Minecraft client, List<BlockPos> posList) {
        Vec3 eyePosition = client.player.getEyePosition();
        BlockPos pos = null;
        double var5 = Double.MAX_VALUE;
        double var7 = client.player.blockInteractionRange();
        double var9 = var7 * var7;
        for (BlockPos pos2 : posList) {
            if (client.level.getBlockState(pos2).is(Blocks.COBWEB)) {
                double var13 = eyePosition.distanceToSqr(Vec3.atCenterOf(pos2));
                if (var13 <= var9 && var13 < var5) {
                    var5 = var13;
                    pos = pos2;
                }
            }
        }
        return pos;
    }

    public boolean isTestMode() {
        return this.mode.is("Test");
    }

    public boolean onGrim75WebContact(BlockPos pos) {
        return !this.isGrim75Mode() ? false : this.grim75.onWebContact(pos);
    }

    @Subscribe
    public void onGrim75Tick(PlayerTickEvent event) {
        if (event.getPhase() == klodovka.klaifmvp.event.player.PlayerTickEvent.Phase.PRE) {
            if (this.isGrim75Mode()) {
                this.grim75.onTick(true);
            }
        }
    }

    public void clearGrim75WebSlowdown(LocalPlayer player) {
        if (player instanceof EntityWebStateAccessor entityWebStateAccessor) {
            entityWebStateAccessor.daamky$clearWebSlowdown();
        }
    }

    public NoWebModule() {
        super("NoWeb", "Убирает замедление в паутине", ModuleCategory.MOVEMENT, -1);
        this.grim75Speed = this.register(new NumberSetting("Скорость", 0.21, 0.1, 1.0, 0.01, "")).visibleWhen(() -> !this.isGrim75Mode());
        this.grim75SpeedY = this.register(new NumberSetting(
            "Скорость по Y", 
            0.9, 
            0.1, 
            2.0, 
            0.01, 
            ""))
            .visibleWhen(() -> !this.isGrim75Mode());
        this.grim75HorizontalSpeed = this.register(new NumberSetting(
            "Горизонтальная скорость", 
            0.11, 
            0.005, 
            0.5, 
            0.005, 
            ""))
            .visibleWhen(() -> !this.isGrim75Mode());
        this.grim75AscendSpeed = this.register(new NumberSetting(
            "Скорость подъёма", 
            0.01, 
            0.005, 
            0.5, 
            0.005, 
            ""))
            .visibleWhen(() -> !this.isGrim75Mode());
        this.grim75DescendSpeed = this.register(new NumberSetting(
            "Скорость спуска", 
            0.125, 
            0.005, 
            0.5, 
            0.005, 
            ""))
            .visibleWhen(() -> !this.isGrim75Mode());
        this.grim75Diagnostics = this.register(new BooleanSetting("Диагностика GrimLast", false))
            .visibleWhen(() -> this.mode.is("GrimLast"));
        this.testMiningFace = Direction.UP;
        this.grim75 = new WebBreaker();
    }

    public static boolean shouldBreakThroughWeb() {
        NoWebModule enabled = ModuleManager.INSTANCE.getEnabled(NoWebModule.class);
        return enabled != null && enabled.breakThroughWeb.getValue();
    }

    @Subscribe
    public void onGrim75Move(EntityMoveEvent event) {
        if (this.isGrim75Mode()) {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null) {
                this.grim75.onMove(player);
            }
        }
    }

    public void reallyWorldBypass(BlockPos pos) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null && client.level != null && client.player.connection != null) {
            if (!this.webBypassAttempted) {
                long var3 = System.nanoTime();
                if (var3 >= this.nextWebBypassNanos) {
                    this.nextWebBypassNanos = var3 + 2000000000L;
                    this.webBypassAttempted = true;
                    BlockStatePredictionHandler blockStatePredictionHandler = ((ClientPredictionAccessor) client.level).daamky$getBlockStatePredictionHandler();
                    try (BlockStatePredictionHandler blockStatePredictionHandler2 = blockStatePredictionHandler.startPredicting()) {
                        client.player.connection.send(new ServerboundPlayerActionPacket(Action.STOP_DEKLAIFMVP_BLOCK, pos, Direction.UP, blockStatePredictionHandler2.currentSequence()));
                    }
                }
            }
        }
    }
}
