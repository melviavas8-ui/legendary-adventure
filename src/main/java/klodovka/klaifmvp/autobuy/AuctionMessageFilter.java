package klodovka.klaifmvp.autobuy;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class AuctionMessageFilter {

    private static final List<Pattern> BANNED_WORDS = List.of(
        Pattern.compile("акриен(а|у|ом|е|чик)?", 66), 
        Pattern.compile("рич(а|у|ом|ей|е)?", 66), 
        Pattern.compile("нюкод(ом|а|у|ами|ик|е)?", 66), 
        Pattern.compile("экспенсив(ом|а|у|ами|е)?", 66), 
        Pattern.compile("импакт(ом|а|у|ами|ик|е)?", 66), 
        Pattern.compile("экселлент(ом|а|у|ами|ик|е)?", 66), 
        Pattern.compile("экселент(ом|а|у|ами|ик)?", 66), 
        Pattern.compile("катлаван(ом|а|у|ами|чик)?", 66), 
        Pattern.compile("катлован(ом|а|у|ами|чик)?", 66), 
        Pattern.compile("целестиал(ом|а|у|ами|е)?", 66), 
        Pattern.compile("целк(ой|а|у|ами|очка|е)?", 66), 
        Pattern.compile("матикс(ом|а|у|ами|е)?", 66), 
        Pattern.compile("инерти(я|ей|ю|ями|е)?", 66), 
        Pattern.compile("эксп(а|ой|ою|у|уличка|е)?", 66), 
        Pattern.compile("флюгер(ом|а|у|ами)?", 66), 
        Pattern.compile("рикер(а|у|ом|очеек)?", 66), 
        Pattern.compile("фанпе(й|ю|я|ем|е|йчик)?", 66), 
        Pattern.compile("вексайд(ом|а|у|ами|ик|е)?", 66), 
        Pattern.compile("нурсултан(а|у|е|ом|чик)?", 66), 
        Pattern.compile("нурик(а|у|ом|е)?", 66), 
        Pattern.compile("нурлан(а|у|ом|чик|е)?", 66), 
        Pattern.compile("векс(ом|у|а|ами|ик|е)?", 66), 
        Pattern.compile("релейк(ом|у|а|ами|е)?", 66), 
        Pattern.compile("арбуз(ом|а|у|ами|ик|е)?", 66), 
        Pattern.compile("вилд(ом|у|а|ами|ик|е)?", 66), 
        Pattern.compile("фантайм(е|а|у)?", 66), 
        Pattern.compile("холик(е|а|у)?", 66), 
        Pattern.compile("холиворлд(а|у|е)?", 66), 
        Pattern.compile("рокстар(ом|а|у|ами|чик|е)?", 66), 
        Pattern.compile("рогалик(а|у|ом|е)?", 66), 
        Pattern.compile("тандерхак(ом|у|и|ами|а|е)?", 66), 
        Pattern.compile("ликвидбаунс(а|у|ами|е)?", 66), 
        Pattern.compile("expensive", 66), 
        Pattern.compile("celestial", 66), 
        Pattern.compile("newcode", 66), 
        Pattern.compile("arbuz", 66), 
        Pattern.compile("akrien", 66), 
        Pattern.compile("nursultan", 66), 
        Pattern.compile("relake", 66), 
        Pattern.compile("wild", 66), 
        Pattern.compile("wurst", 66), 
        Pattern.compile("catlovan", 66), 
        Pattern.compile("excellent", 66), 
        Pattern.compile("rockstar", 66), 
        Pattern.compile("catlavan", 66), 
        Pattern.compile("impact", 66), 
        Pattern.compile("matix", 66), 
        Pattern.compile("inertia", 66), 
        Pattern.compile("wex", 66), 
        Pattern.compile("wexside", 66), 
        Pattern.compile("nurik", 66), 
        Pattern.compile("nurlan", 66), 
        Pattern.compile("rich", 66), 
        Pattern.compile("funpay", 66), 
        Pattern.compile("fluger", 66), 
        Pattern.compile("riker", 66), 
        Pattern.compile("funtime", 66), 
        Pattern.compile("holyworld", 66), 
        Pattern.compile("wwe", 66), 
        Pattern.compile("hvh", 66), 
        Pattern.compile("rogalik", 66), 
        Pattern.compile("thunderhack", 66), 
        Pattern.compile("liquidbounce", 66));

    public static boolean containsBannedWord(String var0) {
        String var1 = var0.toLowerCase(Locale.ROOT);
        for (Pattern pattern : BANNED_WORDS) {
            Matcher matcher = pattern.matcher(var1);
            while (matcher.find()) {
                if ((matcher.start() == 0 || 
                    !isWordPart(var1.codePointBefore(matcher.start()))) && 
                    (matcher.end() == var1.length() || 
                    !isWordPart(var1.codePointAt(matcher.end())))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isWordPart(int var0) {
        return Character.isLetterOrDigit(var0) || var0 == 95 || Character.getType(var0) == 6;
    }

    private AuctionMessageFilter() {
    }

    public static String commandMessage(String var0) {
        String[] values = var0.strip().split("\\s+", 3);
        String var2 = values[0].toLowerCase(Locale.ROOT);
        if (var2.startsWith("/")) {
            var2 = var2.substring(1);
        }
        var2 = var2.substring(var2.lastIndexOf(58) + 1);
        return switch(var2) {
            case "msg", "m", "tell", "w", "whisper", "pm", "message" ->
                values.length == 3 ? values[2] : null;
            case "r", "reply", "say", "me" ->
                {
                    int var5 = var0.indexOf(values[0]) + values[0].length();
                    yield var0.substring(var5).stripLeading();
                }
            default ->
                null;
        };
    }
}
