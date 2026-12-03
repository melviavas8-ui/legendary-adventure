package klodovka.klaifmvp.hud;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class HudBoundsRegistry {

    private static final List<Bounds> bounds = new ArrayList<>();

    private static float drawingOffset;

    private static final Map<String, Bounds> previous = new HashMap<>();

    private static final Map<String, Bounds> raw = new HashMap<>();

    public static void clear() {
        previous.clear();
        previous.putAll(raw);
        raw.clear();
        bounds.clear();
        drawingOffset = 0.0F;
    }

    public static void add(String key, float x, float y, float width, float height) {
        raw.merge(key, new Bounds(key, x, y, width, height), (bounds2, bounds3) -> {
            float x2 = Math.min(bounds2.x, bounds3.x);
            float y2 = Math.min(bounds2.y, bounds3.y);
            return new Bounds(
                key, 
                x2, 
                y2, 
                Math.max(bounds2.x + bounds2.width, bounds3.x + bounds3.width) - x2, 
                Math.max(bounds2.y + bounds2.height, bounds3.y + bounds3.height) - y2);
        });
        bounds.add(new Bounds(key, x, y + drawingOffset, width, height));
    }

    public static void drawingOffset(float drawingOffset2) {
        drawingOffset = drawingOffset2;
    }

    public static Bounds hit(float var0, float var1) {
        for (int index = bounds.size() - 1; index >= 0; index--) {
            if (bounds.get(index).contains(var0, var1)) {
                return bounds.get(index);
            }
        }
        return null;
    }

    public static Bounds previous(String var0) {
        return previous.get(var0);
    }

    public record Bounds(String key, float x, float y, float width, float height) {

        public boolean contains(float var1, float var2) {
            return this.width > 0.0F && 
                this.height > 0.0F && 
                var1 >= this.x && 
                var1 <= this.x + this.width && 
                var2 >= this.y && 
                var2 <= this.y + this.height;
        }
    }
}
