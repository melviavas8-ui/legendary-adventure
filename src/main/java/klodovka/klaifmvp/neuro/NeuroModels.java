package klodovka.klaifmvp.neuro;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import klodovka.klaifmvp.config.ConfigFiles;

public final class NeuroModels {

    private static String cachedName;

    private static RotationNetwork cached;

    private static String activeName;

    public static final String DEFAULT_MODEL = "default";

    public static synchronized RotationNetwork get() {
        String cachedName2 = activeName();
        if (cachedName2.equals(cachedName)) {
            return cached;
        } else {
            cached = load(root(), cachedName2);
            cachedName = cachedName2;
            return cached;
        }
    }

    public static synchronized boolean select(String var0) {
        return select(root(), var0);
    }

    private static void replace(Path path, Path path2) throws IOException {
        try {
            Files.move(path, path2, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException failure) {
            Files.move(path, path2, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    static void publish(Path path, Path path2) throws IOException {
        read(path);
        replace(path, path2);
    }

    public static boolean exists(String var0) {
        String var1 = sanitize(var0);
        return "default".equals(var1) || Files.isRegularFile(modelPath(var1));
    }

    private static RotationNetwork load(Path path, String var1) {
        try {
            Path path2 = path.resolve(var1 + ".json");
            JsonObject json;
            if (Files.isRegularFile(path2)) {
                json = JsonParser.parseString(Files.readString(path2)).getAsJsonObject();
            } else {
                if (!"default".equals(var1)) {
                    return null;
                }
                try (InputStream resourceAsStream = NeuroModels.class.getClassLoader()
                    .getResourceAsStream("assets/daamky/neuro/default.json")) {
                    if (resourceAsStream == null) {
                        return null;
                    }
                    json = JsonParser.parseReader(new InputStreamReader(resourceAsStream, StandardCharsets.UTF_8)).getAsJsonObject();
                }
            }
            return new RotationNetwork(json);
        } catch (Exception failure) {
            return null;
        }
    }

    public static Path modelPath(String var0) {
        return root().resolve(sanitize(var0) + ".json");
    }

    public static Path root() {
        return ConfigFiles.resolve("neuro");
    }

    public static Path dataDirectory() {
        return root().resolve("data");
    }

    public static synchronized void reload() {
        cached = null;
        cachedName = null;
    }

    // $VF: Could not verify finally blocks. A semaphore variable has been added to preserve control flow.
    // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
    static synchronized boolean select(Path path, String var1) {
        String activeName2 = sanitize(var1);
        if (activeName2.isBlank()) {
            return false;
        } else {
            RotationNetwork cached2 = load(path, activeName2);
            if (cached2 == null) {
                return false;
            } else {
                Path path2 = null;
                boolean var14 = false;
                label93: {
                    boolean var6;
                    try {
                        var14 = true;
                        Files.createDirectories(path);
                        path2 = Files.createTempFile(path, "active-", ".tmp");
                        Files.writeString(path2, activeName2);
                        replace(path2, path.resolve("active.txt"));
                        var14 = false;
                        break label93;
                    } catch (Exception failure) {
                        var6 = false;
                        var14 = false;
                    } finally {
                        if (var14) {
                            if (path2 != null) {
                                try {
                                    Files.deleteIfExists(path2);
                                } catch (IOException failure2) {
                                }
                            }
                        }
                    }
                    if (path2 != null) {
                        try {
                            Files.deleteIfExists(path2);
                        } catch (IOException failure3) {
                        }
                    }
                    return var6;
                }
                if (path2 != null) {
                    try {
                        Files.deleteIfExists(path2);
                    } catch (IOException failure4) {
                    }
                }
                activeName = activeName2;
                cached = cached2;
                cachedName = activeName2;
                return true;
            }
        }
    }

    private NeuroModels() {
    }

    static RotationNetwork read(Path path) throws IOException {
        return new RotationNetwork(JsonParser.parseString(Files.readString(path)).getAsJsonObject());
    }

    public static List<String> models() {
        ArrayList<String> list = new ArrayList();
        list.add("default");
        try {
            Files.createDirectories(root());
            try (var stream = Files.list(root())) {
                stream.filter(path -> Files.isRegularFile(path))
                    .filter(path2 -> path2.getFileName()
                    .toString()
                    .endsWith(".json"))
                    .map(path3 -> path3.getFileName()
                    .toString()
                    .replaceFirst("\\.json$", ""))
                    .filter(var1x -> !list.contains(var1x))
                    .sorted()
                    .forEach(list::add);
            }
        } catch (Exception failure) {
        }
        return list;
    }

    public static String sanitize(String var0) {
        return var0 == null ? "" : var0.replaceAll("[^\\p{L}\\p{N}_.-]", "").toLowerCase(Locale.ROOT);
    }

    public static synchronized String activeName() {
        if (activeName != null) {
            return activeName;
        } else {
            try {
                Path path = root().resolve("active.txt");
                activeName = Files.isRegularFile(path) ? sanitize(Files.readString(path).trim()) : "default";
            } catch (Exception failure) {
                activeName = "default";
            }
            if (activeName.isBlank()) {
                activeName = "default";
            }
            return activeName;
        }
    }
}
