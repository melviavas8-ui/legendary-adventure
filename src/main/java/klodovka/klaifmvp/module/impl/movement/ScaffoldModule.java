package klodovka.klaifmvp.module.impl.movement;

import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.input.KeyboardMovementEvent;
import klodovka.klaifmvp.event.player.PlayerPositionSentEvent;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.rotation.MovementCorrection;
import klodovka.klaifmvp.rotation.RotationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class ScaffoldModule extends Module {

    private static final Direction[] SUPPORT_ORDER = new Direction[] { Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.UP };

    private int selectedSlot;

    private int lastPlacementTick;

    private BlockPos lastTarget;

    private int originalSlot = -1;

    private Placement findPlacement(Minecraft client, LocalPlayer player, BlockPos pos) {
        for (Direction direction : SUPPORT_ORDER) {
            BlockPos pos2 = pos.relative(direction);
            BlockState blockState = client.level.getBlockState(pos2);
            if (!blockState.isAir() && 
                !blockState.canBeReplaced() && 
                blockState.getFluidState()
                .isEmpty() && 
                blockState.isFaceSturdy(client.level, pos2, direction.getOpposite())) {
                Direction opposite = direction.getOpposite();
                Vec3 vector = Vec3.atCenterOf(pos2).add(opposite.getStepX() * 0.5, opposite.getStepY() * 0.5, opposite.getStepZ() * 0.5);
                if (player.getEyePosition().distanceToSqr(vector) <= Math.pow(player.blockInteractionRange() + 0.35, 2.0)) {
                    return new Placement(pos2, opposite, vector);
                }
            }
        }
        return null;
    }

    private BlockPos findTarget(Minecraft client, LocalPlayer player) {
        int var3 = (int) Math.floor(player.getY() - 0.05) - 1;
        BlockPos pos = new BlockPos((int) Math.floor(player.getX()), var3, (int) Math.floor(player.getZ()));
        if (replaceable(client, pos) && !blocked(client, pos)) {
            return pos;
        } else {
            Vec3 deltaMovement = player.getDeltaMovement();
            double var6 = deltaMovement.x;
            double var8 = deltaMovement.z;
            if (Math.abs(var6) + Math.abs(var8) < 0.01 && player.input != null) {
                float var10 = player.getYRot() * (float) (Math.PI / 180.0);
                double var11 = player.input.keyPresses.forward() ? 1.0 : 0.0;
                double var13 = player.input.keyPresses.left() ? 1.0 : 0.0;
                double var15 = player.input.keyPresses.right() ? 1.0 : 0.0;
                var6 = -Math.sin(var10) * var11 + Math.cos(var10) * var13 - Math.cos(var10) * var15;
                var8 = Math.cos(var10) * var11 + Math.sin(var10) * var13 - Math.sin(var10) * var15;
            }
            double var17 = Math.hypot(var6, var8);
            if (var17 < 0.01) {
                return null;
            } else {
                int var12 = (int) Math.floor(player.getX() + var6 / var17 * 0.72);
                int var18 = (int) Math.floor(player.getZ() + var8 / var17 * 0.72);
                BlockPos pos2 = new BlockPos(var12, var3, var18);
                return replaceable(client, pos2) && !blocked(client, pos2) ? pos2 : null;
            }
        }
    }

    @Override
    public void onDisable() {
        this.restoreSlot();
        this.lastTarget = null;
        this.lastPlacementTick = Integer.MIN_VALUE;
        RotationManager.disengage();
    }

    @Subscribe(priority = 700)
    public void onMotionPost(PlayerPositionSentEvent event) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (event.isMovementAllowed() && 
            this.isEnabled() && 
            player != null && 
            client.level != null && 
            client.gameMode != null && 
            client.gui.screen() == null && 
            this.lastTarget != null && 
            player.getMainHandItem()
            .getItem() instanceof BlockItem) {
            if (this.lastPlacementTick != player.tickCount) {
                if (replaceable(client, this.lastTarget) && !blocked(client, this.lastTarget)) {
                    Placement placement = this.findPlacement(client, player, this.lastTarget);
                    if (placement != null) {
                        aimAt(player, placement.hitPoint());
                        client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, new BlockHitResult(placement.hitPoint(), placement.face(), placement.support(), false));
                        this.lastPlacementTick = player.tickCount;
                    }
                }
            }
        }
    }

    public ScaffoldModule() {
        super("Scaffold", "Быстрая установка блоков под игроком с серверной ротацией", ModuleCategory.MOVEMENT, -1);
        this.selectedSlot = -1;
        this.lastPlacementTick = Integer.MIN_VALUE;
    }

    private int selectBlock(LocalPlayer player) {
        if (this.selectedSlot >= 0 && this.selectedSlot < 9 && isPlaceableBlock(player.getInventory().getItem(this.selectedSlot))) {
            this.selectSlot(player, this.selectedSlot);
            return this.selectedSlot;
        } else {
            this.selectedSlot = -1;
            for (int selectedSlot = 0; selectedSlot < 9; selectedSlot++) {
                if (isPlaceableBlock(player.getInventory().getItem(selectedSlot))) {
                    this.selectedSlot = selectedSlot;
                    this.selectSlot(player, selectedSlot);
                    return selectedSlot;
                }
            }
            return -1;
        }
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.restoreSlot();
        this.lastTarget = null;
        this.lastPlacementTick = Integer.MIN_VALUE;
        RotationManager.clearToFreeLook();
    }

    private static boolean isPlaceableBlock(ItemStack stack) {
        if (!stack.isEmpty() && stack.getItem() instanceof BlockItem blockItem) {
            Minecraft client = Minecraft.getInstance();
            if (client.level == null) {
                return false;
            } else {
                BlockState blockState = blockItem.getBlock().defaultBlockState();
                return !blockState.is(Blocks.AIR) && 
                    blockState.getFluidState()
                    .isEmpty() && 
                    blockState.isCollisionShapeFullBlock(client.level, client.player == null ? BlockPos.ZERO : client.player.blockPosition());
            }
        } else {
            return false;
        }
    }

    @Subscribe(priority = -900)
    public void onInput(KeyboardMovementEvent event) {
        if (this.isEnabled() && RotationManager.isActive() && !RotationManager.isClientOnly() && Minecraft.getInstance().player != null) {
            MovementCorrection.fixMovement(event, RotationManager.getFreeYaw());
        }
    }

    @Subscribe(priority = 900)
    public void onPlayerTick(PlayerTickEvent event) {
        if (event.isPre()) {
            Minecraft client = Minecraft.getInstance();
            LocalPlayer player = event.getPlayer();
            if (player != null && 
                client.level != null && 
                client.gameMode != null && 
                client.gui.screen() == null && 
                !player.isSpectator() && 
                !player.getAbilities().flying && 
                !player.isFallFlying() && 
                !player.isPassenger()) {
                int var4 = this.selectBlock(player);
                if (var4 < 0) {
                    this.clearAim(player, false);
                } else {
                    BlockPos lastTarget = this.findTarget(client, player);
                    if (lastTarget == null) {
                        this.clearAim(player, false);
                    } else {
                        Placement placement = this.findPlacement(client, player, lastTarget);
                        if (placement == null) {
                            this.clearAim(player, false);
                        } else {
                            aimAt(player, placement.hitPoint());
                            this.lastTarget = lastTarget;
                        }
                    }
                }
            } else {
                this.clearAim(player, true);
            }
        }
    }

    private void restoreSlot() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && this.originalSlot >= 0 && this.originalSlot < 9) {
            this.selectSlot(player, this.originalSlot);
        }
        this.originalSlot = -1;
        this.selectedSlot = -1;
    }

    private static boolean replaceable(Minecraft client, BlockPos pos) {
        return client.level.getBlockState(pos).canBeReplaced() && client.level.getBlockState(pos).getFluidState().isEmpty();
    }

    private static boolean hasMovementInput(LocalPlayer player) {
        if (player == null) {
            return false;
        } else {
            if (player.input != null) {
                Input input = player.input.keyPresses;
                if (input.forward() || input.backward() || input.left() || input.right()) {
                    return true;
                }
            }
            return Math.abs(player.getDeltaMovement().x) + Math.abs(player.getDeltaMovement().z) > 0.015;
        }
    }

    private static boolean blocked(Minecraft client, BlockPos pos) {
        AABB bounds = new AABB(pos);
        return client.level.getEntities(null, bounds).stream().anyMatch(entity -> entity.isAlive() && !(entity instanceof ItemEntity));
    }

    @Override
    public void onEnable() {
        LocalPlayer player = Minecraft.getInstance().player;
        this.originalSlot = player == null ? -1 : player.getInventory().getSelectedSlot();
        this.selectedSlot = -1;
        this.lastTarget = null;
        this.lastPlacementTick = Integer.MIN_VALUE;
    }

    private static void aimAt(LocalPlayer player, Vec3 vector) {
        Vec3 vector2 = vector.subtract(player.getEyePosition());
        float var3 = (float) Math.toDegrees(Math.atan2(-vector2.x, vector2.z));
        float var4 = (float) (-Math.toDegrees(Math.atan2(vector2.y, Math.hypot(vector2.x, vector2.z))));
        RotationManager.setRotation(var3, var4);
    }

    private void selectSlot(LocalPlayer player, int var2) {
        if (player.getInventory().getSelectedSlot() != var2) {
            player.getInventory().setSelectedSlot(var2);
        }
    }

    private void clearAim(LocalPlayer player, boolean var2) {
        if (var2 || !hasMovementInput(player)) {
            this.lastTarget = null;
            if (RotationManager.isActive()) {
                RotationManager.clearToFreeLook();
            }
        }
    }

    record Placement(BlockPos support, Direction face, Vec3 hitPoint) {
    }
}
