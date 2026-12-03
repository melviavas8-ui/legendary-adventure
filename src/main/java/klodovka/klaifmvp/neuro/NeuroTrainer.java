package klodovka.klaifmvp.neuro;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.ProcessBuilder.Redirect;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import klodovka.klaifmvp.chat.ChatMessages;
import net.minecraft.client.Minecraft;

public final class NeuroTrainer {

    private static final AtomicBoolean TRAINING = new AtomicBoolean();

    private NeuroTrainer() {
    }

    private static void message(String var0, boolean var1) {
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> ChatMessages.addText(var1 ? ChatMessages.red(var0) : ChatMessages.gray(var0)));
    }

    private static List<String> ensurePackages(List<String> list) throws Exception {
        if (runSetup(join(list, "-c", "import numpy, torch"), 120L) != 0) {
            message("Устанавливаю numpy и torch (~200 МБ, один раз)...", false);
            if (runSetup(join(list, "-m", "pip", "install", "--disable-pip-version-check", "numpy", "torch"), 1800L) != 0) {
                throw new IllegalStateException("не установились numpy/torch; см. trainer/setup.log");
            }
        }
        return list;
    }

    public static void train(String var0, int var1) {
        if (RotationDatasetRecorder.INSTANCE.isRecording()) {
            message("Сначала останови запись: .neuro stop", true);
        } else {
            String var2 = NeuroModels.sanitize(var0);
            if (var2.isBlank()) {
                message("Некорректное имя модели", true);
            } else if (!TRAINING.compareAndSet(false, true)) {
                message("Обучение уже идёт", true);
            } else {
                Thread thread = new Thread(() -> run(var2, var1), "daamky-neuro-train");
                thread.setDaemon(true);
                thread.start();
            }
        }
    }

    // $VF: Removed empty exception range
    private static int runSetup(List<String> list, long var1) throws Exception {
        Path path = NeuroModels.root().resolve("trainer/setup.log");
        Files.createDirectories(path.getParent());
        Process process = new ProcessBuilder(list).redirectErrorStream(true).redirectOutput(Redirect.appendTo(path.toFile())).start();
        int var5;
        try {
            if (!process.waitFor(var1, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Python не ответил вовремя; см. trainer/setup.log");
            }
            var5 = process.exitValue();
        } finally {
            if (process.isAlive()) {
                process.deklaifmvpForcibly();
            }
        }
        return var5;
    }

    private static List<String> join(List<String> list, String... values) {
        ArrayList<String> list2 = new ArrayList(list);
        list2.addAll(List.of(values));
        return list2;
    }

    private static Path extract(String var0) throws Exception {
        Path path = NeuroModels.root().resolve("trainer");
        Files.createDirectories(path);
        Path path2 = path.resolve(var0);
        try (InputStream resourceAsStream = NeuroTrainer.class.getClassLoader()
            .getResourceAsStream("assets/daamky/neuro/trainer/" + var0)) {
            if (resourceAsStream == null) {
                throw new IllegalStateException("нет ресурса " + var0);
            }
            Files.copy(resourceAsStream, path2, StandardCopyOption.REPLACE_EXISTING);
        }
        return path2;
    }

    private static void run(String var0, int var1) {
        Path path = null;
        try {
            int var3 = RotationDatasetRecorder.totalRows();
            if (var3 < 12000) {
                message("Мало данных: " + RotationDatasetRecorder.minutes(var3) + ", нужно хотя бы " + RotationDatasetRecorder.minutes(12000), true);
                return;
            }
            Files.createDirectories(NeuroModels.root());
            Path path2 = extract("train_aura.py");
            extract("common.py");
            var list = ensurePython();
            if (list == null) {
                message("Python 3 не найден. Установи Python и повтори .neuro train", true);
                return;
            }
            path = Files.createTempFile(NeuroModels.root(), "training-", ".tmp");
            ArrayList list2 = new ArrayList(list);
            list2.add("-u");
            list2.add(path2.toString());
            list2.add("--data");
            list2.add(NeuroModels.dataDirectory().toString());
            list2.add("--out");
            list2.add(path.toString());
            list2.add("--epochs");
            list2.add(Integer.toString(Math.max(0, var1)));
            message("Обучение «" + var0 + "» началось на " + RotationDatasetRecorder.minutes(var3) + (var1 == 0 ? " (авторежим)" : " (" + var1 + " эпох)"), false);
            ProcessBuilder processBuilder = new ProcessBuilder(list2).redirectErrorStream(true);
            processBuilder.environment().put("PYTHONUTF8", "1");
            Process process = processBuilder.start();
            try {
                BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
                String var10;
                try {
                    while ((var10 = bufferedReader.readLine()) != null) {
                        String var11 = var10.strip();
                        if (!var11.isEmpty() && 
                            (var11.startsWith("!!") || 
                            var11.startsWith("!") || 
                            var11.startsWith("прогресс") || 
                            var11.startsWith("выгружено") || 
                            var11.startsWith("сессий") || 
                            var11.startsWith("мало данных"))) {
                            message(var11, var11.startsWith("!!"));
                        }
                    }
                } catch (Throwable failure) {
                    try {
                        bufferedReader.close();
                    } catch (Throwable failure2) {
                        failure.addSuppressed(failure2);
                    }
                    throw failure;
                }
                bufferedReader.close();
                int var36 = process.waitFor();
                if (var36 == 0 && Files.isRegularFile(path)) {
                    NeuroModels.publish(path, NeuroModels.modelPath(var0));
                    if (NeuroModels.select(var0)) {
                        message("Модель «" + var0 + "» обучена и загружена", false);
                    } else {
                        message("Модель сохранена, но выбрать её не удалось. Проверь доступ к active.txt", true);
                    }
                } else {
                    message("Обучение завершилось с кодом " + var36, true);
                }
            } finally {
                if (process.isAlive()) {
                    process.deklaifmvpForcibly();
                }
            }
        } catch (Exception failure3) {
            message("Обучение сорвалось: " + failure3.getMessage(), true);
        } finally {
            if (path != null) {
                try {
                    Files.deleteIfExists(path);
                } catch (Exception failure4) {
                }
            }
            TRAINING.set(false);
        }
    }

    public static boolean isTraining() {
        return TRAINING.get();
    }

    private static List<String> ensurePython() throws Exception {
        Path path = NeuroModels.root().resolve("python");
        Path path2 = path.resolve(System.getProperty("os.name").toLowerCase().contains("win") ? "Scripts/python.exe" : "bin/python");
        if (Files.isRegularFile(path2)) {
            return ensurePackages(List.of(path2.toString()));
        } else {
            List<List> lists = List.of(List.of("py", "-3"), List.of("python"), List.of("python3"));
            List list = null;
            for (List list2 : lists) {
                try {
                    if (runSetup(join(list2, "--version"), 15L) == 0) {
                        list = list2;
                        break;
                    }
                } catch (Exception failure) {
                }
            }
            if (list == null) {
                return null;
            } else {
                if (!Files.isRegularFile(path2)) {
                    message("Создаю Python-окружение для нейро...", false);
                    if (runSetup(join(list, "-m", "venv", path.toString()), 180L) != 0) {
                        throw new IllegalStateException("не удалось создать Python venv; см. trainer/setup.log");
                    }
                }
                return ensurePackages(List.of(path2.toString()));
            }
        }
    }
}
