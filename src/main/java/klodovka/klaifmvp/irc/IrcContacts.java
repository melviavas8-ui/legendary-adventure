package klodovka.klaifmvp.irc;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import klodovka.klaifmvp.config.ConfigFiles;
import klodovka.klaifmvp.friend.FriendManager;

final class IrcContacts {

    private final LinkedHashMap<String, String> names = new LinkedHashMap<>();

    private final Path path;

    IrcContacts(Path path, Collection<String> list) {
        this.path = path;
        JsonObject json = ConfigFiles.read(path);
        if (json == null) {
            for (String var5 : list) {
                if (valid(var5)) {
                    this.names.put(key(var5), var5.strip());
                }
            }
        } else if (json.has("friends") && json.get("friends").isJsonArray()) {
            for (JsonElement element : json.getAsJsonArray("friends")) {
                if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
                    String asString = element.getAsString();
                    if (valid(asString)) {
                        this.names.put(key(asString), asString.strip());
                    }
                }
            }
        }
    }

    static IrcContacts get() {
        return Holder.INSTANCE;
    }

    static boolean valid(String var0) {
        return var0 != null && 
            !var0.isBlank() && 
            var0.strip()
            .length() <= 32 && 
            var0.codePoints()
            .noneMatch(var0x -> Character.isISOControl(var0x) || 
            var0x == 167);
    }

    boolean contains(String var1) {
        return var1 != null && this.names.containsKey(key(var1));
    }

    List<String> names() {
        return List.copyOf(this.names.values());
    }

    boolean set(String var1, boolean var2) {
        if (!valid(var1)) {
            return false;
        } else {
            LinkedHashMap<String, String> map = new LinkedHashMap<>(this.names);
            if (var2) {
                map.put(key(var1), var1.strip());
            } else {
                map.remove(key(var1));
            }
            JsonObject json = new JsonObject();
            JsonArray array = new JsonArray();
            map.values().forEach(array::add);
            json.add("friends", array);
            if (!ConfigFiles.write(this.path, json)) {
                return false;
            } else {
                this.names.clear();
                this.names.putAll(map);
                return true;
            }
        }
    }

    private static String key(String var0) {
        return var0.strip().toLowerCase(Locale.ROOT);
    }

    static final class Holder {

        static final IrcContacts INSTANCE = new IrcContacts(ConfigFiles.resolve("irc-friends.json"), FriendManager.INSTANCE.getFriends());

        private Holder() {
        }
    }
}
