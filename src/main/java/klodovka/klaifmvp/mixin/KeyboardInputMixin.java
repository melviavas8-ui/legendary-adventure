package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.combat.AttackInputFreeze;
import klodovka.klaifmvp.dance.EmoteWheelScreen;
import klodovka.klaifmvp.event.EventBus;
import klodovka.klaifmvp.event.input.KeyboardMovementEvent;
import klodovka.klaifmvp.event.input.KeyboardMovementPostEvent;
import klodovka.klaifmvp.inventory.InventoryActionManager;
import klodovka.klaifmvp.irc.IrcScreen;
import klodovka.klaifmvp.minigame.chicken.ChickenGunScreen;
import klodovka.klaifmvp.module.impl.combat.AuraModule;
import klodovka.klaifmvp.module.impl.misc.AutoSellModule;
import klodovka.klaifmvp.module.impl.misc.ServerHelperModule;
import klodovka.klaifmvp.module.impl.movement.GuiMoveModule;
import klodovka.klaifmvp.module.impl.movement.SprintModule;
import klodovka.klaifmvp.module.impl.player.FreeCamModule;
import klodovka.klaifmvp.screen.editor.HandsEditorScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends ClientInput {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void daamky$chickenInputOnly(CallbackInfo callback) {
        if (Minecraft.getInstance().gui.screen() instanceof ChickenGunScreen) {
            this.keyPresses = Input.EMPTY;
            this.moveVector = Vec2.ZERO;
            callback.cancel();
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void onPlayerInputTick(CallbackInfo callback) {
        if (HandsEditorScreen.active()) {
            this.keyPresses = Input.EMPTY;
            this.moveVector = Vec2.ZERO;
        } else {
            Input keyPresses = GuiMoveModule.screenInput();
            if (keyPresses != null) {
                this.keyPresses = keyPresses;
                this.moveVector = new Vec2(impulse(keyPresses.left(), keyPresses.right()), impulse(keyPresses.forward(), keyPresses.backward()));
            }
            if (!this.keyPresses.sprint() && SprintModule.shouldForceSprintKey()) {
                this.keyPresses = new Input(
                    this.keyPresses.forward(), 
                    this.keyPresses.backward(), 
                    this.keyPresses.left(), 
                    this.keyPresses.right(), 
                    this.keyPresses.jump(), 
                    this.keyPresses.shift(), 
                    true);
            }
            if (FreeCamModule.isActive()) {
                this.moveVector = Vec2.ZERO;
                this.keyPresses = Input.EMPTY;
            } else if (AttackInputFreeze.shouldFreezeMovementInput()) {
                this.moveVector = Vec2.ZERO;
                this.keyPresses = new Input(false, false, false, false, this.keyPresses.jump(), this.keyPresses.shift(), false);
            }
            if (InventoryActionManager.shouldStopMovement() || GuiMoveModule.shouldStopMovement()) {
                this.moveVector = Vec2.ZERO;
                this.keyPresses = new Input(false, false, false, false, false, this.keyPresses.shift(), false);
            }
            if (EventBus.hasListeners(KeyboardMovementEvent.class) || EventBus.hasListeners(KeyboardMovementPostEvent.class)) {
                KeyboardMovementEvent event = EventBus.call(new KeyboardMovementEvent((KeyboardInput) (Object) (Object) this, this.keyPresses, this.getMoveVector()));
                if (!event.isCancelled()) {
                    EventBus.call(new KeyboardMovementPostEvent(event));
                }
                this.keyPresses = event.getKeyPresses();
                this.moveVector = event.getMoveVector();
            }
            Screen screen = Minecraft.getInstance().gui.screen();
            if (FreeCamModule.isActive() || 
                screen instanceof ChatScreen || 
                screen instanceof IrcScreen || 
                screen instanceof EmoteWheelScreen) {
                this.keyPresses = Input.EMPTY;
                this.moveVector = Vec2.ZERO;
            }
            Input keyPresses2 = ServerHelperModule.antiFlightInputOverride();
            if (keyPresses2 != null) {
                this.keyPresses = keyPresses2;
                this.moveVector = Vec2.ZERO;
            }
            if (AuraModule.isSprintResetPending()) {
                Input input = this.keyPresses;
                this.keyPresses = new Input(
                    input.forward(), 
                    input.backward(), 
                    input.left(), 
                    input.right(), 
                    input.jump(), 
                    input.shift(), 
                    false);
            }
            if (GuiMoveModule.shouldStopMovement() || AutoSellModule.shouldStopMovement()) {
                this.moveVector = Vec2.ZERO;
                this.keyPresses = Input.EMPTY;
            } else if (GuiMoveModule.shouldBlockGuiSneaking() && this.keyPresses.shift()) {
                Input input2 = this.keyPresses;
                this.keyPresses = new Input(
                    input2.forward(), 
                    input2.backward(), 
                    input2.left(), 
                    input2.right(), 
                    input2.jump(), 
                    false, 
                    input2.sprint());
            }
        }
    }

    private static float impulse(boolean var0, boolean var1) {
        if (var0 == var1) {
            return 0.0F;
        } else {
            return var0 ? 1.0F : -1.0F;
        }
    }
}
