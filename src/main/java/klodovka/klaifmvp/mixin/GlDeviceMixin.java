package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.optimization.GlStateShortcuts;
import klodovka.klaifmvp.render.OpenGlCompatibility;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlDevice")
public abstract class GlDeviceMixin {

    @Inject(method = "<init>", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL;createCapabilities()Lorg/lwjgl/opengl/GLCapabilities;", shift = Shift.AFTER))
    private void daamky$stabilizeNvidiaContext(CallbackInfo callback) {
        GlStateShortcuts.initializeContext();
        OpenGlCompatibility.apply();
    }
}
