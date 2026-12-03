package klodovka.klaifmvp.dance;

import klodovka.klaifmvp.dance.DanceStyle.Joint;
import klodovka.klaifmvp.dance.DanceStyle.Pose;
import klodovka.klaifmvp.mixin.ModelPartCubesAccessor;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.ModelPart.Cube;
import net.minecraft.client.model.geom.PartPose;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class DancePose {

    private DancePose() {
    }

    static float arc(float var0, float var1, float var2) {
        float var3 = (float) (Math.PI * 2);
        float var4 = (var1 - var0) % var3;
        if (var4 > Math.PI) {
            var4 -= var3;
        }
        if (var4 < -Math.PI) {
            var4 += var3;
        }
        return var0 + var4 * var2;
    }

    public static void reset(HumanoidModel<?> humanoidModel) {
        bend(humanoidModel.leftArm, 4.0F, 0.0F);
        bend(humanoidModel.rightArm, 4.0F, 0.0F);
        bend(humanoidModel.leftLeg, 6.0F, 0.0F);
        bend(humanoidModel.rightLeg, 6.0F, 0.0F);
    }

    static float reach(Joint joint) {
        return 6.0F * (float) (Math.cos(joint.x()) + Math.cos(joint.x() + joint.bend())) * (float) Math.cos(joint.z());
    }

    public static void apply(HumanoidModel<?> humanoidModel, Pose pose) {
        apply(humanoidModel, pose, 1.0F);
    }

    private static void upper(
        ModelPart modelPart, 
        float var1, 
        float var2, 
        float var3, 
        Joint joint, 
        Quaternionf quaternionf, 
        Vector3f vector) {
        Vector3f vector2 = new Vector3f(var1, var2, var3).rotate(quaternionf).add(vector);
        modelPart.setPos(vector2.x, vector2.y, vector2.z);
        Quaternionf quaternionf2 = new Quaternionf(quaternionf).mul(new Quaternionf().rotationZYX(joint.z(), joint.y(), joint.x()));
        Vector3f eulerAnglesZYX = quaternionf2.getEulerAnglesZYX(new Vector3f());
        modelPart.setRotation(eulerAnglesZYX.x, eulerAnglesZYX.y, eulerAnglesZYX.z);
    }

    static void applyPose(HumanoidModel<?> humanoidModel, Pose pose) {
        Quaternionf quaternionf = new Quaternionf().rotationZYX(pose.body().z(), pose.body().y(), pose.body().x());
        float var3 = Float.isFinite(pose.hipDrop()) ? pose.hipDrop() : 12.0F - Math.max(reach(pose.leftLeg()), reach(pose.rightLeg()));
        Vector3f vector = new Vector3f(0.0F, -12.0F, 0.0F).rotate(quaternionf)
            .add(pose.rootX(), 12.0F + var3 + pose.bounce(), pose.rootZ());
        humanoidModel.body.setPos(vector.x, vector.y, vector.z);
        humanoidModel.body.setRotation(pose.body().x(), pose.body().y(), pose.body().z());
        upper(humanoidModel.head, 0.0F, 0.0F, 0.0F, pose.head(), quaternionf, vector);
        PartPose initialPose = humanoidModel.leftArm.getInitialPose();
        PartPose initialPose2 = humanoidModel.rightArm.getInitialPose();
        upper(humanoidModel.leftArm, initialPose.x(), initialPose.y(), initialPose.z(), pose.leftArm(), quaternionf, vector);
        upper(humanoidModel.rightArm, initialPose2.x(), initialPose2.y(), initialPose2.z(), pose.rightArm(), quaternionf, vector);
        leg(humanoidModel.leftLeg, pose.leftLeg(), pose.rootX(), var3 + pose.bounce(), pose.rootZ());
        leg(humanoidModel.rightLeg, pose.rightLeg(), pose.rootX(), var3 + pose.bounce(), pose.rootZ());
    }

    private static float lerp(float var0, float var1, float var2) {
        return var0 + (var1 - var0) * var2;
    }

    static PartPose mix(PartPose partPose, PartPose partPose2, float var2) {
        return new PartPose(
            lerp(partPose.x(), partPose2.x(), var2), 
            lerp(partPose.y(), partPose2.y(), var2), 
            lerp(partPose.z(), partPose2.z(), var2), 
            arc(partPose.xRot(), partPose2.xRot(), var2), 
            arc(partPose.yRot(), partPose2.yRot(), var2), 
            arc(partPose.zRot(), partPose2.zRot(), var2), 
            lerp(partPose.xScale(), partPose2.xScale(), var2), 
            lerp(partPose.yScale(), partPose2.yScale(), var2), 
            lerp(partPose.zScale(), partPose2.zScale(), var2));
    }

    private static void bend(ModelPart modelPart, float hinge, float bend, float wrist) {
        for (ModelPart modelPart2 : modelPart.getAllParts()) {
            ModelPartCubesAccessor modelPartCubesAccessor = (ModelPartCubesAccessor) (Object) modelPart2;
            var cubes = modelPartCubesAccessor.daamky$getCubes();
            if ((bend != 0.0F || wrist != 0.0F) && cubes.stream().anyMatch(cube -> !(cube instanceof BendingModelCube))) {
                modelPartCubesAccessor.daamky$setCubes(cubes.stream()
                    .map(cube2 -> (Cube) (cube2 instanceof BendingModelCube ? cube2 : new BendingModelCube(cube2, hinge)))
                    .toList());
            }
            for (Cube cube3 : modelPartCubesAccessor.daamky$getCubes()) {
                if (cube3 instanceof BendingModelCube bendingModelCube) {
                    bendingModelCube.bend(bend, wrist);
                }
            }
        }
    }

    private static void bend(ModelPart modelPart, float hinge, float bend2) {
        bend(modelPart, hinge, bend2, 0.0F);
    }

    public static void apply(HumanoidModel<?> humanoidModel, Pose pose, float var2) {
        if (var2 >= 1.0F) {
            applyPose(humanoidModel, pose);
        } else {
            ModelPart[] modelParts = new ModelPart[] { humanoidModel.head, humanoidModel.body, humanoidModel.leftArm, humanoidModel.rightArm, humanoidModel.leftLeg, humanoidModel.rightLeg };
            PartPose[] partPoses = new PartPose[modelParts.length];
            for (int index = 0; index < modelParts.length; index++) {
                partPoses[index] = modelParts[index].storePose();
            }
            applyPose(humanoidModel, pose);
            for (int index2 = 0; index2 < modelParts.length; index2++) {
                modelParts[index2].loadPose(mix(partPoses[index2], modelParts[index2].storePose(), var2));
            }
        }
        bend(humanoidModel.leftArm, 4.0F, pose.leftArm().bend() * var2, pose.leftArm().wrist() * var2);
        bend(humanoidModel.rightArm, 4.0F, pose.rightArm().bend() * var2, pose.rightArm().wrist() * var2);
        bend(humanoidModel.leftLeg, 6.0F, pose.leftLeg().bend() * var2);
        bend(humanoidModel.rightLeg, 6.0F, pose.rightLeg().bend() * var2);
    }

    private static void leg(ModelPart modelPart, Joint joint, float var2, float var3, float var4) {
        PartPose initialPose = modelPart.getInitialPose();
        modelPart.setPos(initialPose.x() + var2, initialPose.y() + var3, initialPose.z() + var4);
        modelPart.setRotation(joint.x(), joint.y(), joint.z());
    }
}
