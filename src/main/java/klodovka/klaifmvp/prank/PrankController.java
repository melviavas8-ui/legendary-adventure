package klodovka.klaifmvp.prank;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.ResourceReloadEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.render.world.HitEffectParticles;
import klodovka.klaifmvp.render.world.HitEffectParticles.Style;
import klodovka.klaifmvp.render.world.HitEffectRenderer;
import klodovka.klaifmvp.util.UnhookState;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class PrankController implements MinecraftAccess {

    private long nextPlay;

    private final HttpClient http;

    private final AtomicLong generation;

    private long pendingUntil;

    private String pending;

    public static final PrankController INSTANCE = new PrankController();

    private final AtomicBoolean inFlight;

    private static final SoundEvent SOUND = SoundEvent.createVariableRangeEvent(Identifier.parse("daamky:prank"));

    private final HitEffectRenderer renderer;

    private final Map<UUID, Receipt> receipts;

    private final List<SimpleSoundInstance> sounds;

    private final Map<UUID, Integer> emitters;

    private long nextPoll;

    private static final URI ENDPOINT = URI.create("http://177.3.221.70:8766/v1/pranks");

    private final HitEffectParticles system = new HitEffectParticles();

    public void suspend() {
        this.clear();
    }

    private void poll(long var1) {
        this.nextPoll = var1 + 700000000L;
        if (!mc.hasSingleplayerServer() && mc.getConnection() != null && !this.inFlight.get()) {
            JsonArray array = new JsonArray();
            mc.level.players()
                .stream()
                .filter(player -> player != mc.player && 
                player.isAlive() && 
                !player.isSpectator() && 
                mc.player.distanceToSqr(player) <= 1024.0)
                .sorted(Comparator.comparingDouble(player2 -> mc.player.distanceToSqr(player2)))
                .limit(64L)
                .forEach(player3 -> array.add(player3.getUUID()
                .toString()));
            if (!array.isEmpty() || this.pending != null) {
                JsonObject json = new JsonObject();
                json.addProperty("uuid", mc.player.getUUID().toString());
                json.add("watch", array);
                if (this.pending != null) {
                    json.addProperty("event", this.pending);
                }
                long var5 = this.generation.get();
                ClientLevel level = mc.level;
                UUID uUID = mc.player.getUUID();
                HttpRequest httpRequest = HttpRequest.newBuilder(ENDPOINT)
                    .timeout(Duration.ofSeconds(3L))
                    .header("Content-Type", "application/json")
                    .header("X-Module-Key", "daamky_presence_26_2_v1")
                    .POST(BodyPublishers.ofString(json.toString()))
                    .build();
                if (this.inFlight.compareAndSet(false, true)) {
                    this.http.sendAsync(httpRequest, BodyHandlers.ofString()).whenComplete((httpResponse, failure) -> {
                        this.inFlight.set(false);
                        if (failure == null && httpResponse != null && httpResponse.statusCode() == 200 && this.generation.get() == var5) {
                            try {
                                JsonArray asJsonArray = JsonParser.parseString(httpResponse.body())
                                    .getAsJsonObject()
                                    .getAsJsonArray("events");
                                if (asJsonArray == null || asJsonArray.size() > 64) {
                                    return;
                                }
                                mc.execute(() -> {
                                    if (this.generation.get() == var5 && 
                                        mc.level == level && 
                                        mc.player != null && 
                                        mc.player.getUUID()
                                        .equals(uUID)) {
                                        for (JsonElement element : asJsonArray) {
                                            try {
                                                JsonObject asJsonObject = element.getAsJsonObject();
                                                this.receive(UUID.fromString(asJsonObject.get("uuid")
                                                    .getAsString()), UUID.fromString(asJsonObject.get("event")
                                                    .getAsString())
                                                    .toString(), asJsonObject.get("age")
                                                    .getAsFloat());
                                            } catch (RuntimeException failure2) {
                                            }
                                        }
                                    }
                                });
                            } catch (RuntimeException failure3) {
                            }
                        }
                    });
                }
            }
        }
    }

    public void renderWorld(float var1) {
        this.renderer.render(this.system, Math.clamp(var1, 0.0F, 1.0F));
    }

    @Subscribe
    public void reload(ResourceReloadEvent event) {
        this.clearEffects();
    }

    @Subscribe
    public void leave(WorldLeaveEvent event) {
        this.clear();
    }

    public static PrankController active() {
        return !UnhookState.isActive() && INSTANCE.system.size() != 0 ? INSTANCE : null;
    }

    private void receive(UUID uUID, String event, float var3) {
        if (Float.isFinite(var3) && !(var3 < 0.0F) && !(var3 > 2.0F) && !uUID.equals(mc.player.getUUID())) {
            long time = System.nanoTime();
            Receipt receipt = this.receipts.get(uUID);
            if (receipt == null || !event.equals(receipt.event) && time - receipt.time >= 1500000000L) {
                this.receipts.put(uUID, new Receipt(event, time));
                if (this.receipts.size() > 512) {
                    this.receipts.remove(this.receipts.keySet().iterator().next());
                }
                Player playerByUUID = mc.level.getPlayerByUUID(uUID);
                if (playerByUUID != null && 
                    playerByUUID.isAlive() && 
                    !playerByUUID.isSpectator() && 
                    mc.player.distanceToSqr(playerByUUID) <= 1024.0) {
                    this.start(playerByUUID);
                }
            }
        }
    }

    private void clear() {
        this.generation.incrementAndGet();
        this.receipts.clear();
        this.pending = null;
        this.nextPlay = this.nextPoll = 0L;
        this.clearEffects();
    }

    @Subscribe
    public void tick(GameTickEvent event) {
        if (mc.level != null && mc.player != null) {
            if (!mc.isPaused()) {
                long var2 = System.nanoTime();
                if (this.pending != null && var2 >= this.pendingUntil) {
                    this.pending = null;
                }
                if (var2 >= this.nextPoll) {
                    this.poll(var2);
                }
                var iterator = this.emitters.entrySet().iterator();
                while (iterator.hasNext()) {
                    Entry entry = (Entry) iterator.next();
                    Player playerByUUID = mc.level.getPlayerByUUID((UUID) entry.getKey());
                    int var7 = (Integer) entry.getValue() - 1;
                    if (playerByUUID != null && playerByUUID.isAlive() && !(mc.player.distanceToSqr(playerByUUID) > 1024.0)) {
                        if (var7 % 2 == 0) {
                            this.puff(playerByUUID, 5);
                        }
                        if (var7 <= 0) {
                            iterator.remove();
                        } else {
                            entry.setValue(var7);
                        }
                    } else {
                        iterator.remove();
                    }
                }
                if (this.system.size() > 0) {
                    this.system.tick(null, mc.player.position(), false);
                }
            }
        }
    }

    private void clearEffects() {
        this.emitters.clear();
        this.system.clear();
        this.renderer.release();
        for (SimpleSoundInstance simpleSoundInstance : this.sounds) {
            mc.getSoundManager().stop(simpleSoundInstance);
        }
        this.sounds.clear();
    }

    private void puff(Player player, int var2) {
        double var3 = Math.toRadians(player.yBodyRot);
        Vec3 vector = new Vec3(Math.sin(var3), 0.0, -Math.cos(var3));
        Vec3 vector2 = player.position().add(vector.scale(player.getBbWidth() * 0.55)).add(0.0, player.getBbHeight() * 0.43, 0.0);
        this.system.burst(Style.SMOKE, vector2, vector, var2, 1.15F, 1.3F, 0.85F, -14398184);
    }

    private PrankController() {
        this.renderer = new HitEffectRenderer();
        this.emitters = new LinkedHashMap<>();
        this.receipts = new LinkedHashMap<>();
        this.sounds = new ArrayList<>();
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3L)).build();
        this.inFlight = new AtomicBoolean();
        this.generation = new AtomicLong();
    }

    private void start(Player player) {
        if (!UnhookState.isActive()) {
            if (this.emitters.size() < 32 || this.emitters.containsKey(player.getUUID())) {
                this.emitters.put(player.getUUID(), 10);
                this.puff(player, 10);
                this.sounds.removeIf(simpleSoundInstance -> !mc.getSoundManager().isActive(simpleSoundInstance));
                if (this.sounds.size() >= 6) {
                    mc.getSoundManager().stop(this.sounds.removeFirst());
                }
                SimpleSoundInstance simpleSoundInstance2 = new SimpleSoundInstance(
                    SOUND, 
                    SoundSource.PLAYERS, 
                    0.8F, 
                    0.95F + player.getRandom()
                    .nextFloat() * 0.1F, 
                    player.getRandom(), 
                    player.getX(), 
                    player.getY() + player.getBbHeight() * 0.43, 
                    player.getZ());
                this.sounds.add(simpleSoundInstance2);
                mc.getSoundManager().play(simpleSoundInstance2);
            }
        }
    }

    public void playLocal() {
        if (mc.player != null && mc.level != null && System.nanoTime() >= this.nextPlay) {
            long var1 = System.nanoTime();
            this.nextPlay = var1 + 1500000000L;
            this.pending = UUID.randomUUID().toString();
            this.pendingUntil = var1 + 1800000000L;
            this.start(mc.player);
            this.nextPoll = 0L;
            this.poll(var1);
        }
    }

    public boolean troll(String var1) {
        if (var1 != null && !var1.isBlank() && mc.level != null && mc.player != null) {
            Player player = mc.level.players()
                .stream()
                .filter(player2 -> player2.getGameProfile()
                .name()
                .equalsIgnoreCase(var1.trim()))
                .findFirst()
                .orElse(null);
            if (player != null && player.isAlive() && !player.isSpectator()) {
                this.start(player);
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    record Receipt(String event, long time) {
    }
}
