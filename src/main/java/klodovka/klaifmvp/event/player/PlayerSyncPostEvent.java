package klodovka.klaifmvp.event.player;

import lombok.Generated;
import klodovka.klaifmvp.event.Event;
import net.minecraft.client.player.LocalPlayer;

public final class PlayerSyncPostEvent extends Event {

    private LocalPlayer player;

    public PlayerSyncPostEvent set(LocalPlayer player) {
        this.player = player;
        return this;
    }

    @Generated
    public LocalPlayer getPlayer() {
        return this.player;
    }
}
