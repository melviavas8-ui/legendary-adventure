package klodovka.klaifmvp.mixin;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.suggestion.Suggestions;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import klodovka.klaifmvp.chat.SensitiveCommandMask;
import klodovka.klaifmvp.command.CommandManager;
import klodovka.klaifmvp.util.UnhookState;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CommandSuggestions.class)
public abstract class CommandSuggestionsMixin {

    @Shadow
    @Final
    private Screen screen;

    @Shadow
    @Final
    private EditBox input;

    @Shadow
    @Final
    private List<FormattedCharSequence> commandUsage;

    @Shadow
    private CompletableFuture<Suggestions> pendingSuggestions;

    @Shadow
    private boolean keepSuggestions;

    @Shadow
    private boolean allowSuggestions;

    @Shadow
    public abstract void showSuggestions(boolean var1);

    @Shadow
    public abstract void hide();

    @Inject(method = "updateCommandInfo", at = @At("HEAD"), cancellable = true)
    private void suggestClientCommands(CallbackInfo callback) {
        if (!UnhookState.isActive()) {
            if (this.screen instanceof ChatScreen) {
                String var2 = this.input.getValue();
                if (SensitiveCommandMask.hasSecret(var2)) {
                    callback.cancel();
                    this.input.setSuggestion(null);
                    this.hide();
                    this.commandUsage.clear();
                    this.pendingSuggestions = null;
                } else {
                    String prefix = CommandManager.INSTANCE.getPrefix();
                    if (!prefix.equals("/") && var2.startsWith(prefix)) {
                        callback.cancel();
                        if (!this.keepSuggestions) {
                            this.input.setSuggestion(null);
                            this.hide();
                            this.commandUsage.clear();
                            StringReader stringReader = new StringReader(var2);
                            stringReader.setCursor(prefix.length());
                            CommandDispatcher dispatcher = CommandManager.INSTANCE.getDispatcher();
                            ParseResults parseResults = dispatcher.parse(stringReader, new Object());
                            int var7 = Math.max(this.input.getCursorPosition(), prefix.length());
                            CompletableFuture pendingSuggestions = dispatcher.getCompletionSuggestions(parseResults, var7);
                            this.pendingSuggestions = pendingSuggestions;
                            pendingSuggestions.thenRun(() -> {
                                if (this.pendingSuggestions == pendingSuggestions && 
                                    pendingSuggestions.isDone() && 
                                    !((Suggestions) pendingSuggestions.join()).isEmpty() && 
                                    this.allowSuggestions) {
                                    this.showSuggestions(false);
                                }
                            });
                        }
                    }
                }
            }
        }
    }
}
