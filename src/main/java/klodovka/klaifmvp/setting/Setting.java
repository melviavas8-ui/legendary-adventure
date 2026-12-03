package klodovka.klaifmvp.setting;

import com.google.gson.JsonElement;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import lombok.Generated;

public abstract class Setting<T> {

    private String configKey;

    private BooleanSupplier visibility;

    private Runnable changeListener;

    private WarningLevel staticWarningLevel;

    private Double warningExtraRiskValue;

    private final T defaultValue;

    private final Map<String, WarningLevel> optionWarningLevels;

    private Double warningRiskValue;

    private T value;

    private final String name;

    private boolean persistent = true;

    @Generated
    public boolean isPersistent() {
        return this.persistent;
    }

    protected T normalize(T value) {
        return (T) value;
    }

    public final WarningLevel warningLevel() {
        Object var1 = this.getValue();
        if (var1 instanceof Number var2 && this.warningRiskValue != null) {
            double var3 = var2.doubleValue();
            if (this.warningExtraRiskValue != null && var3 >= this.warningExtraRiskValue) {
                return WarningLevel.EXTRA_RISK;
            }
            if (var3 >= this.warningRiskValue) {
                return WarningLevel.RISK;
            }
        }
        WarningLevel warningLevel = this.optionWarningLevel(var1);
        if (warningLevel != WarningLevel.NONE) {
            return warningLevel;
        } else {
            return this.staticWarningLevel != WarningLevel.NONE && 
                this.isStaticWarningActive(var1) ? this.staticWarningLevel : WarningLevel.NONE;
        }
    }

    public final void reset() {
        this.setValue(this.defaultValue);
    }

    public final <S extends Setting<T>> S configKey(String configKey) {
        if (configKey != null && !configKey.isBlank()) {
            this.configKey = configKey;
            return this.self();
        } else {
            throw new IllegalArgumentException("Setting config key cannot be blank");
        }
    }

    private <S extends Setting<T>> S warning(double warningRiskValue, Double warningExtraRiskValue) {
        this.warningRiskValue = warningRiskValue;
        this.warningExtraRiskValue = warningExtraRiskValue;
        return this.self();
    }

    public final <S extends Setting<T>> S visibleWhen(BooleanSupplier visibility) {
        this.visibility = visibility == null ? () -> true : visibility;
        return this.self();
    }

    public final <S extends Setting<T>> S risk(String option) {
        this.optionWarningLevels.put(this.normalizeWarningOption(option), WarningLevel.RISK);
        return this.self();
    }

    public final void setValue(T value) {
        Object value2 = this.normalize((T) value);
        if (this.value == null || !this.value.equals(value2)) {
            this.value = (T) value2;
            this.changeListener.run();
        }
    }

    @Generated
    public Map<String, WarningLevel> getOptionWarningLevels() {
        return this.optionWarningLevels;
    }

    @Generated
    public T getValue() {
        return this.value;
    }

    protected String normalizeWarningOption(String option) {
        return Objects.requireNonNull(option, "option");
    }

    public final <S extends Setting<T>> S extraRisk(String option) {
        this.optionWarningLevels.put(this.normalizeWarningOption(option), WarningLevel.EXTRA_RISK);
        return this.self();
    }

    public final <S extends Setting<T>> S warning(double warningRiskValue) {
        return this.warning(warningRiskValue, null);
    }

    protected abstract T readValue(JsonElement element);

    private WarningLevel optionWarningLevel(Object var1) {
        if (!this.optionWarningLevels.isEmpty() && var1 != null) {
            if (var1 instanceof Collection list) {
                WarningLevel warningLevel = WarningLevel.NONE;
                for (Object var5 : list) {
                    WarningLevel warningLevel2 = this.optionWarningLevel(String.valueOf(var5));
                    if (warningLevel2.ordinal() > warningLevel.ordinal()) {
                        warningLevel = warningLevel2;
                    }
                }
                return warningLevel;
            } else {
                return this.optionWarningLevel(String.valueOf(var1));
            }
        } else {
            return WarningLevel.NONE;
        }
    }

    private boolean isStaticWarningActive(Object var1) {
        return var1 instanceof Boolean var2 ? var2 : false;
    }

    public final <S extends Setting<T>> S warning(double warningRiskValue, double var3) {
        return this.warning(warningRiskValue, Double.valueOf(var3));
    }

    public final WarningLevel warningLevel(String option) {
        return this.optionWarningLevels.getOrDefault(this.normalizeWarningOption(option), WarningLevel.NONE);
    }

    @Generated
    public Double getWarningExtraRiskValue() {
        return this.warningExtraRiskValue;
    }

    public final <S extends Setting<T>> S risk() {
        this.staticWarningLevel = WarningLevel.RISK;
        return this.self();
    }

    public final <S extends Setting<T>> S extrarisk() {
        return this.extraRisk();
    }

    @Generated
    public BooleanSupplier getVisibility() {
        return this.visibility;
    }

    @Generated
    public String getConfigKey() {
        return this.configKey;
    }

    public final <S extends Setting<T>> S extrarisk(String option) {
        return this.extraRisk(option);
    }

    public final <S extends Setting<T>> S extraRisk() {
        this.staticWarningLevel = WarningLevel.EXTRA_RISK;
        return this.self();
    }

    public Setting(String name, T defaultValue) {
        this.changeListener = () -> {
        };
        this.visibility = () -> true;
        this.staticWarningLevel = WarningLevel.NONE;
        this.optionWarningLevels = new LinkedHashMap<>();
        this.name = name;
        this.defaultValue = (T) defaultValue;
        this.configKey = name;
        this.value = (T) defaultValue;
    }

    private WarningLevel optionWarningLevel(String option) {
        return this.optionWarningLevels.getOrDefault(this.normalizeWarningOption(option), WarningLevel.NONE);
    }

    @Generated
    public Runnable getChangeListener() {
        return this.changeListener;
    }

    protected abstract JsonElement writeValue(T value);

    public final boolean isVisible() {
        return this.visibility.getAsBoolean();
    }

    public final JsonElement write() {
        return this.writeValue(this.value);
    }

    @Generated
    public T getDefaultValue() {
        return this.defaultValue;
    }

    private <S extends Setting<T>> S self() {
        return (S) this;
    }

    @Generated
    public WarningLevel getStaticWarningLevel() {
        return this.staticWarningLevel;
    }

    public final <S extends Setting<T>> S nonPersistent() {
        this.persistent = false;
        return this.self();
    }

    public final void setChangeListener(Runnable listener) {
        this.changeListener = listener == null ? () -> {
        } : listener;
    }

    @Generated
    public Double getWarningRiskValue() {
        return this.warningRiskValue;
    }

    @Generated
    public String getName() {
        return this.name;
    }

    public final void read(JsonElement element) {
        this.setValue(this.readValue(element));
    }

    public static enum WarningLevel {

        NONE, RISK, EXTRA_RISK
    }
}
