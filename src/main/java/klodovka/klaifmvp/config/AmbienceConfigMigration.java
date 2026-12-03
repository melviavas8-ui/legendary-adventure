package klodovka.klaifmvp.config;

import com.google.gson.JsonObject;

final class AmbienceConfigMigration {

    private AmbienceConfigMigration() {
    }

    static boolean migrate(JsonObject json) {
        if (json.has("WorldTweaks") && json.get("WorldTweaks").isJsonObject()) {
            JsonObject asJsonObject = json.getAsJsonObject("WorldTweaks");
            if (asJsonObject.has("settings") && asJsonObject.get("settings").isJsonObject()) {
                JsonObject json2 = json.has("Ambience") && 
                    json.get("Ambience")
                    .isJsonObject() ? json.getAsJsonObject("Ambience") : new JsonObject();
                boolean var3 = !json.has("Ambience");
                JsonObject json3 = json2.has("settings") && 
                    json2.get("settings")
                    .isJsonObject() ? json2.getAsJsonObject("settings") : new JsonObject();
                JsonObject asJsonObject2 = asJsonObject.getAsJsonObject("settings");
                for (String var9 : new String[] { "render.worldtweaks.saturation", "render.worldtweaks.saturation.amount", "render.worldtweaks.changeworldcolor", "render.worldtweaks.changeworldcolor.mode", "render.worldtweaks.changeworldcolor.color" }) {
                    if (asJsonObject2.has(var9) && !json3.has(var9)) {
                        json3.add(var9, asJsonObject2.get(var9).deepCopy());
                    }
                }
                if (var3) {
                    for (String var13 : new String[] { "ambience.time", "ambience.sky", "ambience.fog", "ambience.reflections" }) {
                        json3.addProperty(var13, false);
                    }
                    if (asJsonObject.has("enabled")) {
                        json2.add("enabled", asJsonObject.get("enabled").deepCopy());
                    }
                }
                json2.add("settings", json3);
                json.add("Ambience", json2);
                json.remove("WorldTweaks");
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }
}
