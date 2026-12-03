package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import klodovka.klaifmvp.animation.ScreenTransitionAnimation;
import klodovka.klaifmvp.event.EventBus;
import klodovka.klaifmvp.event.input.MouseButtonInputEvent;
import klodovka.klaifmvp.event.input.MouseScrollEvent;
import klodovka.klaifmvp.minigame.chicken.ChickenGunScreen;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.combat.MaceHelperModule;
import klodovka.klaifmvp.module.impl.player.FreeCamModule;
import klodovka.klaifmvp.module.impl.visual.FreeLookModule;
import klodovka.klaifmvp.rotation.RotationManager;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import klodovka.klaifmvp.screen.editor.HandsEditorScreen;
import klodovka.klaifmvp.util.UnhookState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.player.LocalPlayer;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Unique
    private boolean daamky$scrollEventsUnavailable;

    @Unique
    private boolean daamky$menuStateUnavailable;

    @Unique
    private boolean daamky$menuScrollUnavailable;

    @Inject(method = "onMove", at = @At("HEAD"), cancellable = true)
    private void daamky$chickenAim(long var1, double var3, double var5, double var7, double var9, CallbackInfo callback) {
        if (this.minecraft.gui.screen() instanceof ChickenGunScreen chickenGunScreen && chickenGunScreen.capturesMouse()) {
            if (var1 == this.minecraft.getWindow().handle()) {
                chickenGunScreen.look(var7, var9);
            }
            callback.cancel();
        }
    }

    @Unique
    private static void daamky$reportScrollFailure(String var0, LinkageError failure) {
        LoggerFactory.getLogger(MouseHandler.class)
            .error("Disabled Daamky {} because a required class could not load; vanilla scrolling continues", var0, failure);
    }

    @Unique
    private boolean daamky$menuBlocksScroll() {
        if (this.daamky$menuStateUnavailable) {
            return false;
        } else {
            try {
                return ClickGuiManager.blocksInput();
            } catch (LinkageError failure) {
                this.daamky$menuStateUnavailable = true;
                daamky$reportScrollFailure("menu input state", failure);
                return false;
            }
        }
    }

    @WrapOperation(method = "onButton", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseClicked(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z"))
    private boolean daamky$animatedClick(Screen screen, MouseButtonEvent mouseEvent, boolean var3, Operation<Boolean> operation) {
        return (Boolean) operation.call(new Object[] { screen, ScreenTransitionAnimation.input(screen, mouseEvent), var3 });
    }

    @WrapOperation(method = "onButton", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseReleased(Lnet/minecraft/client/input/MouseButtonEvent;)Z"))
    private boolean daamky$animatedRelease(Screen screen, MouseButtonEvent mouseEvent, Operation<Boolean> operation) {
        return (Boolean) operation.call(new Object[] { screen, ScreenTransitionAnimation.input(screen, mouseEvent) });
    }

    @WrapOperation(method = "handleAccumulatedMovement", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseDragged(Lnet/minecraft/client/input/MouseButtonEvent;DD)Z"))
    private boolean daamky$animatedDrag(
        Screen screen, 
        MouseButtonEvent mouseEvent, 
        double var3, 
        double var5, 
        Operation<Boolean> operation) {
        return (Boolean) operation.call(new Object[] { screen, ScreenTransitionAnimation.input(screen, mouseEvent), var3, var5 });
    }

    @WrapOperation(method = "onScroll", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseScrolled(DDDD)Z"))
    private boolean daamky$animatedScroll(Screen screen, double var2, double var4, double var6, double var8, Operation<Boolean> operation) {
        return (Boolean) operation.call(new Object[] { screen, var2, var4 - ScreenTransitionAnimation.offset(screen), var6, var8 });
    }

    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void onMouseButton(long window, MouseButtonInfo mouseButtonInfo, int action, CallbackInfo callback) {
        if (!HandsEditorScreen.active()) {
            if (!(this.minecraft.gui.screen() instanceof ChickenGunScreen)) {
                if (EventBus.hasListeners(MouseButtonInputEvent.class)) {
                    MouseButtonInputEvent event = EventBus.call(new MouseButtonInputEvent(window, mouseButtonInfo.button(), action, mouseButtonInfo.modifiers()));
                    if (event.isCancelled()) {
                        callback.cancel();
                    }
                }
            }
        }
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void blockWorldScrollWhileMenuOpen(long window, double horizontal, double vertical, CallbackInfo callback) {
        if (!HandsEditorScreen.active()) {
            if (this.minecraft.gui.screen() instanceof ChickenGunScreen) {
                callback.cancel();
            } else if (!UnhookState.isActive()) {
                if (this.minecraft.level != null) {
                    if (!this.daamky$scrollEventsUnavailable) {
                        try {
                            if (EventBus.hasListeners(MouseScrollEvent.class)) {
                                MouseScrollEvent event = EventBus.call(new MouseScrollEvent(window, horizontal, vertical));
                                if (event.isCancelled()) {
                                    callback.cancel();
                                    return;
                                }
                            }
                        } catch (LinkageError failure) {
                            this.daamky$scrollEventsUnavailable = true;
                            daamky$reportScrollFailure("scroll events", failure);
                        }
                    }
                    if (this.daamky$menuBlocksScroll()) {
                        callback.cancel();
                        if (!this.daamky$menuScrollUnavailable) {
                            try {
                                ClickGuiManager.handleScroll(vertical);
                            } catch (LinkageError failure2) {
                                this.daamky$menuScrollUnavailable = true;
                                daamky$reportScrollFailure("menu scrolling", failure2);
                            }
                        }
                    }
                }
            }
        }
    }

    @Redirect(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void onTurnPlayer(LocalPlayer player, double var2, double var4) {
        if (!(this.minecraft.gui.screen() instanceof ChickenGunScreen)) {
            if (FreeCamModule.isActive()) {
                FreeCamModule.onMouseTurn(var2, var4);
            } else if (FreeLookModule.isActive()) {
                FreeLookModule.onMouseTurn(var2, var4);
            } else {
                MaceHelperModule enabled = ModuleManager.INSTANCE.getEnabled(MaceHelperModule.class);
                if (enabled == null || !enabled.onMouseTurn(player, var2, var4)) {
                    if (!RotationManager.onMouseTurn(var2, var4)) {
                        player.turn(var2, var4);
                    }
                }
            }
        }
    }
}
