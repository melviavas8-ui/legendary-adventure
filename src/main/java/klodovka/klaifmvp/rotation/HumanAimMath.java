package klodovka.klaifmvp.rotation;

import net.minecraft.util.Mth;

public class HumanAimMath {

    public static long calculateFittsLawTime(double var0, double var2, double var4, double var6) {
        if (var2 <= 0.0) {
            var2 = 0.1;
        }
        double var8 = Math.log(var0 / var2 + 1.0) / Math.log(2.0);
        if (var8 < 0.0) {
            var8 = 0.0;
        }
        return (long) (var4 + var6 * var8);
    }

    public static double getMinimumJerk(double var0, double var2, double var4) {
        var4 = Mth.clamp(var4, 0.0, 1.0);
        double var6 = var4 * var4 * var4;
        double var8 = var6 * var4;
        double var10 = var8 * var4;
        double var12 = 10.0 * var6 - 15.0 * var8 + 6.0 * var10;
        return var0 + (var2 - var0) * var12;
    }
}
