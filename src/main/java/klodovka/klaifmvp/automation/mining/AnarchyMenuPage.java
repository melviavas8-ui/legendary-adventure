package klodovka.klaifmvp.automation.mining;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import klodovka.klaifmvp.automation.ServerAmounts;

public final class AnarchyMenuPage {

    private static final Pattern GRIEF = Pattern.compile("(?:гриф|grief)\\s*(?:#|№|no)?\\s*(\\d{1,2})(?![\\d.])");

    private static final Pattern PAGE = Pattern.compile("(?<!\\d)([1-3])\\s*/\\s*3(?!\\d)");

    private AnarchyMenuPage() {
    }

    public static int pageFor(int var0) {
        return var0 >= 1 && var0 <= 88 ? (var0 - 1) / 32 + 1 : 0;
    }

    public static int pageNumber(String var0) {
        String var1 = ServerAmounts.normalize(var0);
        if (!var1.contains("гриф") && !var1.contains("grief")) {
            return 0;
        } else {
            Matcher matcher = PAGE.matcher(var1);
            return matcher.find() ? Integer.parseInt(matcher.group(1)) : 0;
        }
    }

    public static boolean isPageArrow(String var0, boolean var1) {
        return var1 ? ServerAmounts.containsAny(
            var0, 
            "следующая страница", 
            "вперед", 
            "далее", 
            "next page") : ServerAmounts.containsAny(
            var0, 
            "предыдущая страница", 
            "назад", 
            "previous page", 
            "back");
    }

    public static int griefNumber(String var0) {
        Matcher matcher = GRIEF.matcher(ServerAmounts.normalize(var0));
        if (!matcher.find()) {
            return 0;
        } else {
            int var2 = Integer.parseInt(matcher.group(1));
            return var2 >= 1 && var2 <= 88 ? var2 : 0;
        }
    }

    public static boolean isSelectorTitle(String var0) {
        return pageNumber(var0) > 0 || ServerAmounts.containsAny(var0, "выбор сервера", "server selector", "server selection");
    }
}
