package klodovka.klaifmvp.automation.loot;

public final class WardenAggression {

    public static boolean isAggressive(long var0, double var2, double var4, double var6) {
        return var0 >= 0L && var0 <= 5000L && var2 < 900.0 && Math.abs(var4) < 10.0 && (var2 < 16.0 || var6 > 0.01);
    }

    public static boolean isAggressionSound(String var0) {
        return var0.contains("warden.roar") || var0.contains("warden.angry") || var0.contains("warden.sonic");
    }

    private WardenAggression() {
    }
}
