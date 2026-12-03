package klodovka.klaifmvp.event.input;

import lombok.Generated;
import klodovka.klaifmvp.event.CancellableEvent;

public final class MouseButtonInputEvent extends CancellableEvent {

    private final int button;

    private final long window;

    private final int modifiers;

    private final int action;

    @Generated
    public long getWindow() {
        return this.window;
    }

    public MouseButtonInputEvent(long window, int button, int action, int modifiers) {
        this.window = window;
        this.button = button;
        this.action = action;
        this.modifiers = modifiers;
    }

    @Generated
    public int getAction() {
        return this.action;
    }

    @Generated
    public int getButton() {
        return this.button;
    }

    @Generated
    public int getModifiers() {
        return this.modifiers;
    }
}
