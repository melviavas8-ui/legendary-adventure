package klodovka.klaifmvp.command.impl;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.List;
import klodovka.klaifmvp.bot.BotManager;
import klodovka.klaifmvp.bot.BotSession;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.command.Command;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

public final class BotCommand extends Command {

    @Override
    public void build(LiteralArgumentBuilder<Object> literalArgumentBuilder) {
        literalArgumentBuilder.executes(commandContext -> {
            ChatMessages.info(".bot connect <ник> [сервер] | control <ник> | return | remove <ник> | chat <ник> <текст> | list");
            return 1;
        });
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("connect")
            .then(((RequiredArgumentBuilder) RequiredArgumentBuilder.argument("nickname", StringArgumentType.word())
            .executes(commandContext2 -> {
            Minecraft client = Minecraft.getInstance();
            ServerData currentServer = client.getCurrentServer();
            if (currentServer != null && currentServer.ip != null && !currentServer.ip.isBlank()) {
                BotManager.INSTANCE.connect(StringArgumentType.getString(commandContext2, "nickname"), currentServer.ip.trim());
                return 1;
            } else {
                ChatMessages.error("Сначала подключите основной аккаунт к серверу или укажите адрес: .bot connect <ник> <сервер>");
                return 0;
            }
        })).then(RequiredArgumentBuilder.argument("server", StringArgumentType.string()).executes(commandContext3 -> {
            BotManager.INSTANCE.connect(StringArgumentType.getString(commandContext3, "nickname"), StringArgumentType.getString(commandContext3, "server"));
            return 1;
        }))));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("control")
            .then(RequiredArgumentBuilder.argument("nickname", StringArgumentType.word())
            .executes(commandContext4 -> {
            BotManager.INSTANCE.control(StringArgumentType.getString(commandContext4, "nickname"));
            return 1;
        })));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("return").executes(commandContext5 -> {
            BotManager.INSTANCE.returnToMain();
            return 1;
        }));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("remove")
            .then(RequiredArgumentBuilder.argument("nickname", StringArgumentType.word())
            .executes(commandContext6 -> {
            BotManager.INSTANCE.remove(StringArgumentType.getString(commandContext6, "nickname"));
            return 1;
        })));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("chat")
            .then(RequiredArgumentBuilder.argument("nickname", StringArgumentType.word())
            .then(RequiredArgumentBuilder.argument("message", StringArgumentType.greedyString())
            .executes(commandContext7 -> {
            BotManager.INSTANCE.chat(StringArgumentType.getString(commandContext7, "nickname"), StringArgumentType.getString(commandContext7, "message"));
            return 1;
        }))));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("list").executes(commandContext8 -> {
            for (BotSession botSession : BotManager.INSTANCE.sessions()) {
                ChatMessages.info(botSession.nickname + " — " + botSession.status);
            }
            return 1;
        }));
    }

    @Override
    public List<String> aliases() {
        return List.of("bots");
    }

    public BotCommand() {
        super("bot", "Подключение, управление и просмотр ботов");
    }
}
