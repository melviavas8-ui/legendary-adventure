package klodovka.klaifmvp.command.impl;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.command.Command;
import klodovka.klaifmvp.command.CommandManager;
import klodovka.klaifmvp.party.PartyClient;
import klodovka.klaifmvp.party.PartyConfig;

public final class PartyCommand extends Command {

    private static RequiredArgumentBuilder<Object, String> argument(String var0, StringArgumentType stringArgumentType) {
        return RequiredArgumentBuilder.argument(var0, stringArgumentType);
    }

    public PartyCommand() {
        super("party", "Управление пати через отдельный сервер");
    }

    @Override
    public void build(LiteralArgumentBuilder<Object> literalArgumentBuilder) {
        literalArgumentBuilder.executes(commandContext -> {
            String var1x = PartyClient.hasParty() ? "Пати: " + PartyClient.getPartyName() + " (участников: " + PartyClient.getMemberNames()
                .size() + ")" : "Ты не в пати";
            ChatMessages.addText(ChatMessages.gray(var1x));
            String prefix = CommandManager.INSTANCE.getPrefix();
            ChatMessages.addText(ChatMessages.gray("Использование: " + prefix + "party create <название> | invite <ник> | accept | decline | leave | disband | kick <ник> | chat <текст>"));
            if (!PartyConfig.configured()) {
                ChatMessages.addText(ChatMessages.red("Пати-сервер не настроен: укажи PARTY_API_KEY (адрес — PARTY_API_URL)."));
            }
            return 1;
        });
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("create")
            .then(argument("name", StringArgumentType.greedyString())
            .executes(commandContext2 -> {
            PartyClient.create(StringArgumentType.getString(commandContext2, "name"));
            return 1;
        })));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("invite")
            .then(argument("player", StringArgumentType.word())
            .executes(commandContext3 -> {
            PartyClient.invite(StringArgumentType.getString(commandContext3, "player"));
            return 1;
        })));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("accept").executes(commandContext4 -> {
            PartyClient.accept();
            return 1;
        }));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("decline").executes(commandContext5 -> {
            PartyClient.decline();
            return 1;
        }));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("leave").executes(commandContext6 -> {
            PartyClient.leave();
            return 1;
        }));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("disband").executes(commandContext7 -> {
            PartyClient.disband();
            return 1;
        }));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("kick")
            .then(argument("player", StringArgumentType.word())
            .executes(commandContext8 -> {
            PartyClient.kick(StringArgumentType.getString(commandContext8, "player"));
            return 1;
        })));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("chat")
            .then(argument("message", StringArgumentType.greedyString())
            .executes(commandContext9 -> {
            PartyClient.sendChat(StringArgumentType.getString(commandContext9, "message"));
            return 1;
        })));
    }
}
