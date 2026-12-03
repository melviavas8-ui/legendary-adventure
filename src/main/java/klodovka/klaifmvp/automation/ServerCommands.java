package klodovka.klaifmvp.automation;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

public final class ServerCommands {

    private static final Pattern AUCTION_ROOT = Pattern.compile("(?:ah|auction)");

    private static final Pattern QUERY = Pattern.compile("[\\p{L}\\p{N}_ .,'’\\-]{1,40}");

    private ServerCommands() {
    }

    private static String root(String var0) {
        if (var0 == null) {
            return "";
        } else {
            String var1 = var0.trim().toLowerCase(Locale.ROOT);
            while (var1.startsWith("/")) {
                var1 = var1.substring(1).trim();
            }
            return var1;
        }
    }

    public static Optional<String> pay(String var0, long var1) {
        return ServerAmounts.isSafePlayerName(var0) && 
            var1 > 0L && 
            var1 <= 2147483647L ? Optional.of("pay " + var0 + " " + var1) : Optional.empty();
    }

    public static Optional<String> auctionRoot(String var0) {
        String var1 = root(var0);
        return AUCTION_ROOT.matcher(var1).matches() ? Optional.of(var1) : Optional.empty();
    }

    public static Optional<String> auctionSell(String var0, long var1) {
        return auctionRoot(var0).filter(var2 -> var1 > 0L && var1 <= 2147483647L).map(var2 -> var2 + " sell " + var1);
    }

    public static String shop() {
        return "shop";
    }

    public static Optional<String> clanInvest(long var0) {
        return var0 > 0L && var0 <= 2147483647L ? Optional.of("clan invest " + var0) : Optional.empty();
    }

    public static Optional<String> auctionSearch(String var0, String var1) {
        var optional = auctionRoot(var0);
        String var3 = var1 == null ? "" : var1.trim().replaceAll("\\s+", " ");
        return !optional.isEmpty() && 
            QUERY.matcher(var3)
            .matches() ? Optional.of((String) optional.get() + " search " + var3) : Optional.empty();
    }
}
