package klodovka.klaifmvp.animation;

public final class AnimationClock {

    private boolean initialized;

    private double seconds;

    private long previousNanos;

    public void reset() {
        this.initialized = false;
        this.previousNanos = 0L;
        this.seconds = 0.0;
    }

    public double advance(long previousNanos, boolean var3) {
        if (this.initialized && !var3) {
            this.seconds = this.seconds + Math.clamp((previousNanos - this.previousNanos) / 1.0E9, 0.0, 0.1);
        }
        this.previousNanos = previousNanos;
        this.initialized = true;
        return this.seconds;
    }
}
