package klodovka.klaifmvp.animation;

public final class HermiteAnimation {

    public static Sample sample(double var0, double var2, double var4, double var6, double var8, double var10) {
        double var12 = Math.max(0.001, var8);
        double var14 = Math.clamp(var6 / var12, 0.0, 1.0);
        double var16 = var14 * var14;
        double var18 = var16 * var14;
        double position = var0 + (var4 - var0) * (3.0 * var16 - 2.0 * var18) + var2 * var12 * (var18 - 2.0 * var16 + var14) + 16.0 * var10 * var16 * (1.0 - var14) * (1.0 - var14);
        double var22 = ((var4 - var0) * (6.0 * var14 - 6.0 * var16) + var2 * var12 * (3.0 * var16 - 4.0 * var14 + 1.0) + 32.0 * var10 * var14 * (1.0 - var14) * (1.0 - 2.0 * var14)) / var12;
        return new Sample(position, var6 >= var12 ? 0.0 : var22);
    }

    public record Sample(double position, double velocity) {
    }
}
