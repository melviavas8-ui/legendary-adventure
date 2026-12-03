package klodovka.klaifmvp.event.client;

import lombok.Generated;
import klodovka.klaifmvp.event.Event;
import net.minecraft.client.Minecraft;

public final class ClientStartEvent extends Event {

    private Minecraft client;

    public ClientStartEvent set(Minecraft client) {
        this.client = client;
        return this;
    }

    @Generated
    public Minecraft getClient() {
        return this.client;
    }
}
