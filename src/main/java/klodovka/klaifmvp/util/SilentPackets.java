package klodovka.klaifmvp.util;

import java.util.ArrayList;
import java.util.List;
import klodovka.klaifmvp.api.MinecraftAccess;
import net.minecraft.network.protocol.Packet;

public final class SilentPackets implements MinecraftAccess {

    private static final List<Packet<?>> silentPackets = new ArrayList<>();

    public static synchronized void sendSilentPacket(Packet<?> packet) {
        if (packet != null && mc.getConnection() != null) {
            silentPackets.add(packet);
            mc.getConnection().send(packet);
        }
    }

    private SilentPackets() {
    }

    public static synchronized void clearSilentPackets() {
        silentPackets.clear();
    }

    public static synchronized boolean consumeSilent(Packet<?> packet) {
        for (int index = 0; index < silentPackets.size(); index++) {
            if (silentPackets.get(index) == packet) {
                silentPackets.remove(index);
                return true;
            }
        }
        return false;
    }
}
