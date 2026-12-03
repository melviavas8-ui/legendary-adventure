package klodovka.klaifmvp.event.screen;

import lombok.Generated;
import klodovka.klaifmvp.event.CancellableEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public final class ScreenOpenEvent extends CancellableEvent {

    private Screen screen;

    private Minecraft client;

    @Generated
    public Minecraft getClient() {
        return this.client;
    }

    @Generated
    public Screen getScreen() {
        return this.screen;
    }

    public ScreenOpenEvent set(Minecraft client, Screen screen) {
        this.client = client;
        this.screen = screen;
        return this;
    }
}
