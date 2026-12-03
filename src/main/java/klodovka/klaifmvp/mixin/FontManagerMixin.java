package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.optimization.PreparedTextCache;
import net.minecraft.client.Options;
import net.minecraft.client.gui.font.FontManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FontManager.class)
public class FontManagerMixin {

    @Inject(method = { "apply", "close" }, at = @At("HEAD"))
    private void daamky$optimization$clearBeforeFontRelease(CallbackInfo callback) {
        PreparedTextCache.clear();
    }

    @Inject(method = "apply", at = @At("TAIL"))
    private void daamky$optimization$clearOnReload(CallbackInfo callback) {
        PreparedTextCache.clear();
    }

    @Inject(method = "updateOptions", at = @At("TAIL"))
    private void daamky$optimization$clearOnOptions(Options options, CallbackInfo callback) {
        PreparedTextCache.clear();
    }
}
