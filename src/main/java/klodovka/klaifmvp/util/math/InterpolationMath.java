package klodovka.klaifmvp.util.math;

import lombok.Generated;

public final class InterpolationMath {

    public static long clamp(long var0, long var2, long var4) {
        return Math.max(var2, Math.min(var4, var0));
    }

    public static double clamp01(double var0) {
        return clamp(var0, 0.0, 1.0);
    }

    public static int clampByte(int var0) {
        return clamp(var0, 0, 255);
    }

    public static double easeOutCubic(double var0) {
        double var2 = clamp01(var0);
        return 1.0 - Math.pow(1.0 - var2, 3.0);
    }

    public static float easeOutCubic(float var0) {
        float var1 = clamp01(var0);
        return 1.0F - (float) Math.pow(1.0F - var1, 3.0);
    }

    public static float clamp01(float var0) {
        return clamp(var0, 0.0F, 1.0F);
    }

    public static float lerp(float var0, float var1, float var2) {
        return var0 + (var1 - var0) * var2;
    }

    @Generated
    private InterpolationMath() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static double lerp(double var0, double var2, double var4) {
        return var0 + (var2 - var0) * var4;
    }

    public static int clamp(int var0, int var1, int var2) {
        return Math.max(var1, Math.min(var2, var0));
    }

    public static float clamp(float var0, float var1, float var2) {
        return Math.max(var1, Math.min(var2, var0));
    }

    public static double clamp(double var0, double var2, double var4) {
        return Math.max(var2, Math.min(var4, var0));
    }
}
