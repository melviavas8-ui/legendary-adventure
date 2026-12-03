package klodovka.klaifmvp.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.math.BigDecimal;
import java.math.RoundingMode;
import lombok.Generated;
import klodovka.klaifmvp.util.math.InterpolationMath;

public final class NumberSetting extends Setting<Double> {

    private final String suffix;

    private final double max;

    private final double step;

    private final double min;

    @Generated
    public double getStep() {
        return this.step;
    }

    public double getProgress() {
        return this.max <= this.min ? 0.0 : (this.getValue() - this.min) / (this.max - this.min);
    }

    protected JsonElement writeValue(Double value) {
        return new JsonPrimitive(value);
    }

    @Generated
    public double getMax() {
        return this.max;
    }

    @Generated
    public double getMin() {
        return this.min;
    }

    protected Double normalize(Double value) {
        double var2 = InterpolationMath.clamp(value, this.min, this.max);
        if (this.step <= 0.0) {
            return var2;
        } else {
            int var4 = Math.max(0, BigDecimal.valueOf(this.step).stripTrailingZeros().scale());
            double var5 = BigDecimal.valueOf(this.min)
                .add(BigDecimal.valueOf(this.step)
                .multiply(BigDecimal.valueOf(Math.round((var2 - this.min) / this.step))))
                .setScale(var4, RoundingMode.HALF_UP)
                .doubleValue();
            return InterpolationMath.clamp(var5, this.min, this.max);
        }
    }

    protected Double readValue(JsonElement element) {
        return element.getAsDouble();
    }

    public NumberSetting(String name, double defaultValue, double min, double max, double step, String suffix) {
        super(name, defaultValue);
        this.min = min;
        this.max = max;
        this.step = step;
        this.suffix = suffix;
    }

    public NumberSetting(String name, double defaultValue, double min, double max, double step) {
        this(name, defaultValue, min, max, step, "");
    }

    @Generated
    public String getSuffix() {
        return this.suffix;
    }

    public String getFormattedValue() {
        int var1 = this.step > 0.0 ? Math.max(0, BigDecimal.valueOf(this.step).stripTrailingZeros().scale()) : 6;
        return BigDecimal.valueOf(this.getValue()).setScale(var1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    public String getFormattedNumber() {
        return this.getFormattedValue();
    }

    public String getDisplayValue() {
        return this.getFormattedValue() + this.suffix;
    }
}
