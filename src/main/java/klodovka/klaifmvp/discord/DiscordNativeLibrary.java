package klodovka.klaifmvp.discord;

import com.sun.jna.Native;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

final class DiscordNativeLibrary {

    private static final String RESOURCE = "/win32-x86-64/discord-rpc.dll";

    private DiscordNativeLibrary() {
    }

    static DiscordRpcLibrary load() {
        String var0 = System.getProperty("os.name", "").toLowerCase();
        String var1 = System.getProperty("os.arch", "").toLowerCase();
        if (var0.contains("win") && var1.contains("64")) {
            try {
                DiscordRpcLibrary discordRpcLibrary;
                try (InputStream resourceAsStream = DiscordNativeLibrary.class.getResourceAsStream("/win32-x86-64/discord-rpc.dll")) {
                    if (resourceAsStream == null) {
                        throw new IllegalStateException("Discord RPC native is missing: /win32-x86-64/discord-rpc.dll");
                    }
                    Path tempDirectory = Files.createTempDirectory("daamky-discord-rpc-");
                    Path path = tempDirectory.resolve("discord-rpc.dll");
                    Files.copy(resourceAsStream, path, StandardCopyOption.REPLACE_EXISTING);
                    tempDirectory.toFile().deleteOnExit();
                    path.toFile().deleteOnExit();
                    discordRpcLibrary = (DiscordRpcLibrary) Native.load(path.toAbsolutePath().toString(), DiscordRpcLibrary.class);
                }
                return discordRpcLibrary;
            } catch (IOException failure) {
                throw new IllegalStateException("Failed to extract Discord RPC native", failure);
            }
        } else {
            throw new IllegalStateException("Bundled Discord RPC supports 64-bit Windows only");
        }
    }
}
