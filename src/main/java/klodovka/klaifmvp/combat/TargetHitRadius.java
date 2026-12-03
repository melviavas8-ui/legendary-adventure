package klodovka.klaifmvp.combat;

import net.minecraft.world.phys.Vec3;

public final class TargetHitRadius {

    public static boolean contains(Vec3 vector, Vec3 vector2, double var2) {
        double var4 = vector2.length();
        if (var4 < 1.0E-8) {
            return true;
        } else {
            double var6 = vector.dot(vector2) / (Math.max(1.0E-8, vector.length()) * var4);
            return var6 + 1.0E-9 >= Math.cos(Math.toRadians(Math.clamp(var2, 1.0, 180.0) * 0.5));
        }
    }

    public static double radius(double var0, double var2, double var4) {
        return var0 >= 180.0 ? Double.POSITIVE_INFINITY : var4 * 0.5 * Math.tan(Math.toRadians(var0 * 0.5)) / Math.tan(Math.toRadians(Math.clamp(var2, 1.0, 179.0) * 0.5));
    }

    private TargetHitRadius() {
    }
}
