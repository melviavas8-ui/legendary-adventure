package klodovka.klaifmvp.combat;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import klodovka.klaifmvp.hud.NotificationsHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

public final class AttackReceipts {

    private static final long WINDOW_NANOS = 1500000000L;

    private final Map<UUID, Attack> pending = new HashMap<>();

    public void attacked(Player player) {
        long time = System.nanoTime();
        this.pending.values().removeIf(attack -> time - attack.time() > 1500000000L);
        if (player.isBlocking()) {
            this.pending.put(player.getUUID(), new Attack(player, time, player.getMainHandItem()
                .is(Items.SHIELD), player.getOffhandItem()
                .is(Items.SHIELD)));
        }
    }

    public void receive(Minecraft client, Packet<?> packet) {
        if (packet instanceof ClientboundEntityEventPacket || 
            packet instanceof ClientboundSoundEntityPacket || 
            packet instanceof ClientboundSoundPacket) {
            if (!client.isSameThread()) {
                ClientLevel level = client.level;
                client.execute(() -> {
                    if (client.level == level) {
                        this.receive(client, packet);
                    }
                });
            } else if (client.level != null && client.player != null) {
                long var3 = System.nanoTime();
                this.pending.values().removeIf(attack -> var3 - attack.time() > 1500000000L || attack.player().level() != client.level);
                if (!this.pending.isEmpty()) {
                    Player player = null;
                    if (packet instanceof ClientboundEntityEventPacket clientboundEntityEventPacket) {
                        if (clientboundEntityEventPacket.getEntity(client.level) instanceof Player player2) {
                            Attack attack2 = this.pending.get(player2.getUUID());
                            byte eventId = clientboundEntityEventPacket.getEventId();
                            if (attack2 != null && 
                                (eventId == 30 || 
                                eventId == 47 && 
                                attack2.mainShield() || 
                                eventId == 48 && 
                                attack2.offShield())) {
                                player = player2;
                            }
                        }
                    } else if (packet instanceof ClientboundSoundEntityPacket clientboundSoundEntityPacket && 
                        clientboundSoundEntityPacket.getSound()
                        .value()
                        .equals(SoundEvents.SHIELD_BREAK.value())) {
                        if (client.level.getEntity(clientboundSoundEntityPacket.getId()) instanceof Player player3 && 
                            this.pending.containsKey(player3.getUUID())) {
                            player = player3;
                        }
                    } else if (packet instanceof ClientboundSoundPacket clientboundSoundPacket && 
                        clientboundSoundPacket.getSound()
                        .value()
                        .equals(SoundEvents.SHIELD_BREAK.value())) {
                        double var16 = 4.0;
                        for (Attack attack3 : this.pending.values()) {
                            double var13 = attack3.player()
                                .distanceToSqr(clientboundSoundPacket.getX(), clientboundSoundPacket.getY(), clientboundSoundPacket.getZ());
                            if (var13 < var16) {
                                var16 = var13;
                                player = attack3.player();
                            }
                        }
                    }
                    if (player != null) {
                        this.pending.remove(player.getUUID());
                        NotificationsHud.shieldBroken();
                    }
                }
            } else {
                this.reset();
            }
        }
    }

    public void reset() {
        this.pending.clear();
    }

    record Attack(Player player, long time, boolean mainShield, boolean offShield) {
    }
}
