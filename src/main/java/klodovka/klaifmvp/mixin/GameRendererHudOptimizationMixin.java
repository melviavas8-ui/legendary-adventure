package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import klodovka.klaifmvp.optimization.HudExtraction;
import klodovka.klaifmvp.optimization.HudRenderCache;
import klodovka.klaifmvp.render.HudBounds;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GameRenderer.class)
public class GameRendererHudOptimizationMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;render()V"))
    private void daamky$optimization$drawHud(GuiRenderer guiRenderer, Operation<Void> operation) {
        DeltaTracker deltaTracker = this.minecraft.getDeltaTracker();
        if (!HudRenderCache.active()) {
            GuiGraphicsExtractor guiGraphicsExtractor = new GuiGraphicsExtractor(this.minecraft, ((GameRenderer) (Object) (Object) this).gameRenderState().guiRenderState, 0, 0);
            ((GuiHudLayerAccessor) ((GameRenderer) (Object) (Object) this).gameRenderState().guiRenderState).daamky$extractInHudLayer(() -> HudExtraction.extractMinimalTags(this.minecraft, guiGraphicsExtractor, deltaTracker));
            operation.call(new Object[] { guiRenderer });
        } else {
            if (!HudRenderCache.skipExtraction()) {
                HudRenderCache.drawIntoTexture(() -> operation.call(new Object[] { guiRenderer }));
            }
            if (!this.minecraft.gui.hud.isHidden()) {
                GuiGraphicsExtractor guiGraphicsExtractor2 = new GuiGraphicsExtractor(this.minecraft, ((GameRenderer) (Object) (Object) this).gameRenderState().guiRenderState, 0, 0);
                HudOverlayOptimizationMixin hudOverlayOptimizationMixin = (HudOverlayOptimizationMixin) this.minecraft.gui.hud;
                hudOverlayOptimizationMixin.daamky$optimization$extractCameraOverlays(guiGraphicsExtractor2, deltaTracker);
                hudOverlayOptimizationMixin.daamky$optimization$extractCrosshair(guiGraphicsExtractor2, deltaTracker);
                operation.call(new Object[] { guiRenderer });
            }
            HudRenderCache.composite();
            if (!this.minecraft.gui.hud.isHidden()) {
                HudBounds.beginHudFrame();
                GuiGraphicsExtractor guiGraphicsExtractor3 = new GuiGraphicsExtractor(this.minecraft, ((GameRenderer) (Object) (Object) this).gameRenderState().guiRenderState, 0, 0);
                HudExtraction.extract(this.minecraft, guiGraphicsExtractor3, deltaTracker);
                HudExtraction.extractMinimalTags(this.minecraft, guiGraphicsExtractor3, deltaTracker);
                operation.call(new Object[] { guiRenderer });
            }
        }
    }
}
