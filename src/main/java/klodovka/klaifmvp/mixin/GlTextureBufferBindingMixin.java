package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import klodovka.klaifmvp.optimization.OptimizationOptions;
import klodovka.klaifmvp.optimization.TextureBufferBindings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlCommandEncoder")
public class GlTextureBufferBindingMixin {

    @WrapOperation(method = "setupDraw", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL33C;glBindTexture(II)V"))
    private void daamky$optimization$trackTbo(int var1, int boundTexture, Operation<Void> operation) {
        if (var1 == 35882) {
            TextureBufferBindings.boundTexture = boundTexture;
        }
        operation.call(new Object[] { var1, boundTexture });
    }

    @WrapOperation(method = "setupDraw", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL33C;glTexBuffer(III)V"))
    private void daamky$optimization$texBufferOnce(int var1, int var2, int var3, Operation<Void> operation) {
        if (!OptimizationOptions.tboCache() || !TextureBufferBindings.attached(var2, var3)) {
            operation.call(new Object[] { var1, var2, var3 });
            TextureBufferBindings.attach(var2, var3);
        }
    }
}
