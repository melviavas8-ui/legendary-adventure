package klodovka.klaifmvp.irc;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

final class IrcMessageParser {

    private IrcMessageParser() {
    }

    static boolean matches(Event event, boolean var1, String var2, String var3) {
        return !var1 ? !event.direct() : event.direct() && 
            !var2.isEmpty() && 
            (event.author()
            .equalsIgnoreCase(var2) && 
            event.recipient()
            .equalsIgnoreCase(var3) || 
            event.author()
            .equalsIgnoreCase(var3) && 
            event.recipient()
            .equalsIgnoreCase(var2));
    }

    static List<String> wrap(String var0, float var1, ToDoubleFunction<String> toDoubleFunction) {
        ArrayList<String> list = new ArrayList();
        for (String var7 : var0.replace('\r', ' ').split("\n", -1)) {
            if (var7.isEmpty()) {
                list.add("");
            } else {
                String var8 = var7;
                while (!var8.isEmpty()) {
                    int var9 = 0;
                    int var10 = -1;
                    while (var9 < var8.length()) {
                        int var11 = var8.offsetByCodePoints(var9, 1);
                        if (var9 > 0 && toDoubleFunction.applyAsDouble(var8.substring(0, var11)) > var1) {
                            break;
                        }
                        if (Character.isWhitespace(var8.codePointAt(var9))) {
                            var10 = var9;
                        }
                        var9 = var11;
                    }
                    if (var9 < var8.length() && var10 > 0) {
                        var9 = var10;
                    }
                    list.add(var8.substring(0, var9).stripTrailing());
                    var8 = var8.substring(var9).stripLeading();
                }
            }
        }
        return List.copyOf(list);
    }

    record Event(String role, String author, String recipient, String text, long timestamp, boolean direct, String voice) {

        Event(String role, String author, String recipient, String text, long timestamp, boolean direct) {
            this(role, author, recipient, text, timestamp, direct, "");
        }
    }
}
