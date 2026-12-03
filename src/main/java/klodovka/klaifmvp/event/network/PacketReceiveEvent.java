package klodovka.klaifmvp.event.network;

import lombok.Generated;
import klodovka.klaifmvp.event.CancellableEvent;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;

public final class PacketReceiveEvent extends CancellableEvent {

    private final Connection connection;

    private final Phase phase;

    private final Packet<?> packet;

    @Generated
    public Phase getPhase() {
        return this.phase;
    }

    @Generated
    public Connection getConnection() {
        return this.connection;
    }

    public PacketReceiveEvent(Connection connection, Packet<?> packet, Phase phase) {
        this.connection = connection;
        this.packet = packet;
        this.phase = phase;
    }

    @Generated
    public Packet<?> getPacket() {
        return this.packet;
    }

    public static enum Phase {

        PRE, POST
    }
}
