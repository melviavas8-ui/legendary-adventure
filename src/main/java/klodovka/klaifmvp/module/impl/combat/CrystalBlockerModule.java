package klodovka.klaifmvp.module.impl.combat;

import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.combat.CombatInteractions;
import klodovka.klaifmvp.combat.ExplosionDamage;
import klodovka.klaifmvp.combat.MiningController;
import klodovka.klaifmvp.combat.MiningController.State;
import klodovka.klaifmvp.combat.RotationTelemetry;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.input.KeyboardMovementEvent;
import klodovka.klaifmvp.event.player.PlayerSyncPostEvent;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.inventory.BorrowedHotbarSlot;
import klodovka.klaifmvp.inventory.InventoryActionManager;
import klodovka.klaifmvp.inventory.InventoryClicks;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.rotation.RotationManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class CrystalBlockerModule extends Module implements MinecraftAccess {

    private int lastPlaceTick;

    private BorrowedHotbarSlot borrowedObsidian;

    private int lastBreakTick;

    public final NumberSetting placeDelay;

    private Object activeLevel;

    private int selectedObsidianSlot;

    public final BooleanSetting breakObstacles = this.register(new BooleanSetting("Ломать препятствия", true));

    private Object activePlayer;

    public final BooleanSetting takeFromInventory = this.register(new BooleanSetting("Брать из инвентаря", true));

    private BlockPos miningPos;

    private int originalSlot;

    private static final Direction[] SIDES = new Direction[] { Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST };

    private Vec3 miningAim;

    private int miningToolSlot;

    private boolean canBreak(Minecraft client, LocalPlayer player, BlockPos pos, BlockState blockState) {
        if (!ExplosionDamage.isSolidBreakableBlock(blockState) || blockState.is(Blocks.BEDROCK)) {
            return false;
        } else if (CombatInteractions.hasBlockingEntity(client, pos)) {
            return false;
        } else {
            double var5 = player.blockInteractionRange() + 0.25;
            return ExplosionDamage.distanceSquaredToBlock(player.getEyePosition(), pos) <= var5 * var5;
        }
    }

    private void releaseObsidian(Minecraft client) {
        if (this.borrowedObsidian != null) {
            this.borrowedObsidian.release();
            if (!this.borrowedObsidian.isDone()) {
                return;
            }
            this.borrowedObsidian = null;
        }
        if (client.player != null && this.originalSlot >= 0) {
            this.selectObsidianSlot(client.player, this.originalSlot);
        }
        this.originalSlot = -1;
        this.selectedObsidianSlot = -1;
    }

    public CrystalBlockerModule() {
        super("CrystalBlocker", "Закрывает ноги четырьмя блоками обсидиана от взрывов кристаллов", ModuleCategory.COMBAT, -1);
        this.placeDelay = this.register(new NumberSetting("Задержка установки", 1.0, 0.0, 5.0, 1.0, " тиков"));
        this.lastPlaceTick = -100;
        this.lastBreakTick = -100;
        this.originalSlot = -1;
        this.selectedObsidianSlot = -1;
        this.miningToolSlot = -1;
    }

    private void selectObsidianSlot(LocalPlayer player, int var2) {
        if (player.getInventory().getSelectedSlot() != var2) {
            player.getInventory().setSelectedSlot(var2);
            if (player.connection != null) {
                player.connection.send(new ServerboundSetCarriedItemPacket(var2));
            }
        }
    }

    private Vec3 findBreakAimPoint(Minecraft client, LocalPlayer player, BlockPos pos) {
        Vec3 eyePosition = player.getEyePosition();
        Vec3 vector = Vec3.atCenterOf(pos);
        BlockHitResult blockHitResult = client.level.clip(new ClipContext(eyePosition, vector, Block.OUTLINE, Fluid.NONE, player));
        if (blockHitResult.getType() == Type.BLOCK && blockHitResult.getBlockPos().equals(pos)) {
            return blockHitResult.getLocation();
        } else {
            VoxelShape shape = client.level.getBlockState(pos).getShape(client.level, pos);
            if (shape.isEmpty()) {
                shape = client.level.getBlockState(pos).getCollisionShape(client.level, pos);
            }
            if (shape.isEmpty()) {
                return null;
            } else {
                AABB bounds = shape.bounds();
                double[] values = new double[] { 0.12, 0.5, 0.88 };
                Vec3 vector2 = null;
                double var11 = Double.MAX_VALUE;
                for (Direction direction : Direction.values()) {
                    for (double var20 : values) {
                        for (double var25 : values) {
                            double var27 = bounds.minX + (bounds.maxX - bounds.minX) * var20;
                            double var29 = bounds.minY + (bounds.maxY - bounds.minY) * var25;
                            double var31 = bounds.minZ + (bounds.maxZ - bounds.minZ) * var25;
                            Vec3 vector3 = (switch(direction) {
                                case DOWN ->
                                    new Vec3(var27, bounds.minY, var31);
                                case UP ->
                                    new Vec3(var27, bounds.maxY, var31);
                                case NORTH ->
                                    new Vec3(var27, var29, bounds.minZ);
                                case SOUTH ->
                                    new Vec3(var27, var29, bounds.maxZ);
                                case WEST ->
                                    new Vec3(bounds.minX, var29, var31);
                                case EAST ->
                                    new Vec3(bounds.maxX, var29, var31);
                            }).add(pos.getX(), pos.getY(), pos.getZ());
                            Vec3 vector4 = new Vec3(direction.getStepX(), direction.getStepY(), direction.getStepZ());
                            Vec3 vector5 = vector3.add(vector4.scale(0.06));
                            BlockHitResult blockHitResult2 = client.level.clip(new ClipContext(
                                eyePosition, 
                                vector5, 
                                Block.OUTLINE, 
                                Fluid.NONE, 
                                player));
                            if (blockHitResult2.getType() == Type.BLOCK && blockHitResult2.getBlockPos().equals(pos)) {
                                double var37 = eyePosition.distanceToSqr(blockHitResult2.getLocation());
                                if (var37 < var11) {
                                    var11 = var37;
                                    vector2 = blockHitResult2.getLocation();
                                }
                            }
                        }
                    }
                }
                return vector2;
            }
        }
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.stopMining();
        this.releaseObsidian(mc);
        this.reset();
    }

    private boolean isClearForPlacement(Minecraft client, BlockPos pos) {
        return CombatInteractions.isReplaceable(client, pos);
    }

    @Subscribe(priority = -1000)
    public void onInput(KeyboardMovementEvent event) {
        if (this.isEnabled() && 
            mc.player != null && 
            RotationManager.isActive() && 
            !RotationManager.isClientOnly() && 
            RotationTelemetry.INSTANCE.ownsTick(mc.player.tickCount)) {
            Vec2 vector = RotationTelemetry.correctMovement(RotationManager.getFreeYaw(), mc.player.getYRot(), event.getMoveVector());
            Input keyPresses = event.getKeyPresses();
            event.setMoveVector(vector);
            event.setKeyPresses(new Input(
                vector.y > 0.0F, 
                vector.y < 0.0F, 
                vector.x > 0.0F, 
                vector.x < 0.0F, 
                keyPresses.jump(), 
                keyPresses.shift(), 
                keyPresses.sprint()));
        }
    }

    private void reset() {
        this.activeLevel = null;
        this.activePlayer = null;
        this.lastPlaceTick = -100;
        this.lastBreakTick = -100;
        this.miningPos = null;
        this.miningAim = null;
    }

    @Override
    public void onDisable() {
        this.stopMining();
        this.releaseObsidian(mc);
        this.reset();
    }

    @Subscribe(priority = 850)
    public void onPlayerTick(PlayerTickEvent event) {
        if (event.isPre()) {
            Minecraft client = Minecraft.getInstance();
            LocalPlayer activePlayer = event.getPlayer();
            if (activePlayer != null && 
                client.level != null && 
                client.gameMode != null && 
                client.gui.screen() == null && 
                client.mouseHandler.isMouseGrabbed() && 
                activePlayer.isAlive() && 
                !activePlayer.isSpectator() && 
                !activePlayer.isPassenger()) {
                if (this.activePlayer != activePlayer || this.activeLevel != client.level) {
                    this.stopMining();
                    this.releaseObsidian(client);
                    this.activePlayer = activePlayer;
                    this.activeLevel = client.level;
                    this.lastPlaceTick = -100;
                    this.lastBreakTick = -100;
                }
                MiningController miningController = MiningController.INSTANCE;
                if (miningController.isMining(this)) {
                    if (this.miningPos != null && !this.isClearForPlacement(client, this.miningPos)) {
                        miningController.startMining(
                            this, 
                            this.miningPos, 
                            this.miningAim != null ? this.miningAim : Vec3.atCenterOf(this.miningPos), 
                            false, 
                            false, 
                            false, 
                            false);
                    }
                    miningController.updateMiningTick();
                    if (this.miningPos == null || 
                        this.isClearForPlacement(client, this.miningPos) || 
                        miningController.getState() == State.BROKEN || 
                        miningController.getState() == State.STUCK) {
                        if (this.miningPos != null && this.isClearForPlacement(client, this.miningPos)) {
                            this.lastBreakTick = activePlayer.tickCount;
                        }
                        this.stopMining();
                    }
                } else if (!miningController.isMiningAny()) {
                    if (this.equipObsidian(client, activePlayer)) {
                        if (activePlayer.tickCount - this.lastBreakTick >= 2) {
                            if (activePlayer.tickCount - this.lastPlaceTick >= this.placeDelay.getValue().intValue()) {
                                BlockPos pos = activePlayer.blockPosition();
                                for (Direction direction : SIDES) {
                                    BlockPos pos2 = pos.relative(direction).immutable();
                                    BlockState blockState = client.level.getBlockState(pos2);
                                    if (!blockState.is(Blocks.OBSIDIAN) && 
                                        !blockState.is(Blocks.BEDROCK) && 
                                        CombatInteractions.isReplaceable(client, pos2) && 
                                        !CombatInteractions.hasBlockingEntity(client, pos2)) {
                                        boolean active = RotationManager.isActive();
                                        boolean var13 = CombatInteractions.placeBlock(client, activePlayer, pos2, true, false, true, true);
                                        if (!active && RotationManager.isActive()) {
                                            RotationManager.clearToFreeLook();
                                        }
                                        if (var13) {
                                            this.lastPlaceTick = activePlayer.tickCount;
                                            return;
                                        }
                                    }
                                }
                                for (Direction direction2 : SIDES) {
                                    BlockPos miningPos = pos.relative(direction2).immutable();
                                    BlockState blockState2 = client.level.getBlockState(miningPos);
                                    if (!blockState2.is(Blocks.OBSIDIAN) && 
                                        !blockState2.is(Blocks.BEDROCK) && 
                                        !CombatInteractions.isReplaceable(client, miningPos) && 
                                        this.breakObstacles.getValue() && 
                                        this.canBreak(client, activePlayer, miningPos, blockState2)) {
                                        this.miningToolSlot = MiningController.findOptimalTool(blockState2);
                                        if (this.miningToolSlot >= 0) {
                                            this.selectObsidianSlot(activePlayer, this.miningToolSlot);
                                        }
                                        Vec3 miningAim = this.findBreakAimPoint(client, activePlayer, miningPos);
                                        if (miningAim == null) {
                                            miningAim = ExplosionDamage.getVisibleSupportAimPoint(miningPos, activePlayer.getEyePosition(), (float) activePlayer.blockInteractionRange());
                                        }
                                        if (miningAim != null && 
                                            MiningController.INSTANCE.startMining(
                                            this, 
                                            miningPos, 
                                            miningAim, 
                                            false, 
                                            false, 
                                            false, 
                                            false)) {
                                            this.miningPos = miningPos;
                                            this.miningAim = miningAim;
                                            return;
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                this.stopMining();
                if (activePlayer == null || client.level == null) {
                    this.releaseObsidian(client);
                }
            }
        }
    }

    private boolean equipObsidian(Minecraft client, LocalPlayer player) {
        if (this.borrowedObsidian != null) {
            if (!this.borrowedObsidian.isDone()) {
                if (!this.borrowedObsidian.isHeld()) {
                    return false;
                }
                return player.getMainHandItem().is(Items.OBSIDIAN);
            }
            this.borrowedObsidian = null;
        }
        if (this.originalSlot == -1) {
            this.originalSlot = player.getInventory().getSelectedSlot();
        }
        if (this.selectedObsidianSlot >= 0 && 
            this.selectedObsidianSlot < 9 && 
            player.getInventory()
            .getItem(this.selectedObsidianSlot)
            .is(Items.OBSIDIAN)) {
            this.selectObsidianSlot(player, this.selectedObsidianSlot);
            return player.getMainHandItem().is(Items.OBSIDIAN);
        } else {
            this.selectedObsidianSlot = -1;
            for (int selectedObsidianSlot = 0; selectedObsidianSlot < 9; selectedObsidianSlot++) {
                if (player.getInventory().getItem(selectedObsidianSlot).is(Items.OBSIDIAN)) {
                    this.selectedObsidianSlot = selectedObsidianSlot;
                    this.selectObsidianSlot(player, selectedObsidianSlot);
                    return player.getMainHandItem().is(Items.OBSIDIAN);
                }
            }
            if (this.takeFromInventory.getValue() && !InventoryActionManager.isBusy()) {
                int inventorySlot = InventoryClicks.findInventorySlot(player, stack -> stack.is(Items.OBSIDIAN));
                if (inventorySlot < 0) {
                    return false;
                } else {
                    this.borrowedObsidian = InventoryActionManager.borrowTool(this, inventorySlot, this.originalSlot, () -> this.isEnabled() && 
                        mc.player == player && 
                        mc.level != null && 
                        client.gui.screen() == null && 
                        player.isAlive());
                    return this.borrowedObsidian != null && this.borrowedObsidian.isHeld() && player.getMainHandItem().is(Items.OBSIDIAN);
                }
            } else {
                return false;
            }
        }
    }

    @Subscribe(priority = 850)
    public void onPlayerSyncPost(PlayerSyncPostEvent event) {
        if (this.isEnabled() && 
            this.miningPos != null && 
            mc.player != null && 
            mc.level != null && 
            event.getPlayer() == mc.player && 
            MiningController.INSTANCE.isMining(this)) {
            MiningController.INSTANCE.continueMiningBeforeMovement(this, mc.player.getEyePosition(), RotationManager.getServerYaw(), RotationManager.getServerPitch());
        }
    }

    private void stopMining() {
        MiningController.INSTANCE.stopMining(this);
        if (mc.player != null && 
            RotationManager.isActive() && 
            RotationTelemetry.INSTANCE.ownsAppliedRotation(RotationManager.getServerYaw(), RotationManager.getServerPitch())) {
            RotationManager.clearToFreeLook();
        }
        RotationTelemetry.INSTANCE.reset();
        this.miningPos = null;
        this.miningAim = null;
        this.miningToolSlot = -1;
    }

    @Override
    public void onEnable() {
        this.reset();
    }
}
