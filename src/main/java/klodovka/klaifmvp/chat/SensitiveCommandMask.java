package klodovka.klaifmvp.chat;

import java.util.Locale;
import java.util.Set;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

public final class SensitiveCommandMask {

    private static boolean enabled;

    private static final Set<String> COMMANDS = Set.of("/login", "/l", "/pass", "/reg", "/register", "/changepassword", "/cp");

    private SensitiveCommandMask() {
    }

    public static boolean hasSecret(String var0) {
        return enabled && secretStart(var0) >= 0;
    }

    public static FormattedCharSequence format(String var0, String var1, int var2) {
        int var3 = secretStart(var0);
        if (enabled && var3 >= 0 && var2 + var1.length() > var3) {
            Style style = Style.EMPTY.withObfuscated(true);
            return formattedCharSink -> {
                int var5 = 0;
                while (var5 < var1.length()) {
                    int var6 = var1.codePointAt(var5);
                    Style style2 = var2 + var5 >= var3 ? style : Style.EMPTY;
                    if (!formattedCharSink.accept(var5, style2, var6)) {
                        return false;
                    }
                    var5 += Character.charCount(var6);
                }
                return true;
            };
        } else {
            return null;
        }
    }

    public static void toggle() {
        enabled = !enabled;
    }

    public static boolean isEnabled() {
        return enabled;
    }

    private static int secretStart(String var0) {
        if (var0 != null && !var0.isEmpty() && var0.charAt(0) == '/') {
            int var1 = 0;
            while (var1 < var0.length() && !Character.isWhitespace(var0.charAt(var1))) {
                var1++;
            }
            String var2 = var0.substring(0, var1).toLowerCase(Locale.ROOT);
            if (!COMMANDS.contains(var2)) {
                return -1;
            } else {
                int var3 = var1;
                while (var3 < var0.length() && Character.isWhitespace(var0.charAt(var3))) {
                    var3++;
                }
                return var3 < var0.length() ? var3 : -1;
            }
        } else {
            return -1;
        }
    }
}
