package klodovka.klaifmvp.setting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import java.util.Set;
import java.util.TreeSet;

public final class KeySetSetting extends Setting<Set<Integer>> {

    protected Set<Integer> normalize(Set<Integer> set) {
        TreeSet<Integer> treeSet = new TreeSet();
        if (set != null) {
            for (Integer var4 : set) {
                if (var4 != null && var4 >= 0 && var4 < 36) {
                    treeSet.add(var4);
                }
            }
        }
        return Set.copyOf(treeSet);
    }

    public KeySetSetting(String name) {
        super(name, Set.of());
        this.visibleWhen(() -> false);
    }

    protected JsonElement writeValue(Set<Integer> set) {
        JsonArray array = new JsonArray();
        new TreeSet<>(set).forEach(array::add);
        return array;
    }

    protected Set<Integer> readValue(JsonElement element) {
        TreeSet<Integer> treeSet = new TreeSet();
        if (element != null && element.isJsonArray()) {
            for (JsonElement element2 : element.getAsJsonArray()) {
                if (element2.isJsonPrimitive() && element2.getAsJsonPrimitive().isNumber()) {
                    try {
                        int var5 = element2.getAsBigDecimal().intValueExact();
                        if (var5 >= 0 && var5 < 36) {
                            treeSet.add(var5);
                        }
                    } catch (NumberFormatException | ArithmeticException failure) {
                    }
                }
            }
        }
        return treeSet;
    }
}
