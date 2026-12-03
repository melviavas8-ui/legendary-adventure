package klodovka.klaifmvp.event.screen;

import lombok.Generated;
import klodovka.klaifmvp.event.CancellableEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;

public final class ScreenKeyEvent extends CancellableEvent {

    private Screen screen;

    private KeyEvent keyEvent;

    private Action action;

    public ScreenKeyEvent set(Screen screen, KeyEvent keyEvent, Action action) {
        this.screen = screen;
        this.keyEvent = keyEvent;
        this.action = action;
        return this;
    }

    @Generated
    public KeyEvent getKeyEvent() {
        return this.keyEvent;
    }

    @Generated
    public Screen getScreen() {
        return this.screen;
    }

    @Generated
    public Action getAction() {
        return this.action;
    }

    public static enum Action {

        PRESS, RELEASE
    }
}
