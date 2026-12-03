package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import klodovka.klaifmvp.animation.ScreenTransitionAnimation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenBackgroundMixin {

    @Unique
    private float daamky$renderingOffset;

    @Inject(method = "added", at = @At("HEAD"))
    private void daamky$screenOpened(CallbackInfo callback) {
        ScreenTransitionAnimation.opened((Screen) (Object) (Object) this);
    }

    @WrapMethod(method = "extractRenderStateWithTooltipAndSubtitles")
    private void daamky$animateInventory(
        GuiGraphicsExtractor guiGraphicsExtractor, 
        int var2, 
        int var3, 
        float var4, 
        Operation<Void> operation) {
        float daamky$renderingOffset = ScreenTransitionAnimation.beginFrame((Screen) (Object) (Object) this);
        if (daamky$renderingOffset == 0.0F) {
            operation.call(new Object[] { guiGraphicsExtractor, var2, var3, var4 });
        } else {
            this.daamky$renderingOffset = daamky$renderingOffset;
            guiGraphicsExtractor.pose().pushMatrix();
            try {
                guiGraphicsExtractor.pose().translate(0.0F, daamky$renderingOffset);
                operation.call(new Object[] { guiGraphicsExtractor, var2, (int) Math.floor(var3 - daamky$renderingOffset), var4 });
            } finally {
                guiGraphicsExtractor.pose().popMatrix();
                this.daamky$renderingOffset = 0.0F;
            }
        }
    }

    @WrapMethod(method = "extractBackground")
    private void daamky$stationaryWorldBackground(
        GuiGraphicsExtractor guiGraphicsExtractor, 
        int var2, 
        int var3, 
        float var4, 
        Operation<Void> operation) {
        if (this.daamky$renderingOffset == 0.0F) {
            operation.call(new Object[] { guiGraphicsExtractor, var2, var3, var4 });
        } else {
            guiGraphicsExtractor.pose().pushMatrix();
            try {
                guiGraphicsExtractor.pose().translate(0.0F, -this.daamky$renderingOffset);
                operation.call(new Object[] { guiGraphicsExtractor, var2, (int) Math.floor(var3 + this.daamky$renderingOffset), var4 });
            } finally {
                guiGraphicsExtractor.pose().popMatrix();
            }
        }
    }
}
