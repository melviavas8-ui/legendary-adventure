package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.module.impl.movement.GrimGlideModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientGlideCorrectionMixin {

    @Inject(method = "handleMovePlayer", at = @At("HEAD"))
    private void daamky$grimGlideCorrection(ClientboundPlayerPositionPacket clientboundPlayerPositionPacket, CallbackInfo callback) {
        if (Minecraft.getInstance().isSameThread()) {
            GrimGlideModule enabled = GrimGlideModule.getEnabled();
            if (enabled != null) {
                enabled.correction();
            }
        }
    }
}
