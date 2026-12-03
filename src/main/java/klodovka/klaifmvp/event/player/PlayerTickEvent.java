package klodovka.klaifmvp.event.player;

import lombok.Generated;
import klodovka.klaifmvp.event.Event;
import net.minecraft.client.player.LocalPlayer;

public final class PlayerTickEvent extends Event {

    private Phase phase;

    private LocalPlayer player;

    public boolean isPost() {
        return this.phase == Phase.POST;
    }

    @Generated
    public Phase getPhase() {
        return this.phase;
    }

    public PlayerTickEvent set(LocalPlayer player, Phase phase) {
        this.player = player;
        this.phase = phase;
        return this;
    }

    public boolean isPre() {
        return this.phase == Phase.PRE;
    }

    @Generated
    public LocalPlayer getPlayer() {
        return this.player;
    }

    public static enum Phase {

        PRE, POST
    }
}
