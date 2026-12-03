package klodovka.klaifmvp.optimization;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.gui.Font.GlyphVisitor;
import net.minecraft.client.gui.Font.PreparedText;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.util.FormattedCharSequence;

public final class PreparedTextCache {

    private static final PreparedText UNCACHEABLE = new PreparedText() {

        @Override
        public void visit(GlyphVisitor glyphVisitor) {
        }

        @Override
        public ScreenRectangle bounds() {
            return null;
        }
    };

    private static final Map<Key, PreparedText> CACHE = new LinkedHashMap<Key, PreparedText>(512, 0.75F, true) {

        @Override
        protected boolean removeEldestEntry(Entry<Key, PreparedText> entry) {
            return this.size() > 2048;
        }
    };

    // $VF: Removed empty exception range
    public static PreparedText get(Key key) {
        synchronized (CACHE) {
            PreparedText preparedText = CACHE.get(key);
            return preparedText == UNCACHEABLE ? null : preparedText;
        }
    }

    public static boolean isStable(FormattedCharSequence text) {
        return StableFormattedText.isStable(text);
    }

    public static boolean known(Key key) {
        synchronized (CACHE) {
            return CACHE.containsKey(key);
        }
    }

    public static Key key(FormattedCharSequence text, float x, float y, int color, boolean shadow, boolean includeEmpty, int background) {
        return new Key(text, x, y, color, shadow, includeEmpty, background);
    }

    private PreparedTextCache() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static void clear() {
        synchronized (CACHE) {
            CACHE.clear();
        }
    }

    public static boolean enabled() {
        return OptimizationOptions.preparedTextCache();
    }

    public static void put(Key key, PreparedText preparedText) {
        boolean var2 = key.text.accept((var0x, style, var2x) -> !style.isObfuscated());
        synchronized (CACHE) {
            CACHE.put(key, var2 ? preparedText : UNCACHEABLE);
        }
    }

    public record Key(FormattedCharSequence text, float x, float y, int color, boolean shadow, boolean includeEmpty, int background) {

        @Override
        public int hashCode() {
            int var1 = System.identityHashCode(this.text);
            var1 = 31 * var1 + Float.floatToIntBits(this.x);
            var1 = 31 * var1 + Float.floatToIntBits(this.y);
            var1 = 31 * var1 + this.color;
            var1 = 31 * var1 + this.background;
            return 31 * var1 + (this.shadow ? 1 : 0) + (this.includeEmpty ? 2 : 0);
        }

        @Override
        public boolean equals(Object var1) {
            return var1 instanceof Key key && 
                key.text == this.text && 
                key.x == this.x && 
                key.y == this.y && 
                key.color == this.color && 
                key.shadow == this.shadow && 
                key.includeEmpty == this.includeEmpty && 
                key.background == this.background;
        }
    }
}
