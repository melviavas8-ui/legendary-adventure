package klodovka.klaifmvp.command.impl;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.command.Command;
import klodovka.klaifmvp.command.CommandActions;
import klodovka.klaifmvp.command.CommandManager;
import klodovka.klaifmvp.input.KeyNames;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.setting.BindSetting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent.ShowText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

public final class BindCommand extends Command {

    private Module findFeature(CommandContext<Object> commandContext) {
        String string = StringArgumentType.getString(commandContext, "feature");
        Module feature = ModuleManager.INSTANCE.getFeature(string);
        if (feature == null) {
            ChatMessages.invalidArgs(CommandManager.INSTANCE.getPrefix() + "bind " + string);
            return null;
        } else if (!feature.supportsBinds()) {
            ChatMessages.invalidArgs(CommandManager.INSTANCE.getPrefix() + "bind " + string);
            return null;
        } else {
            return feature;
        }
    }

    private int executeClear(CommandContext<Object> commandContext) {
        boolean var2 = false;
        for (Module module : ModuleManager.INSTANCE.getFeatures()) {
            if (module.supportsBinds() && module.getBind().isBound()) {
                module.clearBind();
                var2 = true;
            }
        }
        if (!var2) {
            ChatMessages.addText(ChatMessages.gray("Список биндов пуст!"));
            return 1;
        } else {
            ModuleManager.INSTANCE.save();
            ChatMessages.addText(ChatMessages.gray("Все бинды очищены!"));
            return 1;
        }
    }

    private static CompletableFuture<Suggestions> suggest(SuggestionsBuilder suggestionsBuilder, Iterable<String> iterable) {
        String var2 = suggestionsBuilder.getRemaining().toLowerCase(Locale.ROOT);
        for (String var4 : iterable) {
            if (var4.toLowerCase(Locale.ROOT).startsWith(var2)) {
                suggestionsBuilder.suggest(var4);
            }
        }
        return suggestionsBuilder.buildFuture();
    }

    private int executeRemove(CommandContext<Object> commandContext) {
        Module feature = this.findFeature(commandContext);
        if (feature == null) {
            return 0;
        } else {
            feature.clearBind();
            ModuleManager.INSTANCE.save();
            MutableComponent text = Component.empty()
                .append(ChatMessages.gray("Модуль '"))
                .append(ChatMessages.white(feature.getName()))
                .append(ChatMessages.gray("' удалён из биндов!"));
            ChatMessages.addText(text);
            return 1;
        }
    }

    public BindCommand() {
        super("bind", "Binds a key to a feature");
    }

    private int executeList(CommandContext<Object> commandContext) {
        ArrayList<Module> modules = new ArrayList();
        for (Module module : ModuleManager.INSTANCE.getFeatures()) {
            if (module.supportsBinds() && module.getBind().isBound()) {
                modules.add(module);
            }
        }
        if (modules.isEmpty()) {
            ChatMessages.addText(ChatMessages.gray("Список биндов пуст!"));
            return 1;
        } else {
            String prefix = CommandManager.INSTANCE.getPrefix();
            for (Module module2 : modules) {
                BindSetting bind = module2.getBind();
                StringBuilder textBuilder = new StringBuilder();
                for (int index = 0; index < bind.size(); index++) {
                    if (index > 0) {
                        textBuilder.append(", ");
                    }
                    textBuilder.append(BindSetting.describe(bind.get(index)));
                }
                MutableComponent text = ChatMessages.white(module2.getName());
                MutableComponent text2 = ChatMessages.gray(" Клавиша: ");
                MutableComponent text3 = ChatMessages.white(textBuilder.toString());
                MutableComponent text4 = Component.literal(" [Удалить]")
                    .withStyle(Style.EMPTY.withColor(16733525)
                    .withClickEvent(CommandActions.forCommand(prefix + "bind remove " + module2.getName()))
                    .withHoverEvent(new ShowText(Component.literal("Нажми для удаления бинда")
                    .withStyle(Style.EMPTY.withColor(16733525)))));
                ChatMessages.addText(Component.empty().append(text).append(text2).append(text3).append(text4));
            }
            return 1;
        }
    }

    private CompletableFuture<Suggestions> suggestFeatures(SuggestionsBuilder suggestionsBuilder) {
        return suggest(suggestionsBuilder, ModuleManager.INSTANCE.getFeatures()
            .stream()
            .filter(Module::supportsBinds)
            .map(Module::getName)
            .toList());
    }

    private int executeSet(CommandContext<Object> commandContext) {
        Module feature = this.findFeature(commandContext);
        if (feature == null) {
            return 0;
        } else {
            String string = StringArgumentType.getString(commandContext, "key");
            int bindCode = KeyNames.parse(string);
            if (bindCode == -1) {
                ChatMessages.invalidArgs(CommandManager.INSTANCE.getPrefix() + "bind add " + feature.getName() + " " + string);
                return 0;
            } else {
                feature.setBind(bindCode);
                ModuleManager.INSTANCE.save();
                String var5 = BindSetting.describe(bindCode);
                MutableComponent text = Component.empty()
                    .append(ChatMessages.gray("Установлен бинд "))
                    .append(ChatMessages.white(var5))
                    .append(ChatMessages.gray(" на модуль '"))
                    .append(ChatMessages.white(feature.getName()))
                    .append(ChatMessages.gray("'!"));
                ChatMessages.addText(text);
                return 1;
            }
        }
    }

    @Override
    public void build(LiteralArgumentBuilder<Object> literalArgumentBuilder) {
        literalArgumentBuilder.executes(commandContext -> {
            ChatMessages.invalidArgs(CommandManager.INSTANCE.getPrefix() + "bind");
            return 1;
        });
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("add")
            .then(RequiredArgumentBuilder.argument("feature", StringArgumentType.word())
            .suggests((commandContext2, suggestionsBuilder) -> this.suggestFeatures(suggestionsBuilder))
            .then(RequiredArgumentBuilder.argument("key", StringArgumentType.word())
            .suggests((commandContext3, suggestionsBuilder2) -> suggest(suggestionsBuilder2, KeyNames.suggestions()))
            .executes(this::executeSet))));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("set")
            .then(RequiredArgumentBuilder.argument("feature", StringArgumentType.word())
            .suggests((commandContext4, suggestionsBuilder3) -> this.suggestFeatures(suggestionsBuilder3))
            .then(RequiredArgumentBuilder.argument("key", StringArgumentType.word())
            .suggests((commandContext5, suggestionsBuilder4) -> suggest(suggestionsBuilder4, KeyNames.suggestions()))
            .executes(this::executeSet))));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("remove")
            .then(RequiredArgumentBuilder.argument("feature", StringArgumentType.word())
            .suggests((commandContext6, suggestionsBuilder5) -> this.suggestFeatures(suggestionsBuilder5))
            .executes(this::executeRemove)));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("list").executes(this::executeList));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("clear").executes(this::executeClear));
    }
}
