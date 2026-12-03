package klodovka.klaifmvp.event.screen;

import lombok.Generated;
import klodovka.klaifmvp.event.CancellableEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;

public final class ScreenMouseButtonEvent extends CancellableEvent {

    private Screen screen;

    private MouseButtonEvent mouseButtonEvent;

    private double dragY;

    private double dragX;

    private Action action;

    @Generated
    public MouseButtonEvent getMouseButtonEvent() {
        return this.mouseButtonEvent;
    }

    @Generated
    public double getDragX() {
        return this.dragX;
    }

    @Generated
    public double getDragY() {
        return this.dragY;
    }

    @Generated
    public Action getAction() {
        return this.action;
    }

    public ScreenMouseButtonEvent set(Screen screen, MouseButtonEvent mouseButtonEvent, Action action, double dragX, double dragY) {
        this.screen = screen;
        this.mouseButtonEvent = mouseButtonEvent;
        this.action = action;
        this.dragX = dragX;
        this.dragY = dragY;
        return this;
    }

    @Generated
    public Screen getScreen() {
        return this.screen;
    }

    public static enum Action {

        CLICK, RELEASE, DRAG
    }
}
