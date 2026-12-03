package klodovka.klaifmvp.event.network;

import java.util.Objects;
import lombok.Generated;
import klodovka.klaifmvp.event.CancellableEvent;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;

public final class PacketSendEvent extends CancellableEvent {

    private Packet<?> packet;

    private final Phase phase;

    private final Connection connection;

    public void setPacket(Packet<?> packet) {
        if (this.isCompleted()) {
            throw new IllegalStateException("Cannot replace a packet after event dispatch.");
        } else {
            this.packet = Objects.requireNonNull(packet, "packet");
        }
    }

    @Generated
    public Packet<?> getPacket() {
        return this.packet;
    }

    public PacketSendEvent(Connection connection, Packet<?> packet, Phase phase) {
        this.connection = connection;
        this.packet = packet;
        this.phase = phase;
    }

    @Generated
    public Phase getPhase() {
        return this.phase;
    }

    @Generated
    public Connection getConnection() {
        return this.connection;
    }

    public static enum Phase {

        PRE, POST
    }
}
