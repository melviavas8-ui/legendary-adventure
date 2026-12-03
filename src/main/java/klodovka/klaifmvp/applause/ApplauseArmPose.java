package klodovka.klaifmvp.applause;

import klodovka.klaifmvp.applause.ApplauseFrames.Frame;
import klodovka.klaifmvp.mixin.LivingEntityApplauseAccessor;
import klodovka.klaifmvp.mixin.ModelPartCubesAccessor;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.ModelPart.Cube;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

public final class ApplauseArmPose {

    public static boolean hasArms(Model<?> model) {
        ModelPart modelPart = arm(model, "left_arm");
        ModelPart modelPart2 = arm(model, "right_arm");
        return modelPart != null && modelPart2 != null && modelPart.visible && modelPart2.visible;
    }

    private ApplauseArmPose() {
    }

    public static ModelPart arm(Model<?> model, String var1) {
        for (ModelPart modelPart : model.allParts()) {
            if (modelPart.hasChild(var1)) {
                return modelPart.getChild(var1);
            }
        }
        return null;
    }

    private static float angle(ModelPart modelPart, float var1) {
        float var2 = 10.0F;
        float var3 = 2.0F;
        for (Cube cube : ((ModelPartCubesAccessor) (Object) modelPart).daamky$getCubes()) {
            var2 = Math.max(var2, cube.maxY);
            var3 = Math.max(var3, (cube.maxX - cube.minX) * 0.5F);
        }
        float var6 = (float) Math.asin(Math.clamp((Math.abs(modelPart.x) - var3 * 0.65F) / (var2 * 0.9636F), 0.05F, 0.8F));
        return Mth.lerp(var1, 0.025F, var6);
    }

    public static void apply(Model<?> model, Object var1) {
        if (var1 instanceof LivingEntityRenderState && var1 instanceof LivingEntityApplauseAccessor livingEntityApplauseAccessor) {
            Frame frame = livingEntityApplauseAccessor.daamky$applause();
            if (frame != null) {
                if (!ApplauseFootPose.apply(model, frame)) {
                    ModelPart modelPart = arm(model, "left_arm");
                    ModelPart modelPart2 = arm(model, "right_arm");
                    if (modelPart != null && modelPart2 != null) {
                        pose(modelPart, -1.3F, angle(modelPart, frame.closure()), frame.weight());
                        pose(modelPart2, -1.3F, -angle(modelPart2, frame.closure()), frame.weight());
                    }
                }
            }
        }
    }

    private static void pose(ModelPart modelPart, float var1, float var2, float var3) {
        modelPart.xRot = Mth.lerp(var3, modelPart.xRot, var1);
        modelPart.yRot = Mth.lerp(var3, modelPart.yRot, var2);
        modelPart.zRot = Mth.lerp(var3, modelPart.zRot, 0.0F);
    }
}
