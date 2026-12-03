package klodovka.klaifmvp.config.cloud;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpRequest.Builder;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.cert.CertificateFactory;
import java.time.Duration;
import java.util.Locale;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLException;
import javax.net.ssl.TrustManagerFactory;
import klodovka.klaifmvp.config.ConfigFiles;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.profile.UserProfile;
import klodovka.klaifmvp.setting.Setting;
import klodovka.klaifmvp.setting.StringSetting;
import net.minecraft.client.Minecraft;

public final class CloudConfigClient {

    private static final URI ENDPOINT = URI.create("https://177.3.221.70:8769/v1/configs");

    private static final int MAX_BYTES = 262144;

    private static final Gson GSON = new Gson();

    private static HttpClient http;

    private static final AtomicBoolean BUSY = new AtomicBoolean();

    private static JsonObject sharedCodes;

    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(var0 -> {
        Thread var1 = new Thread(var0, "Daamky cloud configs");
        var1.setDaemon(true);
        return var1;
    });

    public static void share(String var0, Consumer<String> consumer) {
        share(var0, null, consumer);
    }

    public static void shareCurrent(Consumer<String> consumer) {
        share("current", ModuleManager.INSTANCE.snapshotConfiguration(), consumer);
    }

    private static JsonObject request(Builder builder) throws Exception {
        HttpRequest httpRequest = builder.timeout(Duration.ofSeconds(15L)).build();
        HttpResponse httpResponse = http().send(httpRequest, BodyHandlers.ofInputStream());
        JsonObject json;
        try (InputStream inputStream = (InputStream) httpResponse.body()) {
            byte[] nBytes = inputStream.readNBytes(266241);
            if (nBytes.length > 266240) {
                throw new IOException("Слишком большой ответ облака");
            }
            JsonObject asJsonObject = JsonParser.parseString(new String(nBytes, StandardCharsets.UTF_8)).getAsJsonObject();
            if (httpResponse.statusCode() != 200) {
                throw new IOException(asJsonObject.has("error") ? asJsonObject.get("error")
                    .getAsString() : "Ошибка облака " + httpResponse.statusCode());
            }
            json = asJsonObject;
        }
        return json;
    }

    public static boolean validCode(String var0) {
        return var0 != null && var0.matches("daamky_[0-9a-f]{8}_[0-9a-f]{8}");
    }

    static JsonObject publicConfig(JsonObject json) throws IOException {
        if (json != null && json.has("features") && json.get("features").isJsonObject()) {
            JsonObject json2 = new JsonObject();
            json2.addProperty("clientFeatureSchema", json.has("clientFeatureSchema") ? json.get("clientFeatureSchema").getAsInt() : 0);
            JsonObject json3 = json.getAsJsonObject("features").deepCopy();
            if (!json3.isEmpty() && json3.size() <= 512) {
                for (Entry entry : json3.entrySet()) {
                    if (!((JsonElement) entry.getValue()).isJsonObject()) {
                        throw new IOException("Некорректный модуль");
                    }
                    JsonObject asJsonObject = ((JsonElement) entry.getValue()).getAsJsonObject();
                    if (asJsonObject.has("settings") && !asJsonObject.get("settings").isJsonObject()) {
                        throw new IOException("Некорректные настройки");
                    }
                }
                for (Module module : ModuleManager.INSTANCE.getFeatures()) {
                    JsonObject asJsonObject2 = json3.getAsJsonObject(module.getName());
                    if (asJsonObject2 != null && asJsonObject2.has("settings")) {
                        JsonObject asJsonObject3 = asJsonObject2.getAsJsonObject("settings");
                        for (Setting setting : module.getSettings()) {
                            if (setting instanceof StringSetting stringSetting && stringSetting.isSecret()) {
                                asJsonObject3.remove(setting.getConfigKey());
                            }
                        }
                    }
                }
                json2.add("features", json3);
                if (GSON.toJson(json2).getBytes(StandardCharsets.UTF_8).length > 262144) {
                    throw new IOException("Конфиг больше 256 КиБ");
                } else {
                    return json2;
                }
            } else {
                throw new IOException("Некорректный список модулей");
            }
        } else {
            throw new IOException("Некорректный конфиг");
        }
    }

    private static String account() {
        return UserProfile.getInstance().uid() + ":" + UserProfile.getInstance().username();
    }

    public static boolean busy() {
        return BUSY.get();
    }

    private static void share(String var0, JsonObject json, Consumer<String> consumer) {
        if (!validName(var0)) {
            consumer.accept("Имя: 1–32 символа, латиница, цифры, _ или -");
        } else if (!BUSY.compareAndSet(false, true)) {
            consumer.accept("Запрос к облаку уже выполняется");
        } else {
            String var3 = UserProfile.getInstance().username().replaceAll("[^\\p{L}\\p{N}_.-]", "_");
            if (var3.isEmpty()) {
                var3 = "Unknown";
            }
            if (var3.length() > 32) {
                var3 = var3.substring(0, 32);
            }
            String var4 = var3;
            String var5 = account();
            CompletableFuture.<String>supplyAsync(() -> {
                try {
                    JsonObject json2 = json != null ? json : ConfigFiles.read(ConfigFiles.resolve("configs").resolve(var0 + ".json"));
                    if (json2 == null) {
                        throw new IOException("Сначала сохраните конфиг «" + var0 + "»");
                    } else {
                        JsonObject json3 = new JsonObject();
                        json3.addProperty("name", var0);
                        json3.addProperty("author", var4);
                        json3.add("config", publicConfig(json2));
                        byte[] bytes = GSON.toJson(json3).getBytes(StandardCharsets.UTF_8);
                        if (bytes.length > 262144) {
                            throw new IOException("Конфиг больше 256 КиБ");
                        } else {
                            JsonObject json4 = request(HttpRequest.newBuilder(ENDPOINT)
                                .header("Authorization", "Bearer " + credential(var5))
                                .header("Content-Type", "application/json")
                                .POST(BodyPublishers.ofByteArray(bytes)));
                            String asString = json4.get("code").getAsString();
                            if (!validCode(asString)) {
                                throw new IOException("Облако вернуло некорректный код");
                            } else {
                                return asString;
                            }
                        }
                    }
                } catch (Exception failure) {
                    throw new CompletionException(failure);
                }
            }, WORKER).whenComplete((var3x, failure2) -> Minecraft.getInstance().execute(() -> {
                BUSY.set(false);
                if (failure2 != null) {
                    consumer.accept(error(failure2));
                } else {
                    codes().addProperty(var5 + "/" + var0, var3x);
                    ConfigFiles.write(ConfigFiles.resolve("cloud-configs.json"), codes());
                    Minecraft.getInstance().keyboardHandler.setClipboard(var3x);
                    consumer.accept("Код скопирован: " + var3x);
                }
            }));
        }
    }

    private static JsonObject codes() {
        if (sharedCodes == null) {
            sharedCodes = ConfigFiles.read(ConfigFiles.resolve("cloud-configs.json"));
            if (sharedCodes == null) {
                sharedCodes = new JsonObject();
            }
        }
        return sharedCodes;
    }

    private static HttpClient http() throws Exception {
        if (http != null) {
            return http;
        } else {
            KeyStore keyStore = KeyStore.getInstance(KeyStore.getDefaultType());
            keyStore.load(null);
            try (InputStream resourceAsStream = CloudConfigClient.class.getResourceAsStream("/assets/daamky/cloud/config-service.crt")) {
                if (resourceAsStream == null) {
                    throw new IOException("Отсутствует сертификат облака");
                }
                keyStore.setCertificateEntry("daamky-cloud", CertificateFactory.getInstance("X.509").generateCertificate(resourceAsStream));
            }
            TrustManagerFactory trustManagerFactory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            trustManagerFactory.init(keyStore);
            SSLContext sSLContext = SSLContext.getInstance("TLS");
            sSLContext.init(null, trustManagerFactory.getTrustManagers(), null);
            return http = HttpClient.newBuilder()
                .sslContext(sSLContext)
                .connectTimeout(Duration.ofSeconds(8L))
                .followRedirects(Redirect.NEVER)
                .build();
        }
    }

    private CloudConfigClient() {
    }

    private static String error(Throwable failure) {
        while (failure instanceof CompletionException && failure.getCause() != null) {
            failure = failure.getCause();
        }
        return failure instanceof IOException && 
            failure.getMessage() != null && 
            !(failure instanceof ConnectException) && 
            !(failure instanceof SSLException) && 
            !(failure instanceof HttpTimeoutException) ? failure.getMessage() : "Облако недоступно. Проверьте подключение и повторите попытку";
    }

    public static boolean validName(String var0) {
        return var0 != null && var0.matches("[A-Za-z0-9_-]{1,32}");
    }

    private static String credential(String var0) throws Exception {
        return CloudConfigCredential.credential(ConfigFiles.resolve("cloud-config.key"), var0);
    }

    public static String sharedCode(String var0) {
        JsonObject json = codes();
        String var2 = account() + "/" + var0;
        return json.has(var2) && json.get(var2).isJsonPrimitive() ? json.get(var2).getAsString() : "";
    }

    public static void setup(String var0, Consumer<String> consumer) {
        String var3 = var0 == null ? "" : var0.trim().toLowerCase(Locale.ROOT);
        if (!validCode(var3)) {
            consumer.accept("Неверный код. Пример: daamky_38fa91b2_a9a91b23");
        } else if (!BUSY.compareAndSet(false, true)) {
            consumer.accept("Запрос к облаку уже выполняется");
        } else {
            CompletableFuture.<JsonObject>supplyAsync(() -> {
                try {
                    return request(HttpRequest.newBuilder(URI.create(ENDPOINT + "/" + var3)).GET());
                } catch (Exception failure) {
                    throw new CompletionException(failure);
                }
            }, WORKER).whenComplete((json, failure2) -> Minecraft.getInstance().execute(() -> {
                BUSY.set(false);
                if (failure2 != null) {
                    consumer.accept(error(failure2));
                } else {
                    try {
                        JsonObject json2 = publicConfig(json.getAsJsonObject("config"));
                        String var5 = "cloud_" + var3.substring("daamky_".length());
                        if (!ConfigFiles.write(ConfigFiles.resolve("configs")
                            .resolve(var5 + ".json"), json2) || 
                            !ModuleManager.INSTANCE.loadConfig(var5)) {
                            throw new IOException("Не удалось сохранить или загрузить конфиг");
                        }
                        consumer.accept("Загружен «" + json.get("name").getAsString() + "» · автор " + json.get("author").getAsString());
                    } catch (Exception failure3) {
                        consumer.accept(error(failure3));
                    }
                }
            }));
        }
    }
}
