package klodovka.klaifmvp.event.input;

import lombok.Generated;
import klodovka.klaifmvp.event.Event;

public final class KeyboardMovementPostEvent extends Event {

    private final KeyboardMovementEvent input;

    public KeyboardMovementPostEvent(KeyboardMovementEvent input) {
        this.input = input;
    }

    @Generated
    public KeyboardMovementEvent getInput() {
        return this.input;
    }
}
