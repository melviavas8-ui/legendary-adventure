package klodovka.klaifmvp.module.impl.visual;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import klodovka.klaifmvp.applause.ApplauseFrames.Frame;
import klodovka.klaifmvp.applause.ApplauseHitTracker;
import klodovka.klaifmvp.applause.ApplausePose;
import klodovka.klaifmvp.applause.ApplausePose.Pose;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

public final class KillApplauseModule extends Module {

    private final Map<UUID, Act> audience;

    public final NumberSetting radius = this.register(new NumberSetting("Radius", 12.0, 4.0, 24.0, 1.0, "m"));

    public final NumberSetting duration = this.register(new NumberSetting("Duration", 4.0, 2.0, 8.0, 0.5, "s"));

    private final ApplauseHitTracker credit = new ApplauseHitTracker();

    public KillApplauseModule() {
        super("KillApplause", "Nearby mobs applaud your kills", ModuleCategory.VISUAL, -1);
        this.audience = new HashMap<>();
    }

    @Subscribe
    public void packet(PacketReceiveEvent event) {
        if (event.getPhase() == Phase.PRE) {
            Packet packet = event.getPacket();
            if (packet instanceof ClientboundDamageEventPacket || packet instanceof ClientboundEntityEventPacket) {
                Minecraft client = Minecraft.getInstance();
                ClientLevel level = client.level;
                if (level != null && client.player != null) {
                    client.execute(() -> {
                        if (this.isEnabled() && client.level == level && client.player != null) {
                            long var4x = System.nanoTime();
                            if (packet instanceof ClientboundDamageEventPacket clientboundDamageEventPacket) {
                                Entity entity = level.getEntity(clientboundDamageEventPacket.entityId());
                                if (entity instanceof LivingEntity && entity != client.player) {
                                    this.credit.damage(entity.getUUID(), clientboundDamageEventPacket.sourceCauseId() == client.player.getId(), var4x);
                                }
                            } else if (packet instanceof ClientboundEntityEventPacket clientboundEntityEventPacket && 
                                clientboundEntityEventPacket.getEventId() == 3 && 
                                clientboundEntityEventPacket.getEntity(level) instanceof LivingEntity entity2) {
                                this.killed(entity2, var4x);
                            }
                        }
                    });
                }
            }
        }
    }

    @Subscribe
    public void leave(WorldLeaveEvent event) {
        this.clear();
    }

    @Override
    public void onDisable() {
        this.clear();
    }

    @Subscribe
    public void tick(GameTickEvent event) {
        Minecraft client = event.getClient();
        if (client.level != null && client.player != null) {
            long var3 = System.nanoTime();
            this.credit.prune(var3);
            var uUIDs = this.credit.pending();
            for (Entity entity : client.level.entitiesForRendering()) {
                if (entity instanceof LivingEntity entity2 && entity2.isDeadOrDying() && uUIDs.contains(entity2.getUUID())) {
                    this.killed(entity2, var3);
                }
            }
            this.audience.entrySet().removeIf(entry -> (var3 - entry.getValue().start) / 1.0E9 > entry.getValue().duration);
        } else {
            this.clear();
        }
    }

    private void killed(LivingEntity entity, long var2) {
        if (this.credit.death(entity.getUUID(), var2)) {
            Minecraft client = Minecraft.getInstance();
            if (client.player != null && client.level != null && client.player.isAlive()) {
                double var5 = this.radius.getValue();
                for (Mob mob : client.level.getEntitiesOfClass(Mob.class, client.player.getBoundingBox().inflate(var5))) {
                    if (mob != entity && mob.isAlive() && !mob.isInvisible() && !(mob.distanceToSqr(client.player) > var5 * var5)) {
                        long var9 = Math.floorMod(mob.getUUID().hashCode(), 170) * 1000000L;
                        this.audience.put(mob.getUUID(), new Act(var2 + var9, this.duration.getValue()));
                    }
                }
            }
        }
    }

    public Frame frame(LivingEntity entity) {
        if (entity instanceof Mob && entity.isAlive() && !entity.isInvisible()) {
            Act act = this.audience.get(entity.getUUID());
            LocalPlayer player = Minecraft.getInstance().player;
            if (act != null && player != null) {
                Pose pose = ApplausePose.pose((System.nanoTime() - act.start) / 1.0E9, act.duration);
                if (pose.weight() == 0.0F) {
                    return null;
                } else {
                    float facing = (float) Math.toDegrees(Math.atan2(player.getZ() - entity.getZ(), player.getX() - entity.getX())) - 90.0F;
                    return new Frame(pose.weight(), pose.closure(), facing);
                }
            } else {
                return null;
            }
        } else {
            return null;
        }
    }

    private void clear() {
        this.credit.clear();
        this.audience.clear();
    }

    record Act(long start, double duration) {
    }
}
