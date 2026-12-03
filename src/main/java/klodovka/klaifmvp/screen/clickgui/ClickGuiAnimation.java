package klodovka.klaifmvp.screen.clickgui;

import java.util.HashMap;
import java.util.Map;

public final class ClickGuiAnimation {

    private final float[] factors;

    private final Map<Object, Map<String, Value>> values = new HashMap<>();

    private float delta;

    private int factorCount;

    private long frame;

    private final float[] speeds = new float[16];

    public void begin(float var1) {
        this.delta = Math.max(0.0F, Math.min(0.05F, var1));
        this.frame++;
        this.factorCount = 0;
    }

    public static float panelProgress(float var0, int var1) {
        float var2 = Math.max(0.0F, Math.min(1.0F, (var0 - var1 * 0.1F) / 0.6F));
        return 1.0F - (float) Math.pow(1.0F - var2, 3.0);
    }

    private float factor(float var1) {
        for (int index = 0; index < this.factorCount; index++) {
            if (this.speeds[index] == var1) {
                return this.factors[index];
            }
        }
        float var3 = (float) Math.exp(-Math.max(0.0F, this.delta) * var1);
        if (this.factorCount < this.speeds.length) {
            this.speeds[this.factorCount] = var1;
            this.factors[this.factorCount++] = var3;
        }
        return var3;
    }

    public static float clampScroll(float var0, float var1, float var2) {
        return Math.max(0.0F, Math.min(var0, Math.max(0.0F, var1 - var2)));
    }

    public float sample(Object var1, String var2, float var3, float var4, float var5) {
        Map<String, Value> map = this.values.get(var1);
        if (map == null) {
            map = new HashMap();
            this.values.put(var1, (Map<String, Value>) map);
        }
        Value value = (Value) map.get(var2);
        if (value == null) {
            value = new Value(var4);
            map.put(var2, value);
        }
        if (value.frame != this.frame) {
            if (value.value != var3) {
                float var8 = var3 + (value.value - var3) * this.factor(var5);
                value.value = Math.abs(var8 - var3) < 0.001F ? var3 : var8;
            }
            value.frame = this.frame;
        }
        return value.value;
    }

    public static float revealProgress(float var0, int var1, float var2, float var3) {
        float var4 = Math.clamp((var0 - Math.max(0, var1) * var2) / Math.max(0.001F, var3), 0.0F, 1.0F);
        return 1.0F - (float) Math.pow(1.0F - var4, 3.0);
    }

    public static float approach(float var0, float var1, float var2, float var3) {
        float var4 = var1 + (var0 - var1) * (float) Math.exp(-Math.max(0.0F, var2) * var3);
        return Math.abs(var4 - var1) < 0.001F ? var1 : var4;
    }

    public void clear() {
        this.values.clear();
    }

    public ClickGuiAnimation() {
        this.factors = new float[16];
    }

    static final class Value {

        float value;

        long frame = -1L;

        Value(float value) {
            this.value = value;
        }
    }
}
