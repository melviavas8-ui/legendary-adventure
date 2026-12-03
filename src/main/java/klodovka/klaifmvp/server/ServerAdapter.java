package klodovka.klaifmvp.server;

import java.util.Optional;
import net.minecraft.client.player.LocalPlayer;

public interface ServerAdapter {

    default Optional<String> reportCommand(String var1) {
        return Optional.empty();
    }

    default void sendCommand(LocalPlayer player, String var2) {
        if (player != null && var2 != null && !var2.isBlank()) {
            String var3 = var2.charAt(0) == '/' ? var2.substring(1) : var2;
            player.connection.sendCommand(var3);
        }
    }

    default Optional<String> hubCommand() {
        return Optional.empty();
    }

    default Optional<String> auctionCommand() {
        return Optional.empty();
    }

    default Optional<String> anarchyCommand(int var1) {
        return Optional.empty();
    }

    ServerProfile profile();

    default Optional<String> homeCommand(String var1) {
        return Optional.empty();
    }
}
