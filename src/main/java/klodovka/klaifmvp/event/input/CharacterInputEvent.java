package klodovka.klaifmvp.event.input;

import lombok.Generated;
import klodovka.klaifmvp.event.CancellableEvent;

public final class CharacterInputEvent extends CancellableEvent {

    private final int codePoint;

    private final long window;

    @Generated
    public long getWindow() {
        return this.window;
    }

    @Generated
    public int getCodePoint() {
        return this.codePoint;
    }

    public CharacterInputEvent(long window, int codePoint) {
        this.window = window;
        this.codePoint = codePoint;
    }
}
