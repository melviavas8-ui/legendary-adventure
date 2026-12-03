package klodovka.klaifmvp.event.client;

import lombok.Generated;
import klodovka.klaifmvp.event.Event;
import klodovka.klaifmvp.event.TickContext;
import net.minecraft.client.Minecraft;

public final class GameTickEvent extends Event {

    private Minecraft client;

    private TickContext context;

    @Generated
    public TickContext getContext() {
        return this.context;
    }

    public GameTickEvent set(Minecraft client, TickContext context) {
        this.client = client;
        this.context = context;
        return this;
    }

    @Generated
    public Minecraft getClient() {
        return this.client;
    }
}
