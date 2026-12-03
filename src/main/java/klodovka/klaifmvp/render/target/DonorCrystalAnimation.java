package klodovka.klaifmvp.render.target;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class DonorCrystalAnimation {

    private static final float MIN_HEIGHT = -0.5F;

    private static final float MAX_HEIGHT = 0.5F;

    private final TargetValueTween heightTween;

    private boolean towardsTop;

    private static final float DEFAULT_FRAME_SECONDS = 0.016666668F;

    private static final float MAX_FRAME_SECONDS = 0.05F;

    private static final long HEIGHT_TWEEN_NANOS = 350000000L;

    private static final float LOW_PHASE_THRESHOLD = 0.1F;

    private long lastFrameNanos;

    private final TargetValueTween visibilityTween = new TargetValueTween(300000000L, true);

    private final TargetValueTween oscillationTween = new TargetValueTween(670000000L, false);

    private static final float NANOS_TO_SECONDS = 1.0E-9F;

    private static final long VISIBILITY_TWEEN_NANOS = 300000000L;

    private static final float INITIAL_HEIGHT = -0.5F;

    private float elapsedSeconds;

    private static final double LOW_REVERSAL_THRESHOLD = 0.01;

    private boolean hasFrameTime;

    private static final float RESET_HEIGHT = -0.5F;

    private static final float HIGH_PHASE_THRESHOLD = 0.9F;

    private static final double HIGH_REVERSAL_THRESHOLD = 0.99;

    private static final long OSCILLATION_TWEEN_NANOS = 670000000L;

    private float targetHeight;

    public void reset() {
        this.visibilityTween.reset();
        this.oscillationTween.reset();
        this.heightTween.reset();
        this.towardsTop = true;
        this.targetHeight = -0.5F;
        this.lastFrameNanos = 0L;
        this.hasFrameTime = false;
        this.elapsedSeconds = 0.0F;
    }

    public void advance(long lastFrameNanos) {
        float var3 = this.hasFrameTime ? Math.min(Math.max((float) (lastFrameNanos - this.lastFrameNanos) * 1.0E-9F, 0.0F), 0.05F) : 0.016666668F;
        this.lastFrameNanos = lastFrameNanos;
        this.hasFrameTime = true;
        this.elapsedSeconds += var3;
    }

    public void updateOscillation(long startedAt) {
        if (this.oscillationTween.value >= 0.99) {
            this.towardsTop = false;
        } else if (this.oscillationTween.value <= 0.01) {
            this.towardsTop = true;
        }
        float var3 = this.oscillationTween.update(this.towardsTop ? 1.0 : 0.0, startedAt);
        if (var3 > 0.9F) {
            this.targetHeight = 0.5F;
        } else if (var3 < 0.1F) {
            this.targetHeight = -0.5F;
        }
        this.heightTween.update(this.targetHeight, startedAt);
    }

    public float visibility(boolean var1, long startedAt) {
        return this.visibilityTween.update(var1 ? 1.0 : 0.0, startedAt);
    }

    public float verticalOffset() {
        return (float) this.heightTween.value;
    }

    public float phase() {
        return this.elapsedSeconds;
    }

    public float oscillationProgress() {
        return (float) this.oscillationTween.value;
    }

    public DonorCrystalAnimation() {
        this.heightTween = new TargetValueTween(350000000L, false);
        this.towardsTop = true;
        this.targetHeight = -0.5F;
    }
}
