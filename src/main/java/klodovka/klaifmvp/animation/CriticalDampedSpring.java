package klodovka.klaifmvp.animation;

public final class CriticalDampedSpring {

    public static State step(double var0, double var2, double var4, double var6) {
        double var8 = Math.clamp(var6, 0.0, 0.1);
        double var10 = 12.0;
        double var12 = var0 - var4;
        double var14 = var2 + var10 * var12;
        double var16 = Math.exp(-var10 * var8);
        return new State(var4 + (var12 + var14 * var8) * var16, (var2 - var10 * var14 * var8) * var16);
    }

    public record State(double position, double velocity) {
    }
}
