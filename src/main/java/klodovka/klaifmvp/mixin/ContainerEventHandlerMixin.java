package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.event.EventBus;
import klodovka.klaifmvp.event.EventPool;
import klodovka.klaifmvp.event.screen.ScreenKeyEvent;
import klodovka.klaifmvp.event.screen.ScreenMouseButtonEvent;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ContainerEventHandler.class)
public interface ContainerEventHandlerMixin {

    @Inject(method = "keyReleased", at = @At("HEAD"), cancellable = true)
    private void onKeyReleased(KeyEvent keyEvent, CallbackInfoReturnable<Boolean> callback) {
        if (((Object) this) instanceof Screen screen && EventBus.hasListeners(ScreenKeyEvent.class)) {
            if (EventBus.call(EventPool.SCREEN_KEY.set(screen, keyEvent, klodovka.klaifmvp.event.screen.ScreenKeyEvent.Action.RELEASE))
                .isCancelled()) {
                callback.setReturnValue(true);
            }
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void onMouseClicked(MouseButtonEvent mouseEvent, boolean var2, CallbackInfoReturnable<Boolean> callback) {
        if (((Object) this) instanceof Screen screen && EventBus.hasListeners(ScreenMouseButtonEvent.class)) {
            if (EventBus.call(EventPool.SCREEN_MOUSE_BUTTON.set(
                screen, 
                mouseEvent, 
                klodovka.klaifmvp.event.screen.ScreenMouseButtonEvent.Action.CLICK, 
                0.0, 
                0.0))
                .isCancelled()) {
                callback.setReturnValue(true);
            }
        }
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void onMouseReleased(MouseButtonEvent mouseEvent, CallbackInfoReturnable<Boolean> callback) {
        if (((Object) this) instanceof Screen screen && EventBus.hasListeners(ScreenMouseButtonEvent.class)) {
            if (EventBus.call(EventPool.SCREEN_MOUSE_BUTTON.set(
                screen, 
                mouseEvent, 
                klodovka.klaifmvp.event.screen.ScreenMouseButtonEvent.Action.RELEASE, 
                0.0, 
                0.0))
                .isCancelled()) {
                callback.setReturnValue(true);
            }
        }
    }

    @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
    private void onMouseDragged(MouseButtonEvent mouseEvent, double dragX, double dragY, CallbackInfoReturnable<Boolean> callback) {
        if (((Object) this) instanceof Screen screen && EventBus.hasListeners(ScreenMouseButtonEvent.class)) {
            if (EventBus.call(EventPool.SCREEN_MOUSE_BUTTON.set(
                screen, 
                mouseEvent, 
                klodovka.klaifmvp.event.screen.ScreenMouseButtonEvent.Action.DRAG, 
                dragX, 
                dragY))
                .isCancelled()) {
                callback.setReturnValue(true);
            }
        }
    }
}
