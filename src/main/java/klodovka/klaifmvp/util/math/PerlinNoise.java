package klodovka.klaifmvp.util.math;

public final class PerlinNoise {

    private static final int[] P = new int[512];

    private static final int[] PERMUTATION = new int[] { 
        151, 160, 137, 91, 90, 15, 131, 13, 
        201, 95, 96, 53, 194, 233, 7, 225, 
        140, 36, 103, 30, 69, 142, 8, 99, 
        37, 240, 21, 10, 23, 190, 6, 148, 
        247, 120, 234, 75, 0, 26, 197, 62, 
        94, 252, 219, 203, 117, 35, 11, 32, 
        57, 177, 33, 88, 237, 149, 56, 87, 
        174, 20, 125, 136, 171, 168, 68, 175, 
        74, 165, 71, 134, 139, 48, 27, 166, 
        77, 146, 158, 231, 83, 111, 229, 122, 
        60, 211, 133, 230, 220, 105, 92, 41, 
        55, 46, 245, 40, 244, 102, 143, 54, 
        65, 25, 63, 161, 1, 216, 80, 73, 
        209, 76, 132, 187, 208, 89, 18, 169, 
        200, 196, 135, 130, 116, 188, 159, 86, 
        164, 100, 109, 198, 173, 186, 3, 64, 
        52, 217, 226, 250, 124, 123, 5, 202, 
        38, 147, 118, 126, 255, 82, 85, 212, 
        207, 206, 59, 227, 47, 16, 58, 17, 
        182, 189, 28, 42, 223, 183, 170, 213, 
        119, 248, 152, 2, 44, 145, 31, 179, 
        228, 167, 215, 221, 201, 157, 49, 192, 
        239, 97, 30, 181, 141, 180, 193, 39, 
        12, 84, 115, 153, 163, 85, 214, 129, 
        24, 254, 43, 150, 138, 19, 106, 78, 
        13, 67, 112, 61, 66, 114, 249, 14, 
        236, 239, 79, 178, 241, 34, 45, 218, 
        63, 93, 110, 243, 101, 154, 128, 155, 
        144, 145, 152, 246, 127, 156, 22, 251, 
        108, 176, 121, 235, 162, 195, 242, 107, 
        172, 113, 253, 224, 199, 4, 116, 164, 
        222, 185, 184, 179 };

    public static float perlin2D(double var0, double var2) {
        int index = (int) Math.floor(var0) & 0xFF;
        int var5 = (int) Math.floor(var2) & 0xFF;
        var0 -= Math.floor(var0);
        var2 -= Math.floor(var2);
        double var6 = fade(var0);
        double var8 = fade(var2);
        int index2 = P[index] + var5;
        int index3 = P[index + 1] + var5;
        return (float) lerp(var8, lerp(var6, grad(P[index2], var0, var2), grad(P[index3], var0 - 1.0, var2)), lerp(var6, grad(P[index2 + 1], var0, var2 - 1.0), grad(P[index3 + 1], var0 - 1.0, var2 - 1.0)));
    }

    private static double fade(double var0) {
        return var0 * var0 * var0 * (var0 * (var0 * 6.0 - 15.0) + 10.0);
    }

    private static double grad(int var0, double var1, double var3) {
        int var5 = var0 & 7;
        double var6 = var5 < 4 ? var1 : var3;
        double var8 = var5 < 4 ? var3 : var1;
        return ((var5 & 1) == 0 ? var6 : -var6) + ((var5 & 2) == 0 ? var8 : -var8);
    }

    public static float perlin1D(double var0) {
        return perlin2D(var0, 0.5);
    }

    static {
        for (int var0 = 0; var0 < 256; var0++) {
            P[256 + var0] = P[var0] = PERMUTATION[var0 % PERMUTATION.length];
        }
    }

    private PerlinNoise() {
    }

    private static double lerp(double var0, double var2, double var4) {
        return var2 + var0 * (var4 - var2);
    }
}
