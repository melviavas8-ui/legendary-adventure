package klodovka.klaifmvp.mixin;

import com.mojang.renderpearl.api.commands.GpuFence;
import klodovka.klaifmvp.optimization.FrameFenceFactory;
import klodovka.klaifmvp.optimization.SharedFrameFence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlCommandEncoder")
public class GlFrameFenceMixin {

    @Inject(method = "createFence", at = @At("HEAD"), cancellable = true)
    private void daamky$optimization$frameFence(CallbackInfoReturnable<GpuFence> callback) {
        if (SharedFrameFence.enabled() && !FrameFenceFactory.creating) {
            callback.setReturnValue(SharedFrameFence.create());
        }
    }
}
