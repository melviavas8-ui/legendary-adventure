package klodovka.klaifmvp.event.client;

import lombok.Generated;
import klodovka.klaifmvp.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

public final class WorldLeaveEvent extends Event {

    private Minecraft client;

    private ClientLevel level;

    public WorldLeaveEvent set(Minecraft client, ClientLevel level) {
        this.client = client;
        this.level = level;
        return this;
    }

    @Generated
    public Minecraft getClient() {
        return this.client;
    }

    @Generated
    public ClientLevel getLevel() {
        return this.level;
    }
}
