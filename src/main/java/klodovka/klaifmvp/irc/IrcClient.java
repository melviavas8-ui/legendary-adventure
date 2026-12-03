package klodovka.klaifmvp.irc;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.hud.NotificationsHud;
import klodovka.klaifmvp.module.impl.misc.GlobalsModule;
import klodovka.klaifmvp.prank.BugPrankRenderer;
import klodovka.klaifmvp.prank.PrankOverlay;
import klodovka.klaifmvp.profile.UserProfile;
import klodovka.klaifmvp.render.gui.GuiScaleOverride;
import net.minecraft.client.Minecraft;
import org.slf4j.LoggerFactory;

public final class IrcClient {

    private volatile boolean stopped;

    private volatile String lastError;

    private boolean started;

    private volatile Presence presence;

    private long lastQueuedAt;

    private volatile long directReceipt;

    private final ArrayBlockingQueue<String> outgoing;

    private volatile boolean connected;

    private final ArrayBlockingQueue<Message> incomingDirect;

    private volatile JsonObject pendingDirect;

    public static final IrcClient INSTANCE = new IrcClient();

    private static final String PIN = "07b21de6d9ba96a6424772ca2a49477671857799f4355b4aee78b9ea7356175d";

    private volatile boolean voiceSupported;

    private volatile boolean directSupported;

    private volatile boolean ircMuted;

    private final List<Message> messages = new ArrayList<>();

    private volatile boolean suspended;

    private volatile String status;

    public static final int MAX_MESSAGE_LENGTH = 500;

    private Thread worker;

    private volatile SSLSocket activeSocket;

    private long revision;

    private volatile List<String> onlineUsers;

    private final long sessionStartedAt;

    private volatile long pendingSince;

    public List<String> onlineUsers() {
        return this.connected ? this.onlineUsers : List.of();
    }

    public synchronized void setSuspended(boolean suspended) {
        this.suspended = suspended;
        if (suspended) {
            this.connected = false;
            this.outgoing.clear();
            this.incomingDirect.clear();
            this.pendingDirect = null;
            SSLSocket sSLSocket = this.activeSocket;
            if (sSLSocket != null) {
                try {
                    sSLSocket.close();
                } catch (IOException failure) {
                }
            }
        }
    }

    public void clearError() {
        this.lastError = "";
    }

    public synchronized void connect() {
        if (!this.started && !this.stopped && !this.suspended) {
            this.started = true;
            this.worker = Thread.ofPlatform().daemon().name("daamky-irc").start(this::run);
        }
    }

    static String readLine(BufferedReader bufferedReader) throws IOException {
        StringBuilder textBuilder = new StringBuilder();
        int var2;
        while ((var2 = bufferedReader.read()) != -1) {
            if (var2 == 10) {
                return textBuilder.toString();
            }
            if (textBuilder.length() >= 350000) {
                throw new IOException("Response too large");
            }
            textBuilder.append((char) var2);
        }
        return textBuilder.isEmpty() ? null : textBuilder.toString();
    }

    private IrcClient() {
        this.outgoing = new ArrayBlockingQueue<>(8);
        this.status = "Не подключено";
        this.lastError = "";
        this.onlineUsers = List.of();
        this.sessionStartedAt = System.nanoTime();
        this.presence = new Presence("Главное меню", "");
        this.incomingDirect = new ArrayBlockingQueue<>(64);
    }

    public String lastError() {
        return this.lastError;
    }

    private boolean checkRecipient(String var1) {
        if (this.pendingDirect != null) {
            this.lastError = "Дождись доставки предыдущего сообщения";
            return false;
        } else if (!this.directSupported()) {
            this.lastError = "Сервер пока не поддерживает личные сообщения";
            return false;
        } else if (!this.online(var1)) {
            this.lastError = "Собеседник офлайн. Сообщение сохранено.";
            return false;
        } else {
            return true;
        }
    }

    public boolean online(String var1) {
        return this.onlineUsers().stream().anyMatch(var1x -> var1x.equalsIgnoreCase(var1));
    }

    public synchronized boolean send(String var1) {
        return this.send(var1, "");
    }

    public boolean voiceSupported() {
        return this.connected && this.voiceSupported;
    }

    public boolean muted() {
        return this.ircMuted;
    }

    private boolean enqueue(JsonObject pendingDirect) {
        if (!this.stopped && !this.suspended && this.connected) {
            if (this.ircMuted) {
                String var2 = UserProfile.getInstance().profile("role");
                if (!"Admin".equals(var2) && !"Owner".equals(var2)) {
                    this.lastError = "IRC чат временно закрыт администратором.";
                    return false;
                }
            }
            long lastQueuedAt = System.nanoTime();
            if (this.lastQueuedAt != 0L && lastQueuedAt - this.lastQueuedAt < TimeUnit.SECONDS.toNanos(2L)) {
                this.lastError = "Подождите 2 секунды перед отправкой.";
                return false;
            } else if (!this.outgoing.offer(pendingDirect.toString())) {
                this.lastError = "Очередь отправки заполнена. Попробуйте ещё раз.";
                return false;
            } else {
                this.lastQueuedAt = lastQueuedAt;
                if (pendingDirect.has("recipient")) {
                    this.pendingSince = lastQueuedAt;
                    this.pendingDirect = pendingDirect;
                }
                this.lastError = "";
                return true;
            }
        } else {
            return false;
        }
    }

    public synchronized boolean sendVoice(String var1, String var2) {
        if (!this.voiceSupported()) {
            this.lastError = "Сервер пока не поддерживает голосовые";
            return false;
        } else {
            try {
                VoiceMessageCodec.decode(var1);
            } catch (IllegalArgumentException failure) {
                this.lastError = "Запись должна длиться от 0,25 до 15 секунд";
                return false;
            }
            if (!var2.isEmpty() && !this.checkRecipient(var2)) {
                return false;
            } else {
                JsonObject json = new JsonObject();
                json.addProperty("type", var2.isEmpty() ? "voice" : "direct_voice");
                if (!var2.isEmpty()) {
                    json.addProperty("recipient", var2);
                }
                json.addProperty("codec", "ulaw16000");
                json.addProperty("audio", var1);
                return this.enqueue(json);
            }
        }
    }

    public synchronized boolean sendVoice(String var1) {
        return this.sendVoice(var1, "");
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        GuiScaleOverride.tick();
        Minecraft client = event.getClient();
        String gameName = client.player != null ? client.player.getGameProfile().name() : client.getUser().getName();
        String serverAddress = client.level == null ? "Главное меню" : (client.getCurrentServer() == null ? "Одиночная игра" : client.getCurrentServer().ip);
        Presence presence = this.presence;
        if (!Objects.equals(presence.serverAddress(), serverAddress) || !Objects.equals(presence.gameName(), gameName)) {
            this.presence = new Presence(serverAddress, gameName);
        }
        this.connect();
        if (this.pendingDirect != null && System.nanoTime() - this.pendingSince > TimeUnit.SECONDS.toNanos(15L)) {
            this.lastError = "Нет подтверждения доставки. Проверь диалог перед повторной отправкой.";
            this.pendingDirect = null;
        }
        Message message;
        while ((message = this.incomingDirect.poll()) != null) {
            if (GlobalsModule.isIrcEnabled()) {
                String var7 = UserProfile.getInstance().username();
                if (message.recipient()
                    .equalsIgnoreCase(var7) && 
                    !message.username()
                    .equalsIgnoreCase(var7) && 
                    !this.isBlocked(message.username())) {
                    IrcNotifications.receive(event.getClient(), message);
                }
            }
        }
    }

    public synchronized void stop() {
        this.stopped = true;
        this.connected = false;
        this.outgoing.clear();
        if (this.worker != null) {
            this.worker.interrupt();
        }
        SSLSocket sSLSocket = this.activeSocket;
        if (sSLSocket != null) {
            try {
                sSLSocket.close();
            } catch (IOException failure) {
            }
        }
    }

    public synchronized List<Message> messages() {
        return List.copyOf(this.messages);
    }

    public long directReceipt() {
        return this.directReceipt;
    }

    public boolean isBlocked(String var1) {
        return BlockedContacts.get().contains(var1);
    }

    public String status() {
        return this.status;
    }

    private void addPresence(JsonObject json) {
        json.addProperty("fps_control", true);
        json.addProperty("fps_status", GuiScaleOverride.status());
        Presence presence = this.presence;
        json.addProperty("server_address", presence.serverAddress());
        json.addProperty("game_name", presence.gameName());
        json.addProperty("session_seconds", Math.max(0L, (System.nanoTime() - this.sessionStartedAt) / 1000000000L));
    }

    public boolean sendingDirect() {
        return this.pendingDirect != null;
    }

    private synchronized void receive(String var1) throws IOException {
        if (!this.suspended) {
            if (var1 != null && var1.length() <= 350000) {
                JsonObject asJsonObject = JsonParser.parseString(var1).getAsJsonObject();
                String asString = asJsonObject.get("type").getAsString();
                switch(asString) {
                    case "history":
                        this.voiceSupported = asJsonObject.has("voice") && asJsonObject.get("voice").getAsBoolean();
                        this.directSupported = asJsonObject.has("direct") && asJsonObject.get("direct").getAsBoolean();
                        this.messages.removeIf(message -> !message.direct());
                        this.revision++;
                        for (JsonElement element : asJsonObject.getAsJsonArray("messages")) {
                            this.add(element.getAsJsonObject());
                        }
                        break;
                    case "message":
                        this.add(asJsonObject);
                        this.status = "В сети · общий чат";
                        break;
                    case "direct":
                        if (asJsonObject.has("recipient") && !asJsonObject.get("recipient").getAsString().isBlank()) {
                            this.add(asJsonObject);
                            JsonObject json = this.pendingDirect;
                            if (json != null && 
                                json.get("recipient")
                                .getAsString()
                                .equalsIgnoreCase(asJsonObject.get("recipient")
                                .getAsString()) && 
                                (json.has("audio") ? json.get("audio")
                                .equals(asJsonObject.get("audio")) : json.get("text")
                                .equals(asJsonObject.get("text")))) {
                                this.directReceipt++;
                                this.pendingDirect = null;
                            }
                            if (!this.incomingDirect.offer(this.messages.getLast())) {
                                this.incomingDirect.poll();
                                this.incomingDirect.offer(this.messages.getLast());
                            }
                        }
                        break;
                    case "roster":
                        ArrayList<String> list = new ArrayList();
                        if (asJsonObject.has("users") && asJsonObject.get("users").isJsonArray()) {
                            for (JsonElement element2 : asJsonObject.getAsJsonArray("users")) {
                                if (element2.isJsonPrimitive() && list.size() < 500) {
                                    list.add(element2.getAsString());
                                }
                            }
                        }
                        this.onlineUsers = List.copyOf(list);
                        break;
                    case "error":
                        this.lastError = asJsonObject.get("text").getAsString();
                        this.status = this.lastError;
                        this.pendingDirect = null;
                        break;
                    case "admin":
                        this.handleAdmin(asJsonObject);
                }
            } else {
                throw new IOException("Invalid response");
            }
        }
    }

    private void run() {
        while (!this.stopped && !Thread.currentThread().isInterrupted()) {
            if (this.suspended) {
                try {
                    Thread.sleep(250L);
                } catch (InterruptedException failure) {
                    return;
                }
            } else {
                this.status = "Подключение…";
                try {
                    SSLContext sSLContext = SSLContext.getInstance("TLS");
                    sSLContext.init(null, new TrustManager[] { new X509TrustManager() {

                        {
                            Objects.requireNonNull(IrcClient.this);
                        }

                        @Override
                        public X509Certificate[] getAcceptedIssuers() {
                            return new X509Certificate[0];
                        }

                        @Override
                        public void checkClientTrusted(X509Certificate[] x509Certificates, String var2) throws CertificateException {
                            throw new CertificateException();
                        }

                        @Override
                        public void checkServerTrusted(X509Certificate[] x509Certificates, String var2) throws CertificateException {
                            try {
                                x509Certificates[0].checkValidity();
                                String var3 = HexFormat.of()
                                    .formatHex(MessageDigest.getInstance("SHA-256")
                                    .digest(x509Certificates[0].getEncoded()));
                                if (!"07b21de6d9ba96a6424772ca2a49477671857799f4355b4aee78b9ea7356175d".equals(var3)) {
                                    throw new GeneralSecurityException("Certificate mismatch");
                                }
                            } catch (RuntimeException | GeneralSecurityException failure) {
                                throw new CertificateException(failure);
                            }
                        }
                    } }, null);
                    try (SSLSocket activeSocket = (SSLSocket) sSLContext.getSocketFactory().createSocket()) {
                        label315: {
                            this.activeSocket = activeSocket;
                            if (this.stopped) {
                                return;
                            }
                            if (this.suspended) {
                                continue;
                            }
                            activeSocket.connect(new InetSocketAddress("177.3.221.70", 6697), 6000);
                            activeSocket.setSoTimeout(15000);
                            activeSocket.startHandshake();
                            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(activeSocket.getInputStream(), StandardCharsets.UTF_8));
                            BufferedWriter bufferedWriter = new BufferedWriter(new OutputStreamWriter(activeSocket.getOutputStream(), StandardCharsets.UTF_8));
                            JsonObject json = new JsonObject();
                            json.addProperty("type", "hello");
                            json.addProperty("voice", true);
                            json.addProperty("direct", true);
                            UserProfile userProfile = UserProfile.getInstance();
                            json.addProperty("username", userProfile.username());
                            json.addProperty("uid", userProfile.uid());
                            json.addProperty("role", userProfile.profile("role"));
                            json.addProperty("subTime", userProfile.profile("subTime"));
                            this.addPresence(json);
                            write(bufferedWriter, json);
                            this.voiceSupported = false;
                            this.directSupported = false;
                            this.onlineUsers = List.of();
                            this.receive(readLine(bufferedReader));
                            if (!this.stopped) {
                                if (this.suspended) {
                                    continue;
                                }
                                this.connected = true;
                                this.lastError = "";
                                this.status = "В сети · общий чат";
                                Thread thread = Thread.ofPlatform().daemon().name("daamky-irc-send").start(() -> {
                                    try {
                                        long var3x = 0L;
                                        while (!activeSocket.isClosed()) {
                                            String var5x = this.outgoing.poll(5L, TimeUnit.SECONDS);
                                            if (var5x != null) {
                                                write(bufferedWriter, JsonParser.parseString(var5x).getAsJsonObject());
                                            }
                                            if (var3x == 0L || System.nanoTime() - var3x >= TimeUnit.SECONDS.toNanos(5L)) {
                                                JsonObject json2 = new JsonObject();
                                                json2.addProperty("type", "presence");
                                                this.addPresence(json2);
                                                write(bufferedWriter, json2);
                                                var3x = System.nanoTime();
                                            }
                                        }
                                    } catch (Exception failure2) {
                                        try {
                                            activeSocket.close();
                                        } catch (IOException failure3) {
                                        }
                                    }
                                });
                                activeSocket.setSoTimeout(60000);
                                try {
                                    while (true) {
                                        String var8;
                                        if ((var8 = readLine(bufferedReader)) == null) {
                                            break label315;
                                        }
                                        this.receive(var8);
                                    }
                                } finally {
                                    this.connected = false;
                                    thread.interrupt();
                                }
                            }
                            return;
                        }
                    }
                } catch (Exception failure4) {
                } finally {
                    this.connected = false;
                    this.activeSocket = null;
                    this.outgoing.clear();
                    this.pendingDirect = null;
                }
                if (this.stopped) {
                    return;
                }
                this.status = "Нет связи · повтор через 5 с";
                try {
                    Thread.sleep(5000L);
                } catch (InterruptedException failure5) {
                    return;
                }
            }
        }
    }

    public synchronized long revision() {
        return this.revision;
    }

    private static void write(BufferedWriter bufferedWriter, JsonObject json) throws IOException {
        bufferedWriter.write(json.toString());
        bufferedWriter.newLine();
        bufferedWriter.flush();
    }

    private void handleAdmin(JsonObject json) {
        String var2 = json.has("action") ? json.get("action").getAsString() : "";
        switch(var2) {
            case "fps_user":
            case "fps_reset":
                if (!json.has("username") || 
                    !json.get("username")
                    .isJsonPrimitive() || 
                    !json.get("username")
                    .getAsJsonPrimitive()
                    .isString()) {
                    return;
                }
                String var13 = UserProfile.getInstance().username();
                if (var13 == null || !var13.equalsIgnoreCase(json.get("username").getAsString().trim())) {
                    return;
                }
                Minecraft client = Minecraft.getInstance();
                if (var2.equals("fps_reset")) {
                    client.execute(GuiScaleOverride::cancel);
                    return;
                }
                if (!json.has("fps") || !json.get("fps").isJsonPrimitive() || !json.get("fps").getAsJsonPrimitive().isNumber()) {
                    return;
                }
                int queued2;
                try {
                    queued2 = json.get("fps").getAsBigDecimal().intValueExact();
                } catch (NumberFormatException | ArithmeticException failure) {
                    return;
                }
                if (queued2 < 1 || queued2 > 260) {
                    return;
                }
                client.execute(() -> GuiScaleOverride.offer(queued2));
                break;
            case "prank_user":
                if (!json.has("username") || 
                    !json.get("username")
                    .isJsonPrimitive() || 
                    !json.get("username")
                    .getAsJsonPrimitive()
                    .isString()) {
                    return;
                }
                String var12 = UserProfile.getInstance().username();
                if (var12 == null || !var12.equalsIgnoreCase(json.get("username").getAsString().trim())) {
                    return;
                }
                String variant = json.has("prank_type") && 
                    json.get("prank_type")
                    .isJsonPrimitive() && 
                    json.get("prank_type")
                    .getAsJsonPrimitive()
                    .isString() ? json.get("prank_type")
                    .getAsString() : "noticed";
                if (!variant.equals("noticed") && !variant.equals("tushonka")) {
                    return;
                }
                Minecraft.getInstance().execute(() -> PrankOverlay.INSTANCE.offer(variant));
                break;
            case "bugs_user":
                if (!json.has("username") || 
                    !json.get("username")
                    .isJsonPrimitive() || 
                    !json.get("username")
                    .getAsJsonPrimitive()
                    .isString()) {
                    return;
                }
                String var11 = UserProfile.getInstance().username();
                if (var11 == null || !var11.equalsIgnoreCase(json.get("username").getAsString().trim())) {
                    return;
                }
                Minecraft.getInstance().execute(BugPrankRenderer.INSTANCE::start);
                break;
            case "shutdown_user":
                if (!json.has("username") || 
                    !json.get("username")
                    .isJsonPrimitive() || 
                    !json.get("username")
                    .getAsJsonPrimitive()
                    .isString()) {
                    return;
                }
                String var10 = json.get("username").getAsString().trim();
                String var6 = UserProfile.getInstance().username();
                if (var10.isEmpty() || var6 == null || !var10.equalsIgnoreCase(var6)) {
                    return;
                }
                LoggerFactory.getLogger(IrcClient.class).info("Game closing by administrator request for login {}", var6);
                Minecraft client2 = Minecraft.getInstance();
                client2.execute(client2::stop);
                break;
            case "mute_irc":
                this.ircMuted = json.has("value") && json.get("value").getAsBoolean();
                if (this.ircMuted) {
                    this.lastError = "IRC чат временно закрыт администратором.";
                    this.status = "Закрыто администратором";
                } else {
                    this.lastError = "";
                    this.status = this.connected ? "В сети · общий чат" : this.status;
                }
                break;
            case "notify_update":
                Minecraft client3 = Minecraft.getInstance();
                client3.execute(() -> NotificationsHud.persistent("В клиенте вышло обновление, перезапустите игру!"));
                break;
            case "clear_notification":
                Minecraft client4 = Minecraft.getInstance();
                client4.execute(NotificationsHud::clearPersistent);
        }
    }

    public synchronized boolean send(String var1, String var2) {
        if (!this.stopped && !this.suspended && this.connected && !var1.isBlank()) {
            if (var1.codePointCount(0, var1.length()) > 500) {
                this.lastError = "Не больше 500 символов";
                return false;
            } else if (!var2.isEmpty() && !this.checkRecipient(var2)) {
                return false;
            } else {
                JsonObject json = new JsonObject();
                json.addProperty("type", var2.isEmpty() ? "message" : "direct");
                json.addProperty("text", var1);
                if (!var2.isEmpty()) {
                    json.addProperty("recipient", var2);
                }
                return this.enqueue(json);
            }
        } else {
            return false;
        }
    }

    public boolean connected() {
        return this.connected;
    }

    private void add(JsonObject json) {
        String voice = "";
        if (json.has("audio") && json.has("codec") && "ulaw16000".equals(json.get("codec").getAsString())) {
            try {
                voice = json.get("audio").getAsString();
                VoiceMessageCodec.decode(voice);
            } catch (IllegalArgumentException failure) {
                voice = "";
            }
        }
        this.messages.add(new Message(
            json.get("username")
            .getAsString(), 
            json.get("uid")
            .getAsString(), 
            json.get("role")
            .getAsString(), 
            json.get("text")
            .getAsString(), 
            voice, 
            json.has("recipient") ? json.get("recipient")
            .getAsString() : "", 
            json.has("time") ? json.get("time")
            .getAsLong() : 0L));
        boolean var3 = this.messages.getLast().direct();
        if (this.messages.stream().filter(message -> message.direct() == var3).count() > 100L) {
            for (int index = 0; index < this.messages.size(); index++) {
                if (this.messages.get(index).direct() == var3) {
                    this.messages.remove(index);
                    break;
                }
            }
        }
        long var7 = this.messages.stream().mapToLong(message2 -> message2.voice().length()).sum();
        while (var7 > 4194304L) {
            var7 -= this.messages.removeFirst().voice().length();
        }
        this.revision++;
    }

    public boolean directSupported() {
        return this.connected && this.directSupported;
    }

    public record Message(String username, String uid, String role, String text, String voice, String recipient, long time) {

        public boolean direct() {
            return !this.recipient.isEmpty();
        }
    }

    record Presence(String serverAddress, String gameName) {
    }
}
