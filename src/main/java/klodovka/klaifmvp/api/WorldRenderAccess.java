package klodovka.klaifmvp.api;

import klodovka.klaifmvp.render.RenderContext;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;

public interface WorldRenderAccess extends MinecraftAccess {

    default GameRenderer gameRenderer3D() {
        return RenderContext.state3D().getGameRenderer();
    }

    default boolean isInRender3D() {
        return RenderContext.state3D().isActive();
    }

    default DeltaTracker deltaTracker() {
        return RenderContext.state3D().getDeltaTracker();
    }
}
