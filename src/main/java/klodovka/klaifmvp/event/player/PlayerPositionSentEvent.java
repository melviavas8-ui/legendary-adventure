package klodovka.klaifmvp.event.player;

import klodovka.klaifmvp.event.Event;

public final class PlayerPositionSentEvent extends Event {

    private final boolean movementAllowed;

    public boolean isMovementAllowed() {
        return this.movementAllowed;
    }

    public PlayerPositionSentEvent(boolean movementAllowed) {
        this.movementAllowed = movementAllowed;
    }
}
