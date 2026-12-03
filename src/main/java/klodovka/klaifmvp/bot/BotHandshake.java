package klodovka.klaifmvp.bot;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientHandshakePacketListenerImpl;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerData.Type;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.login.ClientboundHelloPacket;

final class BotHandshake extends ClientHandshakePacketListenerImpl {

    private final BotSession session;

    BotHandshake(BotSession session) {
        super(session.connection, Minecraft.getInstance(), new ServerData(session.nickname, session.address, Type.OTHER), null, false, null, text -> session.status = text.getString(), new LevelLoadTracker(), null);
        this.session = session;
    }

    @Override
    public void handleHello(ClientboundHelloPacket clientboundHelloPacket) {
        if (clientboundHelloPacket.shouldAuthenticate()) {
            this.session.connection.disconnect(Component.literal("Сервер требует лицензионный аккаунт для бота " + this.session.nickname));
        } else {
            super.handleHello(clientboundHelloPacket);
        }
    }

    @Override
    public void onDisconnect(DisconnectionDetails disconnectionDetails) {
        BotManager.INSTANCE.disconnected(this.session, disconnectionDetails.reason().getString());
    }
}
