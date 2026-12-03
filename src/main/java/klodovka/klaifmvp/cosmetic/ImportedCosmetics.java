package klodovka.klaifmvp.cosmetic;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import klodovka.klaifmvp.config.MenuConfig;
import net.minecraft.resources.Identifier;

public final class ImportedCosmetics {

    private static final Map<String, List<Item>> CATALOG = load();

    private static final Map<String, Item> BY_KEY = index();

    private static final Map<String, AnimatedCosmeticModel> MODELS = new HashMap<>();

    public static Item selected(String var0) {
        String string = MenuConfig.getString("cosmetics.imported." + var0, "");
        return get(var0 + "/" + string);
    }

    public static Map<String, String> selectedNames() {
        LinkedHashMap<String, String> map = new LinkedHashMap();
        for (String var2 : CATALOG.keySet()) {
            Item item = selected(var2);
            if (item != null) {
                map.put(var2, item.name());
            }
        }
        return Collections.unmodifiableMap(map);
    }

    public static synchronized AnimatedCosmeticModel model(Item item) {
        return MODELS.computeIfAbsent(item.key(), var0x -> new AnimatedCosmeticModel("imported/" + var0x + "/model.geo", false));
    }

    public static Set<String> categories() {
        return CATALOG.keySet();
    }

    private ImportedCosmetics() {
    }

    public static void clear(String var0) {
        MenuConfig.save(json -> json.addProperty("cosmetics.imported." + var0, ""));
    }

    private static Map<String, Item> index() {
        LinkedHashMap<String, Item> map = new LinkedHashMap();
        CATALOG.values().forEach(items -> items.forEach(item -> map.put(item.key(), item)));
        return Map.copyOf(map);
    }

    public static void select(Item item) {
        String var1 = "cosmetics.imported." + item.category();
        String var2 = selected(item.category()) == item ? "" : item.name();
        MenuConfig.save(json -> json.addProperty(var1, var2));
    }

    public static Item get(String var0) {
        return BY_KEY.get(var0);
    }

    public static List<Item> items(String var0) {
        return CATALOG.getOrDefault(var0, List.of());
    }

    private static Map<String, List<Item>> load() {
        try {
            Map<String, List<Item>> map;
            try (InputStream resourceAsStream = ImportedCosmetics.class.getResourceAsStream("/assets/daamky/cosmetics/imported/catalog.json")) {
                if (resourceAsStream == null) {
                    throw new IllegalStateException("Missing imported cosmetic catalog");
                }
                LinkedHashMap<String, List<Item>> map2 = new LinkedHashMap();
                for (JsonElement element : JsonParser.parseReader(new InputStreamReader(resourceAsStream, StandardCharsets.UTF_8))
                    .getAsJsonArray()) {
                    JsonObject asJsonObject = element.getAsJsonObject();
                    String asString = asJsonObject.get("category").getAsString();
                    String asString2 = asJsonObject.get("name").getAsString();
                    String var10000;
                    if (asJsonObject.has("attach")) {
                        var10000 = asJsonObject.get("attach").getAsString();
                    } else {
                        switch(asString) {
                            case "hats":
                            case "masks":
                            case "ears":
                            case "heads":
                                var10000 = "head";
                                break;
                            case "paws":
                            case "stockings":
                                var10000 = asString;
                                break;
                            default:
                                var10000 = "body";
                        }
                    }
                    String attach = var10000;
                    map2.computeIfAbsent(asString, var0x -> new ArrayList<>())
                        .add(new Item(
                        asString, 
                        asString2, 
                        asJsonObject.get("displayName")
                        .getAsString(), 
                        asJsonObject.get("scale")
                        .getAsFloat(), 
                        asJsonObject.get("x")
                        .getAsFloat(), 
                        asJsonObject.get("y")
                        .getAsFloat(), 
                        asJsonObject.get("z")
                        .getAsFloat(), 
                        attach, 
                        asJsonObject.has("animation") && 
                        asJsonObject.get("animation")
                        .getAsBoolean()));
                }
                LinkedHashMap map3 = new LinkedHashMap();
                map2.forEach((var1x, items) -> map3.put(var1x, List.copyOf(items)));
                map = Collections.unmodifiableMap(map3);
            }
            return map;
        } catch (Exception failure) {
            throw new IllegalStateException("Cannot read imported cosmetic catalog", failure);
        }
    }

    public record Item(String category, String name, String displayName, float scale, float x, float y, float z, String attach, boolean animated) {

        public String key() {
            return this.category + "/" + this.name;
        }

        public Identifier texture() {
            return Identifier.fromNamespaceAndPath("daamky", "cosmetics/imported/" + this.key() + "/texture.png");
        }
    }
}
