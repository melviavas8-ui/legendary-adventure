package klodovka.klaifmvp.command.impl;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.List;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.command.Command;
import klodovka.klaifmvp.command.CommandActions;
import klodovka.klaifmvp.command.CommandManager;
import klodovka.klaifmvp.command.Macro;
import klodovka.klaifmvp.input.KeyNames;
import klodovka.klaifmvp.setting.BindSetting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent.ShowText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

public final class MacroCommand extends Command {

    private final CommandManager manager;

    private int executeAdd(CommandContext<Object> commandContext) {
        String string = StringArgumentType.getString(commandContext, "name");
        String string2 = StringArgumentType.getString(commandContext, "key");
        String string3 = StringArgumentType.getString(commandContext, "text");
        int bindCode = KeyNames.parse(string2);
        if (bindCode == -1) {
            ChatMessages.invalidArgs(this.manager.getPrefix() + "macro add " + string + " " + string2 + " " + string3);
            return 0;
        } else {
            this.manager.putMacro(new Macro(string, bindCode, string3));
            MutableComponent text = Component.empty()
                .append(ChatMessages.gray("Макрос с именем '"))
                .append(ChatMessages.white(string))
                .append(ChatMessages.gray("' с клавишей "))
                .append(ChatMessages.white(BindSetting.describe(bindCode)))
                .append(ChatMessages.gray(" добавлен!"));
            ChatMessages.addText(text);
            return 1;
        }
    }

    public MacroCommand(CommandManager manager) {
        super("macro", "Sends a chat message or command on key press");
        this.manager = manager;
    }

    private int executeClear(CommandContext<Object> commandContext) {
        if (this.manager.getMacros().isEmpty()) {
            ChatMessages.addText(ChatMessages.gray("Список макросов пуст!"));
            return 1;
        } else {
            for (Macro macro : List.copyOf(this.manager.getMacros())) {
                this.manager.removeMacro(macro.name());
            }
            ChatMessages.addText(ChatMessages.gray("Список макросов очищен!"));
            return 1;
        }
    }

    @Override
    public void build(LiteralArgumentBuilder<Object> literalArgumentBuilder) {
        literalArgumentBuilder.executes(commandContext -> {
            ChatMessages.invalidArgs(this.manager.getPrefix() + "macro");
            return 1;
        });
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("add")
            .then(RequiredArgumentBuilder.argument("name", StringArgumentType.word())
            .then(RequiredArgumentBuilder.argument("key", StringArgumentType.word())
            .then(RequiredArgumentBuilder.argument("text", StringArgumentType.greedyString())
            .executes(this::executeAdd)))));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("remove")
            .then(RequiredArgumentBuilder.argument("name", StringArgumentType.word())
            .executes(this::executeRemove)));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("list").executes(this::executeList));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("clear").executes(this::executeClear));
    }

    @Override
    public List<String> aliases() {
        return List.of("mac", "macros");
    }

    private int executeList(CommandContext<Object> commandContext) {
        if (this.manager.getMacros().isEmpty()) {
            ChatMessages.addText(ChatMessages.gray("Список макросов пуст!"));
            return 1;
        } else {
            ChatMessages.addText(ChatMessages.gray("Список макросов:"));
            String prefix = this.manager.getPrefix();
            for (Macro macro : this.manager.getMacros()) {
                String var5 = BindSetting.describe(macro.bindCode());
                MutableComponent text = ChatMessages.gray("Имя: ");
                MutableComponent text2 = ChatMessages.white(macro.name());
                MutableComponent text3 = ChatMessages.gray(" Клавиша: ");
                MutableComponent text4 = ChatMessages.white(var5);
                MutableComponent text5 = ChatMessages.gray(" Текст: ");
                MutableComponent text6 = ChatMessages.green(macro.text());
                MutableComponent text7 = Component.literal(" [Удалить]")
                    .withStyle(Style.EMPTY.withColor(16733525)
                    .withClickEvent(CommandActions.forCommand(prefix + "macro remove " + macro.name()))
                    .withHoverEvent(new ShowText(Component.literal("Нажми для удаления макроса")
                    .withStyle(Style.EMPTY.withColor(16733525)))));
                ChatMessages.addText(Component.empty()
                    .append(text)
                    .append(text2)
                    .append(text3)
                    .append(text4)
                    .append(text5)
                    .append(text6)
                    .append(text7));
            }
            ChatMessages.addText(ChatMessages.gray("Всего: " + this.manager.getMacros().size()));
            return 1;
        }
    }

    private int executeRemove(CommandContext<Object> commandContext) {
        String string = StringArgumentType.getString(commandContext, "name");
        if (this.manager.removeMacro(string)) {
            MutableComponent text = Component.empty()
                .append(ChatMessages.gray("Макрос с именем '"))
                .append(ChatMessages.white(string))
                .append(ChatMessages.gray("' удалён!"));
            ChatMessages.addText(text);
            return 1;
        } else {
            ChatMessages.invalidArgs(this.manager.getPrefix() + "macro remove " + string);
            return 0;
        }
    }
}
