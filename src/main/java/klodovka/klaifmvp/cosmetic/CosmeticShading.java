package klodovka.klaifmvp.cosmetic;

public final class CosmeticShading {

    private CosmeticShading() {
    }

    public static int shade(int var0, int var1, int var2) {
        int var3 = var1 >> 4 & 15;
        int var4 = Math.max(0, (var1 >> 20 & 15) - Math.clamp((long) var2, 0, 15));
        float var5 = 0.27F + 0.73F * Math.max(var3, var4) / 15.0F;
        int var6 = var0 & 0xFF000000;
        for (int var10 : new int[] { 0, 8, 16 }) {
            var6 |= Math.round((var0 >> var10 & 0xFF) * var5) << var10;
        }
        return var6;
    }
}
