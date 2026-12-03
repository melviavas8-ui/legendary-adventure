package klodovka.klaifmvp.party;

public final class PartyConfig {

    private static final String DEFAULT_API_KEY = "bcf8ab52e408659844b44abad654ac3f2e50abb2519343449dd51e9d521e5383";

    private static final String DEFAULT_API_URL = "https://skycoreclient.xyz/ptica/burmaldica/";

    public static String apiKey() {
        String var0 = firstNonBlank(System.getProperty("party.api.key"), System.getenv("PARTY_API_KEY"), System.getenv("IRC_API_KEY"));
        return var0 == null ? "bcf8ab52e408659844b44abad654ac3f2e50abb2519343449dd51e9d521e5383" : var0.trim();
    }

    public static String apiUrl() {
        String var0 = firstNonBlank(System.getProperty("party.api.url"), System.getenv("PARTY_API_URL"));
        if (var0 == null) {
            var0 = "https://skycoreclient.xyz/ptica/burmaldica/";
        }
        String var1 = var0.trim();
        while (var1.endsWith("/")) {
            var1 = var1.substring(0, var1.length() - 1);
        }
        return var1 + "/";
    }

    public static String description() {
        return configured() ? apiUrl() : "не настроен PARTY_API_KEY";
    }

    public static boolean configured() {
        return !apiKey().isBlank();
    }

    private PartyConfig() {
    }

    private static String firstNonBlank(String... values) {
        for (String var4 : values) {
            if (var4 != null && !var4.isBlank()) {
                return var4;
            }
        }
        return null;
    }
}
