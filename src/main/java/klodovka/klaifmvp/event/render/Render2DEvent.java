package klodovka.klaifmvp.event.render;

import lombok.Generated;
import klodovka.klaifmvp.event.Event;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class Render2DEvent extends Event {

    private DeltaTracker deltaTracker;

    private Gui gui;

    private GuiGraphicsExtractor guiGraphicsExtractor;

    private Minecraft client;

    @Generated
    public GuiGraphicsExtractor getGuiGraphicsExtractor() {
        return this.guiGraphicsExtractor;
    }

    @Generated
    public Gui getGui() {
        return this.gui;
    }

    @Generated
    public DeltaTracker getDeltaTracker() {
        return this.deltaTracker;
    }

    public Render2DEvent set(Minecraft client, Gui gui, GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker) {
        this.client = client;
        this.gui = gui;
        this.guiGraphicsExtractor = guiGraphicsExtractor;
        this.deltaTracker = deltaTracker;
        return this;
    }

    @Generated
    public Minecraft getClient() {
        return this.client;
    }
}
