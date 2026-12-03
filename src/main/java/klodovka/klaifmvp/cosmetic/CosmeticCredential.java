package klodovka.klaifmvp.cosmetic;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.SecureRandom;
import java.util.Base64;

public final class CosmeticCredential {

    public static String load(Path path) throws IOException {
        if (!Files.exists(path)) {
            Files.createDirectories(path.toAbsolutePath().getParent());
            byte[] bytes = new byte[32];
            new SecureRandom().nextBytes(bytes);
            String var2 = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            try {
                if (Files.getFileStore(path.toAbsolutePath().getParent()).supportsFileAttributeView("posix")) {
                    Files.createFile(path, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
                    Files.writeString(path, var2);
                } else {
                    Files.writeString(path, var2, StandardOpenOption.CREATE_NEW);
                }
            } catch (FileAlreadyExistsException failure) {
            }
        }
        String var4 = Files.readString(path).trim();
        if (!var4.matches("[A-Za-z0-9_-]{43}")) {
            throw new IOException("Invalid cosmetic credential");
        } else {
            return var4;
        }
    }

    private CosmeticCredential() {
    }
}
