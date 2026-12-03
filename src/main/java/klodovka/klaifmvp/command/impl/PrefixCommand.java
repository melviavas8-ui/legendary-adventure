package klodovka.klaifmvp.command.impl;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.command.Command;
import klodovka.klaifmvp.command.CommandManager;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class PrefixCommand extends Command {

    private final CommandManager manager;

    private static final int MAX_LENGTH = 5;

    public PrefixCommand(CommandManager manager) {
        super("prefix", "Shows or changes the command prefix");
        this.manager = manager;
    }

    @Override
    public void build(LiteralArgumentBuilder<Object> literalArgumentBuilder) {
        literalArgumentBuilder.executes(commandContext -> {
            MutableComponent text = Component.empty()
                .append(ChatMessages.gray("Префикс для использования команд установлен на '"))
                .append(ChatMessages.white(this.manager.getPrefix()))
                .append(ChatMessages.gray("'"));
            ChatMessages.addText(text);
            return 1;
        });
        literalArgumentBuilder.then(RequiredArgumentBuilder.argument("prefix", StringArgumentType.word()).executes(commandContext2 -> {
            String string = StringArgumentType.getString(commandContext2, "prefix");
            if (string.length() > 5) {
                ChatMessages.invalidArgs(this.manager.getPrefix() + "prefix " + string);
                return 0;
            } else {
                this.manager.setPrefix(string);
                MutableComponent text2 = Component.empty()
                    .append(ChatMessages.gray("Префикс для использования команд установлен на '"))
                    .append(ChatMessages.white(string))
                    .append(ChatMessages.gray("'"));
                ChatMessages.addText(text2);
                return 1;
            }
        }));
    }
}
