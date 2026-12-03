package klodovka.klaifmvp.command.impl;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.List;
import java.util.Locale;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.command.Command;
import klodovka.klaifmvp.command.CommandManager;
import klodovka.klaifmvp.exploit.TeleportController;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;

public final class TeleportCommand extends Command implements MinecraftAccess {

    private int startToPlayer(String var1) {
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        if (player != null && level != null) {
            for (AbstractClientPlayer player2 : level.players()) {
                if (player2 != player && 
                    !player2.isDeadOrDying() && 
                    !player2.isSpectator() && 
                    player2.getGameProfile()
                    .name()
                    .equalsIgnoreCase(var1)) {
                    return TeleportController.get().startToPlayer(player, level, player2) ? 1 : 0;
                }
            }
            ChatMessages.error("Игрок " + var1 + " не найден рядом.");
            return 0;
        } else {
            ChatMessages.error("Вы не в игре.");
            return 0;
        }
    }

    public TeleportCommand() {
        super("tp", "Телепортация к координатам или игроку рядом через клип под бедрок");
    }

    @Override
    public void build(LiteralArgumentBuilder<Object> literalArgumentBuilder) {
        literalArgumentBuilder.executes(commandContext -> {
            String var1x = CommandManager.INSTANCE != null ? CommandManager.INSTANCE.getPrefix() : ".";
            ChatMessages.invalidArgs(var1x + "tp <ник> | " + var1x + "tp <x> <y> <z> [stopTicks] | " + var1x + "tp <x> <z> | " + var1x + "tp stop | " + var1x + "tp delay <тики>");
            return 0;
        });
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("stop").executes(commandContext2 -> {
            TeleportController.get().stop();
            return 1;
        }));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("cancel").executes(commandContext3 -> {
            TeleportController.get().stop();
            return 1;
        }));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("delay")
            .then(RequiredArgumentBuilder.argument("ticks", IntegerArgumentType.integer(1, 20))
            .executes(commandContext4 -> {
            int integer = IntegerArgumentType.getInteger(commandContext4, "ticks");
            TeleportController.get().setStopTicks(integer);
            return 1;
        })));
        literalArgumentBuilder.then(RequiredArgumentBuilder.argument("player", StringArgumentType.word())
            .suggests((commandContext5, suggestionsBuilder) -> {
            if (mc.level != null) {
                String var2 = suggestionsBuilder.getRemaining().toLowerCase(Locale.ROOT);
                for (AbstractClientPlayer player : mc.level.players()) {
                    String var5 = player.getGameProfile().name();
                    if (player != mc.player && 
                        !player.isDeadOrDying() && 
                        !player.isSpectator() && 
                        var5.toLowerCase(Locale.ROOT)
                        .startsWith(var2)) {
                        suggestionsBuilder.suggest(var5);
                    }
                }
            }
            return suggestionsBuilder.buildFuture();
        }).executes(commandContext6 -> this.startToPlayer(StringArgumentType.getString(commandContext6, "player"))));
        literalArgumentBuilder.then(RequiredArgumentBuilder.argument("x", DoubleArgumentType.doubleArg())
            .then(((RequiredArgumentBuilder) RequiredArgumentBuilder.argument("y_or_z", DoubleArgumentType.doubleArg())
            .executes(commandContext7 -> {
            double var2 = DoubleArgumentType.getDouble(commandContext7, "x");
            double var4 = DoubleArgumentType.getDouble(commandContext7, "y_or_z");
            LocalPlayer player2 = mc.player;
            double var7 = player2 != null ? player2.getY() : 64.0;
            return this.start(var2, var7, var4, TeleportController.get().getStopTicks());
        })).then(((RequiredArgumentBuilder) RequiredArgumentBuilder.argument("z", DoubleArgumentType.doubleArg())
            .executes(commandContext8 -> {
            double var2 = DoubleArgumentType.getDouble(commandContext8, "x");
            double var4 = DoubleArgumentType.getDouble(commandContext8, "y_or_z");
            double var6 = DoubleArgumentType.getDouble(commandContext8, "z");
            return this.start(var2, var4, var6, TeleportController.get().getStopTicks());
        })).then(RequiredArgumentBuilder.argument("stopTicks", IntegerArgumentType.integer(1, 20)).executes(commandContext9 -> {
            double var2 = DoubleArgumentType.getDouble(commandContext9, "x");
            double var4 = DoubleArgumentType.getDouble(commandContext9, "y_or_z");
            double var6 = DoubleArgumentType.getDouble(commandContext9, "z");
            int integer2 = IntegerArgumentType.getInteger(commandContext9, "stopTicks");
            return this.start(var2, var4, var6, integer2);
        })))));
    }

    @Override
    public List<String> aliases() {
        return List.of("teleport", "vtp");
    }

    private int start(double var1, double var3, double var5, int var7) {
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        if (player != null && level != null) {
            return TeleportController.get().start(player, level, var1, var3, var5, var7) ? 1 : 0;
        } else {
            ChatMessages.error("Вы не в игре.");
            return 0;
        }
    }
}
