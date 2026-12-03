package klodovka.klaifmvp.combat;

public final class ServerAttackRules {

    public static boolean usesSpecialTiming(boolean var0, boolean var1, boolean var2) {
        return var0 && (var1 || var2);
    }

    private ServerAttackRules() {
    }

    public static boolean allows(
        long var0, 
        float var2, 
        boolean var3, 
        boolean var4, 
        boolean var5, 
        boolean var6, 
        boolean var7, 
        boolean var8) {
        return var0 >= 450L && var2 > 0.9F && (var3 || !var4 || !var5 || var6 && !var7 || var8);
    }
}
