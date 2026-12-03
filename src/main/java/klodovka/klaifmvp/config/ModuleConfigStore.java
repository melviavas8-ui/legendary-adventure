package klodovka.klaifmvp.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import klodovka.klaifmvp.module.BindMode;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.misc.BassSoundModule;
import klodovka.klaifmvp.module.impl.misc.UnhookClientModule;
import klodovka.klaifmvp.module.impl.pve.PveManagerModule;
import klodovka.klaifmvp.module.impl.visual.NameTagsModule;
import klodovka.klaifmvp.setting.BindSetting;
import klodovka.klaifmvp.setting.MouseBindSetting;
import klodovka.klaifmvp.setting.Setting;
import klodovka.klaifmvp.util.UnhookState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ModuleConfigStore {

    private static final Logger LOGGER = LoggerFactory.getLogger(ModuleConfigStore.class);

    private static final int HUD_ROLLBACK_SCHEMA = 2;

    private static final int CLIENT_FEATURE_SCHEMA = 3;

    private final Path namedDir;

    private final Path path = ConfigFiles.resolve("features.json");

    private static boolean migrateLegacyGlfwBindings(JsonObject json, JsonObject json2, ModuleManager moduleManager) {
        int var3 = json.has("clientFeatureSchema") ? json.get("clientFeatureSchema").getAsInt() : 0;
        if (var3 >= 3) {
            return false;
        } else {
            for (Module module : moduleManager.getFeatures()) {
                JsonObject asJsonObject = json2.getAsJsonObject(module.getName());
                if (asJsonObject != null) {
                    migrateBindingValue(asJsonObject, "bind");
                    migrateBindingValue(asJsonObject, "binds");
                    JsonObject asJsonObject2 = asJsonObject.getAsJsonObject("settings");
                    if (asJsonObject2 != null) {
                        for (Setting setting : module.getSettings()) {
                            if (setting instanceof MouseBindSetting) {
                                migrateBindingValue(asJsonObject2, setting.getConfigKey());
                            }
                        }
                    }
                }
            }
            json.addProperty("clientFeatureSchema", 3);
            return true;
        }
    }

    public JsonObject snapshot(ModuleManager moduleManager) {
        JsonObject json = UnhookState.savedConfiguration();
        if (json != null) {
            return json.deepCopy();
        } else {
            JsonObject json2 = new JsonObject();
            json2.addProperty("clientFeatureSchema", 3);
            JsonObject json3 = new JsonObject();
            for (Module module : moduleManager.getFeatures()) {
                JsonObject json4 = new JsonObject();
                if (module.isToggleable()) {
                    json4.addProperty("enabled", !(module instanceof UnhookClientModule) && module.isEnabled());
                }
                json4.addProperty("visible", module.isVisible());
                if (module.supportsBinds()) {
                    json4.add("binds", module.getBind().write());
                    json4.add("bindModes", module.getBind().writeModes());
                    json4.add("bindVisibility", module.getBind().writeVisibility());
                    json4.addProperty("bind", module.getBind().isBound() ? module.getBind().get(0) : -1);
                    json4.addProperty("bindMode", module.getBindModeAt(0).name());
                }
                JsonObject json5 = new JsonObject();
                for (Setting setting : module.getSettings()) {
                    if (setting.isPersistent()) {
                        json5.add(setting.getConfigKey(), setting.write());
                    }
                }
                json4.add("settings", json5);
                json3.add(module.getName(), json4);
            }
            json2.add("features", json3);
            return json2;
        }
    }

    public boolean deleteNamed(String var1) {
        Path path = this.namedPath(var1);
        try {
            return path != null && Files.deleteIfExists(path);
        } catch (IOException failure) {
            LOGGER.error("Failed to delete config {}", path, failure);
            return false;
        }
    }

    public List<String> listNamed() {
        if (!Files.isDirectory(this.namedDir)) {
            return List.of();
        } else {
            try {
                List<String> list;
                try (var stream = Files.list(this.namedDir)) {
                    list = stream.<String>map(path -> path.getFileName()
                        .toString())
                        .filter(var0 -> var0.endsWith(".json"))
                        .map(var0 -> var0.substring(0, var0.length() - ".json".length()))
                        .sorted()
                        .toList();
                }
                return list;
            } catch (IOException failure) {
                LOGGER.error("Failed to list configs in {}", this.namedDir, failure);
                return List.of();
            }
        }
    }

    public boolean loadNamed(ModuleManager moduleManager, String var2) {
        Path path = this.namedPath(var2);
        if (path != null && Files.exists(path)) {
            if (this.loadFrom(moduleManager, path)) {
                ConfigFiles.write(path, this.snapshot(moduleManager));
            }
            return true;
        } else {
            return false;
        }
    }

    public void save(JsonObject json) {
        ConfigFiles.write(this.path, json);
    }

    public boolean saveNamed(String var1, JsonObject json) {
        Path path = this.namedPath(var1);
        return path != null && ConfigFiles.write(path, json);
    }

    private static boolean restoreHudElementsRemovedByRollback(JsonObject json, JsonObject json2) {
        int var2 = json.has("clientFeatureSchema") ? json.get("clientFeatureSchema").getAsInt() : 0;
        if (var2 >= 2) {
            return false;
        } else {
            JsonObject asJsonObject = json2.getAsJsonObject("HUD");
            JsonObject json3 = asJsonObject == null ? null : asJsonObject.getAsJsonObject("settings");
            JsonArray array = json3 == null ? null : json3.getAsJsonArray("Elements");
            if (array != null) {
                addMissing(array, "ServerHelper");
                addMissing(array, "MediaPlayer");
            }
            json.addProperty("clientFeatureSchema", 2);
            return true;
        }
    }

    private static boolean migrateRenamedModeValue(JsonObject json, String var1, String var2, String var3, String var4) {
        JsonObject json2 = json.has(var1) && json.get(var1).isJsonObject() ? json.getAsJsonObject(var1) : null;
        JsonObject json3 = json2 != null && 
            json2.has("settings") && 
            json2.get("settings")
            .isJsonObject() ? json2.getAsJsonObject("settings") : null;
        if (json3 == null || !json3.has(var2) || !json3.get(var2).isJsonPrimitive()) {
            return false;
        } else if (!var3.equals(json3.get(var2).getAsString())) {
            return false;
        } else {
            json3.addProperty(var2, var4);
            return true;
        }
    }

    public static void loadFeatureConfiguration(Module module, JsonObject json) {
        JsonElement element = json.get("visible");
        if (element != null && element.isJsonPrimitive()) {
            module.setVisible(element.getAsBoolean());
        }
        if (module.supportsBinds()) {
            JsonElement element2 = json.get("bind");
            JsonElement element3 = json.get("binds");
            if (element3 != null) {
                module.getBind().read(element3);
            } else if (element2 != null && element2.isJsonPrimitive()) {
                module.setBind(element2.getAsInt());
            } else {
                module.clearBind();
            }
            JsonElement element4 = json.get("bindMode");
            JsonElement element5 = json.get("bindModes");
            if (element5 != null) {
                module.getBind().readModes(element5);
            } else if (element4 != null && element4.isJsonPrimitive()) {
                module.setBindMode(BindMode.valueOf(element4.getAsString()));
            }
            module.getBind().readVisibility(json.get("bindVisibility"));
        }
        JsonObject asJsonObject = json.getAsJsonObject("settings");
        if (asJsonObject != null) {
            for (Setting setting : module.getSettings()) {
                if (setting.isPersistent()) {
                    JsonElement element6 = asJsonObject.get(setting.getConfigKey());
                    if (element6 != null) {
                        try {
                            setting.read(element6);
                        } catch (Exception failure) {
                            LOGGER.error("Failed to load setting {}.{}; keeping default", new Object[] { module.getName(), setting.getName(), failure });
                        }
                    }
                }
            }
            if (module instanceof NameTagsModule nameTagsModule) {
                nameTagsModule.readLegacyElements(asJsonObject);
            }
            if (module instanceof BassSoundModule bassSoundModule) {
                bassSoundModule.readLegacySettings(asJsonObject);
            }
        }
    }

    public void load(ModuleManager moduleManager) {
        if (this.loadFrom(moduleManager, this.path)) {
            this.save(this.snapshot(moduleManager));
        }
    }

    private Path namedPath(String var1) {
        return var1 != null && var1.matches("[A-Za-z0-9_-]{1,32}") ? this.namedDir.resolve(var1 + ".json") : null;
    }

    private static boolean migrateRenamedFeature(JsonObject json, String var1, String var2) {
        if (!json.has(var2) && json.has(var1)) {
            json.add(var2, json.get(var1).deepCopy());
            json.remove(var1);
            return true;
        } else {
            return false;
        }
    }

    private boolean loadFrom(ModuleManager moduleManager, Path path) {
        JsonObject json = ConfigFiles.read(path);
        if (json == null) {
            return false;
        } else {
            JsonObject asJsonObject = json.getAsJsonObject("features");
            if (asJsonObject == null) {
                return false;
            } else {
                boolean var5 = restoreHudElementsRemovedByRollback(json, asJsonObject);
                var5 |= HeadSwapConfigMigration.migrate(asJsonObject);
                var5 |= migrateLegacyGlfwBindings(json, asJsonObject, moduleManager);
                var5 |= migrateRenamedFeature(asJsonObject, "Test", "Globals");
                var5 |= migrateRenamedFeature(asJsonObject, "Halloween Farm", "Helloween Farm");
                var5 |= migrateRenamedFeature(asJsonObject, "TeleportKeyCard", "KeyFinder");
                var5 |= migrateRenamedFeature(asJsonObject, "StaffSearcher", "StaffCheckerRW");
                var5 |= migrateRenamedFeature(asJsonObject, "SuperSpear", "Spear Exploit");
                var5 |= ServerOptionMigration.migrate(asJsonObject, moduleManager.getFeature(PveManagerModule.class));
                var5 |= AmbienceConfigMigration.migrate(asJsonObject);
                var5 |= NoPushConfigMigration.migrate(asJsonObject);
                boolean var22 = var5 | migrateRenamedModeValue(asJsonObject, "NoWeb", "Mode", "Grim 75", "ReallyWorld New");
                for (Module module : moduleManager.getFeatures()) {
                    JsonObject asJsonObject2 = asJsonObject.getAsJsonObject(module.getName());
                    if (asJsonObject2 != null) {
                        try {
                            loadFeatureConfiguration(module, asJsonObject2);
                        } catch (Exception failure) {
                            LOGGER.error("Failed to load config for feature {} from {}", new Object[] { module.getName(), path, failure });
                        }
                    }
                }
                for (Module module2 : moduleManager.getFeatures()) {
                    JsonObject asJsonObject3 = asJsonObject.getAsJsonObject(module2.getName());
                    if (asJsonObject3 != null) {
                        try {
                            loadFeatureEnabledState(module2, asJsonObject3);
                        } catch (Exception failure2) {
                            LOGGER.error("Failed to apply enabled state for feature {} from {}", new Object[] { module2.getName(), path, failure2 });
                        }
                    }
                }
                return var22;
            }
        }
    }

    public ModuleConfigStore() {
        this.namedDir = ConfigFiles.resolve("configs");
    }

    private static void addMissing(JsonArray array, String var1) {
        for (JsonElement element : array) {
            if (element.isJsonPrimitive() && var1.equalsIgnoreCase(element.getAsString())) {
                return;
            }
        }
        array.add(var1);
    }

    private static void migrateBindingValue(JsonObject json, String var1) {
        JsonElement element = json.get(var1);
        if (element != null && !element.isJsonNull()) {
            if (element.isJsonArray()) {
                JsonArray array = new JsonArray();
                for (JsonElement element2 : element.getAsJsonArray()) {
                    if (element2.isJsonPrimitive() && element2.getAsJsonPrimitive().isNumber()) {
                        int var6 = BindSetting.migrateLegacyGlfwCode(element2.getAsInt());
                        if (var6 != -1) {
                            array.add(var6);
                        }
                    }
                }
                json.add(var1, array);
            } else if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
                json.addProperty(var1, BindSetting.migrateLegacyGlfwCode(element.getAsInt()));
            }
        }
    }

    public static void loadFeatureEnabledState(Module module, JsonObject json) {
        if (!(module instanceof UnhookClientModule)) {
            if (module.isToggleable()) {
                JsonElement element = json.get("enabled");
                if (element != null && element.isJsonPrimitive()) {
                    module.setEnabled(element.getAsBoolean());
                }
            }
        }
    }
}
