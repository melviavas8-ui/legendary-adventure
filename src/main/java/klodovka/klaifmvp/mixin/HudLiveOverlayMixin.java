package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.optimization.HudRenderCache;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public class HudLiveOverlayMixin {

    @Inject(method = { "extractCameraOverlays", "extractCrosshair" }, at = @At("HEAD"), cancellable = true)
    private void daamky$optimization$live(CallbackInfo callback) {
        if (HudRenderCache.suppressLiveParts) {
            callback.cancel();
        }
    }
}
