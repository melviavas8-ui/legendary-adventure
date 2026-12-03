package klodovka.klaifmvp.command.impl;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.command.Command;
import klodovka.klaifmvp.command.CommandManager;
import klodovka.klaifmvp.config.BlockEspStore;
import klodovka.klaifmvp.config.BlockEspStore.Entry;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

public final class BlockEspCommand extends Command {

    private static final Map<String, Integer> COLORS = Map.of(
        "white", 
        16777215, 
        "red", 
        16711680, 
        "blue", 
        255, 
        "green", 
        65280, 
        "yellow", 
        16776960, 
        "cyan", 
        65535, 
        "magenta", 
        16711935, 
        "black", 
        0, 
        "gray", 
        8421504);

    private static final List<String> SHULKER_COLORS = List.of(
        "white", 
        "orange", 
        "magenta", 
        "light_blue", 
        "yellow", 
        "lime", 
        "pink", 
        "gray", 
        "light_gray", 
        "cyan", 
        "purple", 
        "blue", 
        "brown", 
        "green", 
        "red", 
        "black");

    private CompletableFuture<Suggestions> suggestBlocks(CommandContext<Object> commandContext, SuggestionsBuilder suggestionsBuilder) {
        suggest(suggestionsBuilder, "minecart");
        suggest(suggestionsBuilder, "minecraft:minecart");
        for (Identifier identifier : BuiltInRegistries.BLOCK.keySet()) {
            suggest(suggestionsBuilder, identifier.toString());
        }
        return suggestionsBuilder.buildFuture();
    }

    private CompletableFuture<Suggestions> suggestAdded(CommandContext<Object> commandContext, SuggestionsBuilder suggestionsBuilder) {
        for (Entry entry : BlockEspStore.INSTANCE.entries()) {
            suggest(suggestionsBuilder, entry.block());
        }
        return suggestionsBuilder.buildFuture();
    }

    private int list() {
        List<Entry> entries = BlockEspStore.INSTANCE.entries();
        if (entries.isEmpty()) {
            ChatMessages.addText(ChatMessages.gray("Список BlockESP пуст."));
            return 1;
        } else {
            ChatMessages.addText(ChatMessages.gray("BlockESP (" + entries.size() + "):"));
            for (Entry entry : entries) {
                ChatMessages.addText(ChatMessages.white(entry.block() + " #" + hex(entry.color())));
            }
            return 1;
        }
    }

    private int addShulkers(CommandContext<Object> commandContext) {
        Integer var2 = this.color(commandContext);
        if (var2 == null) {
            return 0;
        } else {
            for (String var4 : SHULKER_COLORS) {
                BlockEspStore.INSTANCE.add("minecraft:" + var4 + "_shulker_box", var2);
            }
            ChatMessages.addText(ChatMessages.gray("BlockESP: добавлены все цветные шалкеры."));
            return 1;
        }
    }

    private int remove(CommandContext<Object> commandContext) {
        Identifier argument = (Identifier) commandContext.getArgument("block", Identifier.class);
        if (BlockEspStore.INSTANCE.remove(argument.toString())) {
            ChatMessages.addText(ChatMessages.gray("BlockESP: удалено " + argument + "."));
            return 1;
        } else {
            ChatMessages.addText(ChatMessages.red("Запись BlockESP не найдена: " + argument));
            return 0;
        }
    }

    private static void suggest(SuggestionsBuilder suggestionsBuilder, String var1) {
        if (var1.startsWith(suggestionsBuilder.getRemaining().toLowerCase(Locale.ROOT))) {
            suggestionsBuilder.suggest(var1);
        }
    }

    public BlockEspCommand() {
        super("blockesp", "Настройка подсветки блоков и вагонеток");
    }

    private Integer color(CommandContext<Object> commandContext) {
        String var2 = StringArgumentType.getString(commandContext, "color").trim().toLowerCase(Locale.ROOT);
        Integer var3 = COLORS.get(var2);
        if (var3 != null) {
            return var3;
        } else if (var2.matches("#[0-9a-f]{6}")) {
            return Integer.parseInt(var2.substring(1), 16);
        } else {
            ChatMessages.addText(ChatMessages.red("Укажите цвет: red, green, blue и т.д. или #RRGGBB."));
            return null;
        }
    }

    private static String hex(int var0) {
        return String.format(Locale.ROOT, "%06X", var0 & 16777215);
    }

    private int usage() {
        ChatMessages.invalidArgs(CommandManager.INSTANCE.getPrefix() + "blockesp add <block|minecart|shulkers> <color> | remove <block|minecart> | list | clear");
        return 0;
    }

    @Override
    public void build(LiteralArgumentBuilder<Object> literalArgumentBuilder) {
        literalArgumentBuilder.executes(commandContext -> this.usage());
        literalArgumentBuilder.then(((LiteralArgumentBuilder) LiteralArgumentBuilder.literal("add")
            .then(LiteralArgumentBuilder.literal("shulkers")
            .then(RequiredArgumentBuilder.argument("color", StringArgumentType.greedyString())
            .suggests(this::suggestColors)
            .executes(this::addShulkers)))).then(RequiredArgumentBuilder.argument("block", IdentifierArgument.id())
            .suggests(this::suggestBlocks)
            .then(RequiredArgumentBuilder.argument("color", StringArgumentType.greedyString())
            .suggests(this::suggestColors)
            .executes(this::add))));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("remove")
            .then(RequiredArgumentBuilder.argument("block", IdentifierArgument.id())
            .suggests(this::suggestAdded)
            .executes(this::remove)));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("clear").executes(commandContext2 -> {
            BlockEspStore.INSTANCE.clear();
            ChatMessages.addText(ChatMessages.gray("Список BlockESP очищен."));
            return 1;
        }));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("list").executes(commandContext3 -> this.list()));
    }

    private int add(CommandContext<Object> commandContext) {
        Integer var2 = this.color(commandContext);
        if (var2 == null) {
            return 0;
        } else {
            Identifier argument = (Identifier) commandContext.getArgument("block", Identifier.class);
            if (!argument.toString().equals("minecraft:minecart") && !BuiltInRegistries.BLOCK.containsKey(argument)) {
                ChatMessages.addText(ChatMessages.red("Блок не найден: " + argument));
                return 0;
            } else {
                BlockEspStore.INSTANCE.add(argument.toString(), var2);
                ChatMessages.addText(ChatMessages.gray("BlockESP: добавлено " + argument + " (#" + hex(var2) + ")."));
                return 1;
            }
        }
    }

    private CompletableFuture<Suggestions> suggestColors(CommandContext<Object> commandContext, SuggestionsBuilder suggestionsBuilder) {
        for (String var4 : COLORS.keySet()) {
            suggest(suggestionsBuilder, var4);
        }
        return suggestionsBuilder.buildFuture();
    }
}
