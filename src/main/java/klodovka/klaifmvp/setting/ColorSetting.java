package klodovka.klaifmvp.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import klodovka.klaifmvp.util.Colors;

public final class ColorSetting extends Setting<Integer> {

    protected Integer readValue(JsonElement element) {
        if (element != null && !element.isJsonNull()) {
            if (element.isJsonPrimitive()) {
                JsonPrimitive asJsonPrimitive = element.getAsJsonPrimitive();
                if (asJsonPrimitive.isNumber()) {
                    return asJsonPrimitive.getAsInt();
                }
                Integer var3 = Colors.parse(asJsonPrimitive.getAsString());
                if (var3 != null) {
                    return var3;
                }
            }
            return this.getDefaultValue();
        } else {
            return this.getDefaultValue();
        }
    }

    protected JsonElement writeValue(Integer var1) {
        return new JsonPrimitive(Colors.toHex(var1));
    }

    public ColorSetting(String name, int var2) {
        super(name, Colors.withAlpha(var2, 255));
    }

    protected Integer normalize(Integer var1) {
        return var1 == null ? this.getDefaultValue() : var1;
    }
}
