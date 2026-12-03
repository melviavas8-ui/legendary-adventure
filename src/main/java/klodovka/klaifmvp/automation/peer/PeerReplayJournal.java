package klodovka.klaifmvp.automation.peer;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;

public final class PeerReplayJournal {

    private static final long RETENTION_SECONDS = 86400L;

    private static final int MAX_BYTES = 131072;

    private final Path file;

    private static void write(FileChannel fileChannel, Map<UUID, Long> map) throws IOException {
        StringBuilder textBuilder = new StringBuilder();
        for (Entry entry : map.entrySet()) {
            textBuilder.append(entry.getValue()).append(' ').append(entry.getKey()).append('\n');
        }
        byte[] bytes = textBuilder.toString().getBytes(StandardCharsets.US_ASCII);
        fileChannel.truncate(0L);
        fileChannel.position(0L);
        ByteBuffer buffer = ByteBuffer.wrap(bytes);
        while (buffer.hasRemaining()) {
            fileChannel.write(buffer);
        }
        fileChannel.force(true);
    }

    public PeerReplayJournal(Path path) {
        this.file = path.resolve("local-sync-payments.ledger");
    }

    public synchronized boolean claim(UUID uUID, long var2) {
        if (uUID == null) {
            return false;
        } else {
            try {
                Files.createDirectories(this.file.getParent());
                boolean var14;
                try (FileChannel fileChannel = FileChannel.open(this.file, StandardOpenOption.CREATE, StandardOpenOption.READ, StandardOpenOption.WRITE);
                    FileLock fileLock = fileChannel.tryLock()) {
                    if (fileLock == null) {
                        return false;
                    }
                    var map = read(fileChannel);
                    map.entrySet().removeIf(entry -> (Long) entry.getValue() < var2 - 86400L);
                    if (map.containsKey(uUID)) {
                        return false;
                    }
                    map.put(uUID, var2);
                    write(fileChannel, map);
                    var14 = true;
                }
                return var14;
            } catch (RuntimeException | IOException failure) {
                return false;
            }
        }
    }

    private static Map<UUID, Long> read(FileChannel fileChannel) throws IOException {
        LinkedHashMap<UUID, Long> map = new LinkedHashMap();
        long var2 = fileChannel.size();
        if (var2 > 0L && var2 <= 131072L) {
            ByteBuffer buffer = ByteBuffer.allocate((int) var2);
            fileChannel.position(0L);
            while (buffer.hasRemaining() && fileChannel.read(buffer) >= 0) {
            }
            String var5 = new String(buffer.array(), StandardCharsets.US_ASCII);
            for (String var9 : var5.split("\\R")) {
                String[] values = var9.trim().split(" ", 2);
                if (values.length == 2) {
                    try {
                        map.put(UUID.fromString(values[1]), Long.parseLong(values[0]));
                    } catch (IllegalArgumentException failure) {
                    }
                }
            }
            return map;
        } else {
            return map;
        }
    }
}
