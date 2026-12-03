package klodovka.klaifmvp.api;

import klodovka.klaifmvp.event.PacketEventDispatcher;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;

public interface NetworkAccess extends MinecraftAccess {

    default boolean isConnected() {
        Connection connection = this.connection();
        return connection != null && connection.isConnected();
    }

    default Connection connection() {
        ClientPacketListener clientPacketListener = this.packetListener();
        return clientPacketListener != null ? clientPacketListener.getConnection() : null;
    }

    default ClientPacketListener packetListener() {
        return this.client().getConnection();
    }

    default void sendPacket(Packet<?> packet) {
        Connection connection = this.connection();
        if (connection != null && packet != null) {
            connection.send(packet);
        }
    }

    default boolean hasPacketReceiveListeners() {
        return PacketEventDispatcher.hasReceiveListeners();
    }

    default boolean hasPacketSendListeners() {
        return PacketEventDispatcher.hasSendListeners();
    }

    default boolean hasConnection() {
        return this.connection() != null;
    }
}
