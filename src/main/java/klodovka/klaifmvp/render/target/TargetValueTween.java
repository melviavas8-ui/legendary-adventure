package klodovka.klaifmvp.render.target;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
final class TargetValueTween {

    final long durationNanos;

    double startValue;

    static final double CUBIC_EXPONENT = 3.0;

    static final double COSINE_DIVISOR = 2.0;

    double targetValue;

    double value;

    static final double EASING_PI = Math.PI;

    long startedAt;

    final boolean cubicEasing;

    boolean initialized;

    float update(double targetValue, long startedAt) {
        if (!this.initialized || this.targetValue != targetValue) {
            this.initialized = true;
            this.startedAt = startedAt;
            this.startValue = this.value;
            this.targetValue = targetValue;
        }
        double progress = Math.max(0.0, Math.min(1.0, (double) (startedAt - this.startedAt) / this.durationNanos));
        double easedProgress = this.cubicEasing ? 1.0 - Math.pow(1.0 - progress, 3.0) : 1.0 - Math.cos(Math.PI * progress / 2.0);
        this.value = this.startValue + (this.targetValue - this.startValue) * easedProgress;
        return (float) this.value;
    }

    TargetValueTween(long durationNanos, boolean cubicEasing) {
        this.durationNanos = durationNanos;
        this.cubicEasing = cubicEasing;
    }

    void reset() {
        this.startedAt = 0L;
        this.value = 0.0;
        this.targetValue = 0.0;
        this.startValue = 0.0;
        this.initialized = false;
    }
}
