package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import klodovka.klaifmvp.optimization.OptimizationOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlCommandEncoder")
public class GlFramebufferBindingMixin {

    @WrapOperation(method = "clearColorAndDepthTextures", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlStateManager;_glBindFramebuffer(II)V"))
    private void daamky$optimization$keepBound(int var1, int var2, Operation<Void> operation) {
        if (var2 != 0 || !OptimizationOptions.lazyClear()) {
            operation.call(new Object[] { var1, var2 });
        }
    }
}
