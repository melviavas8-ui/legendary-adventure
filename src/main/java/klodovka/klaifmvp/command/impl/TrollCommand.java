package klodovka.klaifmvp.command.impl;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.command.Command;
import klodovka.klaifmvp.command.TrollTextFile;
import klodovka.klaifmvp.config.ConfigFiles;
import klodovka.klaifmvp.prank.PrankController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.slf4j.LoggerFactory;

public final class TrollCommand extends Command implements MinecraftAccess {

    private static long stopGeneration;

    private static final ScheduledThreadPoolExecutor TIMER = new ScheduledThreadPoolExecutor(1, var0 -> {
        Thread var1 = new Thread(var0, "daamky-troll-delay");
        var1.setDaemon(true);
        return var1;
    });

    private static final List<ScheduledFuture<?>> pendingTasks = new ArrayList<>();

    public TrollCommand() {
        super("troll", "Пранк на игроке, если он находится на сервере");
        try {
            TrollTextFile.ensureExists(textFile());
        } catch (IOException failure) {
            LoggerFactory.getLogger(TrollCommand.class).warn("Could not create default troll.txt", failure);
        }
    }

    private int stop() {
        stopGeneration++;
        for (ScheduledFuture scheduledFuture : pendingTasks) {
            scheduledFuture.cancel(false);
        }
        pendingTasks.clear();
        ChatMessages.addText(ChatMessages.gray("Троллинг остановлен."));
        return 1;
    }

    private static Path textFile() {
        return ConfigFiles.configDir().resolve("troll.txt");
    }

    @Override
    public void build(LiteralArgumentBuilder<Object> literalArgumentBuilder) {
        literalArgumentBuilder.executes(commandContext -> {
            ChatMessages.usage(".troll <ник игрока> [задержка в секундах] | .troll stop");
            return 0;
        });
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("stop").executes(commandContext2 -> this.stop()));
        RequiredArgumentBuilder requiredArgumentBuilder = (RequiredArgumentBuilder) RequiredArgumentBuilder.argument("player", StringArgumentType.word())
            .suggests((commandContext3, suggestionsBuilder) -> {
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
        }).executes(commandContext4 -> this.execute(StringArgumentType.getString(commandContext4, "player"), 7));
        requiredArgumentBuilder.then(RequiredArgumentBuilder.argument("delay", IntegerArgumentType.integer(1, 3600))
            .executes(commandContext5 -> this.execute(StringArgumentType.getString(commandContext5, "player"), IntegerArgumentType.getInteger(commandContext5, "delay"))));
        literalArgumentBuilder.then(requiredArgumentBuilder);
    }

    private int execute(String var1, int var2) {
        Minecraft client = Minecraft.getInstance();
        ClientPacketListener connection = client.getConnection();
        if (client.player != null && client.level != null && connection != null) {
            var first = connection.getOnlinePlayers()
                .stream()
                .filter(playerInfo -> playerInfo.getProfile()
                .name()
                .equalsIgnoreCase(var1.trim()))
                .findFirst();
            if (first.isEmpty()) {
                ChatMessages.addText(ChatMessages.red("Игрок " + var1 + " не найден на сервере."));
                return 0;
            } else {
                String var6 = ((PlayerInfo) first.get()).getProfile().name();
                Path path = textFile();
                List list;
                try {
                    list = TrollTextFile.read(path);
                } catch (Exception failure) {
                    ChatMessages.addText(ChatMessages.red("Не удалось прочитать " + path + " (нужна кодировка UTF-8)"));
                    return 0;
                }
                if (list.isEmpty()) {
                    ChatMessages.addText(ChatMessages.red("Добавь текст в " + path));
                    return 0;
                } else {
                    PrankController.INSTANCE.troll(var6);
                    ClientLevel level = client.level;
                    ChatMessages.addText(ChatMessages.gray("Троллинг запущен на игрока " + var6));
                    pendingTasks.removeIf(Future::isDone);
                    long var10 = stopGeneration;
                    for (int index = 0; index < list.size(); index++) {
                        String var13 = (String) list.get(index);
                        boolean var14 = var13.contains("(ник)") || var13.contains("(ник'а)");
                        String var15 = var13.replace("(ник)", var6).replace("(ник'а)", var6);
                        String var16 = var14 ? var15 : "!" + var6 + ", " + var15;
                        long var17 = (long) index * var2;
                        pendingTasks.add(TIMER.schedule(() -> Minecraft.getInstance().execute(() -> {
                            if (var10 == stopGeneration) {
                                Minecraft client2 = Minecraft.getInstance();
                                if (client2.player != null && client2.getConnection() == connection && client2.level == level) {
                                    boolean var7x = client2.getConnection()
                                        .getOnlinePlayers()
                                        .stream()
                                        .anyMatch(playerInfo2 -> playerInfo2.getProfile()
                                        .name()
                                        .equalsIgnoreCase(var6));
                                    if (var7x) {
                                        client2.player.connection.sendChat(var16);
                                    }
                                }
                            }
                        }), var17, TimeUnit.SECONDS));
                    }
                    return 1;
                }
            }
        } else {
            ChatMessages.addText(ChatMessages.red("Сначала зайди на сервер."));
            return 0;
        }
    }

    static {
        TIMER.setRemoveOnCancelPolicy(true);
    }
}
