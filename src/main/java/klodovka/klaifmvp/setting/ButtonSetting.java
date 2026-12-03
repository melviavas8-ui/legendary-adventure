package klodovka.klaifmvp.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.util.function.Supplier;

public final class ButtonSetting extends Setting<Boolean> {

    private Supplier<String> labelSupplier;

    private final Runnable action;

    private boolean fullWidth;

    private final String buttonLabel;

    public String getButtonLabel() {
        return this.labelSupplier == null ? this.buttonLabel : this.labelSupplier.get();
    }

    public ButtonSetting(String name, Supplier<String> labelSupplier, Runnable runnable) {
        this(name, "Кнопка", runnable);
        this.labelSupplier = labelSupplier;
    }

    public ButtonSetting(String name, String buttonLabel, Runnable runnable) {
        super(name, false);
        this.buttonLabel = buttonLabel;
        this.action = runnable == null ? () -> {
        } : runnable;
        this.nonPersistent();
    }

    protected Boolean readValue(JsonElement element) {
        return false;
    }

    public ButtonSetting fullWidth() {
        this.fullWidth = true;
        return this;
    }

    public boolean isFullWidth() {
        return this.fullWidth;
    }

    protected JsonElement writeValue(Boolean var1) {
        return new JsonPrimitive(false);
    }

    public void press() {
        this.action.run();
    }
}
