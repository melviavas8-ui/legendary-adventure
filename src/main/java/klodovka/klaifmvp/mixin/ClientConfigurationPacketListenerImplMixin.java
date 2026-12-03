package klodovka.klaifmvp.mixin;

import java.util.List;
import klodovka.klaifmvp.bot.BotManager;
import net.minecraft.client.multiplayer.ClientConfigurationPacketListenerImpl;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.configuration.ClientboundSelectKnownPacks;
import net.minecraft.network.protocol.configuration.ServerboundSelectKnownPacks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientConfigurationPacketListenerImpl.class)
public abstract class ClientConfigurationPacketListenerImplMixin {

    @Inject(method = "handleSelectKnownPacks", at = @At("HEAD"), cancellable = true)
    private void daamky$selectBotPacks(ClientboundSelectKnownPacks clientboundSelectKnownPacks, CallbackInfo callback) {
        Connection connection = ((ClientConnectionAccessor) (Object) (Object) (Object) this).daamky$connection();
        if (BotManager.INSTANCE.session(connection) != null) {
            connection.send(new ServerboundSelectKnownPacks(List.of()));
            callback.cancel();
        }
    }
}
