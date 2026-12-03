package klodovka.klaifmvp.command;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class TrollTextFile {

    public static List<String> read(Path path) throws IOException {
        ensureExists(path);
        String string = Files.readString(path, StandardCharsets.UTF_8);
        if (string.startsWith("\ufeff")) {
            string = string.substring(1);
        }
        return string.lines().map(String::trim).filter(var0x -> !var0x.isEmpty() && !var0x.startsWith("#")).toList();
    }

    private TrollTextFile() {
    }

    public static void ensureExists(Path path) throws IOException {
        if (!Files.exists(path)) {
            Files.createDirectories(path.getParent());
            try (InputStream resourceAsStream = TrollTextFile.class.getResourceAsStream("/assets/daamky/defaults/troll.txt")) {
                if (resourceAsStream == null) {
                    throw new IOException("Missing bundled troll.txt");
                }
                try {
                    Files.copy(resourceAsStream, path);
                } catch (FileAlreadyExistsException failure) {
                }
            }
        }
    }
}
