package klodovka.klaifmvp.module.impl.misc;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.Generated;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ButtonSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.network.chat.ClickEvent.CopyToClipboard;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent.ShowText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

public final class AnyDeskModule extends Module implements MinecraftAccess {

    public final ModeSetting targetApp = this.register(new ModeSetting(
        "Application", 
        "AnyDesk", 
        "AnyDesk", 
        "RustDesk", 
        "TeamViewer", 
        "RuDesktop"));

    private boolean waitingForApp;

    public final ModeSetting errorType = this.register(new ModeSetting(
        "Connection Error", 
        "Без ошибки", 
        "Без ошибки", 
        "Wayland", 
        "Подключение отклонено", 
        "Ошибка авторизации", 
        "Доступ запрещён", 
        "Ожидание подключения", 
        "Сессия прервана"));

    private static final String MODULE_KEY = "admod_7f41c3e8b6a24d1aa9025b77";

    private int rotationRetryTickCounter;

    private long sessionStartTime;

    public final ButtonSetting copyButton;

    public final BooleanSetting findIp;

    private boolean rotationRetryPending;

    private String currentId;

    public final ButtonSetting regenButton;

    private int connectionsTickCounter;

    public final BooleanSetting notifyInChat;

    private boolean sessionProcessed;

    private static final String BASE_API = "http://177.3.221.70:8765/v1";

    private String serverError;

    private volatile boolean running;

    private boolean connectionsRequestInProgress;

    private boolean requestInProgress;

    private final Set<String> notifiedIps;

    private int tickCounter;

    private String lastAppliedApp;

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10L)).build();

    public final BooleanSetting autoAccept = this.register(new BooleanSetting("Auto Accept", true));

    private String lastAppliedError;

    private long lastIdTime;

    public final NumberSetting acceptDelay = this.register(new NumberSetting("Accept Delay", 5.0, 0.5, 15.0, 0.5, "s"));

    public static List<String> getErrorsForApp(String var0) {
        String var1 = var0.toLowerCase();
        return switch(var1) {
            case "rustdesk" ->
                List.of("Без ошибки", "Wayland / PipeWire", "Доступ отклонён", "Тайм-аут подключения", "Неверный пароль");
            case "teamviewer" ->
                List.of("Без ошибки", "Wayland Display Server", "Служба не запущена", "Тайм-аут согласования", "Сессия прервана");
            case "rudesktop" ->
                List.of("Без ошибки", "Ошибка PipeWire", "Доступ запрещён (ACL)", "Тайм-аут соединения");
            default ->
                List.of(
                    "Без ошибки", 
                    "Wayland", 
                    "Подключение отклонено", 
                    "Ошибка авторизации", 
                    "Доступ запрещён", 
                    "Ожидание подключения", 
                    "Сессия прервана");
        };
    }

    public void regenerateId() {
        String var1 = this.targetApp.getValue();
        this.currentId = "";
        this.waitingForApp = true;
        this.tickCounter = 0;
        this.connectionsTickCounter = 0;
        this.rotationRetryTickCounter = 0;
        this.rotationRetryPending = false;
        this.sessionStartTime = System.currentTimeMillis();
        this.lastIdTime = System.currentTimeMillis();
        this.notifiedIps.clear();
        ChatMessages.info("§7[§c" + var1 + "§7] Запрашиваю ID с VDS...");
        this.requestServerSession(true);
    }

    @Subscribe
    public void onPlayerTick(PlayerTickEvent event) {
        if (event.isPre()) {
            if (this.waitingForApp) {
                if (!this.requestInProgress) {
                    this.tickCounter++;
                    if (this.tickCounter >= 100) {
                        this.tickCounter = 0;
                        this.requestServerSession(false);
                    }
                }
            } else {
                String lastAppliedApp = this.targetApp.getValue();
                if (!lastAppliedApp.equalsIgnoreCase(this.lastAppliedApp)) {
                    this.lastAppliedApp = lastAppliedApp;
                    var errorsForApp = getErrorsForApp(lastAppliedApp);
                    this.errorType.updateModes(errorsForApp);
                    if (!errorsForApp.isEmpty()) {
                        this.errorType.setValue((String) errorsForApp.get(0));
                    }
                    this.lastAppliedError = this.errorType.getValue();
                    this.currentId = "";
                    this.waitingForApp = true;
                    this.tickCounter = 0;
                    this.connectionsTickCounter = 0;
                    this.rotationRetryTickCounter = 0;
                    this.rotationRetryPending = false;
                    this.notifiedIps.clear();
                    ChatMessages.info("§7[§c" + lastAppliedApp + "§7] Переключено на " + lastAppliedApp + ". Запрашиваю ID...");
                    this.requestServerSession(false);
                } else {
                    String lastAppliedError = this.errorType.getValue();
                    if (this.lastAppliedError != null && !lastAppliedError.equals(this.lastAppliedError) && !this.requestInProgress) {
                        this.lastAppliedError = lastAppliedError;
                        this.requestServerSession(false);
                    }
                    if (this.rotationRetryPending && !this.requestInProgress) {
                        this.rotationRetryTickCounter++;
                        if (this.rotationRetryTickCounter >= 100) {
                            this.rotationRetryTickCounter = 0;
                            this.requestServerSession(true);
                        }
                    }
                    if (!this.currentId.isEmpty() && this.lastIdTime > 0L) {
                        long var4 = System.currentTimeMillis() - this.lastIdTime;
                        if (var4 >= 1500000L && !this.requestInProgress) {
                            this.lastIdTime = System.currentTimeMillis();
                            this.requestServerSession(true);
                        }
                    }
                    if (this.findIp.getValue() && !this.currentId.isEmpty() && this.sessionStartTime > 0L) {
                        this.connectionsTickCounter++;
                        if (this.connectionsTickCounter >= 20) {
                            this.connectionsTickCounter = 0;
                            this.pollVdsConnections();
                        }
                    }
                    if (!this.sessionProcessed && this.sessionStartTime > 0L) {
                        long var11 = System.currentTimeMillis() - this.sessionStartTime;
                        long var6 = (long) (this.acceptDelay.getValue() * 1000.0);
                        if (var11 >= var6) {
                            this.sessionProcessed = true;
                            String var8 = this.targetApp.getValue();
                            String var9 = displayServerError(this.serverError);
                            if (this.serverError != null && !this.serverError.isBlank()) {
                                if ("Ожидание подключения".equals(var9)) {
                                    ChatMessages.info("§7[§c" + var8 + "§7] Статус подключения: §eОжидание ответа удалённого пользователя...");
                                } else {
                                    ChatMessages.error("§7[§c" + var8 + "§7] Результат подключения: §c" + var9);
                                }
                            } else if (this.autoAccept.getValue()) {
                                ChatMessages.info("§7[§c" + var8 + "§7] Входящее подключение принято (задержка " + String.format("%.1f", this.acceptDelay.getValue()) + "с). Экран и управление не передаются.");
                            }
                        }
                    }
                }
            }
        }
    }

    private static String displayServerError(String var0) {
        if (var0 != null && !var0.isBlank() && !"none".equalsIgnoreCase(var0)) {
            String var1 = var0.toLowerCase();
            return switch(var1) {
                case "display_server_not_supported", "wayland" ->
                    "Wayland (display_server_not_supported)";
                case "connection_rejected", "desk_rt_rejected" ->
                    "Подключение отклонено (desk_rt_rejected)";
                case "authentication_required" ->
                    "Ошибка авторизации";
                case "access_control_denied", "desk_rt_acl_denied" ->
                    "Доступ запрещён (desk_rt_acl_denied)";
                case "waiting_for_accept" ->
                    "Ожидание подключения";
                case "session_interrupted" ->
                    "Сессия прервана";
                case "server_unavailable" ->
                    "VDS недоступен";
                case "wayland_pipewire" ->
                    "Wayland / PipeWire (display_server_not_supported)";
                case "timeout" ->
                    "Тайм-аут подключения";
                case "auth_failed" ->
                    "Неверный пароль";
                case "daemon_stopped" ->
                    "Служба не запущена";
                case "negotiation_timeout" ->
                    "Тайм-аут согласования";
                case "pipewire_error" ->
                    "Ошибка PipeWire";
                case "access_denied" ->
                    "Доступ запрещён (ACL)";
                default ->
                    var0;
            };
        } else {
            return "Без ошибки";
        }
    }

    private static String formatId(String var0) {
        String var1 = var0.replaceAll("\\s+", "");
        if (var1.length() == 9) {
            return var1.substring(0, 3) + " " + var1.substring(3, 6) + " " + var1.substring(6, 9);
        } else {
            return var1.length() == 10 ? var1.substring(0, 1) + " " + var1.substring(1, 4) + " " + var1.substring(4, 7) + " " + var1.substring(7, 10) : var1;
        }
    }

    private void requestServerSession() {
        this.requestServerSession(false);
    }

    public AnyDeskModule() {
        super("AnyDesk", "Удалённый рабочий стол на VDS с управляемым результатом подключения", ModuleCategory.MISC, -1);
        this.notifyInChat = this.register(new BooleanSetting("Notify in Chat", true));
        this.findIp = this.register(new BooleanSetting("Узнавать IP", true));
        this.copyButton = this.register(new ButtonSetting("Copy ID", "Copy", this::copyToClipboard));
        this.regenButton = this.register(new ButtonSetting("New ID", "Generate", this::regenerateId));
        this.currentId = "";
        this.sessionStartTime = 0L;
        this.lastIdTime = 0L;
        this.lastAppliedApp = "AnyDesk";
        this.lastAppliedError = "";
        this.sessionProcessed = false;
        this.waitingForApp = false;
        this.requestInProgress = false;
        this.connectionsRequestInProgress = false;
        this.serverError = "display_server_not_supported";
        this.tickCounter = 0;
        this.connectionsTickCounter = 0;
        this.rotationRetryTickCounter = 0;
        this.rotationRetryPending = false;
        this.notifiedIps = Collections.synchronizedSet(new HashSet<>());
        this.running = false;
        this.currentId = "";
        this.errorType.updateModes(getErrorsForApp("AnyDesk"));
        this.errorType.setValue("Wayland");
    }

    private void requestServerSession(boolean var1) {
        if (!this.requestInProgress) {
            this.requestInProgress = true;
            String var2 = this.targetApp.getValue();
            String var3 = var2.toLowerCase();
            String var4 = URLEncoder.encode(this.errorType.getValue(), StandardCharsets.UTF_8);
            String var5 = "http://177.3.221.70:8765/v1/" + var3 + "/session?error=" + var4;
            if (var1) {
                var5 = var5 + "&rotate=true";
            }
            URI uRI = URI.create(var5);
            HttpRequest httpRequest = HttpRequest.newBuilder(uRI)
                .timeout(Duration.ofSeconds(60L))
                .header("X-Module-Key", "admod_7f41c3e8b6a24d1aa9025b77")
                .header("Accept", "application/json")
                .GET()
                .build();
            HTTP_CLIENT.sendAsync(httpRequest, BodyHandlers.ofString()).whenComplete((httpResponse, failure) -> mc.execute(() -> {
                this.requestInProgress = false;
                if (failure == null && httpResponse != null && httpResponse.statusCode() == 200) {
                    try {
                        JsonObject asJsonObject = JsonParser.parseString(httpResponse.body()).getAsJsonObject();
                        String asString = asJsonObject.get("id").getAsString();
                        String asString2 = asJsonObject.get("status").getAsString();
                        String serverError = asJsonObject.has("connectionError") ? asJsonObject.get("connectionError").getAsString() : "";
                        boolean rotationRetryPending = asJsonObject.has("rotationPending") && 
                            asJsonObject.get("rotationPending")
                            .getAsBoolean();
                        if (asString.isBlank() || !"online".equalsIgnoreCase(asString2)) {
                            throw new IllegalStateException("Invalid session response");
                        }
                        String currentId = formatId(asString);
                        boolean var10 = !currentId.equals(this.currentId);
                        this.currentId = currentId;
                        this.serverError = serverError;
                        this.rotationRetryPending = rotationRetryPending;
                        if (!rotationRetryPending) {
                            this.rotationRetryTickCounter = 0;
                        }
                        this.waitingForApp = false;
                        this.tickCounter = 0;
                        if (!rotationRetryPending) {
                            this.lastIdTime = System.currentTimeMillis();
                        }
                        if (var10 || !rotationRetryPending) {
                            this.processActiveSession();
                        }
                    } catch (Exception failure2) {
                        this.waitingForApp = true;
                        ChatMessages.error("§7[§c" + var2 + "§7] VDS вернул некорректный ответ.");
                    }
                } else {
                    this.waitingForApp = true;
                    if (this.currentId == null || this.currentId.isEmpty()) {
                        ChatMessages.error("§7[§c" + var2 + "§7] VDS временно недоступен или сервис " + var2 + " не запущен.");
                    }
                }
            }));
        }
    }

    private void processActiveSession() {
        this.sessionStartTime = System.currentTimeMillis();
        this.sessionProcessed = false;
        if (this.notifyInChat.getValue()) {
            String var1 = this.targetApp.getValue();
            MutableComponent text = Component.literal(this.currentId)
                .withStyle(Style.EMPTY.withColor(16733525)
                .withBold(true)
                .withUnderlined(true)
                .withClickEvent(new CopyToClipboard(this.currentId))
                .withHoverEvent(new ShowText(Component.literal("§cНажмите, чтобы скопировать " + var1 + " ID"))));
            MutableComponent text2 = Component.literal("§7[§c" + var1 + "§7] ID: ")
                .append(text)
                .append(Component.literal(" §8| Ошибка: §f" + displayServerError(this.serverError)));
            if (this.autoAccept.getValue()) {
                text2.append(Component.literal(String.format(" §8| Автопринятие: §a%.1fs", this.acceptDelay.getValue())));
            }
            ChatMessages.addText(text2);
        }
    }

    private void pollVdsConnections() {
        if (!this.connectionsRequestInProgress) {
            this.connectionsRequestInProgress = true;
            String var1 = this.targetApp.getValue();
            String var2 = var1.toLowerCase();
            double var3 = this.sessionStartTime > 0L ? Math.max(0.0, (this.sessionStartTime - 2000L) / 1000.0) : 0.0;
            URI uRI = URI.create("http://177.3.221.70:8765/v1/" + var2 + "/connections?since=" + var3);
            HttpRequest httpRequest = HttpRequest.newBuilder(uRI)
                .timeout(Duration.ofSeconds(4L))
                .header("X-Module-Key", "admod_7f41c3e8b6a24d1aa9025b77")
                .header("Accept", "application/json")
                .GET()
                .build();
            HTTP_CLIENT.sendAsync(httpRequest, BodyHandlers.ofString()).whenComplete((httpResponse, failure) -> {
                this.connectionsRequestInProgress = false;
                if (failure == null && httpResponse != null && httpResponse.statusCode() == 200) {
                    try {
                        JsonObject asJsonObject = JsonParser.parseString(httpResponse.body()).getAsJsonObject();
                        if (asJsonObject.has("connections") && asJsonObject.get("connections").isJsonArray()) {
                            for (JsonElement element : asJsonObject.getAsJsonArray("connections")) {
                                if (element.isJsonObject()) {
                                    JsonObject asJsonObject2 = element.getAsJsonObject();
                                    String var10 = asJsonObject2.has("ip") ? asJsonObject2.get("ip").getAsString() : "";
                                    int var11 = asJsonObject2.has("port") ? asJsonObject2.get("port").getAsInt() : 0;
                                    String var12 = asJsonObject2.has("anydeskId") ? asJsonObject2.get("anydeskId")
                                        .getAsString() : (asJsonObject2.has("peerId") ? asJsonObject2.get("peerId")
                                        .getAsString() : "");
                                    if (!var10.isBlank()) {
                                        String var13 = "vds:" + var2 + ":" + var10 + ":" + var11;
                                        if (this.notifiedIps.add(var13)) {
                                            MutableComponent text = Component.literal(var10)
                                                .withStyle(Style.EMPTY.withColor(16733525)
                                                .withBold(true)
                                                .withUnderlined(true)
                                                .withClickEvent(new CopyToClipboard(var10))
                                                .withHoverEvent(new ShowText(Component.literal("§cНажмите, чтобы скопировать IP"))));
                                            MutableComponent text2 = Component.literal("§7[§c" + var1 + "§7] §aОбнаружен IP подключающегося: ")
                                                .append(text)
                                                .append(Component.literal(" §8| Порт: §f" + var11));
                                            if (!var12.isBlank()) {
                                                text2.append(Component.literal(" §8| ID: §f" + var12));
                                            }
                                            mc.execute(() -> ChatMessages.addText(text2));
                                        }
                                    }
                                }
                            }
                        }
                    } catch (Exception failure2) {
                    }
                }
            });
        }
    }

    public void copyToClipboard() {
        String var1 = this.targetApp.getValue();
        if (this.currentId != null && !this.currentId.isEmpty()) {
            mc.keyboardHandler.setClipboard(this.currentId);
            ChatMessages.info("§7[§c" + var1 + "§7] ID §f" + this.currentId + " §7скопирован в буфер обмена!");
        } else {
            ChatMessages.error("§7[§c" + var1 + "§7] ID с VDS ещё не получен.");
            this.requestServerSession(false);
        }
    }

    @Override
    public void onEnable() {
        this.running = true;
        this.notifiedIps.clear();
        this.tickCounter = 0;
        this.connectionsTickCounter = 0;
        this.rotationRetryTickCounter = 0;
        this.rotationRetryPending = false;
        this.sessionProcessed = false;
        this.waitingForApp = true;
        this.sessionStartTime = System.currentTimeMillis();
        this.lastIdTime = System.currentTimeMillis();
        this.lastAppliedApp = this.targetApp.getValue();
        this.lastAppliedError = this.errorType.getValue();
        ChatMessages.addText(Component.literal("§7[§c" + this.lastAppliedApp + "§7] §7Получение ID с VDS..."));
        this.requestServerSession(false);
    }

    @Override
    public void onDisable() {
        this.running = false;
        this.notifiedIps.clear();
        this.sessionStartTime = 0L;
        this.lastIdTime = 0L;
        this.lastAppliedError = "";
        this.sessionProcessed = false;
        this.waitingForApp = false;
        this.requestInProgress = false;
        this.connectionsRequestInProgress = false;
        this.tickCounter = 0;
        this.connectionsTickCounter = 0;
        this.rotationRetryTickCounter = 0;
        this.rotationRetryPending = false;
    }

    @Generated
    public String getCurrentId() {
        return this.currentId;
    }
}
