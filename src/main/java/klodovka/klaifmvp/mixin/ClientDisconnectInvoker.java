package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.bot.BotManager;
import klodovka.klaifmvp.bot.BotSession;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientCommonPacketListenerImpl.class)
public abstract class ClientDisconnectInvoker {

    @Shadow
    @Final
    protected Connection connection;

    @Inject(method = "onDisconnect", at = @At("HEAD"), cancellable = true)
    private void bots$disconnect(DisconnectionDetails disconnectionDetails, CallbackInfo callback) {
        BotSession botSession = BotManager.INSTANCE.session(this.connection);
        if (botSession != null) {
            BotManager.INSTANCE.disconnected(botSession, disconnectionDetails.reason().getString());
            callback.cancel();
        }
    }
}
