package klodovka.klaifmvp.music;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.ProcessBuilder.Redirect;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import klodovka.klaifmvp.config.ConfigFiles;
import net.fabricmc.loader.api.FabricLoader;

public final class SpotifyLyricsClient implements AutoCloseable {

    private int failures;

    private volatile boolean closed;

    private volatile String source;

    private volatile long lastMessage;

    private long artworkRetryAt;

    private volatile String status;

    private final ScheduledExecutorService watchdog;

    private final TrackIdentity identity;

    private volatile boolean fetching;

    private final Path localDirectory;

    private Process process;

    private final HttpClient http;

    private Path script;

    private String artworkAttemptKey;

    private final ExecutorService fetcher;

    private volatile String coverKey;

    private final boolean lyricsEnabled;

    private volatile long nextLookup;

    private volatile TimedLyrics timeline;

    private volatile String lyricKey;

    private final ExecutorService reader;

    private volatile Playback playback;

    private final ExecutorService artworkFetcher;

    private final boolean artworkEnabled;

    private volatile boolean artworkFetching;

    private volatile boolean timingAvailable;

    private volatile String cover = "";

    private final Map<String, Cached> cache;

    private HttpResponse<String> getPath(String var1, String var2) throws IOException, InterruptedException {
        HttpRequest httpRequest = HttpRequest.newBuilder(URI.create("https://lrclib.net/api/" + var1 + "?" + var2))
            .timeout(Duration.ofSeconds(12L))
            .header("User-Agent", "Daamky-LyricsWorld/1.0")
            .GET()
            .build();
        return this.http.send(httpRequest, BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private Path localFile(String var1) {
        String var2 = UUID.nameUUIDFromBytes(var1.getBytes(StandardCharsets.UTF_8)) + ".txt";
        Path path = this.localDirectory.resolve(var2);
        Path path2 = FabricLoader.getInstance().getConfigDir().resolve("blade/lyrics").resolve(var2);
        if (!Files.exists(path) && Files.isRegularFile(path2)) {
            try {
                Files.createDirectories(this.localDirectory);
                Files.copy(path2, path);
            } catch (IOException failure) {
            }
        }
        return path;
    }

    public void importLyrics(String var1) {
        Playback playback = this.playback;
        if (playback == null) {
            this.status = "Play a track before importing lyrics";
        } else {
            this.fetcher.submit(() -> {
                try {
                    String var3 = var1.strip();
                    String var4 = var3.replace("\"", "");
                    if (!var3.contains("\n") && (var4.endsWith(".lrc") || var4.endsWith(".txt"))) {
                        Path path = Path.of(var4);
                        if (Files.size(path) > 500000L) {
                            throw new IOException();
                        }
                        var3 = Files.readString(path);
                    }
                    if (var3.length() > 500000) {
                        throw new IOException();
                    }
                    TimedLyrics timedLyrics = TimedLyrics.parse(var3, playback.duration());
                    if (timedLyrics.words().isEmpty()) {
                        timedLyrics = TimedLyrics.plain(var3, playback.duration());
                    }
                    if (timedLyrics.words().isEmpty()) {
                        this.status = "Import needs LRC, or text with a known track duration";
                        return;
                    }
                    Files.createDirectories(this.localDirectory);
                    Files.writeString(this.localFile(playback.key()), var3);
                    this.cache.remove(playback.key());
                    this.publish(playback.key(), timedLyrics);
                } catch (Exception failure) {
                    this.status = "Cannot import lyrics: copy text or a readable LRC/TXT path";
                }
            });
        }
    }

    private static String field(JsonObject json, String var1) {
        return json.has(var1) && !json.get(var1).isJsonNull() ? json.get(var1).getAsString() : "";
    }

    private void control(String var1, long var2) {
        if (Set.of("toggle", "next", "previous", "seek").contains(var1) && !this.closed) {
            String var4 = this.source;
            this.fetcher.submit(() -> {
                Path path = this.script;
                if (path != null && Files.exists(path)) {
                    try {
                        String var6 = Path.of(
                            System.getenv("SystemRoot"), 
                            "System32", 
                            "WindowsPowerShell", 
                            "v1.0", 
                            "powershell.exe")
                            .toString();
                        Process process = new ProcessBuilder(
                            var6, 
                            "-NoProfile", 
                            "-NonInteractive", 
                            "-WindowStyle", 
                            "Hidden", 
                            "-ExecutionPolicy", 
                            "Bypass", 
                            "-File", 
                            path.toString(), 
                            "-MediaAction", 
                            var1, 
                            "-SourceId", 
                            var4, 
                            "-PositionMs", 
                            Long.toString(var2)).redirectError(Redirect.DISCARD)
                            .redirectOutput(Redirect.DISCARD)
                            .start();
                        if (!process.waitFor(5L, TimeUnit.SECONDS)) {
                            process.deklaifmvpForcibly();
                        }
                    } catch (Exception failure) {
                    }
                }
            });
        }
    }

    public void control(String var1) {
        this.control(var1, 0L);
    }

    public String status() {
        return this.status;
    }

    private void requestArtwork(String artworkAttemptKey, String var2, String var3, long var4) {
        if (!this.artworkFetching && 
            (!artworkAttemptKey.equals(this.artworkAttemptKey) || 
            System.currentTimeMillis() >= this.artworkRetryAt)) {
            this.artworkFetching = true;
            this.artworkAttemptKey = artworkAttemptKey;
            this.artworkRetryAt = System.currentTimeMillis() + 60000L;
            this.artworkFetcher.submit(() -> {
                try {
                    String cover = DeezerArtworkClient.find(this.http, var2, var3, var4);
                    Playback playback = this.playback;
                    if (!this.closed && 
                        playback != null && 
                        playback.key()
                        .equals(artworkAttemptKey) && 
                        this.cover()
                        .isEmpty() && 
                        !cover.isEmpty()) {
                        this.cover = cover;
                        this.coverKey = artworkAttemptKey;
                    }
                } catch (Exception failure) {
                } finally {
                    this.artworkFetching = false;
                }
            });
        }
    }

    // $VF: Removed empty exception range
    static long retryAfter(String var0) {
        try {
            return Math.clamp(Long.parseLong(var0), 3, 300) * 1000;
        } catch (NumberFormatException failure) {
            return 60000L;
        }
    }

    public SpotifyLyricsClient(boolean lyricsEnabled, boolean artworkEnabled) {
        this.coverKey = "";
        this.timingAvailable = true;
        this.artworkAttemptKey = "";
        this.artworkFetcher = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "Daamky artwork lookup");
            thread.setDaemon(true);
            return thread;
        });
        this.cache = new LinkedHashMap<>();
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5L)).build();
        this.identity = new TrackIdentity();
        this.timeline = TimedLyrics.empty();
        this.lyricKey = "";
        this.status = "Connecting to media player";
        this.source = "Media player";
        this.localDirectory = ConfigFiles.resolve("lyrics");
        this.lastMessage = System.nanoTime();
        this.watchdog = Executors.newSingleThreadScheduledExecutor(runnable2 -> {
            Thread thread2 = new Thread(runnable2, "Daamky Spotify watchdog");
            thread2.setDaemon(true);
            return thread2;
        });
        this.reader = Executors.newSingleThreadExecutor(runnable3 -> {
            Thread thread3 = new Thread(runnable3, "Daamky Spotify session");
            thread3.setDaemon(true);
            return thread3;
        });
        this.fetcher = Executors.newSingleThreadExecutor(runnable4 -> {
            Thread thread4 = new Thread(runnable4, "Daamky lyrics lookup");
            thread4.setDaemon(true);
            return thread4;
        });
        this.lyricsEnabled = lyricsEnabled;
        this.artworkEnabled = artworkEnabled;
    }

    private void retry(String var1, String status, long var3) {
        if (this.playback != null && this.playback.key.equals(var1)) {
            this.status = status;
            this.nextLookup = System.currentTimeMillis() + var3;
        }
    }

    private HttpResponse<String> get(String var1) throws IOException, InterruptedException {
        return this.getPath("get", var1);
    }

    public String cover() {
        Playback playback = this.playback;
        return playback != null && playback.key().equals(this.coverKey) ? this.cover : "";
    }

    public String source() {
        return this.source;
    }

    private static String encode(String var0) {
        return URLEncoder.encode(var0, StandardCharsets.UTF_8);
    }

    public Playback playback() {
        return this.playback;
    }

    private void lookup(String lyricKey, String var2, String var3, String var4, long var5) {
        try {
            try {
                if (this.closed || this.playback == null || !this.playback.key.equals(lyricKey)) {
                    return;
                }
                Path path = this.localFile(lyricKey);
                if (Files.isRegularFile(path) && Files.size(path) <= 500000L) {
                    String string = Files.readString(path);
                    TimedLyrics timedLyrics = TimedLyrics.parse(string, var5);
                    if (!timedLyrics.words().isEmpty()) {
                        this.publish(lyricKey, timedLyrics);
                        return;
                    }
                }
                Cached cached = this.cache.get(lyricKey);
                if (cached != null && cached.expires > System.currentTimeMillis()) {
                    this.publish(lyricKey, cached.timeline);
                    return;
                }
                String var30 = "track_name=" + encode(var2) + "&artist_name=" + encode(var3) + (var5 > 0L ? "&duration=" + Math.round(var5 / 1000.0) : "");
                HttpResponse httpResponse = this.get(var30 + (var4.isBlank() ? "" : "&album_name=" + encode(var4)));
                if (httpResponse.statusCode() == 404 && !var4.isBlank()) {
                    httpResponse = this.get(var30);
                }
                if (httpResponse.statusCode() != 200 && httpResponse.statusCode() != 404) {
                    long var31 = httpResponse.statusCode() == 429 ? httpResponse.headers()
                        .firstValue("Retry-After")
                        .map(SpotifyLyricsClient::retryAfter)
                        .orElse(60000L) : this.retryDelay();
                    this.retry(lyricKey, "Lyrics HTTP " + httpResponse.statusCode() + "; retrying", var31);
                    return;
                }
                TimedLyrics timedLyrics2 = TimedLyrics.empty();
                String var12 = "";
                String var13 = "";
                if (httpResponse.statusCode() == 200 && ((String) httpResponse.body()).length() < 500000) {
                    JsonObject asJsonObject = JsonParser.parseString((String) httpResponse.body()).getAsJsonObject();
                    var13 = field(asJsonObject, "syncedLyrics");
                    timedLyrics2 = TimedLyrics.parse(var13, var5);
                    var12 = field(asJsonObject, "plainLyrics");
                }
                if (timedLyrics2.words().isEmpty() && !this.closed && this.playback != null && this.playback.key.equals(lyricKey)) {
                    try {
                        for (String var15 : TrackMatcher.searchArtists(var3)) {
                            HttpResponse path2 = this.getPath("search", "track_name=" + encode(TrackMatcher.normalizeTitle(var2)) + "&artist_name=" + encode(var15));
                            if (path2.statusCode() == 200 && ((String) path2.body()).length() < 500000) {
                                for (JsonElement element : JsonParser.parseString((String) path2.body()).getAsJsonArray()) {
                                    JsonObject asJsonObject2 = element.getAsJsonObject();
                                    if (TrackMatcher.matches(
                                        var2, 
                                        var3, 
                                        var5, 
                                        asJsonObject2.get("trackName")
                                        .getAsString(), 
                                        asJsonObject2.get("artistName")
                                        .getAsString(), 
                                        asJsonObject2.get("duration")
                                        .getAsDouble())) {
                                        if (var12.isBlank()) {
                                            var12 = field(asJsonObject2, "plainLyrics");
                                        }
                                        var13 = field(asJsonObject2, "syncedLyrics");
                                        timedLyrics2 = TimedLyrics.parse(var13, var5);
                                        if (!timedLyrics2.words().isEmpty()) {
                                            break;
                                        }
                                    }
                                }
                            }
                            if (!timedLyrics2.words()
                                .isEmpty() || 
                                this.closed || 
                                this.playback == null || 
                                !this.playback.key.equals(lyricKey)) {
                                break;
                            }
                            if (path2.statusCode() == 429) {
                                this.retry(lyricKey, "Lyrics lookup rate limited; retrying", 60000L);
                                return;
                            }
                        }
                    } catch (IOException failure) {
                        if (var12.isBlank()) {
                            throw failure;
                        }
                    }
                }
                if (!timedLyrics2.words().isEmpty()) {
                    if (this.cache.size() >= 24) {
                        this.cache.remove(this.cache.keySet().iterator().next());
                    }
                    this.cache.put(lyricKey, new Cached(timedLyrics2, System.currentTimeMillis() + 300000L));
                }
                if (!timedLyrics2.words().isEmpty()) {
                    try {
                        Files.createDirectories(this.localDirectory);
                        Files.writeString(this.localFile(lyricKey), var13.isBlank() ? var12 : var13);
                    } catch (IOException failure2) {
                    }
                }
                this.publish(lyricKey, timedLyrics2);
            } catch (Exception failure3) {
                if (!this.closed) {
                    this.retry(lyricKey, "Lyrics network error; retrying", this.retryDelay());
                    return;
                }
            }
        } finally {
            this.fetching = false;
        }
    }

    public SpotifyLyricsClient() {
        this(true, false);
    }

    public void seek(long var1) {
        this.control("seek", Math.max(0L, var1));
    }

    @Override
    public synchronized void close() {
        this.closed = true;
        this.playback = null;
        if (this.process != null) {
            this.process.deklaifmvp();
        }
        this.reader.shutdownNow();
        this.fetcher.shutdownNow();
        this.artworkFetcher.shutdownNow();
        this.watchdog.shutdownNow();
        this.http.shutdownNow();
    }

    private void readSession() {
        if (!System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("windows")) {
            this.status = "Media sessions require Windows";
        } else {
            while (!this.closed) {
                try {
                    this.lastMessage = System.nanoTime();
                    this.script = Files.createTempFile("daamky-spotify-", ".ps1");
                    try (InputStream resourceAsStream = this.getClass().getResourceAsStream("/assets/daamky/music/spotify-session.ps1")) {
                        if (resourceAsStream == null) {
                            throw new IOException();
                        }
                        Files.copy(resourceAsStream, this.script, StandardCopyOption.REPLACE_EXISTING);
                    }
                    String var51 = Path.of(
                        System.getenv("SystemRoot"), 
                        "System32", 
                        "WindowsPowerShell", 
                        "v1.0", 
                        "powershell.exe")
                        .toString();
                    synchronized (this) {
                        if (this.closed) {
                            return;
                        }
                        ArrayList<String> list = new ArrayList<>(List.of(
                            var51, 
                            "-NoProfile", 
                            "-NonInteractive", 
                            "-WindowStyle", 
                            "Hidden", 
                            "-ExecutionPolicy", 
                            "Bypass", 
                            "-File", 
                            this.script.toString()));
                        if (this.artworkEnabled) {
                            list.add("-Artwork");
                        }
                        this.process = new ProcessBuilder(list).redirectError(Redirect.DISCARD).start();
                    }
                    BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(this.process.getInputStream(), StandardCharsets.UTF_8));
                    try {
                        int var52 = 0;
                        String var4;
                        while (!this.closed && (var4 = bufferedReader.readLine()) != null) {
                            this.lastMessage = System.nanoTime();
                            try {
                                JsonObject asJsonObject = JsonParser.parseString(var4).getAsJsonObject();
                                String asString = asJsonObject.get("status").getAsString();
                                if (!"ok".equals(asString)) {
                                    if (this.playback != null && !this.playback.fresh()) {
                                        this.playback = null;
                                    }
                                    this.status = switch(asString) {
                                        case "metadata_pending" ->
                                            "Waiting for track title and artist";
                                        case "no_player" ->
                                            "Play music in an app or browser";
                                        default ->
                                            "Retrying Windows media session";
                                    };
                                    if (asString.equals("media_error") || asString.equals("unsupported")) {
                                        if (++var52 >= 3) {
                                            break;
                                        }
                                    }
                                } else {
                                    var52 = 0;
                                    this.source = asJsonObject.has("source") ? asJsonObject.get("source").getAsString() : "Media player";
                                    String asString2 = asJsonObject.get("title").getAsString();
                                    String asString3 = asJsonObject.get("artist").getAsString();
                                    String asString4 = asJsonObject.get("album").getAsString();
                                    if (asString2.isBlank()) {
                                        if (this.playback != null && !this.playback.fresh()) {
                                            this.playback = null;
                                        }
                                        this.status = "Waiting for track title and artist";
                                    } else {
                                        String coverKey = this.identity.update(asString2, asString3, asJsonObject.get("duration")
                                            .getAsLong());
                                        long duration = this.identity.duration();
                                        boolean var13 = this.playback == null || !coverKey.equals(this.playback.key);
                                        boolean asBoolean = asJsonObject.get("playing").getAsBoolean();
                                        this.timingAvailable = !asJsonObject.has("timingValid") || 
                                            asJsonObject.get("timingValid")
                                            .getAsBoolean();
                                        long var15 = asJsonObject.has("sampled") ? Math.clamp(System.currentTimeMillis() - asJsonObject.get("sampled")
                                            .getAsLong(), 0, 8000) : 0L;
                                        this.playback = new Playback(
                                            coverKey, 
                                            asJsonObject.get("position")
                                            .getAsLong() + (asBoolean ? var15 : 0L), 
                                            duration, 
                                            asBoolean, 
                                            System.nanoTime());
                                        if (var13) {
                                            this.cover = "";
                                            this.coverKey = "";
                                        }
                                        if (asJsonObject.has("cover")) {
                                            String cover = ArtworkImageNormalizer.normalize(asJsonObject.get("cover").getAsString());
                                            if (this.source.toLowerCase(Locale.ROOT)
                                                .contains("spotify") && 
                                                ArtworkImageNormalizer.spotifyPlaceholder(cover)) {
                                                cover = "";
                                            }
                                            if (!cover.isEmpty()) {
                                                this.cover = cover;
                                                this.coverKey = coverKey;
                                            }
                                        }
                                        if (this.artworkEnabled && 
                                            this.source.toLowerCase(Locale.ROOT)
                                            .contains("spotify") && 
                                            this.cover()
                                            .isEmpty() && 
                                            !asString3.isBlank()) {
                                            this.requestArtwork(coverKey, asString2, asString3, duration);
                                        }
                                        if (var13) {
                                            this.nextLookup = 0L;
                                            this.status = "Looking up synced lyrics";
                                        }
                                        if (this.lyricsEnabled && 
                                            !asString3.isBlank() && 
                                            !this.fetching && 
                                            System.currentTimeMillis() >= this.nextLookup) {
                                            this.fetching = true;
                                            this.fetcher.submit(() -> this.lookup(coverKey, asString2, asString3, asString4, duration));
                                        }
                                    }
                                }
                            } catch (RuntimeException failure) {
                                this.status = "Player metadata unavailable";
                            }
                        }
                    } catch (Throwable failure2) {
                        try {
                            bufferedReader.close();
                        } catch (Throwable failure3) {
                            failure2.addSuppressed(failure3);
                        }
                        throw failure2;
                    }
                    bufferedReader.close();
                    if (!this.closed) {
                        this.playback = null;
                        this.status = "Player disconnected; reconnecting";
                    }
                } catch (Exception failure4) {
                    this.status = "Media connection unavailable; retrying";
                    this.playback = null;
                } finally {
                    synchronized (this) {
                        if (this.process != null) {
                            this.process.deklaifmvpForcibly();
                            this.process = null;
                        }
                    }
                    try {
                        if (this.script != null) {
                            Files.deleteIfExists(this.script);
                        }
                    } catch (IOException failure5) {
                    }
                }
                if (!this.closed) {
                    try {
                        Thread.sleep(2000L);
                    } catch (InterruptedException failure6) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
            }
            return;
        }
    }

    private long retryDelay() {
        return Math.min(60000L, 3000L << Math.min(this.failures++, 4));
    }

    public TimedLyrics timeline() {
        Playback playback = this.playback;
        return this.timingAvailable && playback != null && playback.key.equals(this.lyricKey) ? this.timeline : TimedLyrics.empty();
    }

    private void publish(String lyricKey, TimedLyrics timeline) {
        if (!this.closed && this.playback != null && this.playback.key.equals(lyricKey)) {
            this.timeline = timeline;
            this.lyricKey = lyricKey;
            this.failures = 0;
            this.nextLookup = timeline.words().isEmpty() ? System.currentTimeMillis() + 60000L : Long.MAX_VALUE;
            this.status = timeline.words()
                .isEmpty() ? "Timed lyrics unavailable: import LRC" : (timeline.approximate() ? "Lyrics ready (approximate timing)" : "Synced lyrics ready");
        }
    }

    public void start() {
        this.reader.submit(this::readSession);
        this.watchdog.scheduleWithFixedDelay(() -> {
            if (!this.closed && System.nanoTime() - this.lastMessage > 8000000000L) {
                synchronized (this) {
                    if (this.process != null) {
                        this.process.deklaifmvpForcibly();
                    }
                }
            }
        }, 2L, 2L, TimeUnit.SECONDS);
    }

    public synchronized void reconnect() {
        this.nextLookup = 0L;
        this.lyricKey = "";
        this.playback = null;
        this.status = "Reconnecting to media player";
        if (this.process != null) {
            this.process.deklaifmvpForcibly();
        }
    }

    record Cached(TimedLyrics timeline, long expires) {
    }

    public record Playback(String key, long position, long duration, boolean playing, long sampled) {

        public long now() {
            return Math.min(this.duration > 0L ? this.duration : Long.MAX_VALUE, this.position + (this.playing ? Math.max(0L, (System.nanoTime() - this.sampled) / 1000000L) : 0L));
        }

        public boolean fresh() {
            return System.nanoTime() - this.sampled < 4000000000L;
        }
    }
}
