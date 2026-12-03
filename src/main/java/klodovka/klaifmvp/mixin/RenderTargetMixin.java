package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import klodovka.klaifmvp.optimization.HudRenderCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(RenderTarget.class)
public class RenderTargetMixin {

    @ModifyReturnValue(method = "getColorTexture", at = @At("RETURN"))
    private GpuTexture daamky$optimization$hudColor(GpuTexture gpuTexture) {
        RenderTarget renderTarget = HudRenderCache.redirect((RenderTarget) (Object) (Object) this);
        return renderTarget != null ? renderTarget.getColorTexture() : gpuTexture;
    }

    @ModifyReturnValue(method = "getColorTextureView", at = @At("RETURN"))
    private GpuTextureView daamky$optimization$hudColorView(GpuTextureView gpuTextureView) {
        RenderTarget renderTarget = HudRenderCache.redirect((RenderTarget) (Object) (Object) this);
        return renderTarget != null ? renderTarget.getColorTextureView() : gpuTextureView;
    }

    @ModifyReturnValue(method = "getDepthTexture", at = @At("RETURN"))
    private GpuTexture daamky$optimization$hudDepth(GpuTexture gpuTexture) {
        RenderTarget renderTarget = HudRenderCache.redirect((RenderTarget) (Object) (Object) this);
        return renderTarget != null ? renderTarget.getDepthTexture() : gpuTexture;
    }

    @ModifyReturnValue(method = "getDepthTextureView", at = @At("RETURN"))
    private GpuTextureView daamky$optimization$hudDepthView(GpuTextureView gpuTextureView) {
        RenderTarget renderTarget = HudRenderCache.redirect((RenderTarget) (Object) (Object) this);
        return renderTarget != null ? renderTarget.getDepthTextureView() : gpuTextureView;
    }
}
