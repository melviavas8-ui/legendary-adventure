package klodovka.klaifmvp.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicBoolean;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ConfigFiles {

    private static final Logger LOGGER = LoggerFactory.getLogger(ConfigFiles.class);

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final DateTimeFormatter BACKUP_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private static final AtomicBoolean MIGRATED = new AtomicBoolean(false);

    private static volatile Path fallbackBase;

    public static JsonObject read(Path path) {
        if (!Files.exists(path)) {
            return null;
        } else {
            try {
                JsonObject json;
                try (BufferedReader bufferedReader = Files.newBufferedReader(path)) {
                    json = JsonParser.parseReader(bufferedReader).getAsJsonObject();
                }
                return json;
            } catch (Exception failure) {
                LOGGER.error("Config {} is corrupt; moving it aside and using defaults", path, failure);
                backupCorrupt(path);
                return null;
            }
        }
    }

    public static boolean write(Path path, JsonElement element) {
        try {
            Files.createDirectories(path.getParent());
            Path path2 = path.resolveSibling(path.getFileName() + ".tmp");
            Files.writeString(path2, GSON.toJson(element), StandardCharsets.UTF_8);
            try {
                Files.move(path2, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException failure) {
                Files.move(path2, path, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException failure2) {
            LOGGER.error("Failed to save config {}", path, failure2);
            return false;
        }
    }

    public static Path resolve(String var0) {
        return configDir().resolve(var0);
    }

    // $VF: Removed empty exception range
    private static Path gameDir() {
        try {
            return FabricLoader.getInstance().getGameDir();
        } catch (RuntimeException failure) {
            Path fallbackBase2 = fallbackBase;
            if (fallbackBase2 == null) {
                fallbackBase2 = Path.of("").toAbsolutePath();
                fallbackBase = fallbackBase2;
                LOGGER.warn("Fabric game dir unavailable, using working directory {}", fallbackBase2);
            }
            return fallbackBase2;
        }
    }

    private ConfigFiles() {
    }

    private static void migrateLegacy(Path path) {
        if (MIGRATED.compareAndSet(false, true)) {
            Path path2;
            try {
                path2 = legacyConfigDir();
            } catch (Exception failure) {
                LOGGER.warn("Failed to resolve legacy config dir", failure);
                return;
            }
            if (!path2.equals(path) && Files.isDirectory(path2)) {
                try (var stream = Files.walk(path2)) {
                    for (Path path3 : (Iterable<Path>) stream::iterator) {
                        Path path4 = path2.relativize(path3);
                        if (!path4.toString().isEmpty()) {
                            Path path5 = path.resolve(path4.toString());
                            try {
                                if (Files.isDirectory(path3)) {
                                    Files.createDirectories(path5);
                                } else if (!Files.exists(path5)) {
                                    Files.createDirectories(path5.getParent());
                                    Files.copy(path3, path5);
                                }
                            } catch (IOException failure2) {
                                LOGGER.warn("Failed to migrate config {} -> {}", new Object[] { path3, path5, failure2 });
                            }
                        }
                    }
                    LOGGER.info("Migrated legacy configs from {} to {}", path2, path);
                } catch (IOException failure3) {
                    LOGGER.warn("Failed to migrate legacy configs from {}", path2, failure3);
                }
            }
        }
    }

    public static Path configDir() {
        Path path = gameDir().resolve("Daamky");
        migrateLegacy(path);
        return path;
    }

    public static Path legacyConfigDir() {
        return gameDir().resolve("config").resolve("daamky");
    }

    private static void backupCorrupt(Path path) {
        Path path2 = path.resolveSibling(path.getFileName() + ".corrupt-" + LocalDateTime.now().format(BACKUP_TIME));
        try {
            Files.move(path, path2, StandardCopyOption.REPLACE_EXISTING);
            LOGGER.warn("Corrupt config preserved as {}", path2);
        } catch (IOException failure) {
            LOGGER.error("Failed to back up corrupt config {}", path, failure);
        }
    }
}
