package klodovka.klaifmvp.event.screen;

import lombok.Generated;
import klodovka.klaifmvp.event.CancellableEvent;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

public final class ScreenRenderEvent extends CancellableEvent {

    private GuiGraphicsExtractor guiGraphicsExtractor;

    private float partialTick;

    private int mouseX;

    private int mouseY;

    private Screen screen;

    @Generated
    public float getPartialTick() {
        return this.partialTick;
    }

    @Generated
    public int getMouseY() {
        return this.mouseY;
    }

    @Generated
    public Screen getScreen() {
        return this.screen;
    }

    public ScreenRenderEvent set(Screen screen, GuiGraphicsExtractor guiGraphicsExtractor, int mouseX, int mouseY, float partialTick) {
        this.screen = screen;
        this.guiGraphicsExtractor = guiGraphicsExtractor;
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        this.partialTick = partialTick;
        return this;
    }

    @Generated
    public GuiGraphicsExtractor getGuiGraphicsExtractor() {
        return this.guiGraphicsExtractor;
    }

    @Generated
    public int getMouseX() {
        return this.mouseX;
    }
}
