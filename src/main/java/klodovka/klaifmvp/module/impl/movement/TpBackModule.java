package klodovka.klaifmvp.module.impl.movement;

import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.DisconnectEvent;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundPlayerCombatKillPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class TpBackModule extends Module {

    private volatile boolean teleportAcknowledged;

    private boolean positionSentThisTick;

    private ServerboundMovePlayerPacket returnPacket;

    private volatile DeathPoint lastAlive;

    private int waitTicks;

    private boolean attempted;

    private volatile DeathPoint death;

    private volatile boolean respawnSeen;

    public TpBackModule() {
        super("TpBack", "Attempts one packet return to the death location after respawning", ModuleCategory.MOVEMENT, -1);
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.reset();
    }

    private void reset() {
        this.lastAlive = this.death = null;
        this.respawnSeen = this.teleportAcknowledged = this.attempted = false;
        this.positionSentThisTick = false;
        this.returnPacket = null;
        this.waitTicks = 0;
    }

    private void prepareReturn(Minecraft client, PacketSendEvent event) {
        DeathPoint deathPoint = this.death;
        LocalPlayer player = client.player;
        if (!this.attempted && 
            deathPoint != null && 
            player != null && 
            client.level != null && 
            !player.isDeadOrDying() && 
            !player.isPassenger() && 
            player.connection.getConnection() == deathPoint.connection()) {
            this.attempted = true;
            if (!client.level.dimension().equals(deathPoint.dimension())) {
                ChatMessages.error("TpBack: пакетный возврат между измерениями невозможен.");
                this.setEnabled(false);
            } else {
                Vec3 vector = deathPoint.position();
                if (!Double.isFinite(vector.x) || 
                    !Double.isFinite(vector.y) || 
                    !Double.isFinite(vector.z) || 
                    Math.abs(vector.x) > 2.9999984E7 || 
                    Math.abs(vector.z) > 2.9999984E7 || 
                    vector.y < client.level.getMinY() || 
                    vector.y >= client.level.getMaxY()) {
                    ChatMessages.error("TpBack: точка смерти находится вне границ мира.");
                    this.setEnabled(false);
                } else if (player.position().distanceToSqr(vector) <= 2.25) {
                    ChatMessages.info("TpBack: сервер уже вернул к месту смерти.");
                    this.setEnabled(false);
                } else {
                    this.returnPacket = new PosRot(vector.x, vector.y, vector.z, player.getYRot(), player.getXRot(), false, false);
                    event.setPacket(this.returnPacket);
                }
            }
        }
    }

    @Subscribe(priority = 100)
    public void onPacketReceive(PacketReceiveEvent event) {
        DeathPoint death = this.lastAlive;
        if (event.getPhase() == klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase.PRE && 
            death != null && 
            death.connection() == event.getConnection()) {
            if (event.getPacket() instanceof ClientboundPlayerCombatKillPacket clientboundPlayerCombatKillPacket && 
                clientboundPlayerCombatKillPacket.playerId() == death.player()
                .getId() || 
                event.getPacket() instanceof ClientboundSetHealthPacket clientboundSetHealthPacket && 
                clientboundSetHealthPacket.getHealth() <= 0.0F) {
                if (this.death == null) {
                    this.death = death;
                }
            } else if (event.getPacket() instanceof ClientboundRespawnPacket && this.death != null) {
                this.respawnSeen = true;
                this.teleportAcknowledged = false;
            }
        }
    }

    @Override
    public void onDisable() {
        this.reset();
    }

    @Subscribe(priority = -100)
    public void onPacketSend(PacketSendEvent event) {
        Minecraft client = Minecraft.getInstance();
        if (client.isSameThread()) {
            if (event.getPhase() == klodovka.klaifmvp.event.network.PacketSendEvent.Phase.POST) {
                if (event.getPacket() instanceof ServerboundClientTickEndPacket) {
                    this.positionSentThisTick = false;
                }
                if (event.getPacket() instanceof ServerboundMovePlayerPacket serverboundMovePlayerPacket && 
                    serverboundMovePlayerPacket.hasPosition()) {
                    this.positionSentThisTick = true;
                }
                if (event.getPacket() == this.returnPacket && this.returnPacket != null) {
                    if (client.player != null && 
                        this.death != null && 
                        client.player.connection.getConnection() == this.death.connection()) {
                        client.player.setPos(this.death.position());
                        client.player.setDeltaMovement(Vec3.ZERO);
                        client.player.setOnGround(false);
                        client.player.fallDistance = 0.0;
                    }
                    ChatMessages.info("TpBack: отправлена одна попытка возврата. Модуль выключен.");
                    this.setEnabled(false);
                } else if (event.getPacket() instanceof ServerboundAcceptTeleportationPacket && 
                    this.death != null && 
                    this.respawnSeen && 
                    this.death.connection() == event.getConnection()) {
                    this.teleportAcknowledged = true;
                }
            } else if (event.getPacket() instanceof ServerboundMovePlayerPacket && 
                this.death != null && 
                this.respawnSeen && 
                this.teleportAcknowledged && 
                !this.positionSentThisTick && 
                this.death.connection() == event.getConnection()) {
                this.prepareReturn(client, event);
            }
        }
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        this.reset();
    }

    private static DeathPoint snapshot(Minecraft client) {
        return new DeathPoint(client.player.position(), client.level.dimension(), client.player.connection.getConnection(), client.player);
    }

    @Override
    public void onEnable() {
        this.reset();
        Minecraft client = Minecraft.getInstance();
        if (client.player != null && client.level != null) {
            this.lastAlive = snapshot(client);
        }
    }

    @Subscribe(priority = 100)
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        LocalPlayer player = client.player;
        if (player != null && client.level != null) {
            if (this.lastAlive != null && this.lastAlive.connection() != player.connection.getConnection()) {
                this.reset();
            }
            if (!player.isDeadOrDying()) {
                if (this.death == null) {
                    this.lastAlive = snapshot(client);
                } else if (this.respawnSeen) {
                    if (++this.waitTicks > 100) {
                        ChatMessages.error("TpBack: не получено подтверждение телепорта после возрождения.");
                        this.setEnabled(false);
                    }
                }
            } else {
                if (!this.respawnSeen && (this.death == null || this.death.player() == player)) {
                    this.death = snapshot(client);
                }
            }
        }
    }

    record DeathPoint(Vec3 position, ResourceKey<Level> dimension, Connection connection, LocalPlayer player) {
    }
}
