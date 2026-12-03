package klodovka.klaifmvp.command.impl;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.Locale;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.command.Command;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.misc.InvseeExploitModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;

public final class InvseeCommand extends Command {

    @Override
    public void build(LiteralArgumentBuilder<Object> literalArgumentBuilder) {
        literalArgumentBuilder.executes(commandContext -> {
            ChatMessages.usage(".invsee <ник игрока>");
            return 0;
        });
        literalArgumentBuilder.then(RequiredArgumentBuilder.argument("player", StringArgumentType.word())
            .suggests((commandContext2, suggestionsBuilder) -> {
            ClientPacketListener connection = Minecraft.getInstance().getConnection();
            if (connection != null) {
                for (PlayerInfo playerInfo : connection.getOnlinePlayers()) {
                    String var5 = playerInfo.getProfile().name();
                    if (var5.toLowerCase(Locale.ROOT).startsWith(suggestionsBuilder.getRemainingLowerCase())) {
                        suggestionsBuilder.suggest(var5);
                    }
                }
            }
            return suggestionsBuilder.buildFuture();
        }).executes(commandContext3 -> {
            InvseeExploitModule feature = ModuleManager.INSTANCE.getFeature(InvseeExploitModule.class);
            return feature != null && feature.request(StringArgumentType.getString(commandContext3, "player")) ? 1 : 0;
        }));
    }

    public InvseeCommand() {
        super("invsee", "Запросить инвентарь через второй Minecraft с Daamky");
    }
}
