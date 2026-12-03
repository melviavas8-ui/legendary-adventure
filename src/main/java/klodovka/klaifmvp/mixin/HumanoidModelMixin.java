package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.dance.DanceController;
import klodovka.klaifmvp.dance.DanceController.Frame;
import klodovka.klaifmvp.dance.DancePose;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {

    @Unique
    private boolean daamky$hadDance;

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void daamky$animateDance(HumanoidRenderState humanoidRenderState, CallbackInfo callback) {
        Frame frame = humanoidRenderState instanceof AvatarDanceAccessor avatarDanceAccessor ? avatarDanceAccessor.daamky$dance() : null;
        if (frame != null) {
            DanceController.apply((HumanoidModel<?>) (Object) (Object) this, frame);
            this.daamky$hadDance = true;
        } else if (this.daamky$hadDance) {
            DancePose.reset((HumanoidModel<?>) (Object) (Object) this);
            this.daamky$hadDance = false;
        }
    }
}
