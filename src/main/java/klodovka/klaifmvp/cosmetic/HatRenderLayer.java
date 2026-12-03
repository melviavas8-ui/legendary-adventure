package klodovka.klaifmvp.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import klodovka.klaifmvp.cosmetic.HatFrames.Frame;
import klodovka.klaifmvp.mixin.AvatarHatAccessor;
import klodovka.klaifmvp.render.AccentColors;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;

public final class HatRenderLayer extends RenderLayer<AvatarRenderState, PlayerModel> {

    public HatRenderLayer(RenderLayerParent<AvatarRenderState, PlayerModel> renderLayerParent) {
        super(renderLayerParent);
    }

    public void submit(
        PoseStack pose, 
        SubmitNodeCollector submitNodeCollector, 
        int var3, 
        AvatarRenderState avatarRenderState, 
        float var5, 
        float var6) {
        Frame frame = ((AvatarHatAccessor) avatarRenderState).daamky$hat();
        if (frame != null && !avatarRenderState.isInvisible && !avatarRenderState.isSpectator) {
            var draws = HatModels.INSTANCE.frame(frame.style(), avatarRenderState.ageInTicks / 20.0F);
            pose.pushPose();
            this.getParentModel().head.translateAndRotate(pose);
            HatModels.fitToHead(pose, frame.size(), HumanoidArmorLayer.shouldRender(avatarRenderState.headEquipment, EquipmentSlot.HEAD));
            CosmeticSubmit.submit(
                pose, 
                submitNodeCollector, 
                var3, 
                Identifier.fromNamespaceAndPath("daamky", frame.style()
                .texture()), 
                draws, 
                frame.style() == HatStyle.CROWN ? AccentColors.getAccent() : 0);
            pose.popPose();
        }
    }
}
