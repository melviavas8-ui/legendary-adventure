package klodovka.klaifmvp.network.presence;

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
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import klodovka.klaifmvp.dance.DanceController;
import klodovka.klaifmvp.dance.DanceStyle;
import klodovka.klaifmvp.dance.VoicePhrase;
import klodovka.klaifmvp.dance.VoicePhrasePlayback;
import klodovka.klaifmvp.dance.VoicePhrasePlayback.Pending;
import net.minecraft.client.Minecraft;

public final class DancePresenceClient {

    private static final URI ENDPOINT = URI.create("http://177.3.221.70:8766/v1/presence");

    private final AtomicReference<Set<UUID>> onlinePlayers;

    static final float PHASE_TOLERANCE = 0.25F;

    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(4L);

    private final AtomicReference<Map<UUID, RemoteDance>> dances;

    private volatile long lastSuccessfulRefresh;

    private final AtomicBoolean requestInFlight;

    private static final long STALE_AFTER_NANOS = Duration.ofSeconds(20L).toNanos();

    private final HttpClient http;

    private volatile UUID registeredPlayer;

    public static final DancePresenceClient INSTANCE = new DancePresenceClient();

    private static final String MODULE_KEY = "daamky_presence_26_2_v1";

    private final AtomicLong generation;

    public RemoteDance dance(UUID uUID) {
        RemoteDance remoteDance = this.dances.get().get(uUID);
        return remoteDance != null && System.nanoTime() - remoteDance.seen() <= 2000000000L ? remoteDance : null;
    }

    private DancePresenceClient() {
        this.http = HttpClient.newBuilder().connectTimeout(REQUEST_TIMEOUT).build();
        this.requestInFlight = new AtomicBoolean();
        this.onlinePlayers = new AtomicReference<>(Set.of());
        this.dances = new AtomicReference<>(Map.of());
        this.generation = new AtomicLong();
    }

    public void heartbeat(UUID registeredPlayer, String var2) {
        if (registeredPlayer != null && var2 != null && !var2.isBlank()) {
            if (this.requestInFlight.compareAndSet(false, true)) {
                long var3 = this.generation.get();
                JsonObject json = new JsonObject();
                json.addProperty("uuid", registeredPlayer.toString());
                json.addProperty("name", var2);
                DanceStyle danceStyle = DanceController.current();
                json.addProperty("dance", danceStyle == null ? "" : danceStyle.id);
                json.addProperty("phase", danceStyle == null ? 0.0F : DanceController.seconds() % danceStyle.period);
                Pending pending = VoicePhrasePlayback.pending();
                if (pending != null) {
                    json.addProperty("phrase", pending.phrase().id);
                    json.addProperty("phrase_event", pending.event());
                }
                HttpRequest httpRequest = this.request(json, "POST");
                this.http.sendAsync(httpRequest, BodyHandlers.ofString()).whenComplete((httpResponse, failure) -> {
                    this.requestInFlight.set(false);
                    if (var3 == this.generation.get() && failure == null && httpResponse != null && httpResponse.statusCode() == 200) {
                        try {
                            this.updateSnapshot(httpResponse.body(), var3);
                            this.registeredPlayer = registeredPlayer;
                        } catch (RuntimeException failure2) {
                        }
                    }
                });
            }
        }
    }

    public boolean isOnline(UUID uUID) {
        if (uUID == null) {
            return false;
        } else if (System.nanoTime() - this.lastSuccessfulRefresh > STALE_AFTER_NANOS) {
            this.onlinePlayers.set(Set.of());
            return false;
        } else {
            return this.onlinePlayers.get().contains(uUID);
        }
    }

    private HttpRequest request(JsonObject json, String var2) {
        return HttpRequest.newBuilder(ENDPOINT)
            .timeout(REQUEST_TIMEOUT)
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .header("X-Module-Key", "daamky_presence_26_2_v1")
            .method(var2, BodyPublishers.ofString(json.toString()))
            .build();
    }

    public void leave() {
        this.generation.incrementAndGet();
        UUID uUID = this.registeredPlayer;
        this.registeredPlayer = null;
        this.onlinePlayers.set(Set.of());
        this.dances.set(Map.of());
        this.lastSuccessfulRefresh = 0L;
        if (uUID != null) {
            JsonObject json = new JsonObject();
            json.addProperty("uuid", uUID.toString());
            this.http.sendAsync(this.request(json, "DELETE"), BodyHandlers.discarding());
        }
    }

    private void updateSnapshot(String var1, long var2) {
        JsonObject asJsonObject = JsonParser.parseString(var1).getAsJsonObject();
        JsonArray asJsonArray = asJsonObject.getAsJsonArray("players");
        if (asJsonArray == null) {
            throw new IllegalArgumentException("Missing players");
        } else {
            HashSet<UUID> uUIDs = new HashSet();
            HashMap<UUID, RemoteDance> map = new HashMap();
            var map2 = this.dances.get();
            long seen = System.nanoTime();
            for (JsonElement element : asJsonArray) {
                if (element.isJsonObject()) {
                    try {
                        JsonObject asJsonObject2 = element.getAsJsonObject();
                        UUID uUID = UUID.fromString(asJsonObject2.get("uuid").getAsString());
                        uUIDs.add(uUID);
                        DanceStyle danceStyle = asJsonObject2.has("dance") ? DanceStyle.byId(asJsonObject2.get("dance")
                            .getAsString()) : null;
                        float var16 = asJsonObject2.has("phase") ? asJsonObject2.get("phase").getAsFloat() : 0.0F;
                        if (danceStyle != null && Float.isFinite(var16) && var16 >= 0.0F) {
                            map.put(uUID, RemoteDance.merge((RemoteDance) map2.get(uUID), danceStyle, var16 % danceStyle.period, seen));
                        }
                        VoicePhrase voicePhrase = asJsonObject2.has("phrase") ? VoicePhrase.byId(asJsonObject2.get("phrase")
                            .getAsString()) : null;
                        if (voicePhrase != null && asJsonObject2.has("phrase_event") && asJsonObject2.has("phrase_age")) {
                            String asString = asJsonObject2.get("phrase_event").getAsString();
                            float asFloat = asJsonObject2.get("phrase_age").getAsFloat();
                            Minecraft.getInstance().execute(() -> {
                                if (this.generation.get() == var2) {
                                    VoicePhrasePlayback.receive(uUID, voicePhrase, asString, asFloat);
                                }
                            });
                        }
                    } catch (RuntimeException failure) {
                    }
                }
            }
            this.onlinePlayers.set(Set.copyOf(uUIDs));
            this.dances.set(Map.copyOf(map));
            this.lastSuccessfulRefresh = System.nanoTime();
        }
    }

    public record RemoteDance(DanceStyle dance, float phase, long receivedAt, long seen) {

        static RemoteDance merge(RemoteDance remoteDance, DanceStyle danceStyle, float phase, long seen) {
            if (remoteDance != null && remoteDance.dance == danceStyle) {
                float var5 = (phase - remoteDance.seconds(seen)) % danceStyle.period;
                if (var5 > danceStyle.period / 2.0F) {
                    var5 -= danceStyle.period;
                }
                if (var5 < -danceStyle.period / 2.0F) {
                    var5 += danceStyle.period;
                }
                if (Math.abs(var5) <= 0.25F) {
                    return new RemoteDance(danceStyle, remoteDance.phase, remoteDance.receivedAt, seen);
                }
            }
            return new RemoteDance(danceStyle, phase, seen, seen);
        }

        public float seconds(long var1) {
            return this.phase + (float) (var1 - this.receivedAt) / 1.0E9F;
        }

        public float seconds() {
            return this.seconds(System.nanoTime());
        }
    }
}
