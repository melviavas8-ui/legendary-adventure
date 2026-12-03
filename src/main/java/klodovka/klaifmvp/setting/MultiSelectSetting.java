package klodovka.klaifmvp.setting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;
import lombok.Generated;

public final class MultiSelectSetting extends Setting<Set<String>> {

    private final Map<String, BooleanSupplier> optionVisibility = new HashMap<>();

    private final List<String> options;

    protected JsonElement writeValue(Set<String> set) {
        JsonArray array = new JsonArray();
        for (String var4 : set) {
            array.add(var4);
        }
        return array;
    }

    public void deselect(String var1) {
        LinkedHashSet set = new LinkedHashSet<>(this.getValue());
        set.remove(this.resolveOption(var1));
        this.setValue(set);
    }

    public void toggle(String var1) {
        if (this.isSelected(var1)) {
            this.deselect(var1);
        } else {
            this.select(var1);
        }
    }

    public List<String> getVisibleOptions() {
        return this.optionVisibility.isEmpty() ? this.options : this.options.stream()
            .filter(var1 -> !this.optionVisibility.containsKey(var1) || 
            this.optionVisibility.get(var1)
            .getAsBoolean())
            .toList();
    }

    public MultiSelectSetting optionVisibleWhen(String var1, BooleanSupplier booleanSupplier) {
        this.optionVisibility.put(this.resolveOption(var1), Objects.requireNonNull(booleanSupplier, "visibility"));
        return this;
    }

    @Generated
    public Map<String, BooleanSupplier> getOptionVisibility() {
        return this.optionVisibility;
    }

    public void select(String var1) {
        LinkedHashSet<String> set = new LinkedHashSet<>(this.getValue());
        set.add(this.resolveOption(var1));
        this.setValue(set);
    }

    public MultiSelectSetting(String name, Collection<String> list, String... values) {
        super(name, new LinkedHashSet<>(list));
        if (values != null && values.length != 0) {
            this.options = List.of(values);
            for (String var5 : list) {
                this.ensureOptionExists(var5);
            }
        } else {
            throw new IllegalArgumentException("MultiSelect setting requires at least one option");
        }
    }

    private void ensureOptionExists(String var1) {
        for (String var3 : this.options) {
            if (var3.equalsIgnoreCase(var1)) {
                return;
            }
        }
        throw new IllegalArgumentException("Unknown option '" + var1 + "' for setting " + this.getName());
    }

    public boolean isSelected(String var1) {
        return this.getValue().contains(this.resolveOption(var1));
    }

    @Override
    protected String normalizeWarningOption(String var1) {
        return this.resolveOption(var1);
    }

    private String resolveOption(String var1) {
        this.ensureOptionExists(var1);
        for (String var3 : this.options) {
            if (var3.equalsIgnoreCase(var1)) {
                return var3;
            }
        }
        throw new IllegalArgumentException("Unknown option '" + var1 + "' for setting " + this.getName());
    }

    protected Set<String> normalize(Set<String> set) {
        Objects.requireNonNull(set, "selectedOptions");
        LinkedHashSet<String> set2 = new LinkedHashSet();
        for (String var4 : set) {
            set2.add(this.resolveOption(var4));
        }
        return Set.copyOf(set2);
    }

    protected Set<String> readValue(JsonElement element) {
        LinkedHashSet<String> set = new LinkedHashSet();
        for (JsonElement element2 : element.getAsJsonArray()) {
            String asString = element2.getAsString();
            this.options.stream().filter(var1x -> var1x.equalsIgnoreCase(asString)).findFirst().ifPresent(set::add);
        }
        return set;
    }

    @Generated
    public List<String> getOptions() {
        return this.options;
    }
}
