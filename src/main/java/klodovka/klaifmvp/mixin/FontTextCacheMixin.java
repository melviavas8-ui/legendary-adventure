package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.lifecycle.ResourceTransition;
import klodovka.klaifmvp.optimization.PreparedTextCache;
import klodovka.klaifmvp.optimization.PreparedTextCache.Key;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.PreparedText;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Font.class)
public class FontTextCacheMixin {

    @Inject(method = "prepareText(Lnet/minecraft/util/FormattedCharSequence;FFIZZI)Lnet/minecraft/client/gui/Font$PreparedText;", at = @At("HEAD"), cancellable = true)
    private void daamky$optimization$cached(
        FormattedCharSequence text, 
        float x, 
        float y, 
        int color, 
        boolean shadow, 
        boolean includeEmpty, 
        int background, 
        CallbackInfoReturnable<PreparedText> callback) {
        if (!ResourceTransition.INSTANCE.isTransitioning() && PreparedTextCache.enabled() && PreparedTextCache.isStable(text)) {
            PreparedText preparedText = PreparedTextCache.get(PreparedTextCache.key(text, x, y, color, shadow, includeEmpty, background));
            if (preparedText != null) {
                callback.setReturnValue(preparedText);
            }
        }
    }

    @Inject(method = "prepareText(Lnet/minecraft/util/FormattedCharSequence;FFIZZI)Lnet/minecraft/client/gui/Font$PreparedText;", at = @At("RETURN"))
    private void daamky$optimization$store(
        FormattedCharSequence text, 
        float x, 
        float y, 
        int color, 
        boolean shadow, 
        boolean includeEmpty, 
        int background, 
        CallbackInfoReturnable<PreparedText> callback) {
        if (!ResourceTransition.INSTANCE.isTransitioning() && PreparedTextCache.enabled() && PreparedTextCache.isStable(text)) {
            Key key = PreparedTextCache.key(text, x, y, color, shadow, includeEmpty, background);
            if (!PreparedTextCache.known(key)) {
                PreparedTextCache.put(key, (PreparedText) callback.getReturnValue());
            }
        }
    }
}
