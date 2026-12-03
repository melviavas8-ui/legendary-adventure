package klodovka.klaifmvp.screen.server;

import java.net.InetAddress;
import java.util.Locale;
import java.util.Set;

public final class ServerRedirects {

    private static final String REALLYWORLD_PINNED = "mc.reallyworld.me";

    private static final Set<String> ALIASES = Set.of(
        "mc.svinworld.pw", 
        "mc.svinworld.space", 
        "mc.svinworld.fun", 
        "mc.kabanworld.space", 
        "mc.kabanworld.fun", 
        "mc.isusworld.fun", 
        "play.slimeworld.space", 
        "eu.slimeworld.space", 
        "mc.slimeworld.space", 
        "mc.slimeworld.fun");

    public static final String REDIRECT_DESTINATION = "redirect.bravohvh.fun";

    private static final String FIXED_REALLYWORLD_TRANSFER = "el.reallyworld.ru";

    public static final String FEATURED_DESTINATION = "phb.bravohvh.fun";

    private static final Set<String> REDIRECT_IPS = Set.of("80.242.59.61", "46.174.48.116");

    private static final String BROKEN_REALLYWORLD_TRANSFER = "el.reealyworld.ru";

    public static String redirectEndpoint() {
        return "redirect.bravohvh.fun";
    }

    public static String reallyworldEndpoint() {
        return "mc.reallyworld.me";
    }

    public static boolean shouldRedirect(String var0) {
        String var1 = var0.trim().toLowerCase(Locale.ROOT);
        if (var1.endsWith(".")) {
            var1 = var1.substring(0, var1.length() - 1);
        }
        if (!ALIASES.contains(var1) && !REDIRECT_IPS.contains(var1)) {
            try {
                for (InetAddress inetAddress : InetAddress.getAllByName(var1)) {
                    if (REDIRECT_IPS.contains(inetAddress.getHostAddress())) {
                        return true;
                    }
                }
            } catch (Exception failure) {
            }
            return false;
        } else {
            return true;
        }
    }

    public static String correctedTransferHost(String var0) {
        if (var0 == null) {
            return null;
        } else {
            String var1 = var0.trim().toLowerCase(Locale.ROOT);
            if (var1.endsWith(".")) {
                var1 = var1.substring(0, var1.length() - 1);
            }
            return "el.reealyworld.ru".equals(var1) ? "el.reallyworld.ru" : null;
        }
    }

    private ServerRedirects() {
    }
}
