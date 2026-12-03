package klodovka.klaifmvp.config.cloud;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

final class CloudConfigCredential {

    static synchronized String credential(Path path, String var1) throws Exception {
        Files.createDirectories(path.toAbsolutePath().getParent());
        byte[] bytes;
        try (FileChannel fileChannel = FileChannel.open(path, StandardOpenOption.CREATE, StandardOpenOption.READ, StandardOpenOption.WRITE);
            FileLock fileLock = fileChannel.lock()) {
            if (fileChannel.size() == 0L) {
                bytes = new byte[32];
                new SecureRandom().nextBytes(bytes);
                ByteBuffer buffer = StandardCharsets.US_ASCII.encode(HexFormat.of().formatHex(bytes));
                while (buffer.hasRemaining()) {
                    fileChannel.write(buffer);
                }
                fileChannel.force(true);
            } else {
                if (fileChannel.size() != 64L) {
                    throw new IOException("Повреждён ключ облачных конфигов");
                }
                ByteBuffer buffer2 = ByteBuffer.allocate(64);
                while (buffer2.hasRemaining() && fileChannel.read(buffer2) != -1) {
                }
                try {
                    bytes = HexFormat.of().parseHex(new String(buffer2.array(), StandardCharsets.US_ASCII));
                } catch (IllegalArgumentException failure) {
                    throw new IOException("Повреждён ключ облачных конфигов", failure);
                }
            }
        }
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(bytes, "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(var1.getBytes(StandardCharsets.UTF_8)));
    }

    private CloudConfigCredential() {
    }
}
