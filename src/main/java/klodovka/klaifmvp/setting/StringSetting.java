package klodovka.klaifmvp.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import lombok.Generated;
import klodovka.klaifmvp.chat.ChatTextFormatting;

public final class StringSetting extends Setting<String> {

    private final int maxLength;

    private boolean secret;

    public StringSetting secret() {
        this.secret = true;
        return this;
    }

    @Generated
    public boolean isSecret() {
        return this.secret;
    }

    protected JsonElement writeValue(String var1) {
        return new JsonPrimitive(var1);
    }

    protected String normalize(String var1) {
        return ChatTextFormatting.abbreviate(var1, this.maxLength);
    }

    public StringSetting(String name, String var2) {
        this(name, var2, 64);
    }

    @Generated
    public int getMaxLength() {
        return this.maxLength;
    }

    public StringSetting(String name, String var2, int var3) {
        super(name, ChatTextFormatting.abbreviate(var2, Math.max(0, var3)));
        this.maxLength = Math.max(0, var3);
    }

    protected String readValue(JsonElement element) {
        return element != null && !element.isJsonNull() && element.isJsonPrimitive() ? element.getAsString() : this.getDefaultValue();
    }
}
