package klodovka.klaifmvp.optimization;

public final class RenderDistanceLod {

    public static boolean far(double var0) {
        if (!OptimizationOptions.entityLod()) {
            return false;
        } else {
            double var2 = OptimizationOptions.entityLodDistance();
            return var0 > var2 * var2;
        }
    }

    public static boolean farPlayer(double var0) {
        return false;
    }

    private RenderDistanceLod() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }
}
