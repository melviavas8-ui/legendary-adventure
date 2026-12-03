package klodovka.klaifmvp.automation.loot;

import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import klodovka.klaifmvp.automation.loot.LootServerText.TimerReading;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Display.TextDisplay;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class LootWorldScanner {

    private long nextBlockScanMillis;

    private static final long OBSERVATION_TTL_MILLIS = 1800000L;

    private static final long FAILED_TTL_MILLIS = 90000L;

    private String cachedStorageOptions;

    private long nextStorageScanMillis;

    private final Map<BlockPos, MutableChest> known = new HashMap<>();

    private BlockPos cachedStorageCenter;

    private static final int TIMER_CHEST_SEARCH_RADIUS = 2;

    private final Set<BlockPos> looted;

    private List<StorageChest> cachedStorage;

    private final Map<BlockPos, Long> failedUntil = new HashMap<>();

    private static void appendAdjacentSigns(ClientLevel level, BlockPos pos, StringBuilder textBuilder) {
        for (Direction direction : Direction.values()) {
            if (level.getBlockEntity(pos.relative(direction)) instanceof SignBlockEntity signBlockEntity) {
                appendSignSide(signBlockEntity.getText(SignTextSlot.FRONT), textBuilder);
                appendSignSide(signBlockEntity.getText(SignTextSlot.BACK), textBuilder);
            }
        }
    }

    private static void appendComponent(Object var0, StringBuilder textBuilder) {
        if (var0 instanceof Component text) {
            textBuilder.append(' ').append(text.getString());
        }
    }

    public Optional<ChestObservation> refreshTarget(ClientLevel level, BlockPos pos, long observedAt) {
        if (pos != null && level.hasChunkAt(pos) && isContainer(level.getBlockState(pos))) {
            this.scanTimers(level, new AABB(pos).inflate(4.0, 6.0, 4.0), observedAt);
            return this.observation(canonicalContainer(level, pos));
        } else {
            return Optional.empty();
        }
    }

    void observeTimer(BlockPos pos, TimerReading timerReading, long observedAt) {
        BlockPos pos2 = pos.immutable();
        MutableChest mutableChest = this.known.get(pos2);
        if (mutableChest == null) {
            this.known.put(pos2, new MutableChest(pos2, timerReading.remainingSeconds(), observedAt, true, timerReading.openNow()));
        } else {
            if (!timerReading.openNow() && timerReading.remainingSeconds() > mutableChest.observedSeconds + 5) {
                this.looted.remove(pos2);
                this.failedUntil.remove(pos2);
                mutableChest.stolen = false;
            }
            if (mutableChest.observedSeconds != timerReading.remainingSeconds() || mutableChest.openNow != timerReading.openNow()) {
                mutableChest.observedSeconds = timerReading.remainingSeconds();
                mutableChest.observedAt = observedAt;
            }
            mutableChest.lastSeenAt = observedAt;
            mutableChest.timerSeenAt = observedAt;
            mutableChest.timerKnown = true;
            mutableChest.openNow = timerReading.openNow();
        }
    }

    private static BlockPos otherHalf(ClientLevel level, BlockPos pos) {
        BlockState blockState = level.getBlockState(pos);
        if (blockState.getBlock() instanceof ChestBlock && blockState.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            BlockPos pos2 = pos.relative(ChestBlock.getConnectedDirection(blockState));
            BlockState blockState2 = level.getBlockState(pos2);
            return blockState2.is(blockState.getBlock()) && 
                blockState2.getValue(ChestBlock.TYPE) != ChestType.SINGLE && 
                pos2.relative(ChestBlock.getConnectedDirection(blockState2))
                .equals(pos) ? pos2 : null;
        } else {
            return null;
        }
    }

    // $VF: Removed empty exception range
    private static Method findMethod(Class<?> type, String var1, Class<?>... types) {
        try {
            return type.getMethod(var1, types);
        } catch (NoSuchMethodException failure) {
            return null;
        }
    }

    private static void appendSignSide(SignText signText, StringBuilder textBuilder) {
        appendComponents(signText.getMessages(false), textBuilder);
    }

    public void markFailed(BlockPos pos, long var2, long var4) {
        if (pos != null) {
            this.failedUntil.put(pos.immutable(), var2 + var4);
        }
    }

    private static void mergeReading(Map<BlockPos, TimerReading> map, BlockPos pos, TimerReading timerReading) {
        map.merge(pos, timerReading, (timerReading2, timerReading3) -> (TimerReading) (timerReading2.remainingSeconds() > timerReading3.remainingSeconds() ? timerReading2 : timerReading3));
    }

    private static BlockPos canonicalContainer(ClientLevel level, BlockPos pos) {
        BlockPos pos2 = otherHalf(level, pos);
        return (pos2 != null && pos2.asLong() < pos.asLong() ? pos2 : pos).immutable();
    }

    public List<StorageChest> scanStorage(ClientLevel level, BlockPos pos, int var3, String var4, String var5) {
        int var6 = Math.max(4, Math.min(48, var3));
        String var7 = LootServerText.normalize(var4);
        String var8 = LootServerText.normalize(var5);
        long var9 = System.currentTimeMillis();
        String cachedStorageOptions = var6 + ":" + var7 + ":" + var8;
        if (var9 < this.nextStorageScanMillis && 
            pos.equals(this.cachedStorageCenter) && 
            cachedStorageOptions.equals(this.cachedStorageOptions)) {
            return this.cachedStorage;
        } else {
            LinkedHashMap<BlockPos, StorageChest> map = new LinkedHashMap();
            for (int index = -var6; index <= var6; index++) {
                for (int index2 = -var6; index2 <= var6; index2++) {
                    for (int index3 = -8; index3 <= 8; index3++) {
                        BlockPos pos2 = pos.offset(index, index3, index2);
                        if (level.hasChunkAt(pos2) && isContainer(level.getBlockState(pos2))) {
                            BlockPos pos3 = canonicalContainer(level, pos2);
                            if (!map.containsKey(pos3)) {
                                String signText2 = signText(level, pos3);
                                boolean var19 = !signText2.isBlank();
                                StorageKind storageKind;
                                if (var19 && !var8.isBlank() && signText2.contains(var8)) {
                                    storageKind = StorageKind.SELL;
                                } else if (!var19 || !var7.isBlank() && !signText2.contains(var7)) {
                                    if (var19) {
                                        storageKind = StorageKind.OTHER_SIGNED;
                                    } else {
                                        storageKind = StorageKind.DEPOSIT;
                                    }
                                } else {
                                    storageKind = StorageKind.RESTOCK;
                                }
                                map.put(pos3, new StorageChest(pos3, storageKind, signText2));
                            }
                        }
                    }
                }
            }
            boolean var21 = map.values()
                .stream()
                .anyMatch(storageChest -> storageChest.signText()
                .isBlank() && 
                hasHopperBelow(level, storageChest.position()));
            this.cachedStorage = map.values()
                .stream()
                .map(storageChest2 -> var21 && 
                storageChest2.signText()
                .isBlank() && 
                !hasHopperBelow(level, storageChest2.position()) ? new StorageChest(storageChest2.position(), StorageKind.RESTOCK, storageChest2.signText()) : storageChest2)
                .sorted(Comparator.comparingDouble(storageChest3 -> storageChest3.position()
                .distSqr(pos)))
                .toList();
            this.cachedStorageCenter = pos.immutable();
            this.cachedStorageOptions = cachedStorageOptions;
            this.nextStorageScanMillis = var9 + 1000L;
            return this.cachedStorage;
        }
    }

    static int selectionTier(boolean var0, int var1, double var2) {
        if (!var0) {
            return 6;
        } else if (var1 == 0 && var2 <= 25.0) {
            return 0;
        } else if (var1 <= 5 && var2 <= 144.0) {
            return 1;
        } else if (var1 == 0 && var2 <= 144.0) {
            return 2;
        } else if (var1 <= 15 && var2 <= 625.0) {
            return 3;
        } else {
            return var1 == 0 ? 4 : 5;
        }
    }

    private static int nearbyPlayers(ClientLevel level, LocalPlayer player, BlockPos pos, int var3) {
        if (var3 <= 0) {
            return 0;
        } else {
            AABB bounds = new AABB(pos).inflate(var3);
            return level.getEntitiesOfClass(Player.class, bounds, player2 -> player2 != player).size();
        }
    }

    private static boolean isContainer(BlockState blockState) {
        Block block = blockState.getBlock();
        return block == Blocks.CHEST || block == Blocks.TRAPPED_CHEST || block == Blocks.BARREL;
    }

    public List<ChestObservation> scanLootChests(ClientLevel level, LocalPlayer player, int var3, int var4, long lastSeenAt) {
        int var7 = Math.max(8, Math.min(128, var3));
        AABB bounds = player.getBoundingBox().inflate(var7, 32.0, var7);
        this.scanTimers(level, bounds, lastSeenAt);
        int var9 = Math.min(48, var7);
        BlockPos pos = player.blockPosition();
        if (lastSeenAt >= this.nextBlockScanMillis) {
            this.nextBlockScanMillis = lastSeenAt + 1000L;
            for (int index = -var9; index <= var9; index++) {
                for (int index2 = -var9; index2 <= var9; index2++) {
                    for (int index3 = -10; index3 <= 10; index3++) {
                        BlockPos pos2 = pos.offset(index, index3, index2);
                        if (level.hasChunkAt(pos2) && isContainer(level.getBlockState(pos2))) {
                            BlockPos pos3 = canonicalContainer(level, pos2);
                            this.known.computeIfAbsent(pos3, pos4 -> new MutableChest(
                                pos3, 
                                -1, 
                                lastSeenAt, 
                                false, 
                                false)).lastSeenAt = lastSeenAt;
                        }
                    }
                }
            }
        }
        this.known.values().removeIf(mutableChest -> lastSeenAt - mutableChest.lastSeenAt > 1800000L);
        this.failedUntil.entrySet().removeIf(entry -> entry.getValue() <= lastSeenAt);
        ArrayList<ChestObservation> chestObservations = new ArrayList();
        for (MutableChest mutableChest2 : this.known.values()) {
            if (!this.looted.contains(mutableChest2.position) && 
                this.failedUntil.getOrDefault(mutableChest2.position, 0L) <= lastSeenAt && 
                !(mutableChest2.position.distSqr(pos) > var7 * var7) && 
                level.hasChunkAt(mutableChest2.position) && 
                isContainer(level.getBlockState(mutableChest2.position))) {
                chestObservations.add(mutableChest2.snapshot(nearbyPlayers(level, player, mutableChest2.position, var4)));
            }
        }
        chestObservations.sort(Comparator.comparingLong(chestObservation -> chestObservation.position().asLong()));
        return List.copyOf(chestObservations);
    }

    private static boolean hasHopperBelow(ClientLevel level, BlockPos pos) {
        BlockPos pos2 = otherHalf(level, pos);
        return level.getBlockState(pos.below()).is(Blocks.HOPPER) || pos2 != null && level.getBlockState(pos2.below()).is(Blocks.HOPPER);
    }

    public void markLooted(BlockPos pos) {
        if (pos != null) {
            this.looted.add(pos.immutable());
            MutableChest mutableChest = this.known.get(pos);
            if (mutableChest != null) {
                mutableChest.stolen = true;
            }
        }
    }

    public LootWorldScanner() {
        this.looted = new HashSet<>();
        this.cachedStorageOptions = "";
        this.cachedStorage = List.of();
    }

    public void markFailed(BlockPos pos, long var2) {
        this.markFailed(pos, var2, 90000L);
    }

    public void clearLootedCycle() {
        this.looted.clear();
        this.known.values().forEach(mutableChest -> mutableChest.stolen = false);
    }

    Optional<ChestObservation> observation(BlockPos pos) {
        MutableChest mutableChest = this.known.get(pos);
        return mutableChest == null ? Optional.empty() : Optional.of(mutableChest.snapshot(0));
    }

    private static Optional<BlockPos> findContainerNear(ClientLevel level, BlockPos pos) {
        BlockPos pos2 = null;
        double var3 = Double.POSITIVE_INFINITY;
        for (int index = -2; index <= 2; index++) {
            for (int index2 = -2; index2 <= 2; index2++) {
                for (int index3 = -3; index3 <= 1; index3++) {
                    BlockPos pos3 = pos.offset(index, index3, index2);
                    if (isContainer(level.getBlockState(pos3))) {
                        double var9 = pos3.distSqr(pos);
                        if (var9 < var3) {
                            pos2 = canonicalContainer(level, pos3);
                            var3 = var9;
                        }
                    }
                }
            }
        }
        return Optional.ofNullable(pos2);
    }

    private static String signText(ClientLevel level, BlockPos pos) {
        StringBuilder textBuilder = new StringBuilder();
        appendAdjacentSigns(level, pos, textBuilder);
        BlockPos pos2 = otherHalf(level, pos);
        if (pos2 != null) {
            appendAdjacentSigns(level, pos2, textBuilder);
        }
        return LootServerText.normalize(textBuilder.toString());
    }

    private static void appendComponents(Object var0, StringBuilder textBuilder) {
        if (var0 != null && var0.getClass().isArray()) {
            for (int index = 0; index < Array.getLength(var0); index++) {
                appendComponent(Array.get(var0, index), textBuilder);
            }
        }
    }

    private void scanTimers(ClientLevel level, AABB bounds, long observedAt) {
        HashMap<BlockPos, TimerReading> map = new HashMap<>();
        for (ArmorStand armorStand : level.getEntitiesOfClass(ArmorStand.class, bounds, armorStand2 -> armorStand2.hasCustomName() && 
            armorStand2.getCustomName() != null)) {
            LootServerText.parseChestTimer(armorStand.getCustomName()
                .getString())
                .ifPresent(timerReading -> findContainerNear(level, armorStand.blockPosition())
                .ifPresent(pos -> mergeReading(map, pos, timerReading)));
        }
        for (TextDisplay textDisplay : level.getEntitiesOfClass(TextDisplay.class, bounds)) {
            LootServerText.parseChestTimer(textDisplay.getText()
                .getString())
                .ifPresent(timerReading2 -> findContainerNear(level, textDisplay.blockPosition())
                .ifPresent(pos2 -> mergeReading(map, pos2, timerReading2)));
        }
        map.forEach((pos3, timerReading3) -> this.observeTimer(pos3, timerReading3, observedAt));
    }

    public void clearWorld() {
        this.known.clear();
        this.failedUntil.clear();
        this.looted.clear();
        this.nextBlockScanMillis = 0L;
        this.nextStorageScanMillis = 0L;
        this.cachedStorageCenter = null;
        this.cachedStorage = List.of();
    }

    public Optional<ChestObservation> selectBest(
        Collection<ChestObservation> chestObservations, 
        Vec3 vector, 
        int var3, 
        boolean var4, 
        double var5, 
        long var7) {
        ChestObservation chestObservation = null;
        int var10 = Integer.MAX_VALUE;
        double var11 = Double.POSITIVE_INFINITY;
        for (ChestObservation chestObservation2 : chestObservations) {
            int var15 = chestObservation2.remainingSeconds(var7);
            if (!chestObservation2.stolen() && 
                chestObservation2.timerKnown() && 
                var7 - chestObservation2.lastSeenAtMillis() <= 5000L && 
                var15 <= Math.max(0, var3)) {
                Vec3 vector2 = Vec3.atCenterOf(chestObservation2.position()).subtract(vector);
                double var17 = vector2.x * vector2.x + vector2.z * vector2.z + vector2.y * vector2.y * (vector2.y > 0.0 ? 2 : 1);
                int var19 = selectionTier(chestObservation2.timerKnown(), var15, var17);
                double var20 = (var19 == 5 ? var15 * 1000.0 : 0.0) + var17 + (var4 ? chestObservation2.nearbyPlayers() * Math.max(0.0, var5) : 0.0);
                if (var19 < var10 || var19 == var10 && var20 < var11) {
                    chestObservation = chestObservation2;
                    var10 = var19;
                    var11 = var20;
                }
            }
        }
        return Optional.ofNullable(chestObservation);
    }

    public record ChestObservation(BlockPos position, int observedSeconds, long observedAtMillis, boolean timerKnown, boolean openNow, boolean stolen, int nearbyPlayers, long lastSeenAtMillis) {

        ChestObservation(
            BlockPos pos, 
            int observedSeconds, 
            long observedAtMillis, 
            boolean timerKnown, 
            boolean openNow, 
            boolean stolen, 
            int nearbyPlayers) {
            this(pos, observedSeconds, observedAtMillis, timerKnown, openNow, stolen, nearbyPlayers, observedAtMillis);
        }

        public boolean canOpen(long var1) {
            if (!this.timerKnown || this.stolen || var1 - this.lastSeenAtMillis > 2500L) {
                return false;
            } else {
                return !this.openNow && 
                    this.observedSeconds != 0 ? this.observedSeconds <= 2 && 
                    var1 - this.lastSeenAtMillis >= 250L && 
                    var1 >= this.observedAtMillis + this.observedSeconds * 1000L + 250L : true;
            }
        }

        public int remainingSeconds(long var1) {
            if (!this.timerKnown) {
                return Integer.MAX_VALUE;
            } else if (this.openNow) {
                return 0;
            } else {
                long var3 = Math.max(0L, var1 - this.observedAtMillis) / 1000L;
                return (int) Math.max(0L, this.observedSeconds - var3);
            }
        }
    }

    static final class MutableChest {

        private final BlockPos position;

        private boolean stolen;

        private boolean openNow;

        private int observedSeconds;

        private long observedAt;

        private boolean timerKnown;

        private long lastSeenAt;

        private long timerSeenAt;

        private ChestObservation snapshot(int nearbyPlayers) {
            return new ChestObservation(
                this.position, 
                this.observedSeconds, 
                this.observedAt, 
                this.timerKnown, 
                this.openNow, 
                this.stolen, 
                nearbyPlayers, 
                this.timerSeenAt);
        }

        private MutableChest(BlockPos position, int observedSeconds, long observedAt, boolean timerKnown, boolean openNow) {
            this.position = position;
            this.observedSeconds = observedSeconds;
            this.observedAt = observedAt;
            this.lastSeenAt = observedAt;
            this.timerSeenAt = timerKnown ? observedAt : 0L;
            this.timerKnown = timerKnown;
            this.openNow = openNow;
        }
    }

    public record StorageChest(BlockPos position, StorageKind kind, String signText) {
    }

    public static enum StorageKind {

        DEPOSIT, RESTOCK, SELL, OTHER_SIGNED
    }
}
