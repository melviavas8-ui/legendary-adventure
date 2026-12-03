package klodovka.klaifmvp.module.impl.misc;

import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent.Phase;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;

public final class XCarryModule extends Module {

    private static final int PLAYER_INVENTORY_CONTAINER_ID = 0;

    public XCarryModule() {
        super("XCarry", "Store items in the crafting grid", ModuleCategory.MISC, -1);
    }

    @Subscribe
    public void onPacketSend(PacketSendEvent event) {
        if (event.getPhase() == Phase.PRE) {
            if (event.getPacket() instanceof ServerboundContainerClosePacket serverboundContainerClosePacket && 
                serverboundContainerClosePacket.getContainerId() == 0) {
                event.cancel();
            }
        }
    }
}
