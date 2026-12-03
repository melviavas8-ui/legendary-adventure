package klodovka.klaifmvp.autobuy;

import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

public final class AuctionText {

    private static final int CACHE_LIMIT = 4096;

    private static final ConcurrentHashMap<String, String> CACHE = new ConcurrentHashMap<>();

    public static char foldChar(char var0) {
        return switch(var0) {
            case 'ǫ' ->
                'Q';
            case 'ɢ' ->
                'G';
            case 'ɪ' ->
                'I';
            case 'ɴ' ->
                'N';
            case 'ʀ' ->
                'R';
            case 'ʁ' ->
                'R';
            case 'ʏ' ->
                'Y';
            case 'ʙ' ->
                'B';
            case 'ʛ' ->
                'G';
            case 'ʜ' ->
                'H';
            case 'ʟ' ->
                'L';
            case 'ʰ' ->
                'h';
            case 'ʲ' ->
                'j';
            case 'ʳ' ->
                'r';
            case 'ʷ' ->
                'w';
            case 'ʸ' ->
                'y';
            case 'ˡ' ->
                'l';
            case 'ˢ' ->
                's';
            case 'ˣ' ->
                'x';
            case 'ϙ' ->
                'Q';
            case 'ғ' ->
                'F';
            case 'ᴀ' ->
                'A';
            case 'ᴁ' ->
                'A';
            case 'ᴃ' ->
                'B';
            case 'ᴄ' ->
                'C';
            case 'ᴅ' ->
                'D';
            case 'ᴆ' ->
                'D';
            case 'ᴇ' ->
                'E';
            case 'ᴊ' ->
                'J';
            case 'ᴋ' ->
                'K';
            case 'ᴌ' ->
                'L';
            case 'ᴍ' ->
                'M';
            case 'ᴎ' ->
                'N';
            case 'ᴏ' ->
                'O';
            case 'ᴐ' ->
                'O';
            case 'ᴘ' ->
                'P';
            case 'ᴛ' ->
                'T';
            case 'ᴜ' ->
                'U';
            case 'ᴠ' ->
                'V';
            case 'ᴡ' ->
                'W';
            case 'ᴢ' ->
                'Z';
            case 'ᴦ' ->
                'Г';
            case 'ᴧ', 'ᴫ' ->
                'Л';
            case 'ᴨ' ->
                'П';
            case 'ᴩ' ->
                'Р';
            case 'ᴪ' ->
                'Ψ';
            case 'ᴬ' ->
                'A';
            case 'ᴭ' ->
                'Э';
            case 'ᴮ' ->
                'B';
            case 'ᴰ' ->
                'D';
            case 'ᴱ' ->
                'E';
            case 'ᴳ' ->
                'G';
            case 'ᴴ' ->
                'H';
            case 'ᴵ' ->
                'I';
            case 'ᴶ' ->
                'J';
            case 'ᴷ' ->
                'K';
            case 'ᴸ' ->
                'L';
            case 'ᴹ' ->
                'M';
            case 'ᴺ' ->
                'N';
            case 'ᴼ' ->
                'O';
            case 'ᴾ' ->
                'P';
            case 'ᴿ' ->
                'R';
            case 'ᵀ' ->
                'T';
            case 'ᵁ' ->
                'U';
            case 'ᵂ' ->
                'W';
            case 'ᵃ' ->
                'a';
            case 'ᵇ' ->
                'b';
            case 'ᵈ' ->
                'd';
            case 'ᵉ' ->
                'e';
            case 'ᵍ' ->
                'g';
            case 'ᵏ' ->
                'k';
            case 'ᵐ' ->
                'm';
            case 'ᵒ' ->
                'o';
            case 'ᵖ' ->
                'p';
            case 'ᵗ' ->
                't';
            case 'ᵘ' ->
                'u';
            case 'ᵛ' ->
                'v';
            case 'ᵢ' ->
                'i';
            case 'ᵣ' ->
                'r';
            case 'ᵤ' ->
                'u';
            case 'ᵥ' ->
                'v';
            case 'ᶜ' ->
                'c';
            case 'ᶠ' ->
                'f';
            case 'ᶻ' ->
                'z';
            case 'ⁱ' ->
                'i';
            case 'ⁿ' ->
                'n';
            case 'ₐ' ->
                'a';
            case 'ₑ' ->
                'e';
            case 'ₒ' ->
                'o';
            case 'ₓ' ->
                'x';
            case 'ₕ' ->
                'h';
            case 'ₖ' ->
                'k';
            case 'ₗ' ->
                'l';
            case 'ₘ' ->
                'm';
            case 'ₙ' ->
                'n';
            case 'ₚ' ->
                'p';
            case 'ₛ' ->
                's';
            case 'ₜ' ->
                't';
            case 'ⱼ' ->
                'j';
            case 'ⱽ' ->
                'V';
            case 'ꜰ' ->
                'F';
            case 'ꜱ' ->
                'S';
            default ->
                var0;
        };
    }

    public static String displayText(String var0) {
        if (var0 != null && !var0.isEmpty()) {
            String var1 = foldFancyFont(stripFormatting(var0))
                .replace('•', '-')
                .replace('·', '-')
                .replace("…", "...")
                .replace('«', '"')
                .replace('»', '"')
                .replace('“', '"')
                .replace('”', '"')
                .replace('‘', '\'')
                .replace('’', '\'')
                .replace('—', '-')
                .replace('–', '-')
                .replace('№', '#')
                .replace('★', '*')
                .replace('☆', '*')
                .replace('✦', '*')
                .replace('✧', '*');
            StringBuilder textBuilder = new StringBuilder(var1.length());
            int var3 = 0;
            while (var3 < var1.length()) {
                int var4 = var1.codePointAt(var3);
                var3 += Character.charCount(var4);
                if ((var4 < 32 || var4 > 126) && (var4 < 1024 || var4 > 1279)) {
                    if (Character.isWhitespace(var4)) {
                        textBuilder.append(' ');
                    }
                } else {
                    textBuilder.appendCodePoint(var4);
                }
            }
            return textBuilder.toString().replaceFirst("^\\[\\s*\\*?\\s*\\]\\s*", "").replaceAll("\\s+", " ").trim();
        } else {
            return "";
        }
    }

    public static boolean keywordIn(String var0, String var1) {
        if (var1 == null || var1.isBlank()) {
            return true;
        } else if (var0 == null) {
            return false;
        } else {
            String var2 = normalize(var0);
            String var3 = normalize(var1);
            return var3.isEmpty() || containsWord(var2, var3) || var2.contains(var3);
        }
    }

    public static String foldSmallCaps(String var0) {
        if (var0 != null && !var0.isEmpty()) {
            StringBuilder textBuilder = new StringBuilder(var0.length());
            for (int index = 0; index < var0.length(); index++) {
                textBuilder.append(foldChar(var0.charAt(index)));
            }
            return textBuilder.toString();
        } else {
            return "";
        }
    }

    public static boolean nameMatches(String var0, String var1) {
        if (var0 == null || var0.isBlank()) {
            return true;
        } else if (var1 == null) {
            return false;
        } else {
            String var2 = normalize(var0);
            String var3 = normalize(var1);
            if (var2.isEmpty()) {
                return true;
            } else if (!var2.equals(var3) && !containsWord(var3, var2) && !var3.contains(var2)) {
                return !var2.contains("крушител") || 
                    !var3.contains("крушител") && 
                    (!var3.contains("кру") || 
                    !var3.contains("ител")) && 
                    !var3.contains("круш") ? var2.contains("карател") && 
                    (var3.contains("карател") || 
                    var3.contains("карат")) : true;
            } else {
                return true;
            }
        }
    }

    private AuctionText() {
    }

    private static String normalizeUncached(String var0) {
        if (var0 == null) {
            return "";
        } else {
            String var1 = stripFormatting(var0);
            var1 = Normalizer.normalize(var1, Form.NFKC);
            var1 = foldSmallCaps(var1);
            var1 = var1.toLowerCase(Locale.ROOT).replace('ё', 'е');
            var1 = var1.replaceAll("[\\u4E00-\\u9FFF\\u3400-\\u4DBF\\uF900-\\uFAFF\\uE000-\\uF8FF■□▲△▼▽◆◇○●★☆✓→←↑↓‡†¬∽]", " ");
            var1 = var1.replaceAll("[^\\p{L}\\p{N}\\s]", " ");
            return var1.replaceAll("\\s+", " ").trim();
        }
    }

    public static String normalize(String var0) {
        if (var0 == null) {
            return "";
        } else {
            String var1 = CACHE.get(var0);
            if (var1 != null) {
                return var1;
            } else {
                String var2 = normalizeUncached(var0);
                if (CACHE.size() >= 4096) {
                    CACHE.clear();
                }
                CACHE.put(var0, var2);
                return var2;
            }
        }
    }

    public static String stripFormatting(String var0) {
        return var0 == null ? "" : var0.replaceAll("(?i)[§&][0-9a-fk-orx]", "").replace("§", "");
    }

    public static String foldFancyFont(String var0) {
        if (var0 != null && !var0.isEmpty()) {
            String var1 = Normalizer.normalize(var0, Form.NFKC);
            return foldSmallCaps(var1);
        } else {
            return "";
        }
    }

    private static boolean containsWord(String var0, String var1) {
        if (var0.equals(var1)) {
            return true;
        } else {
            int var2 = 0;
            while (true) {
                int var3 = var0.indexOf(var1, var2);
                if (var3 < 0) {
                    return false;
                }
                boolean var4 = var3 == 0 || var0.charAt(var3 - 1) == ' ';
                int var5 = var3 + var1.length();
                boolean var6 = var5 == var0.length() || var0.charAt(var5) == ' ';
                if (var4 && var6) {
                    return true;
                }
                var2 = var3 + 1;
            }
        }
    }
}
