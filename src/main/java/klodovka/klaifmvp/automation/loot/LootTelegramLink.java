package klodovka.klaifmvp.automation.loot;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpRequest.Builder;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermission;
import java.time.Duration;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Properties;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import klodovka.klaifmvp.config.ConfigFiles;
import net.fabricmc.loader.api.FabricLoader;

public final class LootTelegramLink implements AutoCloseable {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5L);

    private volatile Credentials credentials;

    private static final String TOKEN_ENV = "DAAMKY_TELEGRAM_BOT_TOKEN";

    private final AtomicReference<LinkStatus> status = new AtomicReference<>(LinkStatus.UNCONFIGURED);

    private final Path secretFile;

    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(8L);

    private volatile boolean closed;

    private final HttpClient httpClient;

    private static final String CHAT_ENV = "DAAMKY_TELEGRAM_CHAT_ID";

    private final ExecutorService executor;

    private static void migrateLegacySecret(Path path, Path path2) {
        if (!Files.isRegularFile(path2) && path != null) {
            Path path3 = path.resolve("daamky-secrets").resolve("autowarden-telegram.properties");
            if (!path3.equals(path2) && Files.isRegularFile(path3)) {
                try {
                    Files.createDirectories(path2.getParent());
                    Files.copy(path3, path2, StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException failure) {
                }
            }
        }
    }

    public CompletableFuture<Boolean> send(String var1) {
        if (!this.closed && var1 != null && !var1.isBlank()) {
            Credentials credentials = this.credentials;
            if (credentials != null && this.isLinked()) {
                String var3 = "chat_id=" + encode(credentials.chatId()) + "&disable_web_page_preview=true&text=" + encode(var1);
                HttpRequest httpRequest = this.request("sendMessage", var3);
                return this.httpClient.sendAsync(httpRequest, BodyHandlers.discarding())
                    .orTimeout(REQUEST_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS)
                    .handle((httpResponse, failure) -> failure == null && 
                    httpResponse.statusCode() >= 200 && 
                    httpResponse.statusCode() < 300);
            } else {
                return CompletableFuture.completedFuture(false);
            }
        } else {
            return CompletableFuture.completedFuture(false);
        }
    }

    private static boolean validChat(String var0) {
        return var0.length() <= 32 && var0.matches("-?[0-9]{1,24}");
    }

    private Credentials loadCredentials() {
        String var1 = trimToNull(System.getenv("DAAMKY_TELEGRAM_BOT_TOKEN"));
        String chatId = trimToNull(System.getenv("DAAMKY_TELEGRAM_CHAT_ID"));
        if (var1 == null) {
            var1 = trimToNull(System.getProperty("daamky.telegram.botToken"));
        }
        if (chatId == null) {
            chatId = trimToNull(System.getProperty("daamky.telegram.chatId"));
        }
        if (var1 == null || chatId == null) {
            this.ensureSecretTemplate();
            Properties properties = new Properties();
            if (Files.isRegularFile(this.secretFile)) {
                try (InputStream inputStream = Files.newInputStream(this.secretFile)) {
                    properties.load(inputStream);
                    var1 = trimToNull(properties.getProperty("botToken"));
                    chatId = trimToNull(properties.getProperty("chatId"));
                } catch (IOException failure) {
                    return null;
                }
            }
        }
        return var1 != null && chatId != null && validToken(var1) && validChat(chatId) ? new Credentials(var1.toCharArray(), chatId) : null;
    }

    private static String encode(String var0) {
        return URLEncoder.encode(var0, StandardCharsets.UTF_8);
    }

    public boolean isLinked() {
        return this.status() == LinkStatus.LINKED;
    }

    // $VF: Removed empty exception range
    private static Path resolveSecretFile(Path path) {
        try {
            Path path2 = ConfigFiles.resolve("secrets/autowarden-telegram.properties");
            migrateLegacySecret(path, path2);
            return path2;
        } catch (Throwable failure) {
            return path.resolve("daamky-secrets").resolve("autowarden-telegram.properties");
        }
    }

    public Path secretFile() {
        return this.secretFile;
    }

    private static boolean validToken(String var0) {
        return var0.length() >= 20 && var0.length() <= 256 && var0.matches("[0-9]{5,}:[A-Za-z0-9_-]{20,}");
    }

    // $VF: Removed empty exception range
    private static Path resolveGameDir() {
        try {
            return FabricLoader.getInstance().getGameDir();
        } catch (Throwable failure) {
            return Path.of(".");
        }
    }

    public LinkStatus status() {
        return this.status.get();
    }

    public CompletableFuture<LinkStatus> reloadAndVerify() {
        if (this.closed) {
            return CompletableFuture.completedFuture(LinkStatus.CLOSED);
        } else {
            this.status.set(LinkStatus.CHECKING);
            return CompletableFuture.supplyAsync(this::loadCredentials, this.executor).thenCompose(credentials -> {
                if (credentials == null) {
                    this.status.set(LinkStatus.UNCONFIGURED);
                    return CompletableFuture.completedFuture(LinkStatus.UNCONFIGURED);
                } else {
                    this.replaceCredentials(credentials);
                    HttpRequest httpRequest = this.request("getMe", "");
                    return this.httpClient.sendAsync(httpRequest, BodyHandlers.discarding())
                        .orTimeout(REQUEST_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS)
                        .handle((httpResponse, failure) -> {
                        LinkStatus linkStatus = failure == null && 
                            httpResponse.statusCode() >= 200 && 
                            httpResponse.statusCode() < 300 ? LinkStatus.LINKED : LinkStatus.ERROR;
                        this.status.set(linkStatus);
                        return linkStatus;
                    });
                }
            }).exceptionally(failure2 -> {
                this.status.set(LinkStatus.ERROR);
                return LinkStatus.ERROR;
            });
        }
    }

    public LootTelegramLink(Path path) {
        this.secretFile = resolveSecretFile(path);
        this.executor = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "daamky-autowarden-telegram");
            thread.setDaemon(true);
            return thread;
        });
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(CONNECT_TIMEOUT)
            .executor(this.executor)
            .followRedirects(Redirect.NEVER)
            .build();
    }

    private static void setOwnerOnlyPermissions(Path path) throws IOException {
        var enumSet = EnumSet.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE);
        Files.setPosixFilePermissions(path, enumSet);
    }

    private HttpRequest request(String var1, String var2) {
        Credentials credentials = this.credentials;
        if (credentials == null) {
            throw new IllegalStateException("Telegram credentials are not loaded");
        } else {
            String var4 = new String(credentials.token());
            URI uRI = URI.create("https://api.telegram.org/bot" + var4 + "/" + var1);
            Builder builder = HttpRequest.newBuilder(uRI).timeout(REQUEST_TIMEOUT).header("Accept", "application/json");
            return var2.isEmpty() ? builder.GET()
                .build() : builder.header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                .POST(BodyPublishers.ofString(var2))
                .build();
        }
    }

    public String configurationHint() {
        return "Set DAAMKY_TELEGRAM_BOT_TOKEN and DAAMKY_TELEGRAM_CHAT_ID, or fill " + this.secretFile.toAbsolutePath();
    }

    private static String trimToNull(String var0) {
        if (var0 == null) {
            return null;
        } else {
            String var1 = var0.trim();
            return var1.isEmpty() ? null : var1;
        }
    }

    @Override
    public void close() {
        this.closed = true;
        Credentials credentials = this.credentials;
        this.credentials = null;
        if (credentials != null) {
            credentials.clear();
        }
        this.status.set(LinkStatus.CLOSED);
        this.executor.shutdownNow();
    }

    private void ensureSecretTemplate() {
        if (!Files.exists(this.secretFile)) {
            try {
                Files.createDirectories(this.secretFile.getParent());
                Files.writeString(this.secretFile, "# Auto Warden Telegram secrets. Keep this file private.\nbotToken=\nchatId=\n", StandardCharsets.UTF_8);
                setOwnerOnlyPermissions(this.secretFile);
            } catch (UnsupportedOperationException | IOException failure) {
            }
        }
    }

    private void replaceCredentials(Credentials credentials) {
        Credentials credentials2 = this.credentials;
        this.credentials = credentials;
        if (credentials2 != null) {
            credentials2.clear();
        }
    }

    public LootTelegramLink() {
        this(resolveGameDir());
    }

    record Credentials(char[] token, String chatId) {

        Credentials(char[] token, String chatId) {
            token = Arrays.copyOf(token, token.length);
            this.token = token;
            this.chatId = chatId;
        }

        private void clear() {
            Arrays.fill(this.token, '\u0000');
        }
    }

    public static enum LinkStatus {

        UNCONFIGURED, CHECKING, LINKED, ERROR, CLOSED
    }
}
