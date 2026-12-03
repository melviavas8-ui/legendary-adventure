package klodovka.klaifmvp.event.player;

import lombok.Generated;
import klodovka.klaifmvp.event.CancellableEvent;

public final class FireworkBoostEvent extends CancellableEvent {

    private final int fireworkAge;

    private float speed;

    private float ySpeed;

    public FireworkBoostEvent(float speed, float ySpeed, int fireworkAge) {
        this.speed = speed;
        this.ySpeed = ySpeed;
        this.fireworkAge = fireworkAge;
    }

    @Generated
    public int getFireworkAge() {
        return this.fireworkAge;
    }

    @Generated
    public void setYSpeed(float ySpeed) {
        this.ySpeed = ySpeed;
    }

    @Generated
    public void setSpeed(float speed) {
        this.speed = speed;
    }

    @Generated
    public float getYSpeed() {
        return this.ySpeed;
    }

    @Generated
    public float getSpeed() {
        return this.speed;
    }
}
