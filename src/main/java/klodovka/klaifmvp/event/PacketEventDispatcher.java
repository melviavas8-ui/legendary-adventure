package klodovka.klaifmvp.event;

import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;

public final class PacketEventDispatcher {

    public static PacketSendEvent callSendPre(Connection connection, Packet<?> packet) {
        return EventBus.call(new PacketSendEvent(connection, packet, klodovka.klaifmvp.event.network.PacketSendEvent.Phase.PRE));
    }

    public static void callReceivePost(Connection connection, Packet<?> packet) {
        EventBus.call(new PacketReceiveEvent(connection, packet, klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase.POST));
    }

    public static boolean hasReceiveListeners() {
        return EventBus.hasListeners(PacketReceiveEvent.class);
    }

    public static boolean callReceivePre(Connection connection, Packet<?> packet) {
        return EventBus.call(new PacketReceiveEvent(connection, packet, klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase.PRE))
            .isCancelled();
    }

    public static void callSendPost(Connection connection, Packet<?> packet) {
        EventBus.call(new PacketSendEvent(connection, packet, klodovka.klaifmvp.event.network.PacketSendEvent.Phase.POST));
    }

    public static boolean hasSendListeners() {
        return EventBus.hasListeners(PacketSendEvent.class);
    }

    private PacketEventDispatcher() {
    }
}
