package klodovka.klaifmvp.autosell;

import java.util.Locale;

public final class SellMenuTitles {

    public static String normalize(String var0) {
        return var0.replaceAll("§[0-9a-fk-orA-FK-OR]", "").toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
    }

    public static boolean matchesTitle(String var0) {
        String var1 = normalize(var0);
        return var1.equals("sell") || var1.equals("sell items") || var1.equals("/sell");
    }

    public static boolean isConfirmation(String var0) {
        return normalize(var0).contains("click to sell items");
    }

    private SellMenuTitles() {
    }
}
