package klodovka.klaifmvp.applause;

public final class ApplausePose {

    public static Pose pose(double var0, double var2) {
        if (!(var0 <= 0.0) && !(var0 >= var2)) {
            float weight = (float) (smooth(Math.min(1.0, var0 / 0.3)) * smooth(Math.min(1.0, (var2 - var0) / 0.45)));
            float closure = (float) Math.pow(0.5 - 0.5 * Math.cos(var0 * Math.PI * 2.0 * 3.2), 2.0);
            return new Pose(weight, closure);
        } else {
            return new Pose(0.0F, 0.0F);
        }
    }

    private ApplausePose() {
    }

    private static double smooth(double var0) {
        return var0 * var0 * (3.0 - 2.0 * var0);
    }

    public record Pose(float weight, float closure) {
    }
}
