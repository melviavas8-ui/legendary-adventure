package klodovka.klaifmvp.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Hud.class)
public interface HudOverlayOptimizationMixin {

    @Invoker("extractCameraOverlays")
    void daamky$optimization$extractCameraOverlays(GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker);

    @Invoker("extractCrosshair")
    void daamky$optimization$extractCrosshair(GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker);
}
