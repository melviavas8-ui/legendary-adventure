package klodovka.klaifmvp.module.impl.misc;

import java.util.List;
import java.util.Locale;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.automation.CombatTagTracker;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase;
import klodovka.klaifmvp.friend.FriendManager;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.combat.AuraModule;
import klodovka.klaifmvp.setting.BooleanSetting;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;

public final class AutoTpaAcceptModule extends Module implements MinecraftAccess {

    public final BooleanSetting friendsOnly = this.register(new BooleanSetting("Friends Only", false));

    private static final long ACCEPT_COOLDOWN_MILLIS = 1000L;

    private long lastAcceptAt;

    public final BooleanSetting avoidCombat = this.register(new BooleanSetting("Avoid Combat", true));

    private static final List<String> REQUEST_MARKERS = List.of("has requested teleport", "телепортироваться");

    private boolean isInCombat() {
        if (!CombatTagTracker.INSTANCE.isActive() && this.player().hurtTime <= 0) {
            AuraModule feature = ModuleManager.INSTANCE.getFeature(AuraModule.class);
            return feature != null && feature.getCurrentTarget() != null;
        } else {
            return true;
        }
    }

    public AutoTpaAcceptModule() {
        super("AutoTpaAccept", "Automatically accepts teleport requests", ModuleCategory.MISC, -1);
    }

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPhase() == Phase.PRE && this.player() != null) {
            if (event.getPacket() instanceof ClientboundSystemChatPacket clientboundSystemChatPacket) {
                String string = clientboundSystemChatPacket.content().getString();
                String var4 = string.toLowerCase(Locale.ROOT);
                if (!REQUEST_MARKERS.stream().noneMatch(var4::contains)) {
                    if (!this.avoidCombat.getValue() || !this.isInCombat()) {
                        if (!this.friendsOnly.getValue() || 
                            !FriendManager.INSTANCE.getFriends()
                            .stream()
                            .map(var0 -> var0.toLowerCase(Locale.ROOT))
                            .noneMatch(var4::contains)) {
                            long lastAcceptAt = System.currentTimeMillis();
                            if (lastAcceptAt - this.lastAcceptAt >= 1000L) {
                                this.lastAcceptAt = lastAcceptAt;
                                this.player().connection.sendCommand("tpaccept");
                            }
                        }
                    }
                }
            }
        }
    }
}
