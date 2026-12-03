package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import klodovka.klaifmvp.optimization.EntityAnimationCache;
import klodovka.klaifmvp.optimization.OptimizationOptions;
import klodovka.klaifmvp.optimization.ParallelModelCollector;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.FeatureFrameContext;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.Submit;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelFeatureRenderer.class)
public class ModelAnimationOptimizationMixin {

    @Inject(method = "buildGroup", at = @At("HEAD"), cancellable = true)
    private void daamky$optimization$parallel(FeatureFrameContext featureFrameContext, List<Submit<?>> submits, CallbackInfo callback) {
        if (ParallelModelCollector.buildGroup((ModelFeatureRenderer) (Object) (Object) this, submits)) {
            callback.cancel();
        }
    }

    @WrapOperation(method = "prepareModel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/Model;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"))
    private void daamky$optimization$frozenAnimation(
        Model<?> model, 
        PoseStack pose, 
        VertexConsumer vertexConsumer, 
        int var4, 
        int var5, 
        int var6, 
        Operation<Void> operation, 
        Submit<?> submit) {
        if (OptimizationOptions.entityAnimFreeze() && 
            submit.sheetedDecalPose() == null && 
            submit.state() instanceof EntityRenderState entityRenderState) {
            Entity entity = ((EntitySourceAccessor) entityRenderState).daamky$optimization$entity();
            if (entity != null && 
                EntityAnimationCache.render(
                entity, 
                model, 
                submit.renderType(), 
                null, 
                pose.last()
                .pose(), 
                vertexConsumer, 
                vertexConsumer2 -> operation.call(new Object[] { model, pose, vertexConsumer2, var4, var5, var6 }))) {
                return;
            }
        }
        operation.call(new Object[] { model, pose, vertexConsumer, var4, var5, var6 });
    }
}
