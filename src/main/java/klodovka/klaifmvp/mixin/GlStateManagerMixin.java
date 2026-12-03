package klodovka.klaifmvp.mixin;

import com.mojang.renderpearl.backend.opengl.GlStateManager;
import klodovka.klaifmvp.optimization.GlStateShortcuts;
import klodovka.klaifmvp.optimization.OptimizationOptions;
import org.lwjgl.opengl.GL30;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GlStateManager.class)
public class GlStateManagerMixin {

    @Shadow
    private static int readFbo;

    @Shadow
    private static int writeFbo;

    @Inject(method = "_glBindFramebuffer", at = @At("HEAD"), cancellable = true)
    private static void daamky$optimization$singleBind(int var0, int readFbo2, CallbackInfo callback) {
        if (var0 == 36160 && 
            readFbo != readFbo2 && 
            writeFbo != readFbo2 && 
            GlStateShortcuts.allowsStateShortcuts() && 
            OptimizationOptions.microOpts()) {
            GL30.glBindFramebuffer(36160, readFbo2);
            readFbo = readFbo2;
            writeFbo = readFbo2;
            callback.cancel();
        }
    }
}
