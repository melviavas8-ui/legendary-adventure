package klodovka.klaifmvp.optimization;

public final class GuiItemRefreshPolicy {

    private static long last;

    private static boolean refresh = true;

    public static boolean refresh() {
        return refresh;
    }

    public static void decide() {
        long last2 = System.nanoTime();
        refresh = !OptimizationOptions.guiAnimatedItems() || last2 - last >= FrameInterval.intervalNs(last2);
        if (refresh) {
            last = last2;
        }
    }

    private GuiItemRefreshPolicy() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }
}
