package klodovka.klaifmvp.mixin;

import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.backend.opengl.GlTexture;
import klodovka.klaifmvp.optimization.FastDepthClear;
import klodovka.klaifmvp.optimization.OptimizationOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlCommandEncoder")
public class GlDepthClearMixin {

    @Inject(method = "clearDepthTexture", at = @At("HEAD"), cancellable = true)
    private void daamky$optimization$clearInPlace(GpuTexture gpuTexture, double var2, CallbackInfo callback) {
        if (OptimizationOptions.fboShare() && 
            gpuTexture instanceof GlTexture glTexture && 
            !glTexture.isClosed() && 
            gpuTexture.getDepthOrLayers() == 1 && 
            (gpuTexture.usage() & 16) == 0 && 
            FastDepthClear.clear(glTexture.glId(), var2)) {
            callback.cancel();
        }
    }
}
