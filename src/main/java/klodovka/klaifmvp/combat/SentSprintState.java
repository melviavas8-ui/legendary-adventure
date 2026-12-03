package klodovka.klaifmvp.combat;

import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.WorldJoinEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent.Phase;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;

public final class SentSprintState {

    public static final SentSprintState INSTANCE = new SentSprintState();

    private volatile boolean sprinting;

    public static void recordSent(Packet<?> packet) {
        if (packet instanceof ServerboundPlayerCommandPacket serverboundPlayerCommandPacket) {
            if (serverboundPlayerCommandPacket.getAction() == Action.START_SPRINTING) {
                INSTANCE.sprinting = true;
            } else if (serverboundPlayerCommandPacket.getAction() == Action.STOP_SPRINTING) {
                INSTANCE.sprinting = false;
            }
        }
    }

    private SentSprintState() {
    }

    @Subscribe
    public void onWorldJoin(WorldJoinEvent event) {
        this.sprinting = false;
        MovementHistory.reset();
    }

    public static boolean isServerSprinting() {
        return INSTANCE.sprinting;
    }

    @Subscribe
    public void onPacketSend(PacketSendEvent event) {
        if (event.getPhase() == Phase.POST && event.getPacket() instanceof ServerboundPlayerCommandPacket serverboundPlayerCommandPacket) {
            if (serverboundPlayerCommandPacket.getAction() == Action.START_SPRINTING) {
                this.sprinting = true;
            } else if (serverboundPlayerCommandPacket.getAction() == Action.STOP_SPRINTING) {
                this.sprinting = false;
            }
        }
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.sprinting = false;
        MovementHistory.reset();
    }

    public static void setServerSprinting(boolean sprinting) {
        INSTANCE.sprinting = sprinting;
    }

    public void setSprinting(boolean sprinting) {
        this.sprinting = sprinting;
    }
}
