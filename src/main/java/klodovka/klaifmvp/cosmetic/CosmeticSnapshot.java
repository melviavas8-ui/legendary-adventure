package klodovka.klaifmvp.cosmetic;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public record CosmeticSnapshot(long playerId, Set<WingStyle> owned, Set<HatStyle> ownedHats, Map<UUID, klodovka.klaifmvp.cosmetic.WingFrames.Frame> equipped, Map<UUID, klodovka.klaifmvp.cosmetic.HatFrames.Frame> hats, Set<UUID> capes) {

    public static final CosmeticSnapshot EMPTY = new CosmeticSnapshot(0L, Set.of(), Set.of(), Map.of(), Map.of(), Set.of());

    public static Set<UUID> parseCapes(String var0) {
        JsonObject asJsonObject = JsonParser.parseString(var0).getAsJsonObject();
        if (asJsonObject.has("capes") && asJsonObject.get("capes").isJsonArray()) {
            HashSet set = new HashSet();
            for (JsonElement element : asJsonObject.getAsJsonArray("capes")) {
                try {
                    JsonObject asJsonObject2 = element.getAsJsonObject();
                    if ("daamky".equals(asJsonObject2.get("cape").getAsString())) {
                        set.add(UUID.fromString(asJsonObject2.get("uuid").getAsString()));
                    }
                } catch (RuntimeException failure) {
                }
            }
            return Set.copyOf(set);
        } else {
            return Set.of();
        }
    }

    public static Map<UUID, klodovka.klaifmvp.cosmetic.WingFrames.Frame> parseEquipped(String var0) {
        JsonObject asJsonObject = JsonParser.parseString(var0).getAsJsonObject();
        HashMap map = new HashMap();
        if (asJsonObject.has("equipped") && asJsonObject.get("equipped").isJsonArray()) {
            for (JsonElement element : asJsonObject.getAsJsonArray("equipped")) {
                try {
                    JsonObject asJsonObject2 = element.getAsJsonObject();
                    UUID uUID = UUID.fromString(asJsonObject2.get("uuid").getAsString());
                    WingStyle wingStyle = WingStyle.valueOf(asJsonObject2.get("wing").getAsString().toUpperCase(Locale.ROOT));
                    float asFloat = asJsonObject2.get("size").getAsFloat();
                    if (Float.isFinite(asFloat)) {
                        map.putIfAbsent(uUID, new klodovka.klaifmvp.cosmetic.WingFrames.Frame(wingStyle, Math.clamp(asFloat, 0.6F, 1.5F)));
                    }
                } catch (RuntimeException failure) {
                }
            }
            return Map.copyOf(map);
        } else {
            return Map.of();
        }
    }

    public static CosmeticSnapshot parse(String var0) {
        JsonObject asJsonObject = JsonParser.parseString(var0).getAsJsonObject();
        var enumSet = EnumSet.noneOf(WingStyle.class);
        if (asJsonObject.has("owned") && asJsonObject.get("owned").isJsonArray()) {
            for (JsonElement element : asJsonObject.getAsJsonArray("owned")) {
                try {
                    enumSet.add(WingStyle.valueOf(element.getAsString().toUpperCase(Locale.ROOT)));
                } catch (UnsupportedOperationException | IllegalArgumentException failure) {
                }
            }
        }
        var enumSet2 = EnumSet.noneOf(HatStyle.class);
        if (asJsonObject.has("owned_hats") && asJsonObject.get("owned_hats").isJsonArray()) {
            for (JsonElement element2 : asJsonObject.getAsJsonArray("owned_hats")) {
                try {
                    enumSet2.add(HatStyle.valueOf(element2.getAsString().toUpperCase(Locale.ROOT)));
                } catch (UnsupportedOperationException | IllegalArgumentException failure2) {
                }
            }
        }
        return new CosmeticSnapshot(
            asJsonObject.has("player_id") ? asJsonObject.get("player_id")
            .getAsLong() : 0L, 
            Set.copyOf(enumSet), 
            Set.copyOf(enumSet2), 
            parseEquipped(var0), 
            parseHats(var0), 
            parseCapes(var0));
    }

    public static Map<UUID, klodovka.klaifmvp.cosmetic.HatFrames.Frame> parseHats(String var0) {
        JsonObject asJsonObject = JsonParser.parseString(var0).getAsJsonObject();
        HashMap map = new HashMap();
        if (asJsonObject.has("hats") && asJsonObject.get("hats").isJsonArray()) {
            for (JsonElement element : asJsonObject.getAsJsonArray("hats")) {
                try {
                    JsonObject asJsonObject2 = element.getAsJsonObject();
                    UUID uUID = UUID.fromString(asJsonObject2.get("uuid").getAsString());
                    HatStyle hatStyle = HatStyle.valueOf(asJsonObject2.get("hat").getAsString().toUpperCase(Locale.ROOT));
                    float asFloat = asJsonObject2.get("hat_size").getAsFloat();
                    if (Float.isFinite(asFloat)) {
                        map.putIfAbsent(uUID, new klodovka.klaifmvp.cosmetic.HatFrames.Frame(hatStyle, Math.clamp(asFloat, 0.85F, 1.25F)));
                    }
                } catch (RuntimeException failure) {
                }
            }
            return Map.copyOf(map);
        } else {
            return Map.of();
        }
    }
}
