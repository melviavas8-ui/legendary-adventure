package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.module.impl.movement.NoClipModule;
import klodovka.klaifmvp.module.impl.player.NoPushModule;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerPoseMixin {

    @Inject(method = "isPushedByFluid()Z", at = @At("HEAD"), cancellable = true)
    private void cancelFluidPush(CallbackInfoReturnable<Boolean> callback) {
        if (NoPushModule.shouldCancelFluidPush((Player) (Object) (Object) this)) {
            callback.setReturnValue(false);
        }
    }

    @Inject(method = "updatePlayerPose", at = @At("HEAD"), cancellable = true)
    private void onUpdatePlayerPose(CallbackInfo callback) {
        if (NoClipModule.isNoClipActive()) {
            Player player = (Player) (Object) (Object) this;
            if (player.isFallFlying()) {
                player.setPose(Pose.FALL_FLYING);
            } else if (player.isSleeping()) {
                player.setPose(Pose.SLEEPING);
            } else if (player.isShiftKeyDown() && !player.getAbilities().flying) {
                player.setPose(Pose.CROUCHING);
            } else {
                player.setPose(Pose.STANDING);
            }
            callback.cancel();
        }
    }

    @Inject(method = "canPlayerFitWithinBlocksAndEntitiesWhen", at = @At("HEAD"), cancellable = true)
    private void onCanPlayerFit(Pose pose, CallbackInfoReturnable<Boolean> callback) {
        if (NoClipModule.isNoClipActive()) {
            if (pose == Pose.SWIMMING) {
                callback.setReturnValue(false);
            } else if (pose == Pose.STANDING || pose == Pose.CROUCHING) {
                callback.setReturnValue(true);
            }
        }
    }
}
