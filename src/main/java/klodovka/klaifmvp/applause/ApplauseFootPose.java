package klodovka.klaifmvp.applause;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.WeakHashMap;
import klodovka.klaifmvp.applause.ApplauseFrames.Frame;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.util.Mth;

public final class ApplauseFootPose {

    private static final Map<ModelPart, Foot> FEET = new WeakHashMap<>();

    private static final String[] UPPER = new String[] { "body", "upper_body", "head", "head_parts", "neck", "mane", "tail", "tail1" };

    private static final float REAR_ANGLE = -1.18F;

    public static boolean supports(Model<?> model) {
        return parent(model) != null;
    }

    private static void plant(ModelPart modelPart, float var1) {
        PartPose initialPose = modelPart.getInitialPose();
        modelPart.x = Mth.lerp(var1, modelPart.x, initialPose.x());
        modelPart.y = Mth.lerp(var1, modelPart.y, initialPose.y());
        modelPart.z = Mth.lerp(var1, modelPart.z, initialPose.z());
        modelPart.xRot = Mth.lerp(var1, modelPart.xRot, initialPose.xRot());
        modelPart.yRot = Mth.lerp(var1, modelPart.yRot, initialPose.yRot());
        modelPart.zRot = Mth.lerp(var1, modelPart.zRot, initialPose.zRot());
    }

    public static boolean apply(Model<?> model, Frame frame) {
        ModelPart modelPart = parent(model);
        if (modelPart == null) {
            return false;
        } else {
            float var3 = frame.weight();
            if (var3 <= 0.0F) {
                return true;
            } else {
                ModelPart child = modelPart.getChild("right_hind_leg");
                ModelPart child2 = modelPart.getChild("left_hind_leg");
                PartPose initialPose = child.getInitialPose();
                PartPose initialPose2 = child2.getInitialPose();
                float var8 = (initialPose.y() + initialPose2.y()) * 0.5F;
                float var9 = (initialPose.z() + initialPose2.z()) * 0.5F;
                for (String var13 : UPPER) {
                    if (modelPart.hasChild(var13)) {
                        ModelPart child3 = modelPart.getChild(var13);
                        raise(child3, var8, var9, var3);
                        if (var13.equals("head") || var13.equals("head_parts")) {
                            child3.xRot = Mth.lerp(var3, child3.xRot, child3.getInitialPose().xRot());
                            child3.yRot = Mth.lerp(var3, child3.yRot, child3.getInitialPose().yRot());
                        }
                    }
                }
                plant(child, var3);
                plant(child2, var3);
                for (String var26 : new String[] { "right_front_leg", "left_front_leg" }) {
                    ModelPart child4 = modelPart.getChild(var26);
                    raise(child4, var8, var9, var3);
                    Foot foot2 = foot(child4);
                    float var16 = child4.getInitialPose().x() < 0.0F ? -1.0F : 1.0F;
                    float var17 = Math.abs(child4.getInitialPose().x());
                    float var18 = Math.max(1.0F, foot2.length * (float) Math.sin(1.18));
                    float var19 = foot2.halfWidth * 0.94F;
                    float var20 = var17 + var18 * 0.48F;
                    float var21 = var16 * Mth.lerp(frame.closure(), var20, var19);
                    float var22 = (float) Math.asin(Math.clamp((child4.x + foot2.centerX - var21) / var18, -0.85F, 0.85F));
                    child4.xRot = Mth.lerp(var3, child4.xRot, -1.18F);
                    child4.yRot = Mth.lerp(var3, child4.yRot, var22);
                    child4.zRot = Mth.lerp(var3, child4.zRot, 0.0F);
                }
                return true;
            }
        }
    }

    private static void raise(ModelPart modelPart, float var1, float var2, float var3) {
        PartPose initialPose = modelPart.getInitialPose();
        float var5 = initialPose.y() - var1;
        float var6 = initialPose.z() - var2;
        float var7 = (float) Math.sin(-1.18F);
        float var8 = (float) Math.cos(-1.18F);
        modelPart.x = Mth.lerp(var3, modelPart.x, initialPose.x());
        modelPart.y = Mth.lerp(var3, modelPart.y, var1 + var8 * var5 - var7 * var6);
        modelPart.z = Mth.lerp(var3, modelPart.z, var2 + var7 * var5 + var8 * var6);
        modelPart.xRot = Mth.lerp(var3, modelPart.xRot, initialPose.xRot() + -1.18F);
        modelPart.yRot = Mth.lerp(var3, modelPart.yRot, initialPose.yRot());
        modelPart.zRot = Mth.lerp(var3, modelPart.zRot, initialPose.zRot());
    }

    private static Foot foot(ModelPart modelPart) {
        return FEET.computeIfAbsent(modelPart, modelPart2 -> {
            float[] values = new float[] { Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY };
            modelPart2.visit(new PoseStack(), (pose, var2, var3, cube) -> {
                if (var2.isEmpty()) {
                    values[0] = Math.min(values[0], cube.minX);
                    values[1] = Math.min(values[1], cube.minY);
                    values[2] = Math.min(values[2], cube.minZ);
                    values[3] = Math.max(values[3], cube.maxX);
                    values[4] = Math.max(values[4], cube.maxY);
                    values[5] = Math.max(values[5], cube.maxZ);
                }
            });
            return !Float.isFinite(values[0]) ? new Foot(Math.max(3.0F, 24.0F - modelPart2.getInitialPose()
                .y()), 1.0F, 0.0F, 0.0F) : new Foot(Math.max(1.0F, values[4]), Math.max(0.4F, (values[3] - values[0]) * 0.5F), (values[0] + values[3]) * 0.5F, (values[2] + values[5]) * 0.5F);
        });
    }

    private ApplauseFootPose() {
    }

    private static ModelPart parent(Model<?> model) {
        for (ModelPart modelPart : model.allParts()) {
            if (modelPart.hasChild("right_front_leg") && 
                modelPart.hasChild("left_front_leg") && 
                modelPart.hasChild("right_hind_leg") && 
                modelPart.hasChild("left_hind_leg")) {
                return modelPart;
            }
        }
        return null;
    }

    record Foot(float length, float halfWidth, float centerX, float centerZ) {
    }
}
