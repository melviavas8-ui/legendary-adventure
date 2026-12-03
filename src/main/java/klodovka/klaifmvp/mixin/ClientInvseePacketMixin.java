package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.invsee.InventoryCaptureSession;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetDataPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientInvseePacketMixin {

    @Inject(method = "handleContainerContent", at = @At("TAIL"))
    private void daamky$invseeContent(ClientboundContainerSetContentPacket clientboundContainerSetContentPacket, CallbackInfo callback) {
        InventoryCaptureSession.contentReceived(clientboundContainerSetContentPacket.containerId());
    }

    @Inject(method = "handleContainerSetSlot", at = @At("TAIL"))
    private void daamky$invseeSlot(ClientboundContainerSetSlotPacket clientboundContainerSetSlotPacket, CallbackInfo callback) {
        InventoryCaptureSession.slotReceived(clientboundContainerSetSlotPacket.getContainerId());
    }

    @Inject(method = "handleContainerSetData", at = @At("TAIL"))
    private void daamky$invseeData(ClientboundContainerSetDataPacket clientboundContainerSetDataPacket, CallbackInfo callback) {
        InventoryCaptureSession.slotReceived(clientboundContainerSetDataPacket.getContainerId());
    }
}
