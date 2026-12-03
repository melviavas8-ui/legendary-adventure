package klodovka.klaifmvp.irc;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import klodovka.klaifmvp.config.ConfigFiles;

final class BlockedContacts {

    private final Path path;

    private final LinkedHashMap<String, String> names = new LinkedHashMap<>();

    boolean contains(String var1) {
        return this.names.containsKey(key(var1));
    }

    List<String> names() {
        return List.copyOf(this.names.values());
    }

    boolean set(String var1, boolean var2) {
        String var6 = var1.strip();
        if (!var6.isEmpty() && var6.length() <= 32) {
            LinkedHashMap<String, String> map = new LinkedHashMap<>(this.names);
            if (var2) {
                map.put(key(var6), var6);
            } else {
                map.remove(key(var6));
            }
            JsonObject json = new JsonObject();
            JsonArray array = new JsonArray();
            map.values().forEach(array::add);
            json.add("blocked", array);
            if (!ConfigFiles.write(this.path, json)) {
                return false;
            } else {
                this.names.clear();
                this.names.putAll(map);
                return true;
            }
        } else {
            return false;
        }
    }

    BlockedContacts(Path path) {
        this.path = path;
        JsonObject json = ConfigFiles.read(path);
        if (json != null && json.has("blocked") && json.get("blocked").isJsonArray()) {
            for (JsonElement element : json.getAsJsonArray("blocked")) {
                if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
                    String var5 = element.getAsString().strip();
                    if (!var5.isEmpty() && var5.length() <= 32) {
                        this.names.put(key(var5), var5);
                    }
                }
            }
        }
    }

    private static String key(String var0) {
        return var0.strip().toLowerCase(Locale.ROOT);
    }

    static BlockedContacts get() {
        return Holder.INSTANCE;
    }

    static final class Holder {

        static final BlockedContacts INSTANCE = new BlockedContacts(ConfigFiles.resolve("irc-blocked.json"));

        private Holder() {
        }
    }
}
