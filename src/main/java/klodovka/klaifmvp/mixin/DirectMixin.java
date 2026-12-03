package klodovka.klaifmvp.mixin;

import com.mojang.renderpearl.backend.opengl.GlBuffer.Direct;
import klodovka.klaifmvp.optimization.TextureBufferBindings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Direct.class)
public class DirectMixin {

    @Inject(method = "close", at = @At("HEAD"))
    private void daamky$optimization$forget(CallbackInfo callback) {
        TextureBufferBindings.forget();
    }
}
