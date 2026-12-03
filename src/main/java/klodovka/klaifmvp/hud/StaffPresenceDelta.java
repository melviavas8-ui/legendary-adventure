package klodovka.klaifmvp.hud;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;

final class StaffPresenceDelta {

    private Map<String, String> previous;

    void reset() {
        this.previous = null;
    }

    List<String> update(Collection<String> list) {
        LinkedHashMap<String, String> previous = new LinkedHashMap();
        for (String var4 : list) {
            previous.putIfAbsent(var4.toLowerCase(Locale.ROOT), var4);
        }
        List<String> list2 = this.previous == null ? List.of() : previous.entrySet()
            .stream()
            .filter(entry -> !this.previous.containsKey(entry.getKey()))
            .map(Entry::getValue)
            .toList();
        this.previous = previous;
        return list2;
    }
}
