package klodovka.klaifmvp.optimization;

public final class HudCacheThreshold {

    private static boolean worth = true;

    private static long last;

    private static final double OFF_BELOW = 1.5;

    private static double frameNs;

    private static final double ON_ABOVE = 2.0;

    public static boolean isWorth() {
        return worth;
    }

    private HudCacheThreshold() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static boolean update(long last2, long var2) {
        long var4 = last2 - last;
        last = last2;
        if (var4 > 0L && var4 < 1000000000L) {
            frameNs = frameNs == 0.0 ? var4 : frameNs * 0.95 + var4 * 0.05;
        }
        double var6 = frameNs == 0.0 ? 2.0 : var2 / frameNs;
        if (worth ? var6 < 1.5 : var6 > 2.0) {
            worth = !worth;
        }
        return worth;
    }
}
