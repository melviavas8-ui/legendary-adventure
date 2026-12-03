package klodovka.klaifmvp.render.target;

import net.minecraft.util.Mth;

public final class FragmentAnimation {

    public static double scatter(int var0, int var1, double var2, float var4) {
        int var5 = var0 * -1640531527 + var1 * 2135587861;
        var5 ^= var5 >>> 16;
        var5 *= -2048144789;
        var5 ^= var5 >>> 13;
        float var6 = (var5 >>> 8 & 65535) / 32767.5F - 1.0F;
        return var6 * var2 * (1.0F - var4);
    }

    private FragmentAnimation() {
    }

    public static float assembly(float var0, int var1, int var2) {
        float var3 = var2 <= 1 ? 0.0F : (float) var1 / (var2 - 1);
        float var4 = var3 * 0.22F;
        float var5 = Mth.clamp((var0 - var4) / (1.0F - var4), 0.0F, 1.0F);
        return var5 * var5 * (3.0F - 2.0F * var5);
    }
}
