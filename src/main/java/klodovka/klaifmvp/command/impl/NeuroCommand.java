package klodovka.klaifmvp.command.impl;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.awt.Desktop;
import java.nio.file.Files;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.command.Command;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.neuro.NeuroModels;
import klodovka.klaifmvp.neuro.NeuroTrainer;
import klodovka.klaifmvp.neuro.RotationDatasetRecorder;

public final class NeuroCommand extends Command {

    private CompletableFuture<Suggestions> suggestModels(CommandContext<Object> commandContext, SuggestionsBuilder suggestionsBuilder) {
        String var3 = suggestionsBuilder.getRemaining().toLowerCase(Locale.ROOT);
        for (String var5 : NeuroModels.models()) {
            if (var5.toLowerCase(Locale.ROOT).startsWith(var3)) {
                suggestionsBuilder.suggest(var5);
            }
        }
        return suggestionsBuilder.buildFuture();
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        if (RotationDatasetRecorder.INSTANCE.isRecording()) {
            RotationDatasetRecorder.INSTANCE.stop();
        }
    }

    private int data() {
        List<String> list = RotationDatasetRecorder.datasets();
        if (list.isEmpty()) {
            ChatMessages.addText(ChatMessages.gray("Датасетов нет. Начни: .neuro record <имя>"));
        } else {
            ChatMessages.addText(ChatMessages.gray("Датасеты, всего " + RotationDatasetRecorder.minutes(RotationDatasetRecorder.totalRows()) + ":"));
            for (String var3 : list) {
                ChatMessages.addText(ChatMessages.gray(" · " + var3));
            }
        }
        return 1;
    }

    private int stop() {
        ChatMessages.addText(ChatMessages.gray(RotationDatasetRecorder.INSTANCE.stop()));
        return 1;
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        RotationDatasetRecorder.INSTANCE.tick();
    }

    public NeuroCommand() {
        super("neuro", "Нейро-ротация: запись датасета, обучение и загрузка модели");
    }

    private int why() {
        int var1 = RotationDatasetRecorder.totalRows();
        if (var1 < 12000) {
            ChatMessages.addText(ChatMessages.red("До минимального обучения не хватает " + RotationDatasetRecorder.minutes(12000 - var1)));
        } else {
            ChatMessages.addText(ChatMessages.green("Данных достаточно для обучения"));
        }
        ChatMessages.addText(ChatMessages.gray("Для хорошей модели желательно 20–40 тыс. боевых тиков"));
        return 1;
    }

    private int directory() {
        try {
            Files.createDirectories(NeuroModels.root());
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(NeuroModels.root().toFile());
            }
            ChatMessages.addText(ChatMessages.gray("Папка нейро: " + NeuroModels.root()));
        } catch (Exception failure) {
            ChatMessages.addText(ChatMessages.red("Не удалось открыть папку: " + NeuroModels.root()));
        }
        return 1;
    }

    private int train(String var1, int var2) {
        if (RotationDatasetRecorder.INSTANCE.isRecording()) {
            ChatMessages.addText(ChatMessages.red("Сначала останови запись: .neuro stop"));
            return 1;
        } else {
            NeuroTrainer.train(var1, var2);
            return 1;
        }
    }

    @Override
    public List<String> aliases() {
        return List.of("nr", "neurorotation");
    }

    private int record(String var1) {
        String var2 = RotationDatasetRecorder.INSTANCE.start(var1);
        if (var2 != null) {
            ChatMessages.addText(ChatMessages.red(var2));
        } else {
            ChatMessages.addText(ChatMessages.green("Запись «" + RotationDatasetRecorder.INSTANCE.activeName() + "» началась"));
            ChatMessages.addText(ChatMessages.gray("Бей руками; Aura и другие вращения выключи. Стоп: .neuro stop"));
        }
        return 1;
    }

    private int load(String var1) {
        if (NeuroModels.select(var1)) {
            ChatMessages.addText(ChatMessages.green("Модель «" + var1 + "» загружена"));
        } else {
            ChatMessages.addText(ChatMessages.red("Модель «" + var1 + "» не найдена или повреждена"));
        }
        return 1;
    }

    private int status() {
        ChatMessages.addText(ChatMessages.gray("Модель: " + NeuroModels.activeName() + " — " + (NeuroModels.get() == null ? "не загрузилась" : "готова")));
        ChatMessages.addText(ChatMessages.gray("Запись: " + (RotationDatasetRecorder.INSTANCE.isRecording() ? RotationDatasetRecorder.INSTANCE.activeName() + " (" + RotationDatasetRecorder.minutes(RotationDatasetRecorder.INSTANCE.sessionRows()) + ")" : "выключена")));
        ChatMessages.addText(ChatMessages.gray("Обучение: " + (NeuroTrainer.isTraining() ? "идёт" : "не идёт")));
        ChatMessages.addText(ChatMessages.gray("Данных: " + RotationDatasetRecorder.minutes(RotationDatasetRecorder.totalRows())));
        return 1;
    }

    private int list() {
        ChatMessages.addText(ChatMessages.gray("Модели:"));
        String var1 = NeuroModels.activeName();
        for (String var3 : NeuroModels.models()) {
            ChatMessages.addText(ChatMessages.gray((var3.equals(var1) ? " > " : " · ") + var3 + (var3.equals("default") ? " (встроенная)" : "")));
        }
        return 1;
    }

    @Override
    public void build(LiteralArgumentBuilder<Object> literalArgumentBuilder) {
        literalArgumentBuilder.executes(commandContext -> this.status());
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("status").executes(commandContext2 -> this.status()));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("stop").executes(commandContext3 -> this.stop()));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("data").executes(commandContext4 -> this.data()));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("list").executes(commandContext5 -> this.list()));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("dir").executes(commandContext6 -> this.directory()));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("why").executes(commandContext7 -> this.why()));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("record")
            .then(RequiredArgumentBuilder.argument("name", StringArgumentType.word())
            .executes(commandContext8 -> this.record(StringArgumentType.getString(commandContext8, "name")))));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("load")
            .then(RequiredArgumentBuilder.argument("name", StringArgumentType.word())
            .suggests(this::suggestModels)
            .executes(commandContext9 -> this.load(StringArgumentType.getString(commandContext9, "name")))));
        literalArgumentBuilder.then(LiteralArgumentBuilder.literal("train")
            .then(((RequiredArgumentBuilder) ((RequiredArgumentBuilder) RequiredArgumentBuilder.argument("name", StringArgumentType.word())
            .executes(commandContext10 -> this.train(StringArgumentType.getString(commandContext10, "name"), 400))).then(LiteralArgumentBuilder.literal("auto")
            .executes(commandContext11 -> this.train(StringArgumentType.getString(commandContext11, "name"), 0)))).then(RequiredArgumentBuilder.argument("epochs", IntegerArgumentType.integer(1, 5000))
            .executes(commandContext12 -> this.train(StringArgumentType.getString(commandContext12, "name"), IntegerArgumentType.getInteger(commandContext12, "epochs"))))));
    }
}
