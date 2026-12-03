package klodovka.klaifmvp.event;

import lombok.Generated;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;

public final class Render3DEvent extends Event {

    private Minecraft client;

    private GameRenderer gameRenderer;

    private DeltaTracker deltaTracker;

    @Generated
    public DeltaTracker getDeltaTracker() {
        return this.deltaTracker;
    }

    @Generated
    public Minecraft getClient() {
        return this.client;
    }

    public Render3DEvent set(Minecraft client, GameRenderer gameRenderer, DeltaTracker deltaTracker) {
        this.client = client;
        this.gameRenderer = gameRenderer;
        this.deltaTracker = deltaTracker;
        return this;
    }

    @Generated
    public GameRenderer getGameRenderer() {
        return this.gameRenderer;
    }
}
