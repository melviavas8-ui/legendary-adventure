package klodovka.klaifmvp.music;

import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public final class TrackMatcher {

    private static String normalize(String var0) {
        return Normalizer.normalize(var0, Form.NFKC).strip().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    public static String normalizeTitle(String var0) {
        return normalize(var0.replaceAll("[™®©]", "").replace('’', '\'').replace('–', '-').replace('—', '-'));
    }

    public static List<String> searchArtists(String var0) {
        LinkedHashSet<String> set = new LinkedHashSet();
        set.add(var0.strip());
        String var2 = var0.split("(?i)\\s*(?:,|;|&| feat\\.? | ft\\.? | featuring )\\s*", 2)[0].strip();
        if (!var2.isEmpty()) {
            set.add(var2);
        }
        return List.copyOf(set);
    }

    private TrackMatcher() {
    }

    public static boolean matches(String var0, String var1, long var2, String var4, String var5, double var6) {
        if (!normalizeTitle(var0).equals(normalizeTitle(var4))) {
            return false;
        } else if (var2 > 0L && Math.abs(var6 - var2 / 1000.0) > 3.0) {
            return false;
        } else if (normalize(var1).equals(normalize(var5))) {
            return true;
        } else if (var2 > 0L && !(var6 <= 0.0)) {
            var set = artists(var1);
            var set2 = artists(var5);
            return !set.isEmpty() && !set2.isEmpty() && (set2.containsAll(set) || set.containsAll(set2));
        } else {
            return false;
        }
    }

    private static Set<String> artists(String var0) {
        return Arrays.stream(normalize(var0)
            .split("\\s*(?:,|;|&| feat\\.? | ft\\.? | featuring )\\s*"))
            .map(String::strip)
            .filter(var0x -> !var0x.isEmpty())
            .collect(Collectors.toSet());
    }
}
