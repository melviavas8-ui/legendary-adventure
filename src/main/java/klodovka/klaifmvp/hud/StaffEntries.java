package klodovka.klaifmvp.hud;

import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import klodovka.klaifmvp.staff.StaffNameRegistry;

public final class StaffEntries {

    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{3,16}");

    private static final Pattern FORMATTING = Pattern.compile("(?i)§[0-9a-fk-orx]");

    private static final Pattern ROLE = Pattern.compile("(?<![\\p{L}\\p{N}])(?:admin(?:istrator)?|moderator|mod|staff|helper|curator|designer|developer|owner|support|админ(?:истратор)?|модер(?:атор)?|хелпер|куратор|персонал|стаж[её]р|дизайнер|разработчик|владелец|основатель)(?![\\p{L}\\p{N}])", 66);

    private static boolean valid(String var0, String var1) {
        return var0 != null && NAME.matcher(var0).matches() && !var0.equalsIgnoreCase(var1);
    }

    private StaffEntries() {
    }

    static List<Entry> collect(Collection<Player> players, Collection<Team> teams, String var2) {
        LinkedHashMap<String, Player> map = new LinkedHashMap();
        LinkedHashMap<String, Entry> map2 = new LinkedHashMap();
        for (Player player : players) {
            if (valid(player.name(), var2)) {
                map.put(player.name().toLowerCase(Locale.ROOT), player);
                String role = StaffNameRegistry.role(player.name(), player.role());
                if (!role.isEmpty()) {
                    map2.put(player.name().toLowerCase(Locale.ROOT), new Entry(player.name(), role, false));
                }
            }
        }
        for (Team team : teams) {
            for (String var8 : team.members()) {
                if (valid(var8, var2)) {
                    String var9 = var8.toLowerCase(Locale.ROOT);
                    String role2 = StaffNameRegistry.role(var8, team.role());
                    if (!role2.isEmpty()) {
                        Player player2 = (Player) map.get(var9);
                        if (player2 != null) {
                            map2.putIfAbsent(var9, new Entry(player2.name(), role2, false));
                        }
                    }
                }
            }
        }
        return map2.values().stream().sorted(Comparator.comparing(Entry::name, String.CASE_INSENSITIVE_ORDER)).toList();
    }

    public static String roleFor(String var0, String... values) {
        return StaffNameRegistry.role(var0, role(values));
    }

    public static String role(String... values) {
        for (String var4 : values) {
            if (var4 != null) {
                String var5 = FORMATTING.matcher(Normalizer.normalize(var4, Form.NFKC)).replaceAll("");
                Matcher matcher = ROLE.matcher(var5);
                if (matcher.find()) {
                    String var7 = matcher.group().toLowerCase(Locale.ROOT);
                    return Character.toUpperCase(var7.charAt(0)) + var7.substring(1);
                }
            }
        }
        return "";
    }

    record Entry(String name, String role, boolean vanished) {
    }

    record Player(String name, String role) {
    }

    record Team(String role, Collection<String> members) {
    }
}
