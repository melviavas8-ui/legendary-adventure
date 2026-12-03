package klodovka.klaifmvp.event.client;

import lombok.Generated;
import klodovka.klaifmvp.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public final class DisconnectEvent extends Event {

    private Screen screen;

    private Minecraft client;

    private boolean transferring;

    private boolean resetting;

    @Generated
    public boolean isResetting() {
        return this.resetting;
    }

    @Generated
    public Minecraft getClient() {
        return this.client;
    }

    public DisconnectEvent set(Minecraft client, Screen screen, boolean transferring, boolean resetting) {
        this.client = client;
        this.screen = screen;
        this.transferring = transferring;
        this.resetting = resetting;
        return this;
    }

    @Generated
    public Screen getScreen() {
        return this.screen;
    }

    @Generated
    public boolean isTransferring() {
        return this.transferring;
    }
}
