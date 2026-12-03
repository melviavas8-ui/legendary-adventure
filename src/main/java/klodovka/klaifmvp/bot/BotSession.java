package klodovka.klaifmvp.bot;

import java.util.concurrent.ConcurrentLinkedQueue;
import klodovka.klaifmvp.event.PacketEventDispatcher;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.PacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket.Action;
import net.minecraft.world.phys.HitResult;

public final class BotSession {

    public final BotConnection connection;

    public HitResult hitResult;

    public int receivedPackets;

    public volatile boolean closed;

    public final String address;

    public LocalPlayer player;

    public MultiPlayerGameMode gameMode;

    public ClientLevel level;

    private final ConcurrentLinkedQueue<Incoming> incoming;

    public boolean tapeMouse;

    public final String nickname;

    public volatile String status = "Подключение";

    public long connectedAt = System.currentTimeMillis();

    public boolean ready() {
        return !this.closed && this.player != null && this.level != null && this.connection.isConnected();
    }

    public void enqueue(Packet<?> packet, PacketListener packetListener) {
        if (this.incoming.size() > 32768) {
            this.connection.disconnect(Component.literal("Bot packet queue overflow"));
        } else {
            this.incoming.add(new Incoming(packet, packetListener));
        }
    }

    BotSession(String nickname, String address) {
        this.incoming = new ConcurrentLinkedQueue<>();
        this.nickname = nickname;
        this.address = address;
        this.connection = new BotConnection(this);
    }

    void receive() {
        if (!this.closed && !this.incoming.isEmpty()) {
            try {
                BotManager.INSTANCE.inSession(this, () -> {
                    for (int index = 0; index < 8192 && !this.closed; index++) {
                        Incoming incoming = this.incoming.poll();
                        if (incoming == null) {
                            break;
                        }
                        this.handle(incoming);
                        this.receivedPackets++;
                    }
                });
            } catch (Exception failure) {
                BotManager.INSTANCE.failed(this, failure);
            }
        }
    }

    void capture(Minecraft client) {
        this.level = client.level;
        this.player = client.player;
        this.gameMode = client.gameMode;
        this.hitResult = client.hitResult;
        if (this.player != null) {
            this.status = "В игре";
        }
    }

    private void handle(Incoming incoming) {
        if (incoming.packet instanceof ClientboundResourcePackPushPacket clientboundResourcePackPushPacket) {
            this.connection.send(new ServerboundResourcePackPacket(clientboundResourcePackPushPacket.id(), Action.ACCEPTED));
            this.connection.send(new ServerboundResourcePackPacket(clientboundResourcePackPushPacket.id(), Action.SUCCESSFULLY_LOADED));
        } else {
            if (incoming.listener != null && incoming.listener.shouldHandleMessage(incoming.packet)) {
                boolean var2 = BotManager.INSTANCE.allowsPacketEvents(this.connection);
                if (var2 && PacketEventDispatcher.callReceivePre(this.connection, incoming.packet)) {
                    return;
                }
                ((Packet<PacketListener>) incoming.packet).handle(incoming.listener);
                if (var2) {
                    PacketEventDispatcher.callReceivePost(this.connection, incoming.packet);
                }
            }
        }
    }

    record Incoming(Packet<?> packet, PacketListener listener) {
    }
}
