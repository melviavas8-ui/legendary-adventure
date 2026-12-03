package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import klodovka.klaifmvp.animation.HudVisibilityAnimation;
import klodovka.klaifmvp.module.impl.visual.RemovalsModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BossHealthOverlay.class)
public abstract class BossHealthLayoutMixin {

    @WrapMethod(method = "extractRenderState")
    private void daamky$avoidTab(GuiGraphicsExtractor guiGraphicsExtractor, Operation<Void> operation) {
        int var3 = ((BossHealthEventsAccessor) (Object) (Object) this).blade$getEvents().size();
        int var4 = Math.min(var3, Math.max(1, (int) Math.ceil((guiGraphicsExtractor.guiHeight() / 3 - 12) / 19.0)));
        float bossOffset = var3 != 0 && 
            !RemovalsModule.shouldRemoveBossBar() ? HudVisibilityAnimation.INSTANCE.offset(
            guiGraphicsExtractor.guiWidth() / 2.0F - 100.0F, 
            3.0F, 
            200.0F, 
            19 * var4, 
            guiGraphicsExtractor.guiHeight()) : 0.0F;
        HudVisibilityAnimation.INSTANCE.bossOffset(bossOffset);
        guiGraphicsExtractor.pose().pushMatrix();
        try {
            guiGraphicsExtractor.pose().translate(0.0F, bossOffset);
            operation.call(new Object[] { guiGraphicsExtractor });
        } finally {
            guiGraphicsExtractor.pose().popMatrix();
        }
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void onExtractRenderState(GuiGraphicsExtractor guiGraphicsExtractor, CallbackInfo callback) {
        if (RemovalsModule.shouldRemoveBossBar()) {
            callback.cancel();
        }
    }
}
