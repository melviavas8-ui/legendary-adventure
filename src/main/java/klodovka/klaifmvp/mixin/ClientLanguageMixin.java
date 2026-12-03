package klodovka.klaifmvp.mixin;

import java.lang.System.Logger.Level;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import klodovka.klaifmvp.optimization.OptimizationOptions;
import klodovka.klaifmvp.optimization.StableFormattedText;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLanguage.class)
public class ClientLanguageMixin {

    @Unique
    private final Map<List<Object>, FormattedCharSequence> daamky$optimization$visualOrder = new LinkedHashMap<>(1024, 0.75F, true);

    @Unique
    private volatile boolean daamky$optimization$visualOrderUnavailable;

    @Inject(method = "getVisualOrder", at = @At("HEAD"), cancellable = true)
    private void daamky$optimization$cached(FormattedText text, CallbackInfoReturnable<FormattedCharSequence> callback) {
        if (!this.daamky$optimization$visualOrderUnavailable) {
            try {
                if (!OptimizationOptions.bidiCache()) {
                    return;
                }
                var list = daamky$optimization$key(text);
                FormattedCharSequence text2;
                synchronized (this.daamky$optimization$visualOrder) {
                    text2 = this.daamky$optimization$visualOrder.get(list);
                }
                if (text2 != null) {
                    callback.setReturnValue(text2);
                }
            } catch (LinkageError failure) {
                this.daamky$optimization$disableVisualOrder(failure);
            }
        }
    }

    @Inject(method = "getVisualOrder", at = @At("RETURN"), cancellable = true)
    private void daamky$optimization$store(FormattedText text, CallbackInfoReturnable<FormattedCharSequence> callback) {
        if (!this.daamky$optimization$visualOrderUnavailable) {
            try {
                if (!OptimizationOptions.bidiCache()) {
                    return;
                }
                FormattedCharSequence text2 = StableFormattedText.mark((FormattedCharSequence) callback.getReturnValue());
                var list = daamky$optimization$key(text);
                synchronized (this.daamky$optimization$visualOrder) {
                    this.daamky$optimization$visualOrder.put(list, text2);
                    if (this.daamky$optimization$visualOrder.size() > 1024) {
                        var iterator = this.daamky$optimization$visualOrder.keySet().iterator();
                        iterator.next();
                        iterator.remove();
                    }
                }
                callback.setReturnValue(text2);
            } catch (LinkageError failure) {
                this.daamky$optimization$disableVisualOrder(failure);
            }
        }
    }

    @Unique
    private static List<Object> daamky$optimization$key(FormattedText text) {
        ArrayList list = new ArrayList();
        text.visit((style, var2) -> {
            list.add(style);
            list.add(var2);
            return Optional.empty();
        }, Style.EMPTY);
        return List.copyOf(list);
    }

    @Unique
    private void daamky$optimization$disableVisualOrder(LinkageError failure) {
        synchronized (this.daamky$optimization$visualOrder) {
            if (this.daamky$optimization$visualOrderUnavailable) {
                return;
            }
            this.daamky$optimization$visualOrderUnavailable = true;
            this.daamky$optimization$visualOrder.clear();
        }
        System.getLogger("Daamky/VisualOrderCache")
            .log(Level.ERROR, "Disabled optional visual-order cache until language reload; using vanilla text processing", failure);
    }
}
