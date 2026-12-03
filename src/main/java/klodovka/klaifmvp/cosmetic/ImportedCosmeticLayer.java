package klodovka.klaifmvp.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Map.Entry;
import klodovka.klaifmvp.cosmetic.ImportedCosmetics.Item;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.joml.Matrix4f;
import org.slf4j.LoggerFactory;

public final class ImportedCosmeticLayer extends RenderLayer<AvatarRenderState, PlayerModel> {

    public ImportedCosmeticLayer(RenderLayerParent<AvatarRenderState, PlayerModel> renderLayerParent) {
        super(renderLayerParent);
    }

    private void renderOn(
        PoseStack pose, 
        SubmitNodeCollector submitNodeCollector, 
        int var3, 
        ModelPart modelPart, 
        Item item, 
        float var6, 
        float var7, 
        float var8, 
        boolean var9) {
        pose.pushPose();
        modelPart.translateAndRotate(pose);
        boolean var10 = modelPart == this.getParentModel().rightLeg || modelPart == this.getParentModel().leftLeg;
        if (item.attach().equals("paws")) {
            pose.translate(0.0, var10 ? 0.75 : 0.625, 0.0);
            if (var10) {
                pose.mulPose(new Matrix4f().rotate(Axis.XP.rotationDegrees(-90.0F)));
            }
        }
        Matrix4f matrix = var9 ? CosmeticBodyTransform.limb(item) : CosmeticBodyTransform.body(item);
        CosmeticSubmit.submit(
            pose, 
            submitNodeCollector, 
            var3, 
            item.texture(), 
            ImportedCosmetics.model(item)
            .frameAt(var6, var7, var8, matrix));
        pose.popPose();
    }

    public void submit(
        PoseStack pose, 
        SubmitNodeCollector submitNodeCollector, 
        int var3, 
        AvatarRenderState avatarRenderState, 
        float var5, 
        float var6) {
        if (!avatarRenderState.isInvisible && !avatarRenderState.isSpectator) {
            var map = CosmeticSync.INSTANCE.importedFor(avatarRenderState.id);
            if (!map.isEmpty()) {
                float var8 = avatarRenderState.ageInTicks / 20.0F;
                float var9 = avatarRenderState.walkAnimationSpeed * 3.0F;
                float var10 = avatarRenderState.fallFlyingScale();
                for (Entry entry : map.entrySet()) {
                    Item item = ImportedCosmetics.get((String) entry.getKey() + "/" + (String) entry.getValue());
                    if (item != null) {
                        try {
                            String var14 = item.attach();
                            switch(var14) {
                                case "head":
                                    this.renderOn(
                                        pose, 
                                        submitNodeCollector, 
                                        var3, 
                                        this.getParentModel().head, 
                                        item, 
                                        var8, 
                                        var9, 
                                        var10, 
                                        false);
                                    break;
                                case "body":
                                    this.renderOn(
                                        pose, 
                                        submitNodeCollector, 
                                        var3, 
                                        this.getParentModel().body, 
                                        item, 
                                        var8, 
                                        var9, 
                                        var10, 
                                        false);
                                    break;
                                case "paws":
                                    this.renderOn(
                                        pose, 
                                        submitNodeCollector, 
                                        var3, 
                                        this.getParentModel().rightArm, 
                                        item, 
                                        var8, 
                                        var9, 
                                        var10, 
                                        true);
                                    this.renderOn(
                                        pose, 
                                        submitNodeCollector, 
                                        var3, 
                                        this.getParentModel().leftArm, 
                                        item, 
                                        var8, 
                                        var9, 
                                        var10, 
                                        true);
                                    this.renderOn(
                                        pose, 
                                        submitNodeCollector, 
                                        var3, 
                                        this.getParentModel().rightLeg, 
                                        item, 
                                        var8, 
                                        var9, 
                                        var10, 
                                        true);
                                    this.renderOn(
                                        pose, 
                                        submitNodeCollector, 
                                        var3, 
                                        this.getParentModel().leftLeg, 
                                        item, 
                                        var8, 
                                        var9, 
                                        var10, 
                                        true);
                                    break;
                                case "stockings":
                                    this.renderOn(
                                        pose, 
                                        submitNodeCollector, 
                                        var3, 
                                        this.getParentModel().rightLeg, 
                                        item, 
                                        var8, 
                                        var9, 
                                        var10, 
                                        true);
                                    this.renderOn(
                                        pose, 
                                        submitNodeCollector, 
                                        var3, 
                                        this.getParentModel().leftLeg, 
                                        item, 
                                        var8, 
                                        var9, 
                                        var10, 
                                        true);
                            }
                        } catch (RuntimeException failure) {
                            LoggerFactory.getLogger(ImportedCosmeticLayer.class).warn("Cannot render cosmetic {}", item.key(), failure);
                        }
                    }
                }
            }
        }
    }
}
