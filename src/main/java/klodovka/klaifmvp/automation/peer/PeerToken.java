package klodovka.klaifmvp.automation.peer;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermission;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.EnumSet;
import java.util.Set;

public final class PeerToken {

    private static final Set<PosixFilePermission> OWNER_ONLY = EnumSet.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE);

    private static final String FILE_NAME = "local-sync.token";

    private static byte[] read(Path path) throws IOException {
        if (!Files.isSymbolicLink(path) && Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
            restrictPermissions(path);
            String var1 = Files.readString(path, StandardCharsets.US_ASCII).trim();
            try {
                byte[] bytes = Base64.getUrlDecoder().decode(var1);
                if (bytes.length != 32) {
                    throw new IOException("Synchronization token has an invalid length");
                } else {
                    return bytes;
                }
            } catch (IllegalArgumentException failure) {
                throw new IOException("Synchronization token is malformed", failure);
            }
        } else {
            throw new IOException("Synchronization token path is not a regular file");
        }
    }

    private PeerToken() {
    }

    // $VF: Removed empty exception range
    public static byte[] loadOrCreate(Path path) throws IOException {
        if (path == null) {
            throw new IOException("Missing synchronization configuration directory");
        } else {
            Files.createDirectories(path);
            Path path2 = path.resolve("local-sync.token");
            if (Files.exists(path2, LinkOption.NOFOLLOW_LINKS)) {
                return read(path2);
            } else {
                byte[] bytes = new byte[32];
                new SecureRandom().nextBytes(bytes);
                String var3 = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
                try {
                    Files.writeString(path2, var3, StandardCharsets.US_ASCII, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
                    restrictPermissions(path2);
                    return bytes;
                } catch (FileAlreadyExistsException failure) {
                    return read(path2);
                }
            }
        }
    }

    private static void restrictPermissions(Path path) throws IOException {
        try {
            Files.setPosixFilePermissions(path, OWNER_ONLY);
        } catch (UnsupportedOperationException failure) {
        }
    }
}
