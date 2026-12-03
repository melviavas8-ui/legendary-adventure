package klodovka.klaifmvp.optimization;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;

public final class StableFormattedText implements FormattedCharSequence {

    private final FormattedCharSequence text;

    private static final Set<FormattedCharSequence> STABLE = Collections.newSetFromMap(new WeakHashMap<>());

    public static boolean isStable(FormattedCharSequence text) {
        if (OptimizationOptions.microOpts2()) {
            return text instanceof StableFormattedText;
        } else {
            synchronized (STABLE) {
                return STABLE.contains(text);
            }
        }
    }

    StableFormattedText(FormattedCharSequence text) {
        this.text = text;
    }

    // $VF: Removed empty exception range
    public static FormattedCharSequence mark(FormattedCharSequence text) {
        StableFormattedText stableFormattedText = new StableFormattedText(text);
        synchronized (STABLE) {
            STABLE.add(stableFormattedText);
            return stableFormattedText;
        }
    }

    @Override
    public boolean accept(FormattedCharSink formattedCharSink) {
        return this.text.accept(formattedCharSink);
    }
}
