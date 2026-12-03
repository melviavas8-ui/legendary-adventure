package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import klodovka.klaifmvp.applause.ApplauseArmPose;
import klodovka.klaifmvp.applause.ApplauseFrames.Frame;
import klodovka.klaifmvp.applause.ApplauseHandsLayer;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.visual.KillApplauseModule;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityHandsMixin {

    @Shadow
    @Final
    protected List<RenderLayer> layers;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void daamky$hands(Context context, EntityModel entityModel, float var3, CallbackInfo callback) {
        this.layers.add(new ApplauseHandsLayer((RenderLayerParent<LivingEntityRenderState, EntityModel<LivingEntityRenderState>>) (Object) (Object) this));
    }

    @WrapOperation(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Ljava/lang/Object;)V"))
    private void daamky$poseLayers(EntityModel entityModel, Object var2, Operation<Void> operation) {
        operation.call(new Object[] { entityModel, var2 });
        ApplauseArmPose.apply(entityModel, var2);
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
    private void daamky$extract(LivingEntity entity, LivingEntityRenderState livingEntityRenderState, float var3, CallbackInfo callback) {
        KillApplauseModule enabled = ModuleManager.INSTANCE.getEnabled(KillApplauseModule.class);
        Frame frame = enabled == null ? null : enabled.frame(entity);
        ((LivingEntityApplauseAccessor) livingEntityRenderState).daamky$applause(frame);
        if (frame != null) {
            livingEntityRenderState.bodyRot = livingEntityRenderState.bodyRot + Mth.wrapDegrees(frame.facing() - livingEntityRenderState.bodyRot) * frame.weight();
            livingEntityRenderState.yRot = Mth.lerp(frame.weight(), livingEntityRenderState.yRot, 0.0F);
            livingEntityRenderState.xRot = Mth.lerp(frame.weight(), livingEntityRenderState.xRot, 0.0F);
        }
    }
}
