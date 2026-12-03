package klodovka.klaifmvp.automation;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundDisguisedChatPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerChatPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;

public final class ServerChatText {

    public static String incomingText(Packet<?> packet) {
        if (packet instanceof ClientboundSystemChatPacket clientboundSystemChatPacket) {
            return clientboundSystemChatPacket.content().getString();
        } else if (packet instanceof ClientboundDisguisedChatPacket clientboundDisguisedChatPacket) {
            return clientboundDisguisedChatPacket.message().getString();
        } else {
            return packet instanceof ClientboundPlayerChatPacket clientboundPlayerChatPacket ? clientboundPlayerChatPacket.unsignedContent()
                .map(Component::getString)
                .orElseGet(() -> clientboundPlayerChatPacket.body()
                .content()) : null;
        }
    }

    private ServerChatText() {
    }
}
