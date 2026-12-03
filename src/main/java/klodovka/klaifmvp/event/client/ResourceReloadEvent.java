package klodovka.klaifmvp.event.client;

import lombok.Generated;
import klodovka.klaifmvp.event.Event;
import net.minecraft.client.Minecraft;

public final class ResourceReloadEvent extends Event {

    private Minecraft client;

    @Generated
    public Minecraft getClient() {
        return this.client;
    }

    public ResourceReloadEvent set(Minecraft client) {
        this.client = client;
        return this;
    }
}
