package klodovka.klaifmvp.party;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.command.CommandManager;
import klodovka.klaifmvp.profile.UserProfile;
import net.minecraft.client.Minecraft;

public final class PartyClient {

    private static final ThreadFactory DAEMON_THREADS = var0 -> {
        Thread var1 = new Thread(var0, "daamky-party");
        var1.setDaemon(true);
        return var1;
    };

    private static volatile long lastPresenceAt;

    private static volatile boolean started;

    private static final ScheduledExecutorService SCHEDULER = Executors.newScheduledThreadPool(2, PartyClient.DAEMON_THREADS);

    private static final ExecutorService REQUESTS = Executors.newFixedThreadPool(2, DAEMON_THREADS);

    private static final AtomicBoolean POLL_IN_FLIGHT = new AtomicBoolean();

    private static volatile long lastChatAt;

    private static final AtomicBoolean PRESENCE_IN_FLIGHT = new AtomicBoolean();

    private static final long CHAT_COOLDOWN_MS = 4000L;

    private static final AtomicBoolean MARKERS_IN_FLIGHT = new AtomicBoolean();

    private static final String CLIENT_ID = UUID.randomUUID().toString().replace("-", "");

    private static final Map<String, Long> SHOWN_INVITES = new ConcurrentHashMap<>();

    private static volatile String partyCode = "";

    private static volatile boolean stopped;

    private static volatile String partyName = "";

    private static volatile String partyLeader = "";

    private static volatile String lastTimestamp = "";

    private static volatile String pendingInviteFrom = "";

    private static volatile String pendingInvitePartyName = "";

    private static volatile List<String> memberNames = List.of();

    private static volatile List<PartyMember> markers = List.of();

    private static final long PRESENCE_INTERVAL_MS = 2500L;

    public static synchronized void stop() {
        if (!stopped) {
            stopped = true;
            String var0 = resolveUsername();
            if (started && PartyConfig.configured() && !var0.isBlank()) {
                Thread thread = new Thread(() -> {
                    try {
                        JsonObject json = new JsonObject();
                        json.addProperty("username", var0);
                        json.addProperty("client_id", CLIENT_ID);
                        json.addProperty("status", "offline");
                        PartyHttp.post("/presence", json);
                    } catch (Exception failure) {
                    }
                }, "daamky-party-offline");
                thread.setDaemon(true);
                thread.start();
            }
            SCHEDULER.shutdownNow();
            REQUESTS.shutdownNow();
            clearLocalParty();
        }
    }

    public static void decline() {
        submit(() -> {
            PartyHttp.post("/party_decline", baseJson());
            pendingInviteFrom = "";
            pendingInvitePartyName = "";
            SHOWN_INVITES.clear();
            partySystem("Приглашение отклонено");
        });
    }

    public static String getPendingInviteFrom() {
        return pendingInviteFrom;
    }

    // $VF: Removed empty exception range
    private static void safePresence() {
        if (!stopped && PartyConfig.configured() && PRESENCE_IN_FLIGHT.compareAndSet(false, true)) {
            try {
                long lastPresenceAt2 = System.currentTimeMillis();
                if (lastPresenceAt2 - lastPresenceAt < 2500L) {
                    return;
                }
                String var2 = resolveUsername();
                if (!var2.isBlank()) {
                    JsonObject json = new JsonObject();
                    json.addProperty("username", var2);
                    json.addProperty("client_id", CLIENT_ID);
                    json.addProperty("status", "online");
                    String var4 = resolveGameNick();
                    if (!var4.isBlank()) {
                        json.addProperty("game_nick", var4);
                    }
                    PartyHttp.post("/presence", json);
                    lastPresenceAt = lastPresenceAt2;
                    return;
                }
            } catch (Exception failure) {
                return;
            } finally {
                PRESENCE_IN_FLIGHT.set(false);
            }
        }
    }

    public static String getLeader() {
        return partyLeader;
    }

    private static void submit(ThrowingRunnable throwingRunnable) {
        if (!PartyConfig.configured()) {
            partySystem("Пати не настроено: задай PARTY_API_KEY (адрес — PARTY_API_URL)");
        } else {
            REQUESTS.submit(() -> {
                try {
                    throwingRunnable.run();
                } catch (Exception failure) {
                    partySystem(failure.getMessage() == null ? "Ошибка пати-сервера" : failure.getMessage());
                }
            });
        }
    }

    public static List<String> getMemberNames() {
        return memberNames;
    }

    private static synchronized void updateParty(JsonObject json, boolean var1) {
        String partyCode2 = string(json, "party_code");
        if (!partyCode2.isBlank()) {
            partyCode = partyCode2;
        }
        String partyName2 = string(json, "party_name");
        if (!partyName2.isBlank()) {
            partyName = partyName2;
        }
        String partyLeader2 = first(json, "leader", "party_leader");
        if (!partyLeader2.isBlank()) {
            partyLeader = partyLeader2;
        }
        JsonArray array2 = array(json, "party_members");
        if (array2 == null) {
            array2 = array(json, "members");
        }
        if (array2 != null) {
            ArrayList list = new ArrayList();
            for (JsonElement element : array2) {
                if (element.isJsonPrimitive()) {
                    list.add(element.getAsString());
                } else if (element.isJsonObject()) {
                    String var9 = string(element.getAsJsonObject(), "username");
                    if (!var9.isBlank()) {
                        list.add(var9);
                    }
                }
            }
            memberNames = Collections.unmodifiableList(list);
        } else if (var1 && memberNames.isEmpty()) {
            memberNames = List.of(resolveUsername());
        }
    }

    public static boolean isLeader() {
        String var0 = resolveUsername();
        return hasParty() && !var0.isBlank() && var0.equalsIgnoreCase(partyLeader);
    }

    public static boolean hasPendingInvite() {
        return !pendingInviteFrom.isBlank();
    }

    private static void displayPartyMessage(String var0, String var1) {
        partySystem((var0 != null && !var0.isBlank() ? var0 : "?") + ": " + var1);
    }

    // $VF: Removed empty exception range
    private static JsonObject capturePosition() {
        try {
            Minecraft client = Minecraft.getInstance();
            return client != null && client.player != null && client.level != null ? client.<JsonObject>submit(() -> {
                if (client.player != null && client.level != null) {
                    JsonObject json = new JsonObject();
                    json.addProperty("x", client.player.getX());
                    json.addProperty("y", client.player.getY());
                    json.addProperty("z", client.player.getZ());
                    json.addProperty("hp", client.player.getHealth());
                    return json;
                } else {
                    return null;
                }
            }).get(750L, TimeUnit.MILLISECONDS) : null;
        } catch (Exception failure) {
            return null;
        }
    }

    private static void resetCursor() {
        lastTimestamp = "";
    }

    public static boolean hasParty() {
        return !partyCode.isBlank();
    }

    private static void safeMarkers() {
        if (!stopped && PartyConfig.configured() && hasParty() && MARKERS_IN_FLIGHT.compareAndSet(false, true)) {
            try {
                String var0 = partyCode;
                String var1 = resolveUsername();
                JsonObject json = capturePosition();
                if (var0.isBlank() || var1.isBlank() || json == null) {
                    return;
                }
                JsonObject json2 = baseJson();
                json2.addProperty("party_code", var0);
                json2.addProperty("x", json.get("x").getAsDouble());
                json2.addProperty("y", json.get("y").getAsDouble());
                json2.addProperty("z", json.get("z").getAsDouble());
                json2.addProperty("hp", json.get("hp").getAsFloat());
                PartyHttp.post("/update_coordinates", json2);
                JsonObject json3 = PartyHttp.get("/get_party_coordinates", Map.of("party_code", var0));
                JsonArray array2 = array(json3, "members");
                if (array2 != null) {
                    ArrayList list = new ArrayList();
                    for (JsonElement element : array2) {
                        if (list.size() >= 256) {
                            break;
                        }
                        JsonObject json4 = object(element);
                        if (json4 != null) {
                            String username = string(json4, "username");
                            if (!username.isBlank() && !username.equalsIgnoreCase(var1)) {
                                boolean var11 = !json4.has("online") || json4.get("online").getAsBoolean();
                                if (var11) {
                                    try {
                                        PartyMember partyMember = new PartyMember(
                                            username, 
                                            json4.get("x")
                                            .getAsDouble(), 
                                            json4.has("y") ? json4.get("y")
                                            .getAsDouble() : 64.0, 
                                            json4.get("z")
                                            .getAsDouble(), 
                                            json4.has("hp") ? json4.get("hp")
                                            .getAsFloat() : 20.0F, 
                                            true);
                                        if (partyMember.finite()) {
                                            list.add(partyMember);
                                        }
                                    } catch (RuntimeException failure) {
                                    }
                                }
                            }
                        }
                    }
                    markers = Collections.unmodifiableList(list);
                    return;
                }
                markers = List.of();
            } catch (Exception failure2) {
                return;
            } finally {
                MARKERS_IN_FLIGHT.set(false);
            }
        }
    }

    private PartyClient() {
    }

    public static synchronized void init() {
        if (!started) {
            started = true;
            stopped = false;
            SCHEDULER.scheduleWithFixedDelay(PartyClient::safePoll, 1L, 1L, TimeUnit.SECONDS);
            SCHEDULER.scheduleWithFixedDelay(PartyClient::safePresence, 1L, 1L, TimeUnit.SECONDS);
            SCHEDULER.scheduleWithFixedDelay(PartyClient::safeMarkers, 1200L, 1000L, TimeUnit.MILLISECONDS);
        }
    }

    public static void clearMarkers() {
        markers = List.of();
    }

    private static String string(JsonObject json, String var1) {
        if (json != null && json.has(var1) && !json.get(var1).isJsonNull()) {
            try {
                return json.get(var1).getAsString().trim();
            } catch (RuntimeException failure) {
                return "";
            }
        } else {
            return "";
        }
    }

    public static String getPendingInvitePartyName() {
        return pendingInvitePartyName;
    }

    private static JsonArray array(JsonObject json, String var1) {
        return json.has(var1) && json.get(var1).isJsonArray() ? json.getAsJsonArray(var1) : null;
    }

    // $VF: Removed empty exception range
    private static void safePoll() {
        if (!stopped && PartyConfig.configured() && POLL_IN_FLIGHT.compareAndSet(false, true)) {
            try {
                String var0 = resolveUsername();
                if (!var0.isBlank()) {
                    LinkedHashMap map = new LinkedHashMap();
                    map.put("username", var0);
                    map.put("client_id", CLIENT_ID);
                    map.put("last_timestamp", lastTimestamp);
                    String var2 = resolveGameNick();
                    if (!var2.isBlank()) {
                        map.put("game_nick", var2);
                    }
                    JsonObject json = PartyHttp.get("/get_updates", map);
                    processUpdates(json, var0);
                    return;
                }
            } catch (Exception failure) {
                return;
            } finally {
                POLL_IN_FLIGHT.set(false);
            }
        }
    }

    private static JsonObject object(JsonElement element) {
        return element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
    }

    public static synchronized void sendChat(String var0) {
        String var1 = var0 == null ? "" : var0.trim();
        if (var1.isBlank()) {
            partySystem("Сообщение не может быть пустым");
        } else if (!hasParty()) {
            partySystem("Ты не в пати");
        } else {
            long var2 = System.currentTimeMillis() - lastChatAt;
            if (lastChatAt != 0L && var2 < 4000L) {
                partySystem("Подожди " + (4000L - var2 + 999L) / 1000L + " сек.");
            } else {
                lastChatAt = System.currentTimeMillis();
                submit(() -> {
                    JsonObject json = baseJson();
                    json.addProperty("party_code", partyCode);
                    json.addProperty("message", var1);
                    JsonObject json2 = PartyHttp.post("/send_party_message", json);
                    if (json2.has("timestamp")) {
                        lastTimestamp = json2.get("timestamp").getAsString();
                    }
                    displayPartyMessage(resolveUsername(), var1);
                });
            }
        }
    }

    public static void kick(String var0) {
        String var1 = var0 == null ? "" : var0.trim();
        if (var1.isBlank()) {
            partySystem("Укажи ник для исключения");
        } else if (!hasParty()) {
            partySystem("Ты не в пати");
        } else if (!isLeader()) {
            partySystem("Только лидер может исключать игроков");
        } else {
            submit(() -> {
                JsonObject json = baseJson();
                json.addProperty("party_code", partyCode);
                json.addProperty("kicked_user", var1);
                PartyHttp.post("/kick_party_member", json);
                partySystem("Исключён: " + var1);
            });
        }
    }

    private static void processUpdates(JsonObject json, String var1) {
        if (json.has("party_code") && !json.get("party_code").isJsonNull() && !json.get("party_code").getAsString().isBlank()) {
            updateParty(json, false);
        } else if (hasParty()) {
            clearLocalParty();
        }
        JsonArray array2 = array(json, "invites");
        if (array2 != null && !array2.isEmpty()) {
            JsonObject json2 = object(array2.get(0));
            if (json2 != null) {
                pendingInviteFrom = string(json2, "from");
                pendingInvitePartyName = string(json2, "party_name");
                String var4 = pendingInviteFrom + "|" + pendingInvitePartyName;
                if (SHOWN_INVITES.putIfAbsent(var4, System.currentTimeMillis()) == null) {
                    String prefix = CommandManager.INSTANCE.getPrefix();
                    partySystem("Тебя пригласили в пати «" + (pendingInvitePartyName.isBlank() ? "без названия" : pendingInvitePartyName) + "» от " + pendingInviteFrom + ". Используй " + prefix + "party accept или " + prefix + "party decline");
                }
            }
        } else if (array2 != null && array2.isEmpty() && !hasParty()) {
            pendingInviteFrom = "";
            pendingInvitePartyName = "";
            SHOWN_INVITES.clear();
        }
        JsonArray array3 = array(json, "party_messages");
        if (array3 != null) {
            for (JsonElement element : array3) {
                JsonObject json3 = object(element);
                if (json3 != null) {
                    String var7 = string(json3, "username");
                    String var8 = string(json3, "message");
                    if (!var7.isBlank() && !var8.isBlank() && !var7.equalsIgnoreCase(var1)) {
                        displayPartyMessage(var7, var8);
                    }
                }
            }
        }
        JsonArray array4 = array(json, "invite_events");
        if (array4 != null) {
            for (JsonElement element2 : array4) {
                JsonObject json4 = object(element2);
                if (json4 != null) {
                    String var17 = first(json4, "target", "username", "player", "from");
                    String var9 = string(json4, "type").toLowerCase(Locale.ROOT);
                    if (!var9.contains("accept") && !var9.contains("join")) {
                        if (var9.contains("declin") || var9.contains("reject")) {
                            partySystem(var17.isBlank() ? "Игрок отклонил приглашение" : var17 + " отклонил приглашение");
                        }
                    } else {
                        partySystem(var17.isBlank() ? "Игрок вступил в пати" : var17 + " вступил в пати");
                    }
                }
            }
        }
        if (json.has("latest_timestamp") && !json.get("latest_timestamp").isJsonNull()) {
            lastTimestamp = json.get("latest_timestamp").getAsString();
        }
    }

    public static void create(String var0) {
        String var1 = var0 == null ? "" : var0.trim();
        if (var1.isBlank()) {
            partySystem("Укажи название пати");
        } else if (hasParty()) {
            partySystem("Ты уже в пати «" + getPartyName() + "»");
        } else {
            submit(() -> {
                JsonObject json = baseJson();
                json.addProperty("name", var1);
                JsonObject json2 = PartyHttp.post("/create_party", json);
                updateParty(json2, true);
                partyLeader = resolveUsername();
                resetCursor();
                partySystem("Пати создано: " + getPartyName());
            });
        }
    }

    public static List<PartyMember> getMarkers() {
        return markers;
    }

    private static String first(JsonObject json, String... values) {
        for (String var5 : values) {
            String var6 = string(json, var5);
            if (!var6.isBlank()) {
                return var6;
            }
        }
        return "";
    }

    public static void accept() {
        submit(() -> {
            JsonObject json = PartyHttp.post("/party_accept", baseJson());
            updateParty(json, true);
            pendingInviteFrom = "";
            pendingInvitePartyName = "";
            SHOWN_INVITES.clear();
            resetCursor();
            partySystem("Ты вступил в пати " + getPartyName());
        });
    }

    private static String resolveUsername() {
        try {
            String var0 = UserProfile.getInstance().username();
            if (var0 != null && !var0.isBlank()) {
                return var0.trim();
            }
        } catch (Throwable failure) {
        }
        try {
            Minecraft client = Minecraft.getInstance();
            if (client.player != null && client.player.getGameProfile() != null) {
                return client.player.getGameProfile().name();
            }
            if (client.getUser() != null) {
                return client.getUser().getName();
            }
        } catch (Throwable failure2) {
        }
        return "";
    }

    private static JsonObject baseJson() {
        JsonObject json = new JsonObject();
        json.addProperty("username", resolveUsername());
        return json;
    }

    public static String getPartyCode() {
        return partyCode;
    }

    public static String getPartyName() {
        return partyName.isBlank() ? partyCode : partyName;
    }

    public static void disband() {
        if (!hasParty()) {
            partySystem("Ты не в пати");
        } else if (!isLeader()) {
            partySystem("Только лидер может распустить пати");
        } else {
            submit(() -> {
                JsonObject json = baseJson();
                json.addProperty("party_code", partyCode);
                PartyHttp.post("/disband_party", json);
                clearLocalParty();
                partySystem("Пати распущено");
            });
        }
    }

    public static void invite(String var0) {
        String var1 = var0 == null ? "" : var0.trim();
        if (var1.isBlank()) {
            partySystem("Укажи ник для приглашения");
        } else if (!hasParty()) {
            partySystem("Сначала создай пати");
        } else {
            submit(() -> {
                JsonObject json = baseJson();
                json.addProperty("target", var1);
                json.addProperty("party_code", partyCode);
                PartyHttp.post("/party_invite", json);
                partySystem("Приглашение отправлено: " + var1);
            });
        }
    }

    // $VF: Removed empty exception range
    private static String resolveGameNick() {
        try {
            Minecraft client = Minecraft.getInstance();
            if (client.player != null && client.player.getGameProfile() != null) {
                return client.player.getGameProfile().name();
            } else {
                return client.getUser() == null ? "" : client.getUser().getName();
            }
        } catch (Throwable failure) {
            return "";
        }
    }

    public static void leave() {
        if (isLeader()) {
            partySystem("Лидер не может выйти — распусти пати");
        } else {
            submit(() -> {
                JsonObject json = baseJson();
                json.addProperty("party_code", partyCode);
                PartyHttp.post("/leave_party", json);
                clearLocalParty();
                partySystem("Ты вышел из пати");
            });
        }
    }

    private static void clearLocalParty() {
        partyCode = "";
        partyName = "";
        partyLeader = "";
        memberNames = List.of();
        markers = List.of();
    }

    private static void partySystem(String var0) {
        if (var0 != null && !var0.isBlank()) {
            ChatMessages.addText(ChatMessages.gray(var0));
        }
    }

    @FunctionalInterface
    interface ThrowingRunnable {

        void run() throws Exception;
    }
}
