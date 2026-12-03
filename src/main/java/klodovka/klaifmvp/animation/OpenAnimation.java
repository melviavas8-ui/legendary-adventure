package klodovka.klaifmvp.animation;

public final class OpenAnimation {

    public static final long DURATION_NANOS = 200000000L;

    public static float progress(long var0, long var2) {
        if (var0 == 0L) {
            return 1.0F;
        } else {
            double var4 = Math.clamp((var2 - var0) / 2.0E8, 0.0, 1.0);
            return (float) (1.0 - Math.pow(1.0 - var4, 3.0));
        }
    }

    private OpenAnimation() {
    }
}
