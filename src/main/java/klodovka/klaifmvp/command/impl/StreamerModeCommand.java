package klodovka.klaifmvp.command.impl;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.chat.NameProtection;
import klodovka.klaifmvp.command.Command;
import klodovka.klaifmvp.friend.FriendManager;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class StreamerModeCommand extends Command {

    private int setNickname(CommandContext<Object> commandContext) throws CommandSyntaxException {
        String string = StringArgumentType.getString(commandContext, "nickname");
        if (!FriendManager.isValidName(string)) {
            ChatMessages.error("Укажите корректный никнейм друга: от 3 до 16 латинских букв, цифр или _");
            return 0;
        } else {
            Minecraft client = Minecraft.getInstance();
            if (client == null || 
                (client.player == null || 
                !string.equalsIgnoreCase(client.player.getGameProfile()
                .name())) && 
                (client.getUser() == null || 
                !string.equalsIgnoreCase(client.getUser()
                .getName()))) {
                if (!FriendManager.INSTANCE.isFriend(string)) {
                    ChatMessages.error("Игрок не в друзьях. Сначала добавьте его: .friend add " + string);
                    return 0;
                } else {
                    String var4 = StringArgumentType.getString(commandContext, "text").strip();
                    if (!var4.isEmpty() && StringReader.isQuotedStringStart(var4.charAt(0))) {
                        StringReader stringReader = new StringReader(var4);
                        var4 = stringReader.readQuotedString();
                        stringReader.skipWhitespace();
                        if (stringReader.canRead()) {
                            ChatMessages.error("После текста в кавычках не должно быть других аргументов.");
                            return 0;
                        }
                    }
                    if (!FriendManager.isValidAlias(var4)) {
                        ChatMessages.error("Укажите текст замены: от 1 до 64 символов без переносов строк.");
                        return 0;
                    } else {
                        FriendManager.INSTANCE.setAlias(string, var4);
                        ChatMessages.addText(NameProtection.visibleFriendNames(Component.literal("Замена для друга " + string + ": " + var4.strip() + " (при включённом NameProtect)")));
                        return 1;
                    }
                }
            } else {
                ChatMessages.error("Эта команда задаёт замену для друга. Свой псевдоним меняется в NameProtect.");
                return 0;
            }
        }
    }

    @Override
    public void build(LiteralArgumentBuilder<Object> literalArgumentBuilder) {
        literalArgumentBuilder.executes(commandContext -> this.requestNickname());
        literalArgumentBuilder.then(((LiteralArgumentBuilder) LiteralArgumentBuilder.literal("setnick")
            .executes(commandContext2 -> this.requestNickname())).then(((RequiredArgumentBuilder) RequiredArgumentBuilder.argument("nickname", StringArgumentType.word())
            .suggests((commandContext3, suggestionsBuilder) -> suggestFriends(suggestionsBuilder))
            .executes(commandContext4 -> this.requestReplacement())).then(RequiredArgumentBuilder.argument("text", StringArgumentType.greedyString())
            .executes(this::setNickname))));
    }

    private static CompletableFuture<Suggestions> suggestFriends(SuggestionsBuilder suggestionsBuilder) {
        String var1 = suggestionsBuilder.getRemaining().toLowerCase(Locale.ROOT);
        for (String var3 : FriendManager.INSTANCE.getFriends()) {
            if (var3.toLowerCase(Locale.ROOT).startsWith(var1)) {
                suggestionsBuilder.suggest(var3);
            }
        }
        return suggestionsBuilder.buildFuture();
    }

    public StreamerModeCommand() {
        super("streamermode", "Устанавливает никнейм друга для NameProtect");
    }

    private int requestNickname() {
        ChatMessages.addText("Укажите никнейм друга");
        return 1;
    }

    private int requestReplacement() {
        ChatMessages.addText("Укажите текст замены: .streamermode setnick никдруга указанныйтекст");
        return 1;
    }
}
