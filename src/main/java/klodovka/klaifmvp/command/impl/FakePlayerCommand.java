package klodovka.klaifmvp.command.impl;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.command.Command;
import klodovka.klaifmvp.command.CommandManager;
import klodovka.klaifmvp.fakeplayer.FakePlayers;

public final class FakePlayerCommand extends Command {

    @Override
    public List<String> aliases() {
        return List.of("fake", "fp");
    }

    @Override
    public void build(LiteralArgumentBuilder<Object> literalArgumentBuilder) {
        literalArgumentBuilder.executes(commandContext -> {
            ChatMessages.addText(ChatMessages.red("Использование: " + CommandManager.INSTANCE.getPrefix() + "fakeplayer create | elytra | clear"));
            return 1;
        });
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("elytra").executes(commandContext2 -> {
            FakePlayers.createElytra();
            return 1;
        }));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("create").executes(commandContext3 -> {
            FakePlayers.create();
            return 1;
        }));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("spawn").executes(commandContext4 -> {
            FakePlayers.create();
            return 1;
        }));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("add").executes(commandContext5 -> {
            FakePlayers.create();
            return 1;
        }));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("clear").executes(commandContext6 -> {
            FakePlayers.clear();
            return 1;
        }));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("remove").executes(commandContext7 -> {
            FakePlayers.clear();
            return 1;
        }));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("delete").executes(commandContext8 -> {
            FakePlayers.clear();
            return 1;
        }));
    }

    public FakePlayerCommand() {
        super("fakeplayer", "Тестовый фейк-плеер: манекен или полёт на элитрах");
    }
}
