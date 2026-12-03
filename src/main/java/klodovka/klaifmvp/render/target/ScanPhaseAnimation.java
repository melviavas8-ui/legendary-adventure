package klodovka.klaifmvp.render.target;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class ScanPhaseAnimation {

    private static final float MIN_BAND_AMPLITUDE = 0.1F;

    private static final double MAX_FRAME_SECONDS = 0.1;

    private static final double SCAN_RADIANS_PER_SECOND = Math.PI;

    private static final float REVERSE_DIRECTION = -1.0F;

    private static final float HALF_BAND_HEIGHT = 0.5F;

    private double orbitPhase;

    private long lastFrameNanos;

    private static final double ORBIT_RADIANS_PER_SECOND = 0.2;

    private static final float HALF_BAND_AMPLITUDE = 0.5F;

    private double scanPhase;

    private static final double NANOS_TO_SECONDS = 1.0E-9;

    private static final float MIN_SPEED = 0.05F;

    private static final double TWO_PI = Math.PI * 2;

    private static final double ORBIT_PERIOD_RADIANS = Math.PI * 2;

    private static final float MAX_SPEED = 5.0F;

    private static final double SCAN_PERIOD_RADIANS = Math.PI * 2;

    public float band(float var1, float var2) {
        return var1 + var2 * 0.5F + (float) Math.sin(this.scanPhase) * (var2 * 0.5F + 0.1F);
    }

    public void advance(long lastFrameNanos, float var3, boolean var4) {
        double var5 = this.lastFrameNanos == 0L ? 0.0 : Math.clamp((lastFrameNanos - this.lastFrameNanos) * 1.0E-9, 0.0, 0.1);
        this.lastFrameNanos = lastFrameNanos;
        if (!var4) {
            float var7 = Float.isFinite(var3) ? Math.clamp(var3, 0.05F, 5.0F) : 1.0F;
            this.scanPhase = (this.scanPhase + var5 * Math.PI * var7) % (Math.PI * 2);
            this.orbitPhase = (this.orbitPhase + var5 * 0.2 * var7) % (Math.PI * 2);
        }
    }

    public float phase() {
        return (float) this.orbitPhase;
    }

    public float velocity() {
        return (float) Math.abs(Math.cos(this.scanPhase));
    }

    public float direction() {
        return Math.cos(this.scanPhase) >= 0.0 ? 1.0F : -1.0F;
    }

    public void reset() {
        this.lastFrameNanos = 0L;
        this.orbitPhase = 0.0;
        this.scanPhase = 0.0;
    }
}
