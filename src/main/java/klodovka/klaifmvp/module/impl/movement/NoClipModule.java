package klodovka.klaifmvp.module.impl.movement;

import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.DisconnectEvent;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import klodovka.klaifmvp.inventory.InventoryClicks;
import klodovka.klaifmvp.mixin.GameModeBlockAccessor;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.movement.ObstaclePhase;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class NoClipModule extends Module {

    public final BooleanSetting headDrill;

    private int originalSlot;

    public final NumberSetting flySpeed;

    public final BooleanSetting autoTool;

    public final ModeSetting mode = this.register(new ModeSetting(
        "Mode", 
        "ReallyWorld", 
        "ReallyWorld", 
        "Rw 1.21", 
        "ReallyWorld Fly", 
        "Vanilla"));

    private BlockPos currentTarget;

    public final NumberSetting drillRange;

    private int bobTicks;

    public final BooleanSetting deklaifmvpBlocks;

    private int swappedInventorySlot;

    public final NumberSetting verticalSpeed;

    private int insideTicks;

    public final BooleanSetting autoBob;

    private final ObstaclePhase rw121 = new ObstaclePhase();

    private Direction getHitDirection(ClientLevel level, LocalPlayer player, BlockPos pos) {
        Vec3 eyePosition = player.getEyePosition();
        Vec3 vector = Vec3.atCenterOf(pos);
        BlockHitResult blockHitResult = level.clip(new ClipContext(eyePosition, vector, Block.OUTLINE, Fluid.NONE, player));
        if (blockHitResult.getType() == Type.BLOCK && blockHitResult.getBlockPos().equals(pos)) {
            return blockHitResult.getDirection();
        } else {
            double var7 = eyePosition.x - vector.x;
            double var9 = eyePosition.y - vector.y;
            double var11 = eyePosition.z - vector.z;
            if (Math.abs(var9) > Math.abs(var7) && Math.abs(var9) > Math.abs(var11)) {
                return var9 > 0.0 ? Direction.UP : Direction.DOWN;
            } else if (Math.abs(var7) > Math.abs(var11)) {
                return var7 > 0.0 ? Direction.EAST : Direction.WEST;
            } else {
                return var11 > 0.0 ? Direction.SOUTH : Direction.NORTH;
            }
        }
    }

    public static boolean hasSolidBlocks(LocalPlayer player, AABB box) {
        if (player == null || player.level() == null) {
            return false;
        }
        int minX = (int) Math.floor(box.minX);
        int maxX = (int) Math.floor(box.maxX);
        int minY = (int) Math.floor(box.minY);
        int maxY = (int) Math.floor(box.maxY);
        int minZ = (int) Math.floor(box.minZ);
        int maxZ = (int) Math.floor(box.maxZ);
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos position = new BlockPos(x, y, z);
                    BlockState state = player.level().getBlockState(position);
                    if (!state.isAir() && !state.getCollisionShape(player.level(), position).isEmpty()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public static boolean isNoClipActive() {
        NoClipModule module = (NoClipModule) ModuleManager.INSTANCE.getEnabled(NoClipModule.class);
        if (module == null) {
            return false;
        }
        if (module.mode.is("Rw 1.21")) {
            return module.rw121.controlsMining(Minecraft.getInstance());
        }
        if (module.mode.is("ReallyWorld Fly")) {
            return isBlockMoveActive(Minecraft.getInstance().player);
        }
        return true;
    }

    public static boolean controlsBlockBreaking() {
        NoClipModule enabled = ModuleManager.INSTANCE.getEnabled(NoClipModule.class);
        return enabled != null && enabled.mode.is("Rw 1.21") && enabled.rw121.controlsMining(Minecraft.getInstance());
    }

    @Override
    public void onDisable() {
        this.bobTicks = 0;
        this.insideTicks = 0;
        Minecraft client = Minecraft.getInstance();
        this.rw121.finish(client, true);
        if (client.player != null) {
            client.player.noPhysics = false;
            client.player.fallDistance = 0.0;
        }
        if (client.gameMode != null && this.currentTarget != null) {
            client.gameMode.stopDeklaifmvpBlock();
        }
        this.restoreTool();
        this.currentTarget = null;
    }

    public static boolean isCollidingOrNear(LocalPlayer player, double var1) {
        if (player != null && player.level() != null) {
            AABB bounds = player.getBoundingBox().deflate(0.001);
            if (hasSolidBlocks(player, bounds)) {
                return true;
            } else if (hasSolidBlocks(player, bounds.inflate(0.1))) {
                return true;
            } else {
                Vec2 moveVector = player.input.getMoveVector();
                if (moveVector.lengthSquared() > 0.0F) {
                    float var5 = StrafeModule.movementYaw(player, moveVector);
                    double var6 = Math.toRadians(var5);
                    double var8 = -Math.sin(var6) * var1;
                    double var10 = Math.cos(var6) * var1;
                    AABB bounds2 = bounds.move(var8, 0.0, var10);
                    if (hasSolidBlocks(player, bounds2)) {
                        return true;
                    }
                }
                Minecraft client = Minecraft.getInstance();
                double var14 = client.options.keyJump.isDown() ? var1 : (client.options.keyShift.isDown() ? -var1 : 0.0);
                if (var14 != 0.0) {
                    AABB bounds3 = bounds.move(0.0, var14, 0.0);
                    if (hasSolidBlocks(player, bounds3)) {
                        return true;
                    }
                }
                return false;
            }
        } else {
            return false;
        }
    }

    public static boolean isReallyWorldFlyActive() {
        NoClipModule module = (NoClipModule) ModuleManager.INSTANCE.getEnabled(NoClipModule.class);
        return module != null && module.mode.is("ReallyWorld Fly") && isBlockMoveActive(Minecraft.getInstance().player);
    }

    private void handleBlockDrill(Minecraft client, LocalPlayer player, ClientLevel level) {
        if (client.gameMode instanceof MultiPlayerGameMode) {
            ((GameModeBlockAccessor) client.gameMode).setDeklaifmvpDelay(0);
        }
        Vec2 moveVector = player.input.getMoveVector();
        boolean var5 = moveVector.lengthSquared() > 0.0F;
        float var6 = var5 ? StrafeModule.movementYaw(player, moveVector) : player.getYRot();
        float var7 = (float) Math.toRadians(var6);
        double var8 = this.drillRange.getValue();
        double var10 = -Math.sin(var7) * var8;
        double var12 = Math.cos(var7) * var8;
        BlockPos pos = null;
        if (this.headDrill.getValue()) {
            BlockPos pos2 = BlockPos.containing(player.getX() + var10, player.getY() + 1.4, player.getZ() + var12);
            pos = this.getValidDrillBlock(level, pos2);
        }
        if (pos == null && client.options.keyJump.isDown()) {
            BlockPos pos3 = BlockPos.containing(player.getX() + var10, player.getY() + 2.2, player.getZ() + var12);
            pos = this.getValidDrillBlock(level, pos3);
        }
        if (pos == null) {
            BlockPos pos4 = BlockPos.containing(player.getX() + var10, player.getY() + 0.2, player.getZ() + var12);
            pos = this.getValidDrillBlock(level, pos4);
        }
        if (pos == null && (player.horizontalCollision || var5)) {
            AABB bounds = player.getBoundingBox().move(var10 * 0.5, 0.0, var12 * 0.5).deflate(0.01);
            int var16 = (int) Math.floor(bounds.minX);
            int var17 = (int) Math.floor(bounds.maxX);
            int var18 = (int) Math.floor(bounds.minY);
            int var19 = (int) Math.floor(bounds.maxY);
            int var20 = (int) Math.floor(bounds.minZ);
            int var21 = (int) Math.floor(bounds.maxZ);
            for (int index = var19; index >= var18; index--) {
                for (int index2 = var16; index2 <= var17; index2++) {
                    for (int index3 = var20; index3 <= var21; index3++) {
                        BlockPos pos5 = new BlockPos(index2, index, index3);
                        BlockPos validDrillBlock = this.getValidDrillBlock(level, pos5);
                        if (validDrillBlock != null) {
                            pos = validDrillBlock;
                            break;
                        }
                    }
                    if (pos != null) {
                        break;
                    }
                }
                if (pos != null) {
                    break;
                }
            }
        }
        if (pos == null) {
            if (this.currentTarget != null) {
                client.gameMode.stopDeklaifmvpBlock();
                this.currentTarget = null;
                this.restoreTool();
            }
        } else {
            BlockState blockState = level.getBlockState(pos);
            if (this.autoTool.getValue()) {
                this.selectBestTool(player, blockState);
            }
            Direction hitDirection = this.getHitDirection(level, player, pos);
            if (!pos.equals(this.currentTarget)) {
                if (this.currentTarget != null) {
                    client.gameMode.stopDeklaifmvpBlock();
                }
                this.currentTarget = pos.immutable();
                client.gameMode.startDeklaifmvpBlock(pos, hitDirection);
            }
            client.gameMode.continueDeklaifmvpBlock(pos, hitDirection);
            player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
            if (level.getBlockState(pos).isAir()) {
                this.currentTarget = null;
            }
        }
    }

    public NoClipModule() {
        super("NoClip", "Walk through walls or fly through blocks on ReallyWorld", ModuleCategory.MOVEMENT, -1);
        this.flySpeed = this.register(new NumberSetting(
            "Speed", 
            0.25, 
            0.05, 
            1.0, 
            0.05, 
            " b/t").visibleWhen(() -> this.mode.is("ReallyWorld Fly")));
        this.autoBob = this.register(new BooleanSetting("Auto Bob", true).visibleWhen(() -> this.mode.is("ReallyWorld Fly")));
        this.deklaifmvpBlocks = this.register(new BooleanSetting("Deklaifmvp Blocks", true).visibleWhen(() -> this.mode.is("ReallyWorld")));
        this.headDrill = this.register(new BooleanSetting("Drill Head", true).visibleWhen(() -> this.mode.is("ReallyWorld") && 
            this.deklaifmvpBlocks.getValue()));
        this.autoTool = this.register(new BooleanSetting("Auto Tool", true).visibleWhen(() -> this.mode.is("ReallyWorld") && 
            this.deklaifmvpBlocks.getValue()));
        this.drillRange = this.register(new NumberSetting(
            "Drill Distance", 
            0.7, 
            0.3, 
            1.5, 
            0.1, 
            " m").visibleWhen(() -> this.mode.is("ReallyWorld") && 
            this.deklaifmvpBlocks.getValue()));
        this.verticalSpeed = this.register(new NumberSetting(
            "Vertical Speed", 
            0.2, 
            0.05, 
            0.8, 
            0.05, 
            " b/t").visibleWhen(() -> this.mode.is("Vanilla")));
        this.originalSlot = -1;
        this.swappedInventorySlot = -1;
    }

    public static Iterable<VoxelShape> filterRwBlockCollisions(Entity entity, Iterable<VoxelShape> iterable) {
        NoClipModule enabled = ModuleManager.INSTANCE.getEnabled(NoClipModule.class);
        return enabled != null && 
            enabled.mode.is("Rw 1.21") && 
            entity instanceof LocalPlayer player ? enabled.rw121.filterCollisions(Minecraft.getInstance(), player, iterable) : iterable;
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.rw121.clear();
        this.currentTarget = null;
        this.originalSlot = this.swappedInventorySlot = -1;
    }

    public boolean isNearOrInsideActive() {
        return this.insideTicks > 0;
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        LocalPlayer player = client.player;
        ClientLevel level = client.level;
        if (this.mode.is("Rw 1.21")) {
            if (this.currentTarget != null && client.gameMode != null) {
                client.gameMode.stopDeklaifmvpBlock();
                this.currentTarget = null;
                this.restoreTool();
            }
            this.rw121.tick(client);
        } else {
            this.rw121.finish(client, true);
            if (player == null || level == null) {
                this.bobTicks = 0;
                this.insideTicks = 0;
            } else if (this.mode.is("ReallyWorld Fly")) {
                if (this.currentTarget != null && client.gameMode != null) {
                    client.gameMode.stopDeklaifmvpBlock();
                    this.currentTarget = null;
                    this.restoreTool();
                }
                if (!isBlockMoveActive(player)) {
                    this.bobTicks = 0;
                    this.insideTicks = 0;
                    player.noPhysics = false;
                } else {
                    player.fallDistance = 0.0;
                    boolean collidingOrNear = isCollidingOrNear(player, 0.5);
                    if (collidingOrNear) {
                        this.insideTicks = 3;
                    } else if (this.insideTicks > 0) {
                        this.insideTicks--;
                    }
                    boolean var15 = collidingOrNear || this.insideTicks > 0;
                    if (var15) {
                        double var16 = this.flySpeed.getValue();
                        Vec2 moveVector = player.input.getMoveVector();
                        if (moveVector.lengthSquared() > 0.0F) {
                            float var10 = StrafeModule.movementYaw(player, moveVector);
                            StrafeModule.setHorizontal(player, var10, var16);
                        } else {
                            Vec3 deltaMovement = player.getDeltaMovement();
                            player.setDeltaMovement(0.0, deltaMovement.y, 0.0);
                        }
                        double var19;
                        if (client.options.keyJump.isDown()) {
                            var19 = var16;
                            this.bobTicks = 0;
                        } else if (client.options.keyShift.isDown()) {
                            var19 = -var16;
                            this.bobTicks = 0;
                        } else if (this.autoBob.getValue() && moveVector.lengthSquared() > 0.0F) {
                            this.bobTicks++;
                            double var12 = Math.sin(this.bobTicks * Math.PI * 2.0 / 14.0);
                            var19 = var12 * (var16 * 0.35);
                        } else {
                            var19 = 0.0;
                            this.bobTicks = 0;
                        }
                        Vec3 deltaMovement2 = player.getDeltaMovement();
                        player.setDeltaMovement(deltaMovement2.x, var19, deltaMovement2.z);
                    } else {
                        this.bobTicks = 0;
                    }
                }
            } else if (this.mode.is("Vanilla")) {
                this.bobTicks = 0;
                if (this.currentTarget != null && client.gameMode != null) {
                    client.gameMode.stopDeklaifmvpBlock();
                    this.currentTarget = null;
                    this.restoreTool();
                }
                player.noPhysics = true;
                player.setOnGround(true);
                player.fallDistance = 0.0;
                boolean down = client.options.keyJump.isDown();
                boolean down2 = client.options.keyShift.isDown();
                double var7 = this.verticalSpeed.getValue();
                double var9 = 0.0;
                if (down) {
                    var9 = var7;
                } else if (down2) {
                    var9 = -var7;
                }
                Vec3 deltaMovement3 = player.getDeltaMovement();
                player.setDeltaMovement(deltaMovement3.x, var9, deltaMovement3.z);
            } else {
                this.bobTicks = 0;
                player.noPhysics = false;
                if (this.deklaifmvpBlocks.getValue() && client.gameMode != null) {
                    this.handleBlockDrill(client, player, level);
                } else {
                    if (this.currentTarget != null) {
                        client.gameMode.stopDeklaifmvpBlock();
                        this.currentTarget = null;
                        this.restoreTool();
                    }
                }
            }
        }
    }

    public static boolean hasRwPredictedPassage(Entity entity) {
        NoClipModule enabled = ModuleManager.INSTANCE.getEnabled(NoClipModule.class);
        return enabled != null && 
            enabled.mode.is("Rw 1.21") && 
            entity instanceof LocalPlayer player && 
            enabled.rw121.hasPredictedPassage(Minecraft.getInstance(), player);
    }

    @Override
    public void onEnable() {
        this.rw121.clear();
        this.bobTicks = 0;
        this.insideTicks = 0;
        this.currentTarget = null;
        this.originalSlot = -1;
        this.swappedInventorySlot = -1;
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) {
            if (this.mode.is("ReallyWorld")) {
                client.player.noPhysics = false;
            } else if (this.mode.is("ReallyWorld Fly") && !isBlockMoveActive(client.player)) {
                client.player.noPhysics = false;
            }
        }
    }

    private void restoreTool() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            this.originalSlot = -1;
            this.swappedInventorySlot = -1;
        } else {
            if (this.swappedInventorySlot != -1 && this.originalSlot != -1) {
                InventoryClicks.swapWithHotbar(this.swappedInventorySlot, this.originalSlot);
                this.swappedInventorySlot = -1;
            }
            if (this.originalSlot != -1 && client.player.connection != null) {
                client.player.getInventory().setSelectedSlot(this.originalSlot);
                client.player.connection.send(new ServerboundSetCarriedItemPacket(this.originalSlot));
            }
            this.originalSlot = -1;
        }
    }

    public static boolean isInsideBlocks(LocalPlayer player) {
        return player != null && player.level() != null ? hasSolidBlocks(player, player.getBoundingBox().deflate(0.001)) : false;
    }

    private BlockPos getValidDrillBlock(ClientLevel level, BlockPos pos) {
        BlockState blockState = level.getBlockState(pos);
        return !blockState.isAir() && !blockState.liquid() && !(blockState.getDeklaifmvpSpeed(level, pos) < 0.0F) ? pos : null;
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        this.rw121.clear();
        this.currentTarget = null;
        this.originalSlot = this.swappedInventorySlot = -1;
    }

    public static boolean isBlockMoveActive(LocalPlayer player) {
        NoClipModule enabled = ModuleManager.INSTANCE.getEnabled(NoClipModule.class);
        return enabled != null && 
            enabled.mode.is("ReallyWorld Fly") ? player != null && 
            player == Minecraft.getInstance().player && 
            player.isAlive() && 
            !player.isPassenger() && 
            !player.isSpectator() && 
            player.getAbilities().flying : false;
    }

    @Subscribe(priority = -90)
    public void onPacketSend(PacketSendEvent event) {
        if (event.getPhase() == klodovka.klaifmvp.event.network.PacketSendEvent.Phase.PRE && 
            this.mode.is("Rw 1.21") && 
            this.rw121.buffer(event.getConnection(), event.getPacket())) {
            event.cancel();
        }
    }

    @Subscribe(priority = 100)
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPhase() == klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase.PRE && 
            (event.getPacket() instanceof ClientboundPlayerPositionPacket || 
            event.getPacket() instanceof ClientboundRespawnPacket)) {
            this.rw121.interrupt(event.getConnection());
        }
    }

    public static float getNetworkYaw(LocalPlayer player) {
        NoClipModule module = (NoClipModule) ModuleManager.INSTANCE.getEnabled(NoClipModule.class);
        if (module == null || !module.mode.is("ReallyWorld Fly") || !isBlockMoveActive(player) || !module.isNearOrInsideActive()) {
            return Float.NaN;
        }
        Vec2 movement = player.input.getMoveVector();
        return movement.lengthSquared() > 0.0F ? StrafeModule.movementYaw(player, movement) : Float.NaN;
    }

    private void selectBestTool(LocalPlayer player, BlockState blockState) {
        int var3 = -1;
        float var4 = 1.0F;
        for (int index = 0; index < 9; index++) {
            ItemStack item = player.getInventory().getItem(index);
            if (!item.isEmpty()) {
                float deklaifmvpSpeed = item.getDeklaifmvpSpeed(blockState);
                if (deklaifmvpSpeed > var4) {
                    var4 = deklaifmvpSpeed;
                    var3 = index;
                }
            }
        }
        if (var3 >= 0) {
            if (this.originalSlot == -1) {
                this.originalSlot = player.getInventory().getSelectedSlot();
            }
            if (this.swappedInventorySlot != -1) {
                InventoryClicks.swapWithHotbar(this.swappedInventorySlot, this.originalSlot);
                this.swappedInventorySlot = -1;
            }
            if (player.getInventory().getSelectedSlot() != var3) {
                player.getInventory().setSelectedSlot(var3);
                player.connection.send(new ServerboundSetCarriedItemPacket(var3));
            }
        } else {
            int swappedInventorySlot = -1;
            for (int index2 = 9; index2 < 36; index2++) {
                ItemStack item2 = player.getInventory().getItem(index2);
                if (!item2.isEmpty()) {
                    float deklaifmvpSpeed2 = item2.getDeklaifmvpSpeed(blockState);
                    if (deklaifmvpSpeed2 > var4) {
                        var4 = deklaifmvpSpeed2;
                        swappedInventorySlot = index2;
                    }
                }
            }
            if (swappedInventorySlot != -1) {
                if (this.originalSlot == -1) {
                    this.originalSlot = player.getInventory().getSelectedSlot();
                }
                if (this.swappedInventorySlot != swappedInventorySlot) {
                    if (this.swappedInventorySlot != -1) {
                        InventoryClicks.swapWithHotbar(this.swappedInventorySlot, this.originalSlot);
                    }
                    InventoryClicks.swapWithHotbar(swappedInventorySlot, this.originalSlot);
                    this.swappedInventorySlot = swappedInventorySlot;
                }
                player.getInventory().setSelectedSlot(this.originalSlot);
            }
        }
    }
}
