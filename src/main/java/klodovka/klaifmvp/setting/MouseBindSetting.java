package klodovka.klaifmvp.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class MouseBindSetting extends Setting<Integer> {

    public static final int UNBOUND = -1;

    public void setMouse(int var1) {
        this.setValue(BindSetting.mouse(var1));
    }

    public boolean matches(int var1) {
        return this.isBound() && this.getValue() == BindSetting.key(var1);
    }

    protected Integer normalize(Integer var1) {
        return var1 != null && var1 >= 0 ? var1 : -1;
    }

    public MouseBindSetting(String name, int var2) {
        super(name, var2 < 0 ? -1 : var2);
    }

    protected JsonElement writeValue(Integer var1) {
        return new JsonPrimitive(var1);
    }

    public void setKey(int var1) {
        this.setValue(BindSetting.key(var1));
    }

    public boolean isBound() {
        return this.getValue() != -1;
    }

    public boolean matchesMouse(int var1) {
        return this.isBound() && this.getValue() == BindSetting.mouse(var1);
    }

    public void clear() {
        this.setValue(-1);
    }

    protected Integer readValue(JsonElement element) {
        return element.getAsInt();
    }

    public String getDisplayValue() {
        return this.isBound() ? BindSetting.describe(this.getValue()) : "None";
    }
}
