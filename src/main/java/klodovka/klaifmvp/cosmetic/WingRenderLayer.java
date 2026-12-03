package klodovka.klaifmvp.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import klodovka.klaifmvp.cosmetic.WingFrames.Frame;
import klodovka.klaifmvp.mixin.AvatarWingsAccessor;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;

public final class WingRenderLayer extends RenderLayer<AvatarRenderState, PlayerModel> {

    public void submit(
        PoseStack pose, 
        SubmitNodeCollector submitNodeCollector, 
        int var3, 
        AvatarRenderState avatarRenderState, 
        float var5, 
        float var6) {
        Frame frame = ((AvatarWingsAccessor) avatarRenderState).daamky$wings();
        if (frame != null && !avatarRenderState.isInvisible && !avatarRenderState.isSpectator) {
            var draws = WingModels.INSTANCE.attachedFrame(
                frame.style(), 
                avatarRenderState.ageInTicks / 20.0F, 
                avatarRenderState.walkAnimationSpeed * 3.0F, 
                avatarRenderState.fallFlyingScale(), 
                frame.size());
            pose.pushPose();
            this.getParentModel().body.translateAndRotate(pose);
            CosmeticSubmit.submit(
                pose, 
                submitNodeCollector, 
                var3, 
                Identifier.fromNamespaceAndPath("daamky", "cosmetics/" + frame.style().texture + ".png"), 
                draws);
            pose.popPose();
        }
    }

    public WingRenderLayer(RenderLayerParent<AvatarRenderState, PlayerModel> renderLayerParent) {
        super(renderLayerParent);
    }
}
