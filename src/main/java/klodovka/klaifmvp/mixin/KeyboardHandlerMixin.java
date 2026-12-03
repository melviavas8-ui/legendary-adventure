package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.bot.BotManager;
import klodovka.klaifmvp.event.EventBus;
import klodovka.klaifmvp.event.input.CharacterInputEvent;
import klodovka.klaifmvp.event.input.KeyboardInputEvent;
import klodovka.klaifmvp.minigame.chicken.ChickenGunScreen;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import klodovka.klaifmvp.screen.editor.HandsEditorScreen;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {

    @Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
    private void onCharacterTyped(long window, CharacterEvent event, CallbackInfo callback) {
        if (HandsEditorScreen.active()) {
            callback.cancel();
        } else if (Minecraft.getInstance().gui.screen() instanceof ChickenGunScreen) {
            callback.cancel();
        } else if (event.isAllowedChatCharacter() && EventBus.hasListeners(CharacterInputEvent.class)) {
            CharacterInputEvent event2 = EventBus.call(new CharacterInputEvent(window, event.codepoint()));
            if (event2.isCancelled()) {
                callback.cancel();
            }
        }
    }

    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void onKeyPress(long window, int action, KeyEvent keyEvent, CallbackInfo callback) {
        if (action == 1 && 
            keyEvent.key() == 41 && 
            Minecraft.getInstance().gui.screen() == null && 
            !ClickGuiManager.isOpen() && 
            BotManager.INSTANCE.viewing()) {
            BotManager.INSTANCE.returnToMain();
            callback.cancel();
        } else {
            Screen screen = Minecraft.getInstance().gui.screen();
            if (screen instanceof HandsEditorScreen handsEditorScreen) {
                if (window == Minecraft.getInstance().getWindow().handle()) {
                    if (action == 0) {
                        handsEditorScreen.keyReleased(keyEvent);
                    } else {
                        handsEditorScreen.keyPressed(keyEvent);
                    }
                }
                callback.cancel();
            } else if (screen instanceof ChickenGunScreen chickenGunScreen) {
                if (window == Minecraft.getInstance().getWindow().handle()) {
                    if (action == 0) {
                        chickenGunScreen.keyReleased(keyEvent);
                    } else {
                        chickenGunScreen.keyPressed(keyEvent);
                    }
                }
                callback.cancel();
            } else if (action == 0 || 
                ClickGuiManager.isOpen() || 
                screen == null || 
                !(screen.getFocused() instanceof EditBox editBox && 
                editBox.canConsumeInput())) {
                if (EventBus.hasListeners(KeyboardInputEvent.class)) {
                    KeyboardInputEvent event = EventBus.call(new KeyboardInputEvent(
                        window, 
                        keyEvent.key(), 
                        keyEvent.keycode(), 
                        action, 
                        keyEvent.modifiers()));
                    if (event.isCancelled()) {
                        callback.cancel();
                    }
                }
            }
        }
    }
}
