package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import klodovka.klaifmvp.dance.BendingModelCube;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Model.class)
public abstract class ModelMixin {

    @WrapMethod(method = "renderToBuffer")
    private void daamky$scopeJointRendering(
        PoseStack pose, 
        VertexConsumer vertexConsumer, 
        int var3, 
        int var4, 
        int var5, 
        Operation<Void> operation) {
        if (((Object) this) instanceof HumanoidModel) {
            BendingModelCube.duringModelDraw(() -> operation.call(new Object[] { pose, vertexConsumer, var3, var4, var5 }));
        } else {
            operation.call(new Object[] { pose, vertexConsumer, var3, var4, var5 });
        }
    }
}
