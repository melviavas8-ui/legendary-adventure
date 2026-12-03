package klodovka.klaifmvp.automation;

import java.util.List;
import java.util.Locale;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldJoinEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.combat.AuraModule;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.world.entity.player.Player;

public final class CombatTagTracker {

    private volatile long activeUntil;

    public static final CombatTagTracker INSTANCE = new CombatTagTracker();

    private static final List<String> ENABLE_MARKERS = List.of(
        "pvp mode enabled", 
        "combat mode enabled", 
        "режим pvp активирован", 
        "режим боя активирован", 
        "до конца pvp", 
        "до конца режима боя");

    private volatile boolean serverTagged;

    private static final long LOCAL_COMBAT_MILLIS = 10000L;

    private static final List<String> DISABLE_MARKERS = List.of(
        "pvp mode disabled", 
        "combat mode disabled", 
        "режим pvp деактивирован", 
        "режим боя деактивирован", 
        "you are no longer in combat");

    public void markCombatFor(long var1) {
        this.activeUntil = Math.max(this.activeUntil, System.currentTimeMillis() + Math.max(0L, var1));
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.reset();
    }

    private void reset() {
        this.activeUntil = 0L;
        this.serverTagged = false;
    }

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPhase() == Phase.PRE && event.getPacket() instanceof ClientboundSystemChatPacket clientboundSystemChatPacket) {
            String var4 = clientboundSystemChatPacket.content().getString().toLowerCase(Locale.ROOT);
            if (DISABLE_MARKERS.stream().anyMatch(var4::contains)) {
                this.serverTagged = false;
                this.activeUntil = 0L;
            } else if (ENABLE_MARKERS.stream().anyMatch(var4::contains)) {
                this.serverTagged = true;
            }
        }
    }

    @Subscribe
    public void onWorldJoin(WorldJoinEvent event) {
        this.reset();
    }

    public boolean isActive() {
        return this.serverTagged || System.currentTimeMillis() < this.activeUntil;
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        LocalPlayer player = event.getClient().player;
        if (player != null) {
            if (player.hurtTime > 0 && player.getLastHurtByMob() instanceof Player) {
                this.markCombatFor(10000L);
            }
            AuraModule enabled = ModuleManager.INSTANCE.getEnabled(AuraModule.class);
            if (enabled != null && enabled.getCurrentTarget() instanceof Player) {
                this.markCombatFor(10000L);
            }
        }
    }

    private CombatTagTracker() {
    }
}
