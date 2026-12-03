package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.lang.System.Logger.Level;
import klodovka.klaifmvp.screen.server.ServerRedirects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerData.Type;
import net.minecraft.client.multiplayer.TransferState;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ConnectScreen.class)
public abstract class ConnectScreenMixin {

    @WrapMethod(method = "startConnecting")
    private static void daamky$redirectServers(
        Screen screen, 
        Minecraft client, 
        ServerAddress serverAddress, 
        ServerData serverData, 
        boolean var4, 
        TransferState transferState, 
        Operation<Void> operation) {
        String host = serverAddress.getHost();
        String var8 = ServerRedirects.correctedTransferHost(host);
        if (var8 != null) {
            int port = serverAddress.getPort();
            String var10 = var8 + (port == 25565 ? "" : ":" + port);
            serverAddress = ServerAddress.parseString(var10);
            System.getLogger("Daamky/ServerBrowser")
                .log(Level.INFO, "Corrected malformed ReallyWorld transfer host " + host + " -> " + var8);
        } else if (ServerRedirects.shouldRedirect(serverAddress.getHost())) {
            String var11 = ServerRedirects.redirectEndpoint();
            serverAddress = ServerAddress.parseString(var11);
            serverData = new ServerData(var11, var11, Type.OTHER);
            transferState = null;
            System.getLogger("Daamky/ServerBrowser").log(Level.INFO, "Connecting to " + var11 + " via configured server redirect");
        }
        operation.call(new Object[] { screen, client, serverAddress, serverData, var4, transferState });
    }
}
