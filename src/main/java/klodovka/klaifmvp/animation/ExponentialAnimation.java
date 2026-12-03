package klodovka.klaifmvp.animation;

public final class ExponentialAnimation {

    private float target;

    private float value;

    public void set(float value) {
        this.value = value;
        this.target = value;
    }

    public void update(float var1) {
        float var2 = this.target - this.value;
        if (Math.abs(var2) < 0.001F) {
            this.value = this.target;
        } else {
            this.value = this.value + var2 * Math.min(1.0F, var1 * 12.0F);
        }
    }

    public float get() {
        return this.value;
    }

    public void to(float target) {
        this.target = target;
    }

    public ExponentialAnimation(float value) {
        this.value = value;
        this.target = value;
    }

    public ExponentialAnimation() {
        this(0.0F);
    }
}
