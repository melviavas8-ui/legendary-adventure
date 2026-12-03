package klodovka.klaifmvp.automation.loot;

import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class LootServerText {

    private static final Pattern LEGACY_FORMAT = Pattern.compile("§.");

    private static final Pattern ANARCHY = Pattern.compile("(?iu)(?:анарх(?:ия|ии)?|anarchy|\\ban\\b|\\bан\\b)[^0-9]{0,16}(\\d{3})");

    private static final Pattern ANARCHY_BARE = Pattern.compile("^\\d{3}$");

    private static final Pattern COLON_DURATION = Pattern.compile("(?<!\\d)(?:(\\d{1,2}):)?(\\d{1,2}):(\\d{2})(?!\\d)");

    private static final Pattern SHORT_COLON_DURATION = Pattern.compile("(?<!\\d)(\\d{1,3}):(\\d{2})(?!\\d)");

    private static final Pattern UNIT_DURATION = Pattern.compile("(?iu)(\\d+)\\s*(?:ч(?:ас(?:а|ов)?)?|h(?:ours?)?|м(?:ин(?:ут(?:а|ы)?)?)?|m(?:in(?:utes?)?)?|с(?:ек(?:унд(?:а|ы)?)?)?|s(?:ec(?:onds?)?)?)");

    private static final Pattern NUMBER = Pattern.compile("(?<!\\d)(\\d{1,6})(?!\\d)");

    private static final Pattern OPEN_STATE = Pattern.compile("(?iu)(?<![\\p{L}])(?:открыт|открыто|открыты|доступен|open now|opened)(?![\\p{L}])");

    private static final Pattern BARE_TIMER = Pattern.compile("(?iu)(?:через|таймер|timer|remaining)\\s*[:：]?\\s*(\\d{1,6})(?!\\d)");

    private static final Pattern COMBAT_SECONDS = Pattern.compile("(?iu)(\\d{1,4})\\s*(?:с(?:ек(?:унд(?:а|ы)?)?)?|s(?:ec(?:onds?)?)?)");

    private static final Pattern AMOUNT = Pattern.compile("(?iu)(\\d[\\d\\s\\u00a0_'.’,]*[\\d]|\\d)(?:[.,](\\d{1,2}))?\\s*([kкmмbб])?");

    public static final int MIN_ANARCHY = 101;

    private static final Pattern[] ATTACKER_PATTERNS = new Pattern[] { Pattern.compile("(?iu)(?:^|\\s)(?:убит(?:а|ы)?|убил(?:а)?)\\s+(?:игроком\\s+)?([A-Za-z0-9_]{3,16})(?=$|\\s|[.,!])"), Pattern.compile("(?iu)\\b(?:slain|killed)\\s+by\\s+([A-Za-z0-9_]{3,16})\\b"), Pattern.compile("(?iu)\\b([A-Za-z0-9_]{3,16})\\s+(?:убил|killed)\\s+вас\\b") };

    public static final int MAX_ANARCHY = 905;

    private static final Set<String> TIMER_MARKERS = Set.of(
        "откр", 
        "таймер", 
        "сундук", 
        "chest", 
        "open", 
        "timer", 
        "remaining", 
        "остал", 
        "доступ");

    public static String plain(String var0) {
        return var0 == null ? "" : LEGACY_FORMAT.matcher(var0).replaceAll("");
    }

    public static OptionalLong parseCombatHoldMillis(String var0) {
        String var1 = normalize(plain(var0));
        boolean var2 = var1.contains("недавно были в бою") || 
            var1.contains("режим pvp") || 
            var1.contains("combat") || 
            var1.contains("телепорт");
        if (!var2) {
            return OptionalLong.empty();
        } else {
            Matcher matcher = COMBAT_SECONDS.matcher(var1);
            return matcher.find() ? OptionalLong.of((Long.parseLong(matcher.group(1)) + 1L) * 1000L) : OptionalLong.of(10000L);
        }
    }

    public static boolean indicatesFullAnarchy(String var0) {
        String var1 = normalize(plain(var0));
        boolean var2 = var1.contains("заполн") || 
            var1.contains("полный") || 
            var1.contains("full") || 
            var1.contains("слишком много игроков") || 
            var1.contains("max players");
        return var2 && 
            (var1.contains("кикнут") || 
            var1.contains("подключени") || 
            var1.contains("не удалось") || 
            var1.contains("анарх") || 
            var1.contains("anarchy") || 
            var1.contains("сервер") || 
            var1.contains("full"));
    }

    public static Optional<String> parseAttacker(String var0) {
        String var1 = plain(var0);
        for (Pattern pattern : ATTACKER_PATTERNS) {
            Matcher matcher = pattern.matcher(var1);
            if (matcher.find()) {
                return Optional.of(matcher.group(1));
            }
        }
        return Optional.empty();
    }

    private static int parseGroup(Matcher matcher, int var1) {
        String var2 = matcher.group(var1);
        return var2 == null ? 0 : Integer.parseInt(var2);
    }

    public static OptionalInt parseHomeAnarchy(String var0) {
        if (var0 != null && !var0.isBlank()) {
            try {
                int var1 = Integer.parseInt(var0.trim());
                return isValidAnarchy(var1) ? OptionalInt.of(var1) : OptionalInt.empty();
            } catch (NumberFormatException failure) {
                return OptionalInt.empty();
            }
        } else {
            return OptionalInt.empty();
        }
    }

    public static List<Integer> parseLootAnarchies(String var0, int var1) {
        if (var0 != null && !var0.isBlank()) {
            LinkedHashSet<Integer> set = new LinkedHashSet();
            for (String var6 : var0.split("[^0-9]+")) {
                if (!var6.isEmpty()) {
                    try {
                        int var7 = Integer.parseInt(var6);
                        if (isValidAnarchy(var7) && var7 != var1) {
                            set.add(var7);
                        }
                    } catch (NumberFormatException failure) {
                    }
                }
            }
            return List.copyOf(set);
        } else {
            return List.of();
        }
    }

    public static List<String> plainLines(Iterable<? extends CharSequence> iterable) {
        ArrayList<String> list = new ArrayList();
        if (iterable != null) {
            for (CharSequence charSequence : iterable) {
                if (charSequence != null) {
                    list.add(plain(charSequence.toString()));
                }
            }
        }
        return List.copyOf(list);
    }

    private static int saturatedSeconds(int var0, int var1, int var2) {
        long var3 = var0 * 3600L + var1 * 60L + var2;
        return var3 >= 2147483647L ? Integer.MAX_VALUE : (int) var3;
    }

    public static Optional<TimerReading> parseChestTimer(String var0) {
        String var1 = plain(var0).trim();
        if (var1.isEmpty()) {
            return Optional.empty();
        } else {
            String var2 = normalize(var1);
            boolean var3 = TIMER_MARKERS.stream().anyMatch(var2::contains);
            boolean var4 = var2.matches("(?:\\d{1,2}:)?\\d{1,3}:\\d{2}|(?:\\d+\\s*(?:[hчmмsс])\\s*)+");
            if (!var3 && !var4) {
                return Optional.empty();
            } else if (!var2.contains("недоступ") && 
                !var2.contains("не открыт") && 
                !var2.contains("не открыто") && 
                !var2.contains("через") && 
                OPEN_STATE.matcher(var2)
                .find()) {
                return Optional.of(new TimerReading(0, true));
            } else {
                Matcher matcher = COLON_DURATION.matcher(var2);
                if (matcher.find()) {
                    int group = parseGroup(matcher, 1);
                    int group2 = parseGroup(matcher, 2);
                    int group3 = parseGroup(matcher, 3);
                    if (group2 < 60 && group3 < 60) {
                        return Optional.of(new TimerReading(saturatedSeconds(group, group2, group3), false));
                    }
                }
                Matcher matcher2 = SHORT_COLON_DURATION.matcher(var2);
                if (matcher2.find()) {
                    int group4 = parseGroup(matcher2, 1);
                    int group5 = parseGroup(matcher2, 2);
                    if (group5 < 60) {
                        return Optional.of(new TimerReading(saturatedSeconds(0, group4, group5), false));
                    }
                }
                Matcher matcher3 = UNIT_DURATION.matcher(var2);
                long remainingSeconds = 0L;
                boolean var10 = false;
                while (matcher3.find()) {
                    var10 = true;
                    long var11 = Long.parseLong(matcher3.group(1));
                    String var13 = matcher3.group().substring(matcher3.group(1).length()).trim();
                    if (var13.startsWith("ч") || var13.startsWith("h")) {
                        remainingSeconds += var11 * 3600L;
                    } else if (!var13.startsWith("м") && !var13.startsWith("m")) {
                        remainingSeconds += var11;
                    } else {
                        remainingSeconds += var11 * 60L;
                    }
                    if (remainingSeconds >= 2147483647L) {
                        return Optional.of(new TimerReading(Integer.MAX_VALUE, false));
                    }
                }
                if (var10) {
                    return Optional.of(new TimerReading((int) remainingSeconds, remainingSeconds == 0L));
                } else {
                    Matcher matcher4 = BARE_TIMER.matcher(var2);
                    return matcher4.find() ? Optional.of(new TimerReading(Integer.parseInt(matcher4.group(1)), false)) : Optional.empty();
                }
            }
        }
    }

    private static boolean isValidAnarchy(int var0) {
        return var0 >= 101 && var0 <= 905;
    }

    private LootServerText() {
    }

    public static OptionalLong parseCurrencyAmount(String var0) {
        if (var0 != null && !var0.isBlank()) {
            long var1 = -1L;
            Matcher matcher = AMOUNT.matcher(plain(var0));
            while (matcher.find()) {
                String var4 = matcher.group(1).replaceAll("\\D", "");
                if (!var4.isEmpty()) {
                    try {
                        long var5 = Long.parseLong(var4);
                        String var7 = matcher.group(2);
                        String var8 = matcher.group(3);
                        String var11 = var8 == null ? "" : var8.toLowerCase(Locale.ROOT);
                        long var9 = switch(var11) {
                            case "k", "к" ->
                                1000L;
                            case "m", "м" ->
                                1000000L;
                            case "b", "б" ->
                                1000000000L;
                            default ->
                                1L;
                        };
                        double var14 = var5;
                        if (var7 != null && var9 > 1L) {
                            var14 += Integer.parseInt(var7) / Math.pow(10.0, var7.length());
                        }
                        var1 = Math.max(var1, Math.round(var14 * var9));
                    } catch (NumberFormatException failure) {
                    }
                }
            }
            return var1 < 0L ? OptionalLong.empty() : OptionalLong.of(var1);
        } else {
            return OptionalLong.empty();
        }
    }

    public static String normalize(String var0) {
        return Normalizer.normalize(plain(var0), Form.NFKC).toLowerCase(Locale.ROOT).replace('ё', 'е').trim();
    }

    public static OptionalInt parseAnarchy(String var0) {
        String var1 = plain(var0);
        Matcher matcher = ANARCHY.matcher(var1);
        while (matcher.find()) {
            int var3 = Integer.parseInt(matcher.group(1));
            if (isValidAnarchy(var3)) {
                return OptionalInt.of(var3);
            }
        }
        String var5 = normalize(var1);
        if (ANARCHY_BARE.matcher(var5).matches()) {
            int var4 = Integer.parseInt(var5);
            if (isValidAnarchy(var4)) {
                return OptionalInt.of(var4);
            }
        }
        return OptionalInt.empty();
    }

    public record TimerReading(int remainingSeconds, boolean openNow) {

        public TimerReading(int remainingSeconds, boolean openNow) {
            remainingSeconds = Math.max(0, remainingSeconds);
            openNow = openNow || remainingSeconds == 0;
            this.remainingSeconds = remainingSeconds;
            this.openNow = openNow;
        }
    }
}
