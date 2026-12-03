package klodovka.klaifmvp.hud;

final class TargetHealthAnimation {

    private float previousHealth;

    private int oldNumber;

    private final Tween pulse;

    private long previousFrame;

    private int number;

    private final Tween trail;

    private final Tween health = new Tween(6.0F);

    private final Tween absorption;

    private float numberProgress;

    float pulse() {
        return this.pulse.value;
    }

    float absorption() {
        return this.absorption.value;
    }

    float health() {
        return this.health.value;
    }

    float trail() {
        return this.trail.value;
    }

    int numberDirection() {
        return Integer.compare(this.oldNumber, this.number);
    }

    void reset(float previousHealth, float target, long previousFrame) {
        this.health.reset(previousHealth);
        this.trail.reset(previousHealth);
        this.pulse.reset(0.0F);
        this.absorption.reset(target);
        this.previousHealth = previousHealth;
        this.oldNumber = this.number = Math.max(0, Math.round(previousHealth));
        this.numberProgress = 1.0F;
        this.previousFrame = previousFrame;
    }

    String number() {
        return Integer.toString(this.number);
    }

    TargetHealthAnimation() {
        this.trail = new Tween(2.6F);
        this.pulse = new Tween(4.5F);
        this.absorption = new Tween(6.0F);
        this.numberProgress = 1.0F;
    }

    float numberProgress() {
        return this.numberProgress * this.numberProgress * (3.0F - 2.0F * this.numberProgress);
    }

    void update(float previousHealth, float target, long previousFrame) {
        float var5 = Math.clamp((float) (previousFrame - this.previousFrame) / 1.0E9F, 0.0F, 0.1F);
        this.previousFrame = previousFrame;
        if (Math.abs(previousHealth - this.previousHealth) > 0.01F) {
            this.pulse.reset(1.0F);
        }
        this.previousHealth = previousHealth;
        this.health.update(previousHealth, previousFrame);
        this.trail.update(previousHealth, previousFrame);
        this.pulse.update(0.0F, previousFrame);
        this.absorption.update(target, previousFrame);
        int number = Math.max(0, Math.round(previousHealth));
        if (this.numberProgress >= 1.0F && number != this.number) {
            this.oldNumber = this.number;
            this.number = number;
            this.numberProgress = 0.0F;
        }
        this.numberProgress = Math.min(1.0F, this.numberProgress + var5 / (number != this.number ? 0.14F : 0.22F));
    }

    String oldNumber() {
        return Integer.toString(this.oldNumber);
    }

    static final class Tween {

        private boolean active;

        private float target;

        private float from;

        private final float seconds;

        private long started;

        private float value;

        void reset(float target) {
            this.value = this.from = this.target = target;
            this.active = false;
        }

        Tween(float var1) {
            this.seconds = 2.0F / var1;
        }

        void update(float target, long started) {
            if (target != this.target || !this.active) {
                this.from = this.value;
                this.target = target;
                this.started = started;
                this.active = true;
            }
            float var4 = Math.clamp((float) (started - this.started) / 1.0E9F / this.seconds, 0.0F, 1.0F);
            float var5 = 1.0F - (1.0F - var4) * (1.0F - var4) * (1.0F - var4);
            this.value = this.from + (this.target - this.from) * var5;
        }
    }
}
