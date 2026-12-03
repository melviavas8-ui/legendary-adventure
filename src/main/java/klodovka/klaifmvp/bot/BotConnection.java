package klodovka.klaifmvp.bot;

import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.login.ClientboundLoginCompressionPacket;

public final class BotConnection extends Connection {

    private final BotSession session;

    public BotConnection(BotSession session) {
        super(PacketFlow.CLIENTBOUND);
        this.session = session;
    }

    @Override
    protected void channelRead0(ChannelHandlerContext channelHandlerContext, Packet<?> packet) {
        if (packet instanceof ClientboundLoginCompressionPacket clientboundLoginCompressionPacket) {
            this.setupCompression(clientboundLoginCompressionPacket.getCompressionThreshold(), false);
        } else {
            this.session.enqueue(packet, this.getPacketListener());
        }
    }
}
