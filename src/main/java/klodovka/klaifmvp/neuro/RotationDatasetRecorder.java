package klodovka.klaifmvp.neuro;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.rotation.RotationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class RotationDatasetRecorder {

    private boolean previousAngle;

    private int sessionAttacks;

    private int lastAttackEntityId;

    private int lastAttackTick;

    private String activeName = "session";

    private int sessionRows;

    private boolean attackThisTick;

    private int flushCounter;

    private int ticks;

    public static final RotationDatasetRecorder INSTANCE = new RotationDatasetRecorder();

    private Path activeFile;

    private boolean recording;

    public static final int MIN_TICKS = 12000;

    private BufferedWriter writer;

    private float previousPitch;

    private static final int COLUMN_COUNT = "t,gcd,clean,yaw,pitch,dyaw,dpitch,has,tid,rx,ry,rz,bw,bh,dist,vis,on,atk,hp,ground,sprint\n".trim()
        .split(",").length;

    private static final double RECORD_DISTANCE = 5.0;

    private float previousYaw;

    private static final String HEADER = "t,gcd,clean,yaw,pitch,dyaw,dpitch,has,tid,rx,ry,rz,bw,bh,dist,vis,on,atk,hp,ground,sprint\n";

    public static int totalRows() {
        int var0 = 0;
        try (var stream = Files.list(NeuroModels.dataDirectory())) {
            for (Path path : stream.filter(path2 -> path2.getFileName().toString().endsWith(".csv")).toList()) {
                var0 += countRows(path)[0];
            }
        } catch (Exception failure) {
        }
        return var0;
    }

    public synchronized boolean isRecording() {
        return this.recording;
    }

    public synchronized void tick() {
        if (this.recording && this.writer != null) {
            Minecraft client = Minecraft.getInstance();
            LocalPlayer player = client.player;
            if (player != null && client.level != null) {
                this.ticks++;
                float previousYaw = player.getYRot();
                float previousPitch = player.getXRot();
                float var5 = this.previousAngle ? Mth.wrapDegrees(previousYaw - this.previousYaw) : 0.0F;
                float var6 = this.previousAngle ? previousPitch - this.previousPitch : 0.0F;
                this.previousYaw = previousYaw;
                this.previousPitch = previousPitch;
                this.previousAngle = true;
                LivingEntity target = this.findTarget(player);
                boolean var8 = this.attackThisTick;
                this.attackThisTick = false;
                if (var8) {
                    this.sessionAttacks++;
                }
                Vec3 eyePosition = player.getEyePosition();
                AABB bounds = target == null ? null : target.getBoundingBox();
                Vec3 vector = bounds == null ? Vec3.ZERO : bounds.getCenter().subtract(eyePosition);
                boolean var12 = target != null && player.hasLineOfSight(target);
                boolean var13 = bounds != null && rayHits(previousYaw, previousPitch, eyePosition, bounds);
                try {
                    this.writer.write(String.format(
                        Locale.ROOT, 
                        "%d,%.6f,%d,%.4f,%.4f,%.4f,%.4f,%d,%d,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%d,%d,%d,%.1f,%d,%d%n", 
                        this.ticks, 
                        RotationSampler.mouseGcd(), 
                        RotationManager.isActive() ? 0 : 1, 
                        previousYaw, 
                        previousPitch, 
                        var5, 
                        var6, 
                        target == null ? 0 : 1, 
                        target == null ? -1 : target.getId(), 
                        vector.x, 
                        vector.y, 
                        vector.z, 
                        bounds == null ? 0.0 : bounds.getXsize(), 
                        bounds == null ? 0.0 : bounds.getYsize(), 
                        bounds == null ? -1.0 : distanceToBox(eyePosition, bounds), 
                        var12 ? 1 : 0, 
                        var13 ? 1 : 0, 
                        var8 ? 1 : 0, 
                        target == null ? -1.0F : target.getHealth(), 
                        player.onGround() ? 1 : 0, 
                        player.isSprinting() ? 1 : 0));
                    this.sessionRows++;
                    if (++this.flushCounter >= 256) {
                        this.flushCounter = 0;
                        this.writer.flush();
                    }
                } catch (Exception failure) {
                    this.recording = false;
                    this.closeQuietly();
                    ChatMessages.addText(ChatMessages.red("Запись нейро остановлена: " + failure.getMessage()));
                }
            }
        }
    }

    private static boolean rayHits(float var0, float var1, Vec3 vector, AABB bounds) {
        if (bounds.contains(vector)) {
            return true;
        } else {
            double var4 = Math.toRadians(var0);
            double var6 = Math.toRadians(var1);
            double var8 = Math.cos(var6);
            Vec3 vector2 = new Vec3(-Math.sin(var4) * var8, -Math.sin(var6), Math.cos(var4) * var8);
            return bounds.clip(vector, vector.add(vector2.scale(5.0))).isPresent();
        }
    }

    private static void truncateBrokenTail(Path path) throws IOException {
        try (FileChannel fileChannel = FileChannel.open(path, StandardOpenOption.READ, StandardOpenOption.WRITE)) {
            long var2 = fileChannel.size();
            ByteBuffer buffer = ByteBuffer.allocate(8192);
            while (var2 > 0L) {
                long var5 = Math.max(0L, var2 - buffer.capacity());
                buffer.clear().limit((int) (var2 - var5));
                fileChannel.position(var5);
                while (buffer.hasRemaining() && fileChannel.read(buffer) != -1) {
                }
                for (int index = buffer.position() - 1; index >= 0; index--) {
                    if (buffer.get(index) == 10) {
                        fileChannel.truncate(var5 + index + 1L);
                        return;
                    }
                }
                var2 = var5;
            }
            fileChannel.truncate(0L);
        }
    }

    public synchronized String activeName() {
        return this.activeName;
    }

    static int[] countRows(Path path) {
        int var1 = 0;
        int var2 = 0;
        try (var stream = Files.lines(path)) {
            var iterator = stream.iterator();
            while (iterator.hasNext()) {
                String var5 = (String) iterator.next();
                if (!var5.isBlank() && !var5.startsWith("t,")) {
                    String[] values = var5.split(",", -1);
                    boolean var7 = values.length == COLUMN_COUNT;
                    if (var7) {
                        try {
                            Integer.parseInt(values[0]);
                            for (String var11 : values) {
                                if (!Double.isFinite(Double.parseDouble(var11))) {
                                    var7 = false;
                                    break;
                                }
                            }
                        } catch (NumberFormatException failure) {
                            var7 = false;
                        }
                    }
                    if (var7) {
                        var1++;
                    } else {
                        var2++;
                    }
                }
            }
        } catch (Exception failure2) {
        }
        return new int[] { var1, var2 };
    }

    private LivingEntity findTarget(LocalPlayer player) {
        Minecraft client = Minecraft.getInstance();
        Vec3 eyePosition = player.getEyePosition();
        if (this.lastAttackEntityId >= 0 && 
            this.ticks - this.lastAttackTick <= 60 && 
            client.level.getEntity(this.lastAttackEntityId) instanceof LivingEntity entity && 
            entity.isAlive() && 
            distanceToBox(eyePosition, entity.getBoundingBox()) <= 5.0) {
            return entity;
        } else {
            LivingEntity entity2 = null;
            double var13 = 5.0;
            for (Entity entity3 : client.level.entitiesForRendering()) {
                if (entity3 instanceof LivingEntity entity4 && entity4 != player && entity4.isAlive()) {
                    double var10 = distanceToBox(eyePosition, entity4.getBoundingBox());
                    if (var10 <= var13 && player.hasLineOfSight(entity4)) {
                        entity2 = entity4;
                        var13 = var10;
                    }
                }
            }
            return entity2;
        }
    }

    public synchronized int sessionRows() {
        return this.sessionRows;
    }

    public synchronized void shutdown() {
        this.recording = false;
        this.closeQuietly();
    }

    public static List<String> datasets() {
        ArrayList<String> list = new ArrayList();
        try {
            Files.createDirectories(NeuroModels.dataDirectory());
            try (var stream = Files.list(NeuroModels.dataDirectory())) {
                stream.filter(path -> path.getFileName().toString().endsWith(".csv")).sorted().forEach(path2 -> {
                    int[] values = countRows(path2);
                    list.add(path2.getFileName()
                        .toString()
                        .replaceFirst("\\.csv$", "") + " · " + minutes(values[0]) + (values[1] == 0 ? "" : " · битых строк " + values[1]));
                });
            }
        } catch (Exception failure) {
        }
        return list;
    }

    public synchronized String stop() {
        if (!this.recording) {
            return "Запись не идёт";
        } else {
            this.recording = false;
            this.closeQuietly();
            int var1 = this.activeFile == null ? this.sessionRows : countRows(this.activeFile)[0];
            return this.activeName + ".csv: +" + minutes(this.sessionRows) + " за сессию, всего " + minutes(var1) + ", ударов " + this.sessionAttacks;
        }
    }

    private static double distanceToBox(Vec3 vector, AABB bounds) {
        double var2 = Math.max(Math.max(bounds.minX - vector.x, 0.0), vector.x - bounds.maxX);
        double var4 = Math.max(Math.max(bounds.minY - vector.y, 0.0), vector.y - bounds.maxY);
        double var6 = Math.max(Math.max(bounds.minZ - vector.z, 0.0), vector.z - bounds.maxZ);
        return Math.sqrt(var2 * var2 + var4 * var4 + var6 * var6);
    }

    public static String minutes(int var0) {
        return String.format(Locale.ROOT, "%.1f мин", var0 / 1200.0);
    }

    private RotationDatasetRecorder() {
        this.lastAttackEntityId = -1;
        this.lastAttackTick = Integer.MIN_VALUE;
    }

    static void prepareDataset(Path path) throws IOException {
        if (Files.exists(path) && Files.size(path) != 0L) {
            try (BufferedReader bufferedReader = Files.newBufferedReader(path)) {
                String line = bufferedReader.readLine();
                boolean var3 = line != null && 
                    "t,gcd,clean,yaw,pitch,dyaw,dpitch,has,tid,rx,ry,rz,bw,bh,dist,vis,on,atk,hp,ground,sprint\n".startsWith(line) && 
                    Files.size(path) == line.length();
                if (line == null || 
                    !"t,gcd,clean,yaw,pitch,dyaw,dpitch,has,tid,rx,ry,rz,bw,bh,dist,vis,on,atk,hp,ground,sprint\n".strip()
                    .equals(line) && 
                    !var3) {
                    throw new IOException("Файл другого формата — выбери новое имя датасета");
                }
            }
            truncateBrokenTail(path);
        }
    }

    private void closeQuietly() {
        try {
            if (this.writer != null) {
                this.writer.close();
            }
        } catch (Exception failure) {
        }
        this.writer = null;
    }

    public synchronized void markAttack(Entity entity) {
        if (this.recording && entity instanceof LivingEntity entity2) {
            this.lastAttackEntityId = entity2.getId();
            this.lastAttackTick = this.ticks;
            this.attackThisTick = true;
        }
    }

    // $VF: Removed empty exception range
    public synchronized String start(String var1) {
        if (this.recording) {
            return "Запись уже идёт: " + this.activeName + ". Сначала .neuro stop";
        } else if (NeuroTrainer.isTraining()) {
            return "Дождись завершения обучения перед новой записью";
        } else {
            String activeName = NeuroModels.sanitize(var1);
            if (activeName.isBlank()) {
                return "Некорректное имя датасета";
            } else {
                try {
                    Path path = NeuroModels.dataDirectory();
                    Files.createDirectories(path);
                    Path activeFile = path.resolve(activeName + ".csv");
                    prepareDataset(activeFile);
                    boolean var5 = !Files.exists(activeFile) || Files.size(activeFile) == 0L;
                    this.writer = Files.newBufferedWriter(activeFile, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
                    if (var5) {
                        this.writer.write("t,gcd,clean,yaw,pitch,dyaw,dpitch,has,tid,rx,ry,rz,bw,bh,dist,vis,on,atk,hp,ground,sprint\n");
                    }
                    this.activeFile = activeFile;
                    this.activeName = activeName;
                    this.ticks = 0;
                    this.sessionRows = 0;
                    this.sessionAttacks = 0;
                    this.flushCounter = 0;
                    this.lastAttackEntityId = -1;
                    this.lastAttackTick = Integer.MIN_VALUE;
                    this.attackThisTick = false;
                    this.previousAngle = false;
                    this.recording = true;
                    return null;
                } catch (Exception failure) {
                    this.closeQuietly();
                    return "Не удалось открыть датасет " + activeName + ".csv: " + failure.getMessage();
                }
            }
        }
    }
}
