package klodovka.klaifmvp.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

final class NoPushConfigMigration {

    private static final String[] OPTIONS = new String[] { "Entity", "Blocks", "Water", "Fishing Hook" };

    private NoPushConfigMigration() {
    }

    static boolean migrate(JsonObject json) {
        if (json.has("NoPush") && json.get("NoPush").isJsonObject()) {
            JsonObject asJsonObject = json.getAsJsonObject("NoPush");
            if (asJsonObject.has("settings") && asJsonObject.get("settings").isJsonObject()) {
                JsonObject asJsonObject2 = asJsonObject.getAsJsonObject("settings");
                if (asJsonObject2.has("Mode")) {
                    return false;
                } else {
                    boolean var3 = false;
                    for (String var7 : OPTIONS) {
                        if (asJsonObject2.has(var7) && asJsonObject2.get(var7).isJsonPrimitive()) {
                            var3 = true;
                            break;
                        }
                    }
                    if (!var3) {
                        return false;
                    } else {
                        JsonArray array = new JsonArray();
                        for (String var8 : OPTIONS) {
                            if (asJsonObject2.has(var8) && asJsonObject2.get(var8).isJsonPrimitive()) {
                                JsonPrimitive asJsonPrimitive = asJsonObject2.get(var8).getAsJsonPrimitive();
                                if (asJsonPrimitive.isBoolean() && asJsonPrimitive.getAsBoolean()) {
                                    array.add(var8);
                                }
                            }
                        }
                        asJsonObject2.add("Mode", array);
                        return true;
                    }
                }
            } else {
                return false;
            }
        } else {
            return false;
        }
    }
}
