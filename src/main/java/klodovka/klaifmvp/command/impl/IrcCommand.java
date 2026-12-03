package klodovka.klaifmvp.command.impl;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.command.Command;
import klodovka.klaifmvp.irc.IrcClient;

public final class IrcCommand extends Command {

    @Override
    public void build(LiteralArgumentBuilder<Object> literalArgumentBuilder) {
        literalArgumentBuilder.executes(commandContext -> {
            ChatMessages.addText(ChatMessages.gray("Использование: .irc <сообщение>"));
            return 1;
        });
        literalArgumentBuilder.then(RequiredArgumentBuilder.argument("message", StringArgumentType.greedyString())
            .executes(commandContext2 -> {
            String string = StringArgumentType.getString(commandContext2, "message");
            if (string.isBlank()) {
                ChatMessages.addText(ChatMessages.gray("Сообщение не может быть пустым"));
                return 0;
            } else {
                IrcClient.INSTANCE.connect();
                if (!IrcClient.INSTANCE.connected()) {
                    ChatMessages.addText(ChatMessages.red("IRC не подключен. Подождите подключения."));
                    return 0;
                } else {
                    if (!IrcClient.INSTANCE.send(string)) {
                        String var2 = IrcClient.INSTANCE.lastError();
                        ChatMessages.addText(ChatMessages.red("IRC ⇨ " + (var2.isEmpty() ? "Не удалось отправить" : var2)));
                    }
                    return 1;
                }
            }
        }));
    }

    public IrcCommand() {
        super("irc", "Sends a message to IRC global chat");
    }
}
