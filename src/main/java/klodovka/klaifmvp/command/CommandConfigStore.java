package klodovka.klaifmvp.command;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.ArrayList;
import klodovka.klaifmvp.config.ConfigFiles;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class CommandConfigStore {

    private final Path path = ConfigFiles.resolve("commands.json");

    private static final Logger LOGGER = LoggerFactory.getLogger(CommandConfigStore.class);

    void save(CommandManager commandManager) {
        JsonObject json = new JsonObject();
        json.addProperty("prefix", commandManager.getPrefix());
        JsonArray array = new JsonArray();
        for (Macro macro : commandManager.getMacros()) {
            JsonObject json2 = new JsonObject();
            json2.addProperty("name", macro.name());
            json2.addProperty("bind", macro.bindCode());
            json2.addProperty("text", macro.text());
            array.add(json2);
        }
        json.add("macros", array);
        ConfigFiles.write(this.path, json);
    }

    void load(CommandManager commandManager) {
        JsonObject json = ConfigFiles.read(this.path);
        if (json != null) {
            try {
                String var3 = json.has("prefix") ? json.get("prefix").getAsString() : ".";
                ArrayList<Macro> macros = new ArrayList();
                JsonElement element = json.get("macros");
                if (element != null && element.isJsonArray()) {
                    for (JsonElement element2 : element.getAsJsonArray()) {
                        JsonObject asJsonObject = element2.getAsJsonObject();
                        macros.add(new Macro(asJsonObject.get("name")
                            .getAsString(), asJsonObject.get("bind")
                            .getAsInt(), asJsonObject.get("text")
                            .getAsString()));
                    }
                }
                commandManager.loadState(var3, macros);
            } catch (Exception failure) {
                LOGGER.error("Failed to load command config from {}", this.path, failure);
            }
        }
    }
}
