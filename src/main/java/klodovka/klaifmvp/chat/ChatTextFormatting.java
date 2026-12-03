package klodovka.klaifmvp.chat;

import java.util.Collection;
import java.util.StringJoiner;
import lombok.Generated;

public final class ChatTextFormatting {

    public static String joinLimited(Collection<String> list, int var1) {
        if (list != null && !list.isEmpty()) {
            int var2 = Math.max(0, var1);
            StringJoiner textBuilder = new StringJoiner(", ");
            int var4 = 0;
            for (String var6 : list) {
                if (var4 >= var2) {
                    break;
                }
                textBuilder.add(var6);
                var4++;
            }
            if (list.size() > var2) {
                textBuilder.add("...");
            }
            return textBuilder.toString();
        } else {
            return "";
        }
    }

    @Generated
    private ChatTextFormatting() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static String abbreviate(String var0, int var1) {
        if (var0 == null) {
            return "";
        } else {
            int var2 = Math.max(0, var1);
            return var0.length() <= var2 ? var0 : var0.substring(0, var2);
        }
    }
}
