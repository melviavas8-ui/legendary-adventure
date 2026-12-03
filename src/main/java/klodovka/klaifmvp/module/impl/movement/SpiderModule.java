package klodovka.klaifmvp.module.impl.movement;

import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.DisconnectEvent;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.input.KeyboardMovementEvent;
import klodovka.klaifmvp.event.player.PlayerMotionEvent;
import klodovka.klaifmvp.event.player.PlayerPositionSentEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class SpiderModule extends Module implements MinecraftAccess {

    private boolean placedThisFall;

    private Float requestedPitch;

    private Object player;

    private BlockHitResult pendingHit;

    private Object level;

    private Float cameraPitch;

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.reset();
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        if (this.player != mc.player || this.level != mc.level) {
            this.reset();
            this.player = mc.player;
            this.level = mc.level;
        }
        if (!this.canOperate()) {
            this.placedThisFall = false;
            this.pendingHit = null;
            this.requestedPitch = null;
        } else {
            double var2 = mc.player.getDeltaMovement().y;
            if (mc.player.onGround() || var2 > 0.015) {
                this.placedThisFall = false;
            } else if (!(var2 >= -0.03)) {
                this.prepareHeadPlacement();
            }
        }
    }

    @Subscribe
    public void afterMotion(PlayerPositionSentEvent event) {
        if (this.pendingHit != null && mc.player != null && mc.gameMode != null && this.canOperate()) {
            BlockHitResult blockHitResult = this.pendingHit;
            this.pendingHit = null;
            for (int index = 0; index < 8; index++) {
                if (mc.gameMode.useItemOn(mc.player, InteractionHand.OFF_HAND, blockHitResult).consumesAction()) {
                    mc.player.swing(InteractionHand.OFF_HAND, SwingAnimation.DEFAULT, false);
                    this.placedThisFall = true;
                    break;
                }
            }
        }
        this.requestedPitch = null;
        this.restoreCamera();
    }

    private void reset() {
        this.restoreCamera();
        this.placedThisFall = false;
        this.pendingHit = null;
        this.requestedPitch = null;
        this.player = null;
        this.level = null;
    }

    private boolean canOperate() {
        return mc.player != null && 
            mc.level != null && 
            mc.gameMode != null && 
            mc.player.input != null && 
            mc.player.getOffhandItem()
            .is(Items.PLAYER_HEAD) && 
            mc.player.input.keyPresses.forward();
    }

    @Subscribe
    public void onInput(KeyboardMovementEvent event) {
        if (mc.player != null && 
            mc.level != null && 
            mc.player.getOffhandItem()
            .is(Items.PLAYER_HEAD) && 
            event.getKeyPresses()
            .forward() && 
            mc.player.onGround() && 
            this.hasWallAhead()) {
            event.setJump(true);
        }
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        this.reset();
    }

    private void prepareHeadPlacement() {
        if (this.pendingHit == null) {
            Direction direction = mc.player.getDirection();
            Direction opposite = direction.getOpposite();
            BlockPos pos = BlockPos.containing(mc.player.getX(), mc.player.getY() - 0.5, mc.player.getZ());
            BlockPos pos2 = pos.relative(direction);
            if (this.isSolid(pos2) && mc.level.getBlockState(pos).canBeReplaced()) {
                double var5 = pos2.getX() + 0.5 + opposite.getStepX() * 0.5;
                double var7 = pos2.getZ() + 0.5 + opposite.getStepZ() * 0.5;
                if (opposite.getAxis() == Axis.X) {
                    var7 = Mth.clamp(mc.player.getZ(), pos2.getZ() + 0.05, pos2.getZ() + 0.95);
                } else {
                    var5 = Mth.clamp(mc.player.getX(), pos2.getX() + 0.05, pos2.getX() + 0.95);
                }
                Vec3 vector = new Vec3(var5, pos2.getY() + 0.5, var7);
                Vec3 eyePosition = mc.player.getEyePosition();
                if (!(eyePosition.distanceToSqr(vector) > 20.25)) {
                    Vec3 vector2 = vector.subtract(eyePosition);
                    this.requestedPitch = Mth.clamp((float) (-Math.toDegrees(Math.atan2(vector2.y, Math.sqrt(vector2.x * vector2.x + vector2.z * vector2.z)))), -90.0F, 90.0F);
                    this.pendingHit = new BlockHitResult(vector, opposite, pos2, false);
                }
            }
        }
    }

    private void restoreCamera() {
        if (this.cameraPitch != null && mc.player != null && this.player == mc.player) {
            mc.player.setXRot(this.cameraPitch);
        }
        this.cameraPitch = null;
    }

    public SpiderModule() {
        super("Spider", "Подъём у стены с головой во второй руке", ModuleCategory.MOVEMENT, -1);
    }

    @Override
    public void onDisable() {
        this.reset();
    }

    private boolean isSolid(BlockPos pos) {
        return mc.level.getBlockState(pos).isSolidRender();
    }

    private boolean hasWallAhead() {
        BlockPos pos = mc.player.blockPosition().relative(mc.player.getDirection());
        return this.isSolid(pos) || this.isSolid(pos.above()) || this.isSolid(pos.below());
    }

    @Subscribe(priority = -65)
    public void onMotion(PlayerMotionEvent event) {
        if (this.requestedPitch != null && mc.player != null) {
            this.cameraPitch = mc.player.getXRot();
            event.setPitch(this.requestedPitch);
        }
    }
}
