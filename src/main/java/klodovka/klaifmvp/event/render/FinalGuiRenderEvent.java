package klodovka.klaifmvp.event.render;

import lombok.Generated;
import klodovka.klaifmvp.event.Event;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class FinalGuiRenderEvent extends Event {

    private Gui gui;

    private GuiGraphicsExtractor guiGraphicsExtractor;

    private boolean renderScreen;

    private int mouseX;

    private DeltaTracker deltaTracker;

    private int mouseY;

    private boolean renderHud;

    private Minecraft client;

    @Generated
    public int getMouseX() {
        return this.mouseX;
    }

    @Generated
    public Minecraft getClient() {
        return this.client;
    }

    @Generated
    public boolean isRenderHud() {
        return this.renderHud;
    }

    @Generated
    public GuiGraphicsExtractor getGuiGraphicsExtractor() {
        return this.guiGraphicsExtractor;
    }

    @Generated
    public DeltaTracker getDeltaTracker() {
        return this.deltaTracker;
    }

    @Generated
    public Gui getGui() {
        return this.gui;
    }

    @Generated
    public boolean isRenderScreen() {
        return this.renderScreen;
    }

    public FinalGuiRenderEvent set(
        Minecraft client, 
        Gui gui, 
        GuiGraphicsExtractor guiGraphicsExtractor, 
        DeltaTracker deltaTracker, 
        boolean renderHud, 
        boolean renderScreen, 
        int mouseX, 
        int mouseY) {
        this.client = client;
        this.gui = gui;
        this.guiGraphicsExtractor = guiGraphicsExtractor;
        this.deltaTracker = deltaTracker;
        this.renderHud = renderHud;
        this.renderScreen = renderScreen;
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        return this;
    }

    @Generated
    public int getMouseY() {
        return this.mouseY;
    }
}
