package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import klodovka.klaifmvp.optimization.HudRenderCache;
import klodovka.klaifmvp.screen.editor.HandsEditorScreen;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.components.toasts.ToastManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class GuiOptimizationMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void daamky$optimization$hudFrame(DeltaTracker deltaTracker, boolean var2, boolean var3, CallbackInfo callback) {
        HudRenderCache.beginFrame(var2);
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"))
    private void daamky$optimization$hud(Hud hud, GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker, Operation<Void> operation) {
        if (!HudRenderCache.active()) {
            operation.call(new Object[] { hud, guiGraphicsExtractor, deltaTracker });
        } else if (!HudRenderCache.skipExtraction()) {
            HudRenderCache.suppressLiveParts = true;
            try {
                operation.call(new Object[] { hud, guiGraphicsExtractor, deltaTracker });
            } finally {
                HudRenderCache.suppressLiveParts = false;
            }
        } else {
            this.minecraft.gameRenderer.gameRenderState().guiRenderState.isHudHidden = hud.isHidden();
        }
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractSavingIndicator(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"))
    private void daamky$optimization$savingIndicator(Hud hud, GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker, Operation<Void> operation) {
        if (!HandsEditorScreen.active()) {
            if (!HudRenderCache.skipExtraction()) {
                operation.call(new Object[] { hud, guiGraphicsExtractor, deltaTracker });
            }
        }
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/toasts/ToastManager;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
    private void daamky$optimization$toasts(ToastManager toastManager, GuiGraphicsExtractor guiGraphicsExtractor, Operation<Void> operation) {
        if (!HandsEditorScreen.active()) {
            if (!HudRenderCache.skipExtraction()) {
                operation.call(new Object[] { toastManager, guiGraphicsExtractor });
            }
        }
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractDebugOverlay(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
    private void daamky$optimization$debugOverlay(Hud hud, GuiGraphicsExtractor guiGraphicsExtractor, Operation<Void> operation) {
        if (!HandsEditorScreen.active()) {
            if (!HudRenderCache.skipExtraction()) {
                operation.call(new Object[] { hud, guiGraphicsExtractor });
            }
        }
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractDeferredSubtitles()V"))
    private void daamky$optimization$subtitles(Hud hud, Operation<Void> operation) {
        if (!HandsEditorScreen.active()) {
            if (!HudRenderCache.skipExtraction()) {
                operation.call(new Object[] { hud });
            }
        }
    }
}
