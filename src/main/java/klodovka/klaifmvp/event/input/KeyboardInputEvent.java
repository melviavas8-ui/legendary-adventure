package klodovka.klaifmvp.event.input;

import lombok.Generated;
import klodovka.klaifmvp.event.CancellableEvent;

public final class KeyboardInputEvent extends CancellableEvent {

    private final long window;

    private final int modifiers;

    private final int scanCode;

    private final int key;

    private final int action;

    @Generated
    public int getKey() {
        return this.key;
    }

    @Generated
    public long getWindow() {
        return this.window;
    }

    @Generated
    public int getModifiers() {
        return this.modifiers;
    }

    @Generated
    public int getAction() {
        return this.action;
    }

    @Generated
    public int getScanCode() {
        return this.scanCode;
    }

    public KeyboardInputEvent(long window, int key, int scanCode, int action, int modifiers) {
        this.window = window;
        this.key = key;
        this.scanCode = scanCode;
        this.action = action;
        this.modifiers = modifiers;
    }
}
