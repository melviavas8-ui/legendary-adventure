package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.chat.LocalCommandClick;
import klodovka.klaifmvp.command.CommandManager;
import klodovka.klaifmvp.event.EventBus;
import klodovka.klaifmvp.event.EventPool;
import klodovka.klaifmvp.event.screen.ScreenCloseEvent;
import klodovka.klaifmvp.event.screen.ScreenKeyEvent;
import klodovka.klaifmvp.event.screen.ScreenKeyEvent.Action;
import klodovka.klaifmvp.event.screen.ScreenRenderEvent;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import klodovka.klaifmvp.util.UnhookState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.ClickEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Screen.class)
public abstract class ScreenEventsMixin {

    @Shadow
    @Final
    protected Minecraft minecraft;

    @Inject(method = "defaultHandleGameClickEvent", at = @At("HEAD"), cancellable = true)
    private static void daamky$directInvseeClick(ClickEvent event, Minecraft client, Screen screen, CallbackInfo callback) {
        if (!UnhookState.isActive()) {
            if (LocalCommandClick.handle(event, client)) {
                callback.cancel();
            }
        }
    }

    @Inject(method = "onClose", at = @At("HEAD"), cancellable = true)
    private void onClose(CallbackInfo callback) {
        if (EventBus.hasListeners(ScreenCloseEvent.class)) {
            if (EventBus.call(EventPool.SCREEN_CLOSE.set(this.minecraft, (Screen) (Object) (Object) this)).isCancelled()) {
                callback.cancel();
            }
        }
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void onExtractRenderState(
        GuiGraphicsExtractor guiGraphicsExtractor, 
        int mouseX, 
        int mouseY, 
        float partialTick, 
        CallbackInfo callback) {
        if (EventBus.hasListeners(ScreenRenderEvent.class)) {
            if (EventBus.call(EventPool.SCREEN_RENDER.set(
                (Screen) (Object) (Object) this, 
                guiGraphicsExtractor, 
                mouseX, 
                mouseY, 
                partialTick))
                .isCancelled()) {
                callback.cancel();
            }
        }
    }

    @ModifyVariable(method = "extractRenderState", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private int maskMouseXWhenOverlayOpen(int var1) {
        return ClickGuiManager.isOpen() ? -536870912 : var1;
    }

    @ModifyVariable(method = "extractRenderState", at = @At("HEAD"), ordinal = 1, argsOnly = true)
    private int maskMouseYWhenOverlayOpen(int var1) {
        return ClickGuiManager.isOpen() ? -536870912 : var1;
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void onKeyPressed(KeyEvent keyEvent, CallbackInfoReturnable<Boolean> callback) {
        if (EventBus.hasListeners(ScreenKeyEvent.class)) {
            if (EventBus.call(EventPool.SCREEN_KEY.set((Screen) (Object) (Object) this, keyEvent, Action.PRESS)).isCancelled()) {
                callback.setReturnValue(true);
            }
        }
    }

    @Inject(method = "clickCommandAction", at = @At("HEAD"), cancellable = true)
    private static void onClickCommandAction(LocalPlayer player, String var1, Screen screen, CallbackInfo callback) {
        String message = var1;
        if (var1 != null && 
            var1.startsWith("/") && 
            var1.length() > 1 && 
            !var1.substring(1)
            .startsWith("/") && 
            var1.substring(1)
            .startsWith(CommandManager.INSTANCE.getPrefix())) {
            message = var1.substring(1);
        }
        if (CommandManager.INSTANCE.handleChat(message)) {
            if (screen != null && Minecraft.getInstance().gui.screen() != screen) {
                Minecraft.getInstance().gui.setScreen(screen);
            }
            callback.cancel();
        }
    }
}
