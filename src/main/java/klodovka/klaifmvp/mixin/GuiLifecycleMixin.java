package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.bot.BotManager;
import klodovka.klaifmvp.event.EventBus;
import klodovka.klaifmvp.event.EventPool;
import klodovka.klaifmvp.event.render.FinalGuiRenderEvent;
import klodovka.klaifmvp.module.impl.misc.AutoSellModule;
import klodovka.klaifmvp.module.impl.misc.GodModeModule;
import klodovka.klaifmvp.module.impl.player.GriefJoinerModule;
import klodovka.klaifmvp.render.RenderContext;
import klodovka.klaifmvp.screen.editor.HandsEditorScreen;
import klodovka.klaifmvp.screen.menu.MainMenuScreen;
import klodovka.klaifmvp.util.UnhookState;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(Gui.class)
public abstract class GuiLifecycleMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void daamky$backgroundSell(Screen screen, CallbackInfo callback) {
        if (BotManager.INSTANCE.background()) {
            callback.cancel();
        } else if (GriefJoinerModule.hideSelectorScreen(screen)) {
            callback.cancel();
        } else {
            if (AutoSellModule.hideSellScreen(screen)) {
                callback.cancel();
            }
        }
    }

    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void prepareGodModeForScreen(Screen screen, CallbackInfo callback) {
        if (GodModeModule.onScreenOpening(screen)) {
            callback.cancel();
        }
    }

    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen daamky$mainMenu(Screen screen) {
        return (Screen) (!UnhookState.isActive() && 
            screen != null && 
            screen.getClass() == TitleScreen.class ? new MainMenuScreen() : screen);
    }

    @Inject(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;applyCursor(Lcom/mojang/blaze3d/platform/Window;)V"), locals = LocalCapture.CAPTURE_FAILHARD)
    private void onExtractFinalRenderState(
        DeltaTracker deltaTracker, 
        boolean renderHud, 
        boolean renderScreen, 
        CallbackInfo callback, 
        ProfilerFiller profilerFiller, 
        int mouseX, 
        int mouseY, 
        GuiGraphicsExtractor guiGraphicsExtractor) {
        if (!HandsEditorScreen.active()) {
            if (EventBus.hasListeners(FinalGuiRenderEvent.class)) {
                EventBus.call(EventPool.FINAL_GUI_RENDER.set(
                    this.minecraft, 
                    (Gui) (Object) (Object) this, 
                    guiGraphicsExtractor, 
                    deltaTracker, 
                    renderHud, 
                    renderScreen, 
                    mouseX, 
                    mouseY));
            }
        }
    }

    @Inject(method = "setOverlay", at = @At("HEAD"))
    private void onSetOverlay(Overlay overlay, CallbackInfo callback) {
        if (overlay == null) {
            RenderContext.overlayStartTime = -1L;
        }
    }
}
