package klodovka.klaifmvp.autobuy;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import klodovka.klaifmvp.server.item.DonorItemCatalog.Category;
import klodovka.klaifmvp.server.item.DonorItemCatalog.FunTime;
import klodovka.klaifmvp.server.item.DonorItemCatalog.HolyWorld;

public final class AuctionItemCatalog {

    public static final List<AuctionItemRule> LIST = new ArrayList<>();

    private static List<AuctionItemRule> read() {
        ArrayList<AuctionItemRule> auctionItemRules = new ArrayList();
        try {
            InputStream resourceAsStream = AuctionItemCatalog.class.getResourceAsStream("/assets/daamky/autobuy-items.json");
            if (resourceAsStream == null) {
                resourceAsStream = AuctionItemCatalog.class.getClassLoader().getResourceAsStream("assets/daamky/autobuy-items.json");
            }
            if (resourceAsStream == null) {
                return auctionItemRules;
            }
            InputStream inputStream = resourceAsStream;
            try {
                String var3 = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
                JsonObject asJsonObject = JsonParser.parseString(var3).getAsJsonObject();
                if (asJsonObject.has("items") && asJsonObject.get("items").isJsonArray()) {
                    for (JsonElement element : asJsonObject.getAsJsonArray("items")) {
                        JsonObject asJsonObject2 = element.getAsJsonObject();
                        AuctionItemRule auctionItemRule = new AuctionItemRule();
                        auctionItemRule.itemId = string(asJsonObject2, "itemId", "");
                        auctionItemRule.displayName = string(asJsonObject2, "displayName", null);
                        auctionItemRule.searchQuery = string(asJsonObject2, "searchQuery", null);
                        auctionItemRule.loreKeyword = string(asJsonObject2, "loreKeyword", null);
                        auctionItemRule.requireCustom = bool(asJsonObject2, "custom");
                        auctionItemRule.matchAnySword = bool(asJsonObject2, "matchAnySword");
                        if (asJsonObject2.has("markers") && asJsonObject2.get("markers").isJsonArray()) {
                            for (JsonElement element2 : asJsonObject2.getAsJsonArray("markers")) {
                                JsonObject asJsonObject3 = element2.getAsJsonObject();
                                String var12 = string(asJsonObject3, "type", "");
                                String key = string(asJsonObject3, "key", "");
                                String var14 = string(asJsonObject3, "value", "");
                                switch(var12) {
                                    case "PBV":
                                        auctionItemRule.markers.add(AuctionItemMarker.pbv(key, var14));
                                        break;
                                    case "CUSTOM_DATA":
                                        auctionItemRule.markers.add(AuctionItemMarker.customData(key, var14));
                                        break;
                                    case "CUSTOM_ENCH":
                                        auctionItemRule.markers.add(AuctionItemMarker.customEnch(key));
                                }
                            }
                        }
                        if (isHolyWorldSpecific(auctionItemRule)) {
                            auctionItemRule.server = "HolyWorld";
                            auctionItemRule.requireCustom = true;
                        } else if (isFunTimeSpecific(auctionItemRule)) {
                            auctionItemRule.server = "FunTime";
                            auctionItemRule.requireCustom = true;
                        } else if (asJsonObject2.has("server")) {
                            auctionItemRule.server = string(asJsonObject2, "server", null);
                        } else if (auctionItemRule.requireCustom) {
                            auctionItemRule.server = "HolyWorld";
                        } else {
                            auctionItemRule.server = "All";
                        }
                        for (HolyWorld donItem : HolyWorld.values()) {
                            if (donItem.displayName().equalsIgnoreCase(auctionItemRule.displayName)) {
                                auctionItemRule.donItem = donItem;
                                break;
                            }
                        }
                        auctionItemRules.add(auctionItemRule);
                    }
                }
            } catch (Throwable failure) {
                if (resourceAsStream != null) {
                    try {
                        inputStream.close();
                    } catch (Throwable failure2) {
                        failure.addSuppressed(failure2);
                    }
                }
                throw failure;
            }
            if (resourceAsStream != null) {
                resourceAsStream.close();
            }
        } catch (Throwable failure3) {
            System.err.println("[AutoBuy] Error reading ItemDatabase JSON: " + failure3);
        }
        for (FunTime donItem2 : FunTime.values()) {
            boolean var28 = false;
            for (AuctionItemRule auctionItemRule2 : auctionItemRules) {
                if (auctionItemRule2.matchesServer("FunTime") && donItem2.displayName().equalsIgnoreCase(auctionItemRule2.displayName)) {
                    var28 = true;
                    auctionItemRule2.donItem = donItem2;
                    if ((auctionItemRule2.loreKeyword == null || 
                        auctionItemRule2.loreKeyword.isBlank()) && 
                        !donItem2.loreKeywords()
                        .isEmpty()) {
                        auctionItemRule2.loreKeyword = donItem2.loreKeywords().getFirst();
                    }
                    break;
                }
            }
            if (!var28) {
                AuctionItemRule auctionItemRule3 = new AuctionItemRule();
                auctionItemRule3.server = "FunTime";
                auctionItemRule3.itemId = donItem2.baseItemId();
                auctionItemRule3.displayName = donItem2.displayName();
                auctionItemRule3.searchQuery = donItem2.displayName();
                auctionItemRule3.requireCustom = true;
                auctionItemRule3.donItem = donItem2;
                auctionItemRule3.isArmor = donItem2.category() == Category.ARMOR;
                if (!donItem2.loreKeywords().isEmpty()) {
                    auctionItemRule3.loreKeyword = donItem2.loreKeywords().getFirst();
                }
                if (donItem2.stableId().isPresent()) {
                    String var35 = donItem2.stableId().get();
                    auctionItemRule3.markers.add(AuctionItemMarker.pbv("minecraft:ftid", var35));
                    auctionItemRule3.markers.add(AuctionItemMarker.pbv("ftid", var35));
                }
                if (donItem2.model().isPresent()) {
                    int var36 = Math.round(donItem2.model().get());
                    auctionItemRule3.markers.add(AuctionItemMarker.customData("CustomModelData", String.valueOf(var36)));
                }
                auctionItemRules.add(auctionItemRule3);
            }
        }
        for (HolyWorld donItem3 : HolyWorld.values()) {
            boolean var29 = false;
            for (AuctionItemRule auctionItemRule4 : auctionItemRules) {
                if (auctionItemRule4.matchesServer("HolyWorld") && donItem3.displayName().equalsIgnoreCase(auctionItemRule4.displayName)) {
                    var29 = true;
                    auctionItemRule4.donItem = donItem3;
                    if ((auctionItemRule4.loreKeyword == null || 
                        auctionItemRule4.loreKeyword.isBlank()) && 
                        !donItem3.loreKeywords()
                        .isEmpty()) {
                        auctionItemRule4.loreKeyword = donItem3.loreKeywords().getFirst();
                    }
                    break;
                }
            }
            if (!var29) {
                AuctionItemRule auctionItemRule5 = new AuctionItemRule();
                auctionItemRule5.server = "HolyWorld";
                auctionItemRule5.itemId = donItem3.baseItemId();
                auctionItemRule5.displayName = donItem3.displayName();
                auctionItemRule5.searchQuery = donItem3.displayName();
                auctionItemRule5.requireCustom = true;
                auctionItemRule5.donItem = donItem3;
                auctionItemRule5.isArmor = donItem3.category() == Category.ARMOR;
                if (!donItem3.loreKeywords().isEmpty()) {
                    auctionItemRule5.loreKeyword = donItem3.loreKeywords().getFirst();
                }
                if (donItem3.model().isPresent()) {
                    int var38 = Math.round(donItem3.model().get());
                    auctionItemRule5.markers.add(AuctionItemMarker.customData("CustomModelData", String.valueOf(var38)));
                }
                auctionItemRules.add(auctionItemRule5);
            }
        }
        addVanillaStaple(auctionItemRules, "minecraft:totem_of_undying", "Тотем бессмертия");
        addVanillaStaple(auctionItemRules, "minecraft:enchanted_golden_apple", "Зачарованное яблоко");
        addVanillaStaple(auctionItemRules, "minecraft:golden_apple", "Золотое яблоко");
        addVanillaStaple(auctionItemRules, "minecraft:golden_carrot", "Золотая морковь");
        addVanillaStaple(auctionItemRules, "minecraft:ender_pearl", "Эндер-жемчуг");
        addVanillaStaple(auctionItemRules, "minecraft:chorus_fruit", "Плод хоруса");
        addVanillaStaple(auctionItemRules, "minecraft:experience_bottle", "Пузырек опыта");
        addVanillaStaple(auctionItemRules, "minecraft:elytra", "Элитры");
        addVanillaStaple(auctionItemRules, "minecraft:netherite_scrap", "Незеритовый лом");
        addVanillaStaple(auctionItemRules, "minecraft:netherite_ingot", "Незеритовый слиток");
        addVanillaStaple(auctionItemRules, "minecraft:diamond_block", "Алмазный блок");
        addVanillaStaple(auctionItemRules, "minecraft:netherite_block", "Незеритовый блок");
        addVanillaStaple(auctionItemRules, "minecraft:diamond", "Алмаз");
        addVanillaStaple(auctionItemRules, "minecraft:emerald", "Изумруд");
        addVanillaStaple(auctionItemRules, "minecraft:firework_rocket", "Фейерверк");
        return auctionItemRules;
    }

    public static void reload() {
        LIST.clear();
        LIST.addAll(read());
    }

    public static boolean isFunTimeSpecific(AuctionItemRule auctionItemRule) {
        if (auctionItemRule == null) {
            return false;
        } else {
            String var1 = auctionItemRule.displayName != null ? auctionItemRule.displayName.toLowerCase(Locale.ROOT) : "";
            if (!var1.contains("дезориент") && 
                !var1.contains("крушител") && 
                !var1.contains("сатан") && 
                !var1.contains("катана") && 
                !var1.contains("явная пыль") && 
                !var1.contains("божья аура") && 
                !var1.contains("смерч") && 
                !var1.contains("пласт") && 
                !var1.contains("хлопушк") && 
                !var1.contains("святая вода") && 
                !var1.contains("гнев") && 
                !var1.contains("палладин") && 
                !var1.contains("ассасин") && 
                !var1.contains("радиаци") && 
                !var1.contains("снотворн") && 
                !var1.contains("мрак") && 
                !var1.contains("вихр") && 
                !var1.contains("раздор") && 
                !var1.contains("ярост") && 
                !var1.contains("тиран") && 
                !var1.contains("карател") && 
                !var1.contains("хаос") && 
                !var1.contains("сатир") && 
                !var1.contains("бести") && 
                !var1.contains("арес") && 
                !var1.contains("гидр") && 
                !var1.contains("икар") && 
                !var1.contains("афин") && 
                !var1.contains("титан") && 
                !var1.contains("эрид") && 
                (!var1.contains("изумрудн") || 
                !auctionItemRule.isArmor)) {
                if (auctionItemRule.markers != null) {
                    for (AuctionItemMarker auctionItemMarker : auctionItemRule.markers) {
                        if (auctionItemMarker != null && 
                            auctionItemMarker.key != null && 
                            (auctionItemMarker.key.contains("ftid") || 
                            auctionItemMarker.key.contains("minecraft:ftid"))) {
                            return true;
                        }
                    }
                }
                return false;
            } else {
                return true;
            }
        }
    }

    public static List<AuctionItemRule> getItemsForServer(String var0) {
        ArrayList<AuctionItemRule> auctionItemRules = new ArrayList();
        for (AuctionItemRule auctionItemRule : LIST) {
            if (auctionItemRule.matchesServer(var0)) {
                auctionItemRules.add(auctionItemRule);
            }
        }
        return auctionItemRules;
    }

    private static void addVanillaStaple(List<AuctionItemRule> auctionItemRules, String itemId, String displayName) {
        for (AuctionItemRule auctionItemRule : auctionItemRules) {
            if ("All".equalsIgnoreCase(auctionItemRule.server) && itemId.equalsIgnoreCase(auctionItemRule.itemId)) {
                return;
            }
        }
        AuctionItemRule auctionItemRule2 = new AuctionItemRule();
        auctionItemRule2.server = "All";
        auctionItemRule2.itemId = itemId;
        auctionItemRule2.displayName = displayName;
        auctionItemRule2.searchQuery = displayName;
        auctionItemRule2.requireCustom = false;
        auctionItemRules.add(auctionItemRule2);
    }

    public static boolean isHolyWorldSpecific(AuctionItemRule auctionItemRule) {
        if (auctionItemRule == null) {
            return false;
        } else {
            String var1 = auctionItemRule.displayName != null ? auctionItemRule.displayName.toLowerCase(Locale.ROOT) : "";
            String var2 = auctionItemRule.loreKeyword != null ? auctionItemRule.loreKeyword.toLowerCase(Locale.ROOT) : "";
            if (!var1.contains("eternity") && 
                !var1.contains("infinity") && 
                !var1.contains("stinger") && 
                !var1.contains("цербер") && 
                !var1.contains("победител") && 
                !var1.contains("джейк") && 
                !var1.contains("стан") && 
                !var1.contains("приват") && 
                !var1.contains("спавнер") && 
                !var1.contains("компас") && 
                !var1.contains("фармер") && 
                !var1.contains("отмычк") && 
                !var1.contains("стиллер") && 
                !var1.contains("динамит") && 
                !var1.contains("с4") && 
                !var1.contains("волна") && 
                !var1.contains("тнт") && 
                !var1.contains("бутылек") && 
                !var1.contains("осколочн") && 
                !var1.contains("солнц") && 
                !var1.contains("рюкзак") && 
                !var1.contains("арморталити") && 
                !var1.contains("имморталити") && 
                !var1.contains("гаст") && 
                (auctionItemRule.itemId == null || 
                !auctionItemRule.itemId.contains("ghast_spawn_egg")) && 
                !var2.contains("eternity") && 
                !var2.contains("infinity") && 
                !var2.contains("stinger") && 
                !var2.contains("цербер") && 
                !var2.contains("секретн")) {
                if (auctionItemRule.markers != null) {
                    for (AuctionItemMarker auctionItemMarker : auctionItemRule.markers) {
                        if (auctionItemMarker != null && auctionItemMarker.key != null) {
                            String var5 = auctionItemMarker.key.toLowerCase(Locale.ROOT);
                            if (var5.contains("kringeitems") || 
                                var5.contains("holy-exp") || 
                                var5.contains("pyrotechnic") || 
                                var5.contains("sphereeffect") || 
                                var5.contains("eggkeeper") || 
                                var5.contains("foundry") || 
                                var5.contains("itemserviceid") || 
                                var5.contains("protectionstones") || 
                                var5.contains("gs_marker") || 
                                var5.contains("mysticalship") || 
                                var5.contains("literunes") || 
                                var5.contains("litebackpacks") || 
                                var5.contains("litetntcannon") || 
                                var5.contains("spawner-getter") || 
                                var5.contains("mob-farmer") || 
                                var5.contains("rich-enchant")) {
                                return true;
                            }
                        }
                    }
                }
                return false;
            } else {
                return true;
            }
        }
    }

    private static String string(JsonObject json, String var1, String var2) {
        return json.has(var1) && !json.get(var1).isJsonNull() ? json.get(var1).getAsString() : var2;
    }

    private static boolean bool(JsonObject json, String var1) {
        return json.has(var1) && !json.get(var1).isJsonNull() && json.get(var1).getAsBoolean();
    }

    private AuctionItemCatalog() {
    }
}
