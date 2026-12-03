package klodovka.klaifmvp.command.impl;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.command.Command;
import klodovka.klaifmvp.command.CommandActions;
import klodovka.klaifmvp.command.CommandManager;
import klodovka.klaifmvp.config.ConfigFiles;
import klodovka.klaifmvp.config.cloud.CloudConfigClient;
import klodovka.klaifmvp.module.ModuleManager;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent.ShowText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

public final class ConfigCommand extends Command {

    public ConfigCommand() {
        super("config", "Manages configs");
    }

    private CompletableFuture<Suggestions> suggestConfigs(CommandContext<Object> commandContext, SuggestionsBuilder suggestionsBuilder) {
        String var3 = suggestionsBuilder.getRemaining().toLowerCase(Locale.ROOT);
        for (String var5 : ModuleManager.INSTANCE.configNames()) {
            if (var5.toLowerCase(Locale.ROOT).startsWith(var3)) {
                suggestionsBuilder.suggest(var5);
            }
        }
        return suggestionsBuilder.buildFuture();
    }

    @Override
    public void build(LiteralArgumentBuilder<Object> literalArgumentBuilder) {
        literalArgumentBuilder.then(((LiteralArgumentBuilder) LiteralArgumentBuilder.literal("share").executes(commandContext -> {
            CloudConfigClient.shareCurrent(ChatMessages::addText);
            return 1;
        })).then(RequiredArgumentBuilder.argument("name", StringArgumentType.word())
            .suggests(this::suggestConfigs)
            .executes(commandContext2 -> {
            CloudConfigClient.share(StringArgumentType.getString(commandContext2, "name"), ChatMessages::addText);
            return 1;
        })));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("setup")
            .then(RequiredArgumentBuilder.argument("code", StringArgumentType.word())
            .executes(commandContext3 -> {
            CloudConfigClient.setup(StringArgumentType.getString(commandContext3, "code"), ChatMessages::addText);
            return 1;
        })));
        literalArgumentBuilder.executes(commandContext4 -> {
            ChatMessages.invalidArgs(CommandManager.INSTANCE.getPrefix() + "config");
            return 1;
        });
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("save")
            .then(RequiredArgumentBuilder.argument("name", StringArgumentType.word())
            .executes(commandContext5 -> {
            String string = StringArgumentType.getString(commandContext5, "name");
            ModuleManager.INSTANCE.saveConfigAs(string);
            ChatMessages.addText(this.configActionMessage(string, "сохранён"));
            return 1;
        })));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("load")
            .then(RequiredArgumentBuilder.argument("name", StringArgumentType.word())
            .suggests(this::suggestConfigs)
            .executes(commandContext6 -> {
            String string2 = StringArgumentType.getString(commandContext6, "name");
            if (!ModuleManager.INSTANCE.configNames().contains(string2)) {
                ChatMessages.invalidArgs(CommandManager.INSTANCE.getPrefix() + "config load " + string2);
                return 1;
            } else {
                ModuleManager.INSTANCE.loadConfig(string2);
                ChatMessages.addText(this.configActionMessage(string2, "загружен"));
                return 1;
            }
        })));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("remove")
            .then(RequiredArgumentBuilder.argument("name", StringArgumentType.word())
            .suggests(this::suggestConfigs)
            .executes(commandContext7 -> {
            String string3 = StringArgumentType.getString(commandContext7, "name");
            if (!ModuleManager.INSTANCE.configNames().contains(string3)) {
                ChatMessages.invalidArgs(CommandManager.INSTANCE.getPrefix() + "config remove " + string3);
                return 1;
            } else {
                ModuleManager.INSTANCE.deleteConfig(string3);
                ChatMessages.addText(this.configActionMessage(string3, "удалён"));
                return 1;
            }
        })));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("list").executes(commandContext8 -> {
            var list = ModuleManager.INSTANCE.configNames();
            if (list.isEmpty()) {
                ChatMessages.addText(ChatMessages.gray("Список конфигов пуст!"));
                return 1;
            } else {
                ChatMessages.addText(ChatMessages.gray("Список конфигов:"));
                String prefix = CommandManager.INSTANCE.getPrefix();
                for (String var4 : list) {
                    MutableComponent text = ChatMessages.white(var4);
                    MutableComponent text2 = Component.literal(" [Загрузить]")
                        .withStyle(Style.EMPTY.withColor(5635925)
                        .withClickEvent(CommandActions.forCommand(prefix + "config load " + var4))
                        .withHoverEvent(new ShowText(Component.literal("Загрузить конфиг " + var4)
                        .withStyle(Style.EMPTY.withColor(5635925)))));
                    MutableComponent text3 = Component.literal(" [Удалить]")
                        .withStyle(Style.EMPTY.withColor(16733525)
                        .withClickEvent(CommandActions.forCommand(prefix + "config remove " + var4))
                        .withHoverEvent(new ShowText(Component.literal("Удалить конфиг " + var4)
                        .withStyle(Style.EMPTY.withColor(16733525)))));
                    ChatMessages.addText(Component.empty().append(text).append(text2).append(text3));
                }
                return 1;
            }
        }));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("dir").executes(commandContext9 -> {
            try {
                Path path = ConfigFiles.resolve("configs");
                Files.createDirectories(path);
                Runtime.getRuntime().exec(new String[] { "explorer", path.toAbsolutePath().toString() });
            } catch (IOException failure) {
                failure.printStackTrace();
            }
            return 1;
        }));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("clear").executes(commandContext10 -> {
            var list2 = ModuleManager.INSTANCE.configNames();
            list2.forEach(ModuleManager.INSTANCE::deleteConfig);
            ChatMessages.addText(ChatMessages.gray("Список конфигов очищен!"));
            return 1;
        }));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("reset").executes(commandContext11 -> {
            ModuleManager.INSTANCE.resetToDefaults();
            ChatMessages.addText(ChatMessages.gray("Конфиг сброшен!"));
            return 1;
        }));
    }

    @Override
    public List<String> aliases() {
        return List.of("cfg");
    }

    private Component configActionMessage(String var1, String var2) {
        return Component.empty()
            .append(ChatMessages.gray("Конфиг с именем "))
            .append(ChatMessages.white("\"" + var1 + "\""))
            .append(ChatMessages.gray(" " + var2 + "!"));
    }
}
