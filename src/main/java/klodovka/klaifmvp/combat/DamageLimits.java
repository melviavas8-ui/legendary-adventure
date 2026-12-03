package klodovka.klaifmvp.combat;

public final class DamageLimits {

    public static float healthReserve(boolean var0) {
        return var0 ? 1.0F : 2.0F;
    }

    public static boolean survives(float var0, float var1, float var2, float var3, boolean var4) {
        return survives(var0, var1, var2, var3) && var0 + var1 < var2 + var3 - healthReserve(var4);
    }

    public static boolean survives(float var0, float var1, float var2, float var3) {
        return Float.isFinite(var0) && 
            Float.isFinite(var1) && 
            Float.isFinite(var2) && 
            Float.isFinite(var3) && 
            var0 >= 0.0F && 
            var1 >= 0.0F && 
            var0 + var1 < var2 + var3 - 1.0F;
    }

    private DamageLimits() {
    }

    public static boolean withinLimit(float var0, float var1) {
        return Float.isFinite(var0) && Float.isFinite(var1) && var0 >= 0.0F && var1 >= 0.0F && var0 <= var1;
    }
}
