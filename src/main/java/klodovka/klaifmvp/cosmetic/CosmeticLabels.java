package klodovka.klaifmvp.cosmetic;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import klodovka.klaifmvp.cosmetic.ImportedCosmetics.Item;

public final class CosmeticLabels {

    private static final Map<String, String> NAMES = Map.ofEntries(
        Map.entry("OBSIDIAN", "Обсидиан"), 
        Map.entry("INFERNO", "Инферно"), 
        Map.entry("GLACIER", "Ледник"), 
        Map.entry("ASTRAL", "Астрал"), 
        Map.entry("SERAPH", "Серафим"), 
        Map.entry("BUTTERFLY", "Бабочка"), 
        Map.entry("MECHA", "Механика"), 
        Map.entry("REVENANT", "Ревенант"), 
        Map.entry("PIG", "Свинья"), 
        Map.entry("PANDA", "Панда"), 
        Map.entry("SHEEP", "Овца"), 
        Map.entry("FROG", "Лягушка"), 
        Map.entry("CROWN", "Корона"), 
        Map.entry("daamky_halo", "Нимб"), 
        Map.entry("daamky_four_leaf_hat", "Клевер"), 
        Map.entry("daamky_chicken_hat", "Шляпа-курица"), 
        Map.entry("daamky_sheep_hat", "Шляпа-овца"), 
        Map.entry("angel_halo", "Ангельский нимб"), 
        Map.entry("blackhole_halo", "Чёрная дыра"), 
        Map.entry("pilot", "Пилот"), 
        Map.entry("daamky_vulcano_wings", "Вулкан"), 
        Map.entry("angel", "Ангельские крылья"), 
        Map.entry("wink", "Подмигивание"), 
        Map.entry("angry", "Злая маска"), 
        Map.entry("shades", "Очки"), 
        Map.entry("clown", "Клоун"), 
        Map.entry("daamky_bro9i_mask", "Маска Bro9I"), 
        Map.entry("ai_glasses", "AI-очки"), 
        Map.entry("ai_glasses_on", "AI-очки с подсветкой"), 
        Map.entry("clown_nose", "Клоунский нос"), 
        Map.entry("eye_patch", "Повязка на глаз"), 
        Map.entry("movie_shades", "Киноочки"), 
        Map.entry("bigcat", "Большой кот"), 
        Map.entry("panda", "Панда"), 
        Map.entry("pig", "Свинья"), 
        Map.entry("perch", "Окунь"), 
        Map.entry("guinea_pig", "Морская свинка"), 
        Map.entry("capybara", "Капибара"), 
        Map.entry("dragon", "Дракон"), 
        Map.entry("owl", "Сова"), 
        Map.entry("patrick", "Патрик"), 
        Map.entry("spongebob", "Спанч-Боб"));

    public static final Map<String, String> SECTIONS;

    public static final String NONE = "Ничего";

    private CosmeticLabels() {
    }

    public static Map<String, String> choices(String var0) {
        LinkedHashMap<String, String> map = new LinkedHashMap();
        map.put("Ничего", "");
        if (var0.equals("wings")) {
            for (WingStyle wingStyle : WingStyle.values()) {
                map.put(NAMES.get(wingStyle.name()), wingStyle.name());
            }
        }
        if (var0.equals("hats")) {
            for (HatStyle hatStyle : HatStyle.values()) {
                map.put(NAMES.get(hatStyle.name()), hatStyle.name());
            }
        }
        for (Item item : ImportedCosmetics.items(var0)) {
            String var11 = var0.equals("ears") ? item.displayName()
                .replace("Ушки · ", "") : NAMES.getOrDefault(item.name(), item.displayName());
            if (map.putIfAbsent(var11, "imported:" + item.key()) != null) {
                throw new IllegalStateException("Duplicate cosmetic label: " + var0 + "/" + var11);
            }
        }
        if (var0.equals("cape")) {
            map.put("Daamky", "daamky:CAPE");
        }
        return Collections.unmodifiableMap(map);
    }

    static {
        LinkedHashMap<String, String> var0 = new LinkedHashMap();
        var0.put("wings", "Крылья");
        var0.put("hats", "Шляпы");
        var0.put("masks", "Маски");
        var0.put("pets", "Питомцы");
        var0.put("ears", "Уши");
        var0.put("cape", "Плащи");
        SECTIONS = Collections.unmodifiableMap(var0);
    }
}
