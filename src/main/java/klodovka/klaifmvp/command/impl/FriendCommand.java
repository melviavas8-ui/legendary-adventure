package klodovka.klaifmvp.command.impl;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.chat.NameProtection;
import klodovka.klaifmvp.command.Command;
import klodovka.klaifmvp.command.CommandActions;
import klodovka.klaifmvp.command.CommandManager;
import klodovka.klaifmvp.friend.FriendManager;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent.ShowText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

public final class FriendCommand extends Command {

    private int remove(CommandContext<Object> commandContext) {
        String string = StringArgumentType.getString(commandContext, "name");
        boolean var3 = FriendManager.INSTANCE.remove(string);
        MutableComponent text = ChatMessages.gray("Игрок ");
        MutableComponent text2 = ChatMessages.white("\"" + string + "\"");
        MutableComponent text3 = ChatMessages.gray(var3 ? " удалён из друзей!" : " не находится в списке друзей!");
        ChatMessages.addText(Component.empty().append(text).append(text2).append(text3));
        return var3 ? 1 : 0;
    }

    private LiteralArgumentBuilder<Object> friendRemoval(String var1) {
        return (LiteralArgumentBuilder<Object>) LiteralArgumentBuilder.literal(var1)
            .then(RequiredArgumentBuilder.argument("name", StringArgumentType.word())
            .suggests((commandContext, suggestionsBuilder) -> suggest(suggestionsBuilder, FriendManager.INSTANCE.getFriends()))
            .executes(this::remove));
    }

    private int add(CommandContext<Object> commandContext) {
        String string = StringArgumentType.getString(commandContext, "name");
        boolean friend = FriendManager.INSTANCE.isFriend(string);
        MutableComponent text = ChatMessages.gray("Игрок ");
        MutableComponent text2 = ChatMessages.white("\"" + string + "\"");
        MutableComponent text3 = ChatMessages.gray(friend ? " уже в друзьях!" : " добавлен в друзья!");
        if (!friend) {
            FriendManager.INSTANCE.add(string);
        }
        ChatMessages.addText(Component.empty().append(text).append(text2).append(text3));
        return 1;
    }

    @Override
    public void build(LiteralArgumentBuilder<Object> literalArgumentBuilder) {
        literalArgumentBuilder.executes(commandContext -> {
            ChatMessages.invalidArgs(CommandManager.INSTANCE.getPrefix() + "friend");
            return 1;
        });
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("add")
            .then(RequiredArgumentBuilder.argument("name", StringArgumentType.word())
            .suggests((commandContext2, suggestionsBuilder) -> this.suggestOnlinePlayers(suggestionsBuilder))
            .executes(this::add)));
        literalArgumentBuilder.then(this.friendRemoval("delete"));
        literalArgumentBuilder.then(this.friendRemoval("remove"));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("list").executes(commandContext3 -> this.list()));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("clear").executes(commandContext4 -> this.clear()));
    }

    @Override
    public List<String> aliases() {
        return List.of("fr");
    }

    private int clear() {
        if (!FriendManager.INSTANCE.clear()) {
            ChatMessages.addText(ChatMessages.gray("Список друзей пуст!"));
            return 1;
        } else {
            ChatMessages.addText(ChatMessages.gray("Список друзей очищен!"));
            return 1;
        }
    }

    private int list() {
        Collection<String> friends = FriendManager.INSTANCE.getFriends();
        if (friends.isEmpty()) {
            ChatMessages.addText(ChatMessages.gray("Список друзей пуст!"));
            return 1;
        } else {
            ChatMessages.addText(ChatMessages.gray("Список друзей:"));
            String prefix = CommandManager.INSTANCE.getPrefix();
            for (String var4 : friends) {
                MutableComponent text = ChatMessages.white(var4);
                MutableComponent text2 = Component.literal(" [Удалить]")
                    .withStyle(Style.EMPTY.withColor(16733525)
                    .withClickEvent(CommandActions.forCommand(prefix + "friend remove " + var4))
                    .withHoverEvent(new ShowText(NameProtection.visibleFriendNames(Component.literal("Нажми, чтобы удалить " + var4)
                    .withStyle(Style.EMPTY.withColor(16733525))))));
                ChatMessages.addText(NameProtection.visibleFriendNames(Component.empty().append(text).append(text2)));
            }
            ChatMessages.addText(ChatMessages.gray("Всего: " + friends.size()));
            return 1;
        }
    }

    private CompletableFuture<Suggestions> suggestOnlinePlayers(SuggestionsBuilder suggestionsBuilder) {
        Minecraft client = Minecraft.getInstance();
        return client.getConnection() == null ? suggestionsBuilder.buildFuture() : suggest(suggestionsBuilder, client.getConnection()
            .getListedOnlinePlayers()
            .stream()
            .map(playerInfo -> playerInfo.getProfile()
            .name())
            .filter(var0 -> FriendManager.isValidName(var0) && 
            !FriendManager.INSTANCE.isFriend(var0))
            .toList());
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

    public FriendCommand() {
        super("friend", "Manages the friend list");
    }
}
