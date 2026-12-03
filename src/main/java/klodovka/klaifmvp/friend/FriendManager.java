package klodovka.klaifmvp.friend;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import klodovka.klaifmvp.config.ConfigFiles;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class FriendManager {

    private static final long LAST_SEEN_SAVE_INTERVAL_MS = 60000L;

    private final Path path = ConfigFiles.resolve("friends.json");

    public static final FriendManager INSTANCE = new FriendManager();

    private long nextPresenceUpdate;

    private long revision;

    private boolean initialized;

    private List<FriendEntry> cachedEntries;

    private static final Logger LOGGER = LoggerFactory.getLogger(FriendManager.class);

    private final Map<String, FriendEntry> friends = new LinkedHashMap<>();

    public synchronized void markSeen(String var1) {
        if (var1 != null) {
            String var2 = normalize(var1);
            FriendEntry friendEntry = this.friends.get(var2);
            if (friendEntry != null) {
                long lastSeen = System.currentTimeMillis();
                if (lastSeen - friendEntry.lastSeen() >= 60000L) {
                    this.friends.put(var2, new FriendEntry(friendEntry.name(), friendEntry.pinned(), lastSeen, friendEntry.alias()));
                    this.save();
                }
            }
        }
    }

    public synchronized boolean add(String name) {
        String sanitizedName = sanitize(name);
        if (!isValidName(sanitizedName)) {
            return false;
        }
        String key = normalize(sanitizedName);
        if (this.friends.containsKey(key)) {
            return false;
        }
        this.friends.put(key, new FriendEntry(sanitizedName, false, 0L));
        this.save();
        return true;
    }

    private static String normalize(String var0) {
        return var0.trim().toLowerCase(Locale.ROOT);
    }

    public synchronized long revision() {
        return this.revision;
    }

    private FriendManager() {
    }

    public synchronized void initialize() {
        if (!this.initialized) {
            this.load();
            this.initialized = true;
        }
    }

    public synchronized List<FriendEntry> getEntries() {
        if (this.cachedEntries != null) {
            return this.cachedEntries;
        } else {
            ArrayList list = new ArrayList<>(this.friends.values());
            list.sort(Comparator.comparing(FriendEntry::pinned).reversed());
            return this.cachedEntries = List.copyOf(list);
        }
    }

    public static boolean isValidName(String var0) {
        if (var0 != null && var0.length() >= 3 && var0.length() <= 16) {
            for (int index = 0; index < var0.length(); index++) {
                char var2 = var0.charAt(index);
                if ((var2 < 'A' || var2 > 'Z') && (var2 < 'a' || var2 > 'z') && (var2 < '0' || var2 > '9') && var2 != '_') {
                    return false;
                }
            }
            return true;
        } else {
            return false;
        }
    }

    public synchronized boolean setAlias(String var1, String var2) {
        if (isValidName(var1) && isValidAlias(var2)) {
            String var3 = normalize(var1);
            FriendEntry friendEntry = this.friends.get(var3);
            if (friendEntry == null) {
                return false;
            } else {
                this.friends.put(var3, new FriendEntry(friendEntry.name(), friendEntry.pinned(), friendEntry.lastSeen(), var2.strip()));
                this.save();
                return true;
            }
        } else {
            return false;
        }
    }

    public synchronized boolean clear() {
        if (this.friends.isEmpty()) {
            return false;
        } else {
            this.friends.clear();
            this.save();
            return true;
        }
    }

    private FriendEntry readEntry(JsonElement element) {
        if (element.isJsonPrimitive()) {
            String name2 = sanitize(element.getAsString());
            return isValidName(name2) ? new FriendEntry(name2, false, 0L) : null;
        } else if (!element.isJsonObject()) {
            return null;
        } else {
            JsonObject asJsonObject = element.getAsJsonObject();
            String name = asJsonObject.has("name") ? sanitize(asJsonObject.get("name").getAsString()) : null;
            if (!isValidName(name)) {
                return null;
            } else {
                boolean pinned = asJsonObject.has("pinned") && asJsonObject.get("pinned").getAsBoolean();
                long lastSeen = asJsonObject.has("lastSeen") ? Math.max(0L, asJsonObject.get("lastSeen").getAsLong()) : 0L;
                String var7 = asJsonObject.has("alias") && 
                    asJsonObject.get("alias")
                    .isJsonPrimitive() ? asJsonObject.get("alias")
                    .getAsString() : "";
                return new FriendEntry(name, pinned, lastSeen, isValidAlias(var7) ? var7.strip() : "");
            }
        }
    }

    private void load() {
        this.cachedEntries = null;
        this.revision++;
        JsonObject json = ConfigFiles.read(this.path);
        if (json != null) {
            try {
                JsonElement element = json.get("friends");
                if (element == null || !element.isJsonArray()) {
                    return;
                }
                for (JsonElement element2 : element.getAsJsonArray()) {
                    FriendEntry entry = this.readEntry(element2);
                    if (entry != null) {
                        this.friends.putIfAbsent(normalize(entry.name()), entry);
                    }
                }
            } catch (Exception failure) {
                LOGGER.error("Failed to load friends from {}", this.path, failure);
            }
        }
    }

    private void save() {
        this.cachedEntries = null;
        this.revision++;
        JsonArray array = new JsonArray();
        for (FriendEntry friendEntry : this.friends.values()) {
            JsonObject json = new JsonObject();
            json.addProperty("name", friendEntry.name());
            json.addProperty("pinned", friendEntry.pinned());
            json.addProperty("lastSeen", friendEntry.lastSeen());
            if (!friendEntry.alias().isEmpty()) {
                json.addProperty("alias", friendEntry.alias());
            }
            array.add(json);
        }
        JsonObject json2 = new JsonObject();
        json2.add("friends", array);
        ConfigFiles.write(this.path, json2);
    }

    public synchronized boolean isFriend(String var1) {
        return isValidName(var1) && this.friends.containsKey(normalize(var1));
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        long var2 = System.currentTimeMillis();
        if (var2 >= this.nextPresenceUpdate && event.getClient().getConnection() != null) {
            this.nextPresenceUpdate = var2 + 5000L;
            for (PlayerInfo playerInfo : event.getClient().getConnection().getListedOnlinePlayers()) {
                this.markSeen(playerInfo.getProfile().name());
            }
        }
    }

    public static boolean isValidAlias(String var0) {
        return var0 != null && 
            !var0.isBlank() && 
            var0.codePointCount(0, var0.length()) <= 64 && 
            var0.codePoints()
            .noneMatch(Character::isISOControl);
    }

    private static String sanitize(String var0) {
        if (var0 == null) {
            return null;
        } else {
            String var1 = var0.trim();
            return var1.isEmpty() ? null : var1;
        }
    }

    public synchronized boolean remove(String name) {
        if (name == null || this.friends.remove(normalize(name)) == null) {
            return false;
        }
        this.save();
        return true;
    }

    public synchronized Collection<String> getFriends() {
        return this.getEntries().stream().map(FriendEntry::name).toList();
    }

    public synchronized boolean togglePinned(String var1) {
        if (var1 == null) {
            return false;
        } else {
            String var2 = normalize(var1);
            FriendEntry friendEntry = this.friends.get(var2);
            if (friendEntry == null) {
                return false;
            } else {
                this.friends.put(var2, new FriendEntry(friendEntry.name(), !friendEntry.pinned(), friendEntry.lastSeen(), friendEntry.alias()));
                this.save();
                return true;
            }
        }
    }

    public record FriendEntry(String name, boolean pinned, long lastSeen, String alias) {

        public FriendEntry(String name, boolean pinned, long lastSeen) {
            this(name, pinned, lastSeen, "");
        }
    }
}
