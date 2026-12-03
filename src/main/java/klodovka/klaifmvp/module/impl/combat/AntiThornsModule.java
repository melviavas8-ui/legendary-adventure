package klodovka.klaifmvp.module.impl.combat;

import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.util.Util;
import net.minecraft.world.damagesource.DamageTypes;

public final class AntiThornsModule extends Module {

    private static final long WINDOW_MS = 500L;

    private long thornsAt = -1L;

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPhase() == Phase.PRE) {
            Minecraft client = Minecraft.getInstance();
            if (client.player != null && client.level != null) {
                Packet packet = event.getPacket();
                long thornsAt = Util.getMillis();
                if (packet instanceof ClientboundDamageEventPacket clientboundDamageEventPacket && 
                    clientboundDamageEventPacket.entityId() == client.player.getId() && 
                    clientboundDamageEventPacket.sourceType()
                    .is(DamageTypes.THORNS)) {
                    this.thornsAt = thornsAt;
                } else {
                    if (packet instanceof ClientboundSetEntityMotionPacket clientboundSetEntityMotionPacket && 
                        clientboundSetEntityMotionPacket.id() == client.player.getId() && 
                        client.player.isFallFlying() && 
                        this.thornsAt >= 0L && 
                        thornsAt - this.thornsAt <= 500L) {
                        event.cancel();
                        this.thornsAt = -1L;
                    }
                }
            }
        }
    }

    public AntiThornsModule() {
        super("AntiThorns", "Cancels the Thorns knockback during Elytra flight", ModuleCategory.COMBAT, -1);
    }

    @Override
    public void onDisable() {
        this.thornsAt = -1L;
    }
}
