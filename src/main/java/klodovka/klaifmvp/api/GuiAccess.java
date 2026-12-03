package klodovka.klaifmvp.api;

import klodovka.klaifmvp.render.RenderContext;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public interface GuiAccess extends MinecraftAccess {

    default DeltaTracker deltaTracker() {
        return RenderContext.state2D().getDeltaTracker();
    }

    default boolean isInRender2D() {
        return RenderContext.state2D().isActive();
    }

    default GuiGraphicsExtractor guiGraphicsExtractor() {
        return RenderContext.state2D().getGuiGraphicsExtractor();
    }

    default Gui gui() {
        return RenderContext.state2D().getGui();
    }
}
