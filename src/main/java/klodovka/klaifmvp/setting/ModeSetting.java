package klodovka.klaifmvp.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.Generated;

public class ModeSetting extends Setting<String> {

    private volatile List<String> modes;

    public int indexOf(String mode) {
        for (int index = 0; index < this.modes.size(); index++) {
            if (this.modes.get(index).equalsIgnoreCase(mode)) {
                return index;
            }
        }
        return -1;
    }

    public void cycle() {
        int var1 = (this.indexOf(this.getValue()) + 1) % this.modes.size();
        this.setValue(this.modes.get(var1));
    }

    public synchronized void updateModes(List<String> modes) {
        if (modes != null && !modes.isEmpty()) {
            List<String> modes2 = List.copyOf(new ArrayList(modes));
            if (!modes2.contains(this.getDefaultValue())) {
                ArrayList<String> list = new ArrayList();
                list.add(this.getDefaultValue());
                for (String var5 : modes2) {
                    if (!list.contains(var5)) {
                        list.add(var5);
                    }
                }
                modes2 = List.copyOf(list);
            }
            this.modes = modes2;
            if (this.indexOf(this.getValue()) == -1) {
                this.setValue(this.getDefaultValue());
            }
        }
    }

    public ModeSetting(String name, String defaultValue, String... modes) {
        super(name, defaultValue);
        if (modes != null && modes.length != 0) {
            this.modes = List.copyOf(new ArrayList<>(List.of(modes)));
            if (!this.containsMode(defaultValue)) {
                throw new IllegalArgumentException("Default mode must exist in modes: " + defaultValue);
            }
        } else {
            throw new IllegalArgumentException("Mode setting requires at least one mode");
        }
    }

    protected String normalize(String value) {
        Objects.requireNonNull(value, "mode");
        int var2 = this.indexOf(value);
        if (var2 == -1) {
            throw new IllegalArgumentException("Unknown mode '" + value + "' for setting " + this.getName());
        } else {
            return this.modes.get(var2);
        }
    }

    @Override
    protected String normalizeWarningOption(String option) {
        Objects.requireNonNull(option, "mode");
        int var2 = this.indexOf(option);
        if (var2 == -1) {
            throw new IllegalArgumentException("Unknown mode '" + option + "' for setting " + this.getName());
        } else {
            return this.modes.get(var2);
        }
    }

    public boolean is(String mode) {
        return this.getValue().equalsIgnoreCase(mode);
    }

    public String readValue(JsonElement element) {
        String asString = element.getAsString();
        int var3 = this.indexOf(asString);
        return var3 == -1 ? this.getDefaultValue() : this.modes.get(var3);
    }

    @Generated
    public List<String> getModes() {
        return this.modes;
    }

    public boolean containsMode(String mode) {
        return this.indexOf(mode) != -1;
    }

    protected JsonElement writeValue(String value) {
        return new JsonPrimitive(value);
    }
}
