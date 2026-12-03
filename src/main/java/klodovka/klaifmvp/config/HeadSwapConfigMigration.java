package klodovka.klaifmvp.config;

import com.google.gson.JsonObject;

final class HeadSwapConfigMigration {

    private HeadSwapConfigMigration() {
    }

    private static void copy(JsonObject json, JsonObject json2, String var2, String var3) {
        if (json.has(var2)) {
            json2.add(var3, json.get(var2).deepCopy());
        }
    }

    static boolean migrate(JsonObject json) {
        if (json.has("AutoSwap") && json.get("AutoSwap").isJsonObject()) {
            JsonObject asJsonObject = json.getAsJsonObject("AutoSwap");
            if (asJsonObject.has("settings") && asJsonObject.get("settings").isJsonObject()) {
                JsonObject asJsonObject2 = asJsonObject.getAsJsonObject("settings");
                if (!asJsonObject2.has("Кнопка каски") && !asJsonObject2.has("Первая каска") && !asJsonObject2.has("Вторая каска")) {
                    return false;
                } else {
                    if (!json.has("HeadSwap")) {
                        JsonObject json2 = new JsonObject();
                        JsonObject json3 = new JsonObject();
                        copy(asJsonObject2, json3, "Кнопка каски", "Бинд");
                        copy(asJsonObject2, json3, "Первая каска", "Первый предмет");
                        copy(asJsonObject2, json3, "Вторая каска", "Второй предмет");
                        copy(asJsonObject2, json3, "Режим свапа", "Тип свапа");
                        boolean var5 = asJsonObject2.has("Кнопка каски") && 
                            asJsonObject2.get("Кнопка каски")
                            .isJsonPrimitive() && 
                            asJsonObject2.get("Кнопка каски")
                            .getAsInt() >= 0;
                        boolean var6 = !asJsonObject2.has("Мод") || "Обычный".equals(asJsonObject2.get("Мод").getAsString());
                        json2.addProperty("enabled", var5 && 
                            var6 && 
                            asJsonObject.has("enabled") && 
                            asJsonObject.get("enabled")
                            .getAsBoolean());
                        json2.add("settings", json3);
                        json.add("HeadSwap", json2);
                    }
                    asJsonObject2.remove("Кнопка каски");
                    asJsonObject2.remove("Первая каска");
                    asJsonObject2.remove("Вторая каска");
                    return true;
                }
            } else {
                return false;
            }
        } else {
            return false;
        }
    }
}
