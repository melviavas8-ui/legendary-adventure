package klodovka.klaifmvp.dance;

import com.mojang.blaze3d.vertex.PoseStack;
import klodovka.klaifmvp.dance.DanceController.Frame;
import klodovka.klaifmvp.mixin.AvatarDanceAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public final class DanceDigitLayer extends RenderLayer<AvatarRenderState, PlayerModel> {

    public DanceDigitLayer(RenderLayerParent<AvatarRenderState, PlayerModel> renderLayerParent) {
        super(renderLayerParent);
    }

    private static void digit(
        PoseStack pose, 
        SubmitNodeCollector submitNodeCollector, 
        ModelPart modelPart, 
        float var3, 
        String var4, 
        float var5) {
        pose.pushPose();
        modelPart.translateAndRotate(pose);
        pose.translate(0.0F, 0.25F, 0.0F);
        pose.mulPose(new Matrix4f().rotation(new Quaternionf().rotationX(var3)));
        pose.translate(0.0F, -0.25F, 0.0F);
        pose.translate(0.0F, 0.56F, 0.0F);
        Matrix3f matrix = new Matrix3f(pose.last().pose()).invert();
        pose.mulPose(new Matrix4f(matrix));
        pose.mulPose(new Matrix4f().rotation(Minecraft.getInstance().gameRenderer.mainCamera().rotation()));
        pose.translate(0.0F, 0.0F, 0.2F);
        DanceDigitRenderer.submit(pose, submitNodeCollector, var4, var5);
        pose.popPose();
    }

    public void submit(
        PoseStack pose, 
        SubmitNodeCollector submitNodeCollector, 
        int var3, 
        AvatarRenderState avatarRenderState, 
        float var5, 
        float var6) {
        Frame frame = ((AvatarDanceAccessor) avatarRenderState).daamky$dance();
        if (frame != null && 
            frame.dance() == DanceStyle.SIX_SEVEN && 
            !(frame.weight() <= 0.01F) && 
            !avatarRenderState.isInvisible && 
            !avatarRenderState.isSpectator) {
            PlayerModel parentModel = this.getParentModel();
            digit(
                pose, 
                submitNodeCollector, 
                parentModel.rightArm, 
                frame.pose()
                .rightArm()
                .bend() * frame.weight(), 
                DanceDigitRenderer.rightHandDigit(), 
                frame.weight());
            digit(
                pose, 
                submitNodeCollector, 
                parentModel.leftArm, 
                frame.pose()
                .leftArm()
                .bend() * frame.weight(), 
                DanceDigitRenderer.leftHandDigit(), 
                frame.weight());
        }
    }
}
