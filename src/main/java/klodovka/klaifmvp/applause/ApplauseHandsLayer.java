package klodovka.klaifmvp.applause;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import klodovka.klaifmvp.applause.ApplauseFrames.Frame;
import klodovka.klaifmvp.cosmetic.AnimatedCosmeticModel.Draw;
import klodovka.klaifmvp.cosmetic.AnimatedCosmeticModel.Quad;
import klodovka.klaifmvp.cosmetic.CosmeticSubmit;
import klodovka.klaifmvp.mixin.LivingEntityApplauseAccessor;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class ApplauseHandsLayer extends RenderLayer<LivingEntityRenderState, EntityModel<LivingEntityRenderState>> {

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("daamky", "cosmetics/solid.png");

    private static final List<Draw> HAND = hand();

    public void submit(
        PoseStack pose, 
        SubmitNodeCollector submitNodeCollector, 
        int var3, 
        LivingEntityRenderState livingEntityRenderState, 
        float var5, 
        float var6) {
        Frame frame = ((LivingEntityApplauseAccessor) livingEntityRenderState).daamky$applause();
        if (frame != null && 
            !livingEntityRenderState.isInvisible && 
            !(livingEntityRenderState.deathTime > 0.0F) && 
            !ApplauseArmPose.hasArms(this.getParentModel()) && 
            !ApplauseFootPose.supports(this.getParentModel())) {
            float var8 = Math.clamp(livingEntityRenderState.boundingBoxWidth, 0.45F, 1.3F);
            float var9 = 1.5F - Math.clamp(livingEntityRenderState.boundingBoxHeight * 0.6F, 0.22F, 2.5F);
            float var10 = -livingEntityRenderState.boundingBoxWidth * 0.5F - 0.18F;
            float var11 = (0.034F + 0.24F * (1.0F - frame.closure())) * var8;
            for (int var15 : new int[] { -1, 1 }) {
                pose.pushPose();
                pose.translate(var15 * var11, var9, var10);
                float var16 = var8 * frame.weight();
                pose.scale(var16, var16, var16);
                pose.mulPose(new Matrix4f().rotation(new Quaternionf().rotationZ(var15 * 0.12F * (1.0F - frame.closure()))));
                CosmeticSubmit.submit(pose, submitNodeCollector, var3, TEXTURE, HAND);
                pose.popPose();
            }
        }
    }

    public ApplauseHandsLayer(RenderLayerParent<LivingEntityRenderState, EntityModel<LivingEntityRenderState>> renderLayerParent) {
        super(renderLayerParent);
    }

    private static List<Draw> hand() {
        ArrayList list = new ArrayList();
        box(list, -0.032F, -0.07F, -0.075F, 0.064F, 0.15F, 0.15F, 16773592);
        for (int index = 0; index < 4; index++) {
            float var2 = index == 0 ? 0.067F : (index == 3 ? 0.079F : 0.105F);
            box(list, -0.029F, -0.07F - var2, -0.073F + index * 0.038F, 0.058F, var2, 0.031F, 16775400);
        }
        box(list, -0.032F, -0.013F, -0.115F, 0.064F, 0.086F, 0.045F, 15784119);
        box(list, -0.04F, 0.075F, -0.06F, 0.08F, 0.045F, 0.12F, 13286312);
        return List.of(new Draw(new Matrix4f(), List.copyOf(list)));
    }

    private static void box(List<Quad> quads, float var1, float var2, float var3, float var4, float var5, float var6, int var7) {
        float var8 = var1 + var4;
        float var9 = var2 + var5;
        float var10 = var3 + var6;
        var vectors = List.of(
            new Vector3f(var1, var2, var3), 
            new Vector3f(var8, var2, var3), 
            new Vector3f(var8, var9, var3), 
            new Vector3f(var1, var9, var3), 
            new Vector3f(var1, var2, var10), 
            new Vector3f(var8, var2, var10), 
            new Vector3f(var8, var9, var10), 
            new Vector3f(var1, var9, var10));
        int[][] matrix = new int[][] { { 0, 3, 2, 1 }, { 4, 5, 6, 7 }, { 0, 4, 7, 3 }, { 1, 2, 6, 5 }, { 0, 1, 5, 4 }, { 3, 7, 6, 2 } };
        for (int[] values : matrix) {
            quads.add(new Quad(List.of((Vector3f) vectors.get(values[0]), (Vector3f) vectors.get(values[1]), (Vector3f) vectors.get(values[2]), (Vector3f) vectors.get(values[3])), new float[] { 0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.5F }, var7 | 0xFF000000, false));
        }
    }
}
