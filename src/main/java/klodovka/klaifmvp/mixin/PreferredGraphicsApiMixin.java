package klodovka.klaifmvp.mixin;

import com.mojang.renderpearl.api.device.GpuBackend;
import com.mojang.renderpearl.backend.opengl.GlBackend;
import net.minecraft.client.PreferredGraphicsApi;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PreferredGraphicsApi.class)
public abstract class PreferredGraphicsApiMixin {

    private static final Logger LOGGER = LoggerFactory.getLogger("Daamky-GraphicsCompatibility");

    @Inject(method = "getBackendsToTry", at = @At("HEAD"), cancellable = true)
    private void daamky$preferOpenGlBeforeVulkan(CallbackInfoReturnable<GpuBackend[]> callback) {
        if ((Object) (Object) (Object) this == PreferredGraphicsApi.VULKAN) {
            LOGGER.info("Using OpenGL only; Vulkan is disabled to avoid native RenderPearl pipeline driver crashes");
            callback.setReturnValue(new GpuBackend[] { new GlBackend() });
        }
    }
}
