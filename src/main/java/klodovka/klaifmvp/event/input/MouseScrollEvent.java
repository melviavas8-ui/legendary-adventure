package klodovka.klaifmvp.event.input;

import lombok.Generated;
import klodovka.klaifmvp.event.CancellableEvent;

public final class MouseScrollEvent extends CancellableEvent {

    private final double horizontal;

    private final long window;

    private final double vertical;

    public MouseScrollEvent(long window, double horizontal, double vertical) {
        this.window = window;
        this.horizontal = horizontal;
        this.vertical = vertical;
    }

    @Generated
    public double getHorizontal() {
        return this.horizontal;
    }

    @Generated
    public long getWindow() {
        return this.window;
    }

    @Generated
    public double getVertical() {
        return this.vertical;
    }
}
