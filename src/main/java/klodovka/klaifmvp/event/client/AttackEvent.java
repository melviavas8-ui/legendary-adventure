package klodovka.klaifmvp.event.client;

import lombok.Generated;
import klodovka.klaifmvp.event.CancellableEvent;
import net.minecraft.client.Minecraft;

public final class AttackEvent extends CancellableEvent {

    private Minecraft client;

    public AttackEvent set(Minecraft client) {
        this.client = client;
        return this;
    }

    @Generated
    public Minecraft getClient() {
        return this.client;
    }
}
