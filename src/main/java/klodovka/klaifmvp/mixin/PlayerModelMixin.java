package klodovka.klaifmvp.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import klodovka.klaifmvp.dance.DanceController.Frame;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {

    @Inject(method = "translateToHand(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;)V", at = @At("TAIL"))
    private void daamky$followWrist(AvatarRenderState avatarRenderState, HumanoidArm humanoidArm, PoseStack pose, CallbackInfo callback) {
        Frame frame = ((AvatarDanceAccessor) avatarRenderState).daamky$dance();
        if (frame != null) {
            float var6 = (humanoidArm == HumanoidArm.LEFT ? frame.pose().leftArm() : frame.pose().rightArm()).bend() * frame.weight();
            pose.translate(0.0F, 0.25F, 0.0F);
            pose.mulPose(new Matrix4f().rotation(new Quaternionf().rotationX(var6)));
            pose.translate(0.0F, -0.25F, 0.0F);
        }
    }
}
