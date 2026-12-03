package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import klodovka.klaifmvp.animation.ScreenTransitionAnimation;
import klodovka.klaifmvp.chat.LocalCommandClick;
import klodovka.klaifmvp.chat.SensitiveCommandMask;
import klodovka.klaifmvp.command.CommandActions;
import klodovka.klaifmvp.command.CommandManager;
import klodovka.klaifmvp.i18n.Translations;
import klodovka.klaifmvp.irc.IrcButton;
import klodovka.klaifmvp.irc.IrcScreen;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.misc.GlobalsModule;
import klodovka.klaifmvp.module.impl.visual.BetterMinecraftModule;
import klodovka.klaifmvp.util.UnhookState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin extends Screen {

    @Shadow
    protected EditBox input;

    @Shadow
    private CommandSuggestions commandSuggestions;

    @Unique
    private Button privacyButton;

    @Shadow
    private boolean closeOnSubmit;

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"))
    private void daamky$removeInputBackground(
        GuiGraphicsExtractor guiGraphicsExtractor, 
        int var2, 
        int var3, 
        int var4, 
        int var5, 
        int var6, 
        Operation<Void> operation) {
        if (ModuleManager.INSTANCE.getEnabled(BetterMinecraftModule.class) == null) {
            operation.call(new Object[] { guiGraphicsExtractor, var2, var3, var4, var5, var6 });
        }
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"))
    private void daamky$animateChatInput(
        ChatScreen chatScreen, 
        GuiGraphicsExtractor guiGraphicsExtractor, 
        int var3, 
        int var4, 
        float var5, 
        Operation<Void> operation) {
        float var7 = ScreenTransitionAnimation.progress(chatScreen);
        boolean var8 = var7 < 1.0F && BetterMinecraftModule.animates("Открытие чата");
        if (var8) {
            guiGraphicsExtractor.enableScissor(0, (int) (this.height * (1.0F - var7)), this.width, this.height);
        }
        try {
            operation.call(new Object[] { chatScreen, guiGraphicsExtractor, var3, var4, var5 });
        } finally {
            if (var8) {
                guiGraphicsExtractor.disableScissor();
            }
        }
    }

    @Shadow
    public abstract void moveInHistory(int var1);

    protected ChatScreenMixin(Component text) {
        super(text);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void addPrivacyButton(CallbackInfo callback) {
        if (!UnhookState.isActive()) {
            this.privacyButton = Button.builder(privacyLabel(), button -> {
                SensitiveCommandMask.toggle();
                this.privacyButton.setMessage(privacyLabel());
                this.commandSuggestions.updateCommandInfo();
                this.focusInputAfterClick();
            }).bounds(this.width - 150, this.height - 40, 146, 20).build();
            this.addRenderableWidget(this.privacyButton);
            if (GlobalsModule.isIrcInterfaceMode()) {
                this.addRenderableWidget(new IrcButton(this.width - 100, this.height - 82, () -> Minecraft.getInstance()
                    .setScreenAndShow(new IrcScreen(this.input.getValue()))));
            }
            this.setFocused(this.input);
            this.input.setFocused(true);
        }
    }

    @Inject(method = "keyPressed", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;keyPressed(Lnet/minecraft/client/input/KeyEvent;)Z"), cancellable = true)
    private void keepArrowKeysForChatHistory(KeyEvent keyEvent, CallbackInfoReturnable<Boolean> callback) {
        int var3 = keyEvent.shortcutKey();
        if (var3 == 1073741906 || var3 == 1073741905) {
            this.setFocused(this.input);
            this.input.setFocused(true);
            this.moveInHistory(var3 == 1073741906 ? -1 : 1);
            callback.setReturnValue(true);
        }
    }

    @Inject(method = "formatChat", at = @At("HEAD"), cancellable = true)
    private void maskSensitiveText(String var1, int var2, CallbackInfoReturnable<FormattedCharSequence> callback) {
        if (!UnhookState.isActive()) {
            FormattedCharSequence text = SensitiveCommandMask.format(this.input.getValue(), var1, var2);
            if (text != null) {
                callback.setReturnValue(text);
            }
        }
    }

    @Inject(method = "handleComponentClicked", at = @At("HEAD"), cancellable = true)
    private void handleLocalCommandClick(Style style, boolean var2, CallbackInfoReturnable<Boolean> callback) {
        if (!UnhookState.isActive()) {
            if (!var2 && (LocalCommandClick.handle(style.getClickEvent()) || CommandActions.handle(style.getClickEvent()))) {
                callback.setReturnValue(true);
            }
        }
    }

    @Inject(method = "handleChatInput", at = @At("HEAD"), cancellable = true)
    private void handleClientCommand(String var1, boolean var2, CallbackInfo callback) {
        ChatScreen chatScreen = (ChatScreen) (Object) (Object) this;
        String message = chatScreen.normalizeChatMessage(var1);
        boolean var6 = UnhookState.tryRestore(message);
        if (var6 || CommandManager.INSTANCE.handleChat(message)) {
            if (var2 && !var6) {
                Minecraft.getInstance().gui.hud.getChat().addRecentChat(message);
            }
            this.input.setValue("");
            if (this.minecraft != null && 
                this.minecraft.gui != null && 
                this.minecraft.gui.hud != null && 
                this.minecraft.gui.hud.getChat() != null) {
                this.minecraft.gui.hud.getChat().discardDraft();
            }
            if (this.closeOnSubmit) {
                if (this.minecraft != null && this.minecraft.gui != null) {
                    this.minecraft.gui.setScreen(null);
                } else {
                    Minecraft.getInstance().setScreenAndShow(null);
                }
            }
            callback.cancel();
        }
    }

    @Unique
    private static Component privacyLabel() {
        return Component.literal(Translations.ui("Hide data") + ": " + Translations.ui(SensitiveCommandMask.isEnabled() ? "On" : "Off"));
    }

    @Unique
    private void focusInputAfterClick() {
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> {
            if (client.gui.screen() == (ChatScreen) (Object) (Object) this) {
                this.setFocused(this.input);
                this.input.setFocused(true);
            }
        });
    }
}
