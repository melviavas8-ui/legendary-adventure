package klodovka.klaifmvp.cosmetic;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import klodovka.klaifmvp.config.ConfigFiles;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.friend.FriendManager;
import klodovka.klaifmvp.hud.NotificationsHud;
import klodovka.klaifmvp.module.impl.misc.GlobalsModule;
import klodovka.klaifmvp.module.impl.visual.CosmeticsModule;
import klodovka.klaifmvp.profile.UserProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CosmeticSync {

    private static final Logger LOGGER = LoggerFactory.getLogger(CosmeticSync.class);

    private Map<UUID, klodovka.klaifmvp.cosmetic.WingFrames.Frame> remoteWings;

    private Map<UUID, Map<String, String>> remoteImported;

    public static final CosmeticSync INSTANCE = new CosmeticSync();

    private String lastSentEquipment;

    private String token;

    private long nextSync;

    private final AtomicBoolean viewBusy;

    private long nextWarning;

    private final AtomicBoolean busy;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4L)).build();

    private long nextView;

    private Map<UUID, klodovka.klaifmvp.cosmetic.HatFrames.Frame> remoteHats;

    private long refreshed;

    private CosmeticSnapshot snapshot;

    private long viewRefreshed;

    private UUID account;

    private boolean identityFailed;

    private static final URI ENDPOINT = URI.create("http://177.3.221.70:8766/v1/cosmetics");

    private Set<UUID> remoteCapes;

    private long generation;

    public klodovka.klaifmvp.cosmetic.WingFrames.Frame frame(UUID uUID) {
        if (uUID == null) {
            return null;
        } else {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null && uUID.equals(player.getUUID())) {
                return CosmeticSelection.localWings();
            } else if (this.isFriendCosmeticsHidden(uUID)) {
                return null;
            } else if (!GlobalsModule.isCosmeticsEnabled()) {
                return null;
            } else if (this.viewRefreshed != 0L && System.nanoTime() - this.viewRefreshed < 15000000000L) {
                return this.remoteWings.get(uUID);
            } else {
                return this.fresh() ? this.snapshot.equipped().get(uUID) : null;
            }
        }
    }

    @Subscribe
    public void leave(WorldLeaveEvent event) {
        this.reset();
    }

    public CosmeticSnapshot collection() {
        return this.fresh() ? this.snapshot : CosmeticSnapshot.EMPTY;
    }

    private void reset() {
        this.generation++;
        this.account = null;
        this.snapshot = CosmeticSnapshot.EMPTY;
        this.refreshed = 0L;
        this.nextSync = 0L;
        this.remoteWings = Map.of();
        this.remoteHats = Map.of();
        this.remoteCapes = Set.of();
        this.remoteImported = Map.of();
        this.lastSentEquipment = "";
        this.nextView = 0L;
        this.viewRefreshed = 0L;
        this.identityFailed = false;
    }

    @Subscribe
    public void viewTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        if (!GlobalsModule.isCosmeticsEnabled()) {
            this.clearRemoteView();
        } else if (client.level != null && client.player != null) {
            long var3 = System.nanoTime();
            if (var3 >= this.nextView && this.viewBusy.compareAndSet(false, true)) {
                this.nextView = var3 + 2000000000L;
                long var5 = this.generation;
                ClientLevel level = client.level;
                HttpRequest httpRequest = HttpRequest.newBuilder(URI.create(ENDPOINT + "/equipped"))
                    .timeout(Duration.ofSeconds(4L))
                    .header("X-Module-Key", "daamky_presence_26_2_v1")
                    .GET()
                    .build();
                this.http.sendAsync(httpRequest, BodyHandlers.ofString()).whenComplete((httpResponse, failure) -> {
                    Map map = null;
                    Map map2 = null;
                    Set set = null;
                    Map map3 = null;
                    if (failure == null && httpResponse != null && httpResponse.statusCode() == 200) {
                        try {
                            map = CosmeticSnapshot.parseEquipped(httpResponse.body());
                            map2 = CosmeticSnapshot.parseHats(httpResponse.body());
                            set = CosmeticSnapshot.parseCapes(httpResponse.body());
                            map3 = parseImported(httpResponse.body());
                        } catch (RuntimeException failure2) {
                        }
                    }
                    Map<UUID, klodovka.klaifmvp.cosmetic.WingFrames.Frame> remoteWings = map;
                    var map4 = map2;
                    var set2 = set;
                    var map5 = map3;
                    client.execute(() -> {
                        this.viewBusy.set(false);
                        if (this.generation == var5 && client.level == level && GlobalsModule.isCosmeticsEnabled()) {
                            if (remoteWings == null) {
                                this.warnSyncFailure("view", httpResponse, failure);
                            } else {
                                this.remoteWings = remoteWings;
                                this.remoteHats = map4 == null ? Map.of() : map4;
                                this.remoteCapes = set2 == null ? Set.of() : set2;
                                this.remoteImported = map5 == null ? Map.of() : map5;
                                this.viewRefreshed = System.nanoTime();
                            }
                        }
                    });
                });
            }
        }
    }

    @Subscribe
    public void tick(PlayerTickEvent event) {
        if (event.isPre()) {
            LocalPlayer player = event.getPlayer();
            if (!player.getUUID().equals(this.account)) {
                this.reset();
                this.account = player.getUUID();
            }
            long var3 = System.nanoTime();
            boolean cosmeticsEnabled = GlobalsModule.isCosmeticsEnabled();
            klodovka.klaifmvp.cosmetic.WingFrames.Frame frame = cosmeticsEnabled ? CosmeticSelection.localWings() : null;
            klodovka.klaifmvp.cosmetic.HatFrames.Frame frame2 = cosmeticsEnabled ? CosmeticSelection.localHat() : null;
            Map<String, String> map = cosmeticsEnabled ? CosmeticSelection.localImported() : Map.of();
            boolean var9 = cosmeticsEnabled && CosmeticSelection.cape() && CosmeticSelection.localEnabled();
            String lastSentEquipment = frame + "/" + frame2 + "/" + var9 + "/" + map;
            if ((var3 >= this.nextSync || 
                !lastSentEquipment.equals(this.lastSentEquipment)) && 
                !this.identityFailed && 
                this.busy.compareAndSet(false, true)) {
                this.nextSync = var3 + 3000000000L;
                try {
                    if (this.token == null) {
                        this.token = CosmeticCredential.load(ConfigFiles.resolve("cosmetics.key"));
                    }
                } catch (IOException failure) {
                    this.identityFailed = true;
                    this.busy.set(false);
                    NotificationsHud.info("Не удалось прочитать ключ косметики");
                    return;
                }
                long var11 = this.generation;
                JsonObject json = new JsonObject();
                json.addProperty("uuid", this.account.toString());
                json.addProperty("token", this.token);
                json.addProperty("name", player.getGameProfile().name());
                json.addProperty("login", UserProfile.getInstance().username());
                json.addProperty("uid", UserProfile.getInstance().uid());
                json.addProperty("wing", frame == null ? "" : frame.style().name().toLowerCase(Locale.ROOT));
                json.addProperty("size", frame == null ? 1.0F : frame.size());
                json.addProperty("hat", frame2 == null ? "" : frame2.style().name().toLowerCase(Locale.ROOT));
                json.addProperty("hat_size", frame2 == null ? 1.0F : frame2.size());
                json.addProperty("cape", var9 ? "daamky" : "");
                JsonObject json2 = new JsonObject();
                map.forEach(json2::addProperty);
                json.add("imported", json2);
                this.lastSentEquipment = lastSentEquipment;
                HttpRequest httpRequest = HttpRequest.newBuilder(ENDPOINT)
                    .timeout(Duration.ofSeconds(4L))
                    .header("Content-Type", "application/json")
                    .header("X-Module-Key", "daamky_presence_26_2_v1")
                    .POST(BodyPublishers.ofString(json.toString()))
                    .build();
                this.http.sendAsync(httpRequest, BodyHandlers.ofString()).whenComplete((httpResponse, failure2) -> {
                    CosmeticSnapshot cosmeticSnapshot = null;
                    if (failure2 == null && httpResponse != null && httpResponse.statusCode() == 200) {
                        try {
                            cosmeticSnapshot = CosmeticSnapshot.parse(httpResponse.body());
                        } catch (RuntimeException failure3) {
                        }
                    }
                    CosmeticSnapshot snapshot = cosmeticSnapshot;
                    Minecraft.getInstance().execute(() -> {
                        this.busy.set(false);
                        if (this.generation == var11) {
                            if (snapshot == null) {
                                this.warnSyncFailure("equipment", httpResponse, failure2);
                            } else {
                                Minecraft client = Minecraft.getInstance();
                                if (client.player != null && client.player.getUUID().equals(this.account)) {
                                    this.snapshot = snapshot;
                                    this.refreshed = System.nanoTime();
                                }
                            }
                        }
                    });
                });
            }
        }
    }

    private void clearRemoteView() {
        if (!this.remoteWings.isEmpty() || 
            !this.remoteHats.isEmpty() || 
            !this.remoteCapes.isEmpty() || 
            !this.remoteImported.isEmpty() || 
            this.viewRefreshed != 0L) {
            this.generation++;
            this.remoteWings = Map.of();
            this.remoteHats = Map.of();
            this.remoteCapes = Set.of();
            this.remoteImported = Map.of();
            this.viewRefreshed = 0L;
            this.nextView = 0L;
        }
    }

    private static Map<UUID, Map<String, String>> parseImported(String var0) {
        JsonObject asJsonObject = JsonParser.parseString(var0).getAsJsonObject();
        if (asJsonObject.has("imported") && asJsonObject.get("imported").isJsonArray()) {
            HashMap map = new HashMap();
            for (JsonElement element : asJsonObject.getAsJsonArray("imported")) {
                try {
                    JsonObject asJsonObject2 = element.getAsJsonObject();
                    UUID uUID = UUID.fromString(asJsonObject2.get("uuid").getAsString());
                    HashMap map2 = new HashMap();
                    for (Entry entry : asJsonObject2.getAsJsonObject("styles").entrySet()) {
                        String key = (String) entry.getKey();
                        String asString = ((JsonElement) entry.getValue()).getAsString();
                        if (ImportedCosmetics.get(key + "/" + asString) != null) {
                            map2.put(key, asString);
                        }
                    }
                    map.put(uUID, Map.copyOf(map2));
                } catch (RuntimeException failure) {
                }
            }
            return Map.copyOf(map);
        } else {
            return Map.of();
        }
    }

    private boolean isFriendCosmeticsHidden(UUID uUID) {
        CosmeticsModule cosmeticsModule = CosmeticsModule.getInstance();
        if (cosmeticsModule != null && !cosmeticsModule.showOnFriends.getValue()) {
            Minecraft client = Minecraft.getInstance();
            if (client.level == null) {
                return false;
            } else {
                Player playerByUUID = client.level.getPlayerByUUID(uUID);
                return playerByUUID != null && FriendManager.INSTANCE.isFriend(playerByUUID.getGameProfile().name());
            }
        } else {
            return false;
        }
    }

    public Map<String, String> importedFor(int var1) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            return Map.of();
        } else {
            Entity entity = client.level.getEntity(var1);
            if (entity == null) {
                return Map.of();
            } else if (client.player != null && entity.getUUID().equals(client.player.getUUID())) {
                return CosmeticSelection.localImported();
            } else if (this.isFriendCosmeticsHidden(entity.getUUID())) {
                return Map.of();
            } else if (!GlobalsModule.isCosmeticsEnabled()) {
                return Map.of();
            } else {
                return this.viewRefreshed != 0L && 
                    System.nanoTime() - this.viewRefreshed < 15000000000L ? this.remoteImported.getOrDefault(entity.getUUID(), Map.of()) : Map.of();
            }
        }
    }

    private boolean fresh() {
        return this.refreshed != 0L && System.nanoTime() - this.refreshed < 15000000000L;
    }

    private CosmeticSync() {
        this.busy = new AtomicBoolean();
        this.viewBusy = new AtomicBoolean();
        this.remoteWings = Map.of();
        this.remoteHats = Map.of();
        this.remoteCapes = Set.of();
        this.remoteImported = Map.of();
        this.snapshot = CosmeticSnapshot.EMPTY;
        this.lastSentEquipment = "";
    }

    private void warnSyncFailure(String var1, HttpResponse<?> httpResponse, Throwable failure) {
        long var4 = System.nanoTime();
        if (var4 >= this.nextWarning) {
            this.nextWarning = var4 + 30000000000L;
            String var6 = failure != null ? failure.getClass()
                .getSimpleName() : (httpResponse == null ? "no response" : (httpResponse.statusCode() == 200 ? "invalid response" : "HTTP " + httpResponse.statusCode()));
            LOGGER.warn("Cosmetics {} sync failed: {}", var1, var6);
        }
    }

    public boolean capeVisible(UUID uUID) {
        if (uUID == null) {
            return false;
        } else {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null && uUID.equals(player.getUUID())) {
                return CosmeticSelection.cape() && CosmeticSelection.visibleOnSelf(uUID);
            } else if (this.isFriendCosmeticsHidden(uUID)) {
                return false;
            } else if (!GlobalsModule.isCosmeticsEnabled()) {
                return false;
            } else {
                return this.viewRefreshed != 0L && 
                    System.nanoTime() - this.viewRefreshed < 15000000000L ? this.remoteCapes.contains(uUID) : this.fresh() && 
                    this.snapshot.capes()
                    .contains(uUID);
            }
        }
    }

    public klodovka.klaifmvp.cosmetic.HatFrames.Frame hatFrame(UUID uUID) {
        if (uUID == null) {
            return null;
        } else {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null && uUID.equals(player.getUUID())) {
                return CosmeticSelection.localHat();
            } else if (this.isFriendCosmeticsHidden(uUID)) {
                return null;
            } else if (!GlobalsModule.isCosmeticsEnabled()) {
                return null;
            } else if (this.viewRefreshed != 0L && System.nanoTime() - this.viewRefreshed < 15000000000L) {
                return this.remoteHats.get(uUID);
            } else {
                return this.fresh() ? this.snapshot.hats().get(uUID) : null;
            }
        }
    }
}
