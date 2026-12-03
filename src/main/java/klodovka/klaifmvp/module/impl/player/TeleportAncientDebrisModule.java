package klodovka.klaifmvp.module.impl.player;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.config.ConfigFiles;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.DisconnectEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.i18n.Language;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.util.SilentPackets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

public final class TeleportAncientDebrisModule extends Module {

    private int debrisMinedCount;

    public final NumberSetting pauseOnRollback;

    private static final int LOCAL_DEBRIS_RADIUS = 2;

    private double driftAccumX;

    private int miningTicks;

    private int legProgress;

    private int spiralZ;

    private double driftDirZ;

    private int originChunkZ;

    private Vec3 targetPosition;

    private final Set<Long> scannedChunks;

    private int unloadedChunkWaitTicks;

    private int directionX;

    private int originChunkX;

    private static final int SMART_STRIDE_CHUNKS = 6;

    private final ArrayDeque<BlockPos> clusterQueue;

    private double voidY;

    private int chargeTicks;

    private int completedLegs;

    private static final double SMART_DRIFT_CHUNKS = 4.0;

    private int spiralX;

    public final NumberSetting stepDelay = this.register(new NumberSetting("Step Delay", 0.0, 0.0, 5.0, 1.0, " ticks"));

    private int rollbackPauseTicks;

    private BlockPos currentMiningBlock;

    private static final Path LOOTED_FILE = ConfigFiles.resolve("temp/ancientexploit.file");

    private int collectWaitTicks;

    private Vec3 position;

    private int directionZ;

    private double driftAccumZ;

    private int stopCooldown;

    private BlockPos primaryDebris;

    public final BooleanSetting notifyChat;

    private double driftDirX;

    private int legLength;

    private static final double STEP = 9.5;

    private static final Path ALT_LOOTED_FILE = ConfigFiles.resolve("temp/teleportdebris.txt");

    private State state;

    private final Set<Long> visitedChunks;

    private BlockPos headroomBlock;

    private Vec3 exploreDestination;

    private final Set<String> handledTargets;

    public final BooleanSetting returnOnDisable;

    private Vec3 startPos;

    private void selectBestTool(BlockState blockState) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            int selectedSlot = player.getInventory().getSelectedSlot();
            float deklaifmvpSpeed = player.getInventory().getItem(selectedSlot).getDeklaifmvpSpeed(blockState);
            for (int index = 0; index < 9; index++) {
                ItemStack item = player.getInventory().getItem(index);
                float deklaifmvpSpeed2 = item.getDeklaifmvpSpeed(blockState);
                if (deklaifmvpSpeed2 > deklaifmvpSpeed) {
                    deklaifmvpSpeed = deklaifmvpSpeed2;
                    selectedSlot = index;
                }
            }
            this.selectHotbarSlot(selectedSlot);
        }
    }

    private void lookAt(Vec3 vector) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            Vec3 eyePosition = player.getEyePosition();
            double var4 = vector.x - eyePosition.x;
            double var6 = vector.y - eyePosition.y;
            double var8 = vector.z - eyePosition.z;
            double var10 = Math.hypot(var4, var8);
            float var12 = (float) Math.toDegrees(Math.atan2(var8, var4)) - 90.0F;
            float var13 = (float) (-Math.toDegrees(Math.atan2(var6, var10)));
            player.setYRot(var12);
            player.setXRot(var13);
        }
    }

    private static boolean isPickaxe(ItemStack stack) {
        return stack != null && 
            !stack.isEmpty() ? stack.is(Items.NETHERITE_PICKAXE) || 
            stack.is(Items.DIAMOND_PICKAXE) || 
            stack.is(Items.IRON_PICKAXE) || 
            stack.is(Items.GOLDEN_PICKAXE) || 
            stack.is(Items.STONE_PICKAXE) || 
            stack.is(Items.WOODEN_PICKAXE) : false;
    }

    private void updateTravelingToDebris(ClientLevel level) {
        if (this.targetPosition == null) {
            this.state = State.EXPLORING;
        } else {
            double var2 = this.targetPosition.x - this.position.x;
            double var4 = this.targetPosition.z - this.position.z;
            double var6 = Math.hypot(var2, var4);
            if (var6 < 1.0) {
                this.state = State.ASCENDING_TO_DEBRIS;
                this.chargeTicks = -1;
            } else if (this.stepDelay.getValue() > 0.0 && this.stopCooldown > 0) {
                this.stopCooldown--;
            } else {
                double var8 = Math.min(9.5, var6);
                double var10 = var8 / var6;
                Vec3 position = new Vec3(this.position.x + var2 * var10, this.voidY, this.position.z + var4 * var10);
                if (level.hasChunk(SectionPos.blockToSectionCoord(position.x), SectionPos.blockToSectionCoord(position.z))) {
                    send(position);
                    this.position = position;
                    this.stopCooldown = (int) this.stepDelay.getValue().doubleValue();
                }
            }
        }
    }

    private void updateClearingHeadroom(LocalPlayer player, ClientLevel level) {
        if (this.headroomBlock == null) {
            this.state = State.DISABLING_FLIGHT;
        } else {
            BlockState blockState = level.getBlockState(this.headroomBlock);
            if (!blockState.isAir() && !blockState.canBeReplaced()) {
                boolean var4 = this.breakBlock(this.headroomBlock, false);
                this.miningTicks++;
                if (var4 || level.getBlockState(this.headroomBlock).isAir() || this.miningTicks > 60) {
                    this.stopDeklaifmvping();
                    this.state = State.DISABLING_FLIGHT;
                }
            } else {
                this.state = State.DISABLING_FLIGHT;
            }
        }
    }

    private void beginTargetDebris(BlockPos pos) {
        this.primaryDebris = pos.immutable();
        this.currentMiningBlock = this.primaryDebris;
        this.markTargetHandled(this.primaryDebris);
        BlockPos pos2 = pos.below(2);
        this.headroomBlock = pos.below(1).immutable();
        this.targetPosition = new Vec3(pos.getX() + 0.5, pos2.getY(), pos.getZ() + 0.5);
        this.state = State.TRAVELING_TO_DEBRIS;
        this.stopCooldown = 0;
        if (this.notifyChat.getValue()) {
            ChatMessages.info(this.isRu() ? "Найден древний обломок на " + this.primaryDebris.toShortString() + ". Летим к нему..." : "Found ancient debris at " + this.primaryDebris.toShortString() + ". Flying to it...");
        }
    }

    private boolean selectBestPickaxe(BlockState blockState) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return false;
        } else {
            int var3 = -1;
            float var4 = -1.0F;
            for (int index = 0; index < 9; index++) {
                ItemStack item = player.getInventory().getItem(index);
                if (item.is(Items.DIAMOND_PICKAXE) || item.is(Items.NETHERITE_PICKAXE)) {
                    float deklaifmvpSpeed = item.getDeklaifmvpSpeed(blockState);
                    if (deklaifmvpSpeed > var4) {
                        var4 = deklaifmvpSpeed;
                        var3 = index;
                    }
                }
            }
            if (var3 != -1) {
                this.selectHotbarSlot(var3);
                return true;
            } else {
                for (int index2 = 0; index2 < 9; index2++) {
                    ItemStack item2 = player.getInventory().getItem(index2);
                    if (isPickaxe(item2)) {
                        float deklaifmvpSpeed2 = item2.getDeklaifmvpSpeed(blockState);
                        if (deklaifmvpSpeed2 > var4) {
                            var4 = deklaifmvpSpeed2;
                            var3 = index2;
                        }
                    }
                }
                if (var3 != -1) {
                    this.selectHotbarSlot(var3);
                    return true;
                } else {
                    return false;
                }
            }
        }
    }

    private boolean breakBlock(BlockPos pos, boolean var2) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        ClientLevel level = client.level;
        if (player != null && level != null && pos != null) {
            BlockState blockState = level.getBlockState(pos);
            if (blockState.isAir()) {
                return true;
            } else {
                Vec3 vector = Vec3.atCenterOf(pos);
                this.lookAt(vector);
                if (var2) {
                    this.selectBestPickaxe(blockState);
                } else {
                    this.selectBestTool(blockState);
                }
                Direction direction = Direction.UP;
                if (client.gameMode != null) {
                    client.gameMode.startDeklaifmvpBlock(pos, direction);
                    client.gameMode.continueDeklaifmvpBlock(pos, direction);
                    player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                }
                return level.getBlockState(pos).isAir();
            }
        } else {
            return false;
        }
    }

    private Vec3 nextSpiralChunkDestination() {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            return null;
        } else {
            WorldBorder worldBorder = client.level.getWorldBorder();
            for (int index = 0; index < 50000; index++) {
                this.advanceSpiral();
                int var4 = this.originChunkX + (int) Math.round(this.driftAccumX) + this.spiralX;
                int var5 = this.originChunkZ + (int) Math.round(this.driftAccumZ) + this.spiralZ;
                double var6 = (var4 << 4) + 8.5;
                double var8 = (var5 << 4) + 8.5;
                if (worldBorder == null || 
                    !(var6 <= worldBorder.getMinX() + 32.0) && 
                    !(var6 >= worldBorder.getMaxX() - 32.0) && 
                    !(var8 <= worldBorder.getMinZ() + 32.0) && 
                    !(var8 >= worldBorder.getMaxZ() - 32.0)) {
                    long var10 = SectionPos.asLong(var4, 0, var5);
                    if (this.visitedChunks.add(var10)) {
                        return new Vec3(var6, this.voidY, var8);
                    }
                }
            }
            return null;
        }
    }

    private void stopDeklaifmvping() {
        Minecraft client = Minecraft.getInstance();
        if (client.gameMode != null) {
            client.gameMode.stopDeklaifmvpBlock();
        }
    }

    private void computeDriftDirection(LocalPlayer player) {
        double var2;
        double var4;
        if (Math.hypot(player.getX(), player.getZ()) > 150.0) {
            var2 = player.getX();
            var4 = player.getZ();
        } else {
            float var6 = (float) Math.toRadians(player.getYRot());
            var2 = -Math.sin(var6);
            var4 = Math.cos(var6);
        }
        double var8 = Math.hypot(var2, var4);
        if (var8 < 0.001) {
            var2 = 1.0;
            var4 = 1.0;
            var8 = Math.hypot(var2, var4);
        }
        this.driftDirX = var2 / var8;
        this.driftDirZ = var4 / var8;
    }

    private BlockPos scanChunkForDebris(ClientLevel level, int var2, int var3) {
        LevelChunk chunk = level.getChunk(var2, var3);
        if (chunk == null) {
            return null;
        } else {
            int var5 = var2 << 4;
            int var6 = var3 << 4;
            MutableBlockPos pos = new MutableBlockPos();
            for (int index = 8; index <= 119; index++) {
                for (int index2 = 0; index2 < 16; index2++) {
                    for (int index3 = 0; index3 < 16; index3++) {
                        pos.set(var5 + index2, index, var6 + index3);
                        BlockState blockState = chunk.getBlockState(pos);
                        if (blockState.is(Blocks.ANCIENT_DEBRIS)) {
                            String var12 = this.debrisKey(pos);
                            if (!this.handledTargets.contains(var12)) {
                                return pos.immutable();
                            }
                        }
                    }
                }
            }
            return null;
        }
    }

    private static void send(Vec3 vector) {
        SilentPackets.sendSilentPacket(new Pos(vector.x, vector.y, vector.z, false, false));
        SilentPackets.sendSilentPacket(ServerboundClientTickEndPacket.INSTANCE);
    }

    private double horizontalDistance(Vec3 vector, Vec3 vector2) {
        return Math.hypot(vector2.x - vector.x, vector2.z - vector.z);
    }

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        if (this.state != State.IDLE) {
            if (event.getPhase() == klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase.PRE && 
                event.getPacket() instanceof ClientboundPlayerPositionPacket) {
                if (this.rollbackPauseTicks <= 0 && this.notifyChat.getValue()) {
                    ChatMessages.error(String.format(Locale.ROOT, this.isRu() ? "Сервер откатил позицию (rollback). Пауза %.1f сек..." : "Server rolled back position. Pausing for %.1f s...", this.pauseOnRollback.getValue()));
                }
                this.rollbackPauseTicks = (int) (this.pauseOnRollback.getValue() * 20.0);
            }
        }
    }

    private void saveHandledTargets() {
        try {
            Files.createDirectories(ALT_LOOTED_FILE.getParent());
            Files.write(ALT_LOOTED_FILE, this.handledTargets.stream().sorted().toList(), StandardCharsets.UTF_8);
        } catch (Exception failure) {
        }
    }

    @Override
    public void onDisable() {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player != null) {
            if (player.containerMenu != player.inventoryMenu) {
                player.closeContainer();
            }
            if (client.gameMode != null) {
                client.gameMode.stopDeklaifmvpBlock();
            }
            if (!player.getAbilities().flying && player.getAbilities().mayfly) {
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
            }
        }
        if (this.returnOnDisable.getValue() && 
            this.startPos != null && 
            player != null && 
            this.position != null && 
            this.position.y < player.level()
            .getMinY()) {
            this.clipImmediate(this.startPos);
            player.setPos(this.startPos);
        }
        this.state = State.IDLE;
        this.clearTarget();
        this.visitedChunks.clear();
        this.scannedChunks.clear();
        this.clusterQueue.clear();
        this.rollbackPauseTicks = 0;
        this.exploreDestination = null;
        this.driftAccumX = 0.0;
        this.driftAccumZ = 0.0;
        this.unloadedChunkWaitTicks = 0;
        if (this.notifyChat.getValue()) {
            ChatMessages.info(this.isRu() ? "TeleportAncientDebris остановлен." : "TeleportAncientDebris stopped.");
        }
    }

    private BlockPos findNearestUnhandledDebris(ClientLevel level) {
        int var2 = SectionPos.blockToSectionCoord(this.position.x);
        int var3 = SectionPos.blockToSectionCoord(this.position.z);
        BlockPos pos = null;
        double var5 = Double.MAX_VALUE;
        for (int index = -3; index <= 3; index++) {
            for (int index2 = -3; index2 <= 3; index2++) {
                int var9 = var2 + index;
                int var10 = var3 + index2;
                long var11 = SectionPos.asLong(var9, 0, var10);
                if (level.hasChunk(var9, var10) && !this.scannedChunks.contains(var11)) {
                    BlockPos pos2 = this.scanChunkForDebris(level, var9, var10);
                    if (pos2 != null) {
                        double var14 = this.horizontalDistanceSq(this.position, Vec3.atCenterOf(pos2));
                        if (var14 < var5) {
                            var5 = var14;
                            pos = pos2;
                        }
                    } else {
                        this.scannedChunks.add(var11);
                    }
                }
            }
        }
        return pos;
    }

    private static int packetsFor(double var0) {
        return Math.max(1, (int) Math.ceil(var0 / 9.5));
    }

    @Subscribe
    public void onPlayerTick(PlayerTickEvent event) {
        if (event.isPre()) {
            if (this.state != State.IDLE) {
                Minecraft client = Minecraft.getInstance();
                LocalPlayer player = client.player;
                ClientLevel level = client.level;
                if (player == null || level == null || player.isDeadOrDying()) {
                    this.setEnabled(false);
                } else if (this.rollbackPauseTicks > 0) {
                    this.rollbackPauseTicks--;
                    this.position = player.position();
                    player.setDeltaMovement(Vec3.ZERO);
                    player.fallDistance = 0.0;
                    if (this.rollbackPauseTicks == 0 && this.notifyChat.getValue()) {
                        ChatMessages.info(this.isRu() ? "Пауза отката завершена. Продолжаем добычу." : "Rollback pause ended. Resuming mining.");
                    }
                } else {
                    switch(this.state) {
                        case ASCENDING_TO_DEBRIS:
                            this.clip(new Vec3(this.position.x, this.voidY, this.position.z), State.EXPLORING);
                            if (this.state == State.EXPLORING && this.notifyChat.getValue()) {
                                ChatMessages.info(this.isRu() ? "Спуск завершен. Поиск обломков под адом на 1 тике..." : "Descent finished. Searching for debris under nether on 1 tick...");
                            }
                            break;
                        case DESCENDING_TO_VOID:
                            this.updateExploring(level);
                            break;
                        case EXPLORING:
                            this.updateTravelingToDebris(level);
                            break;
                        case STARTING_CLIP:
                            this.updateAscendingToDebris(player);
                            break;
                        case CLEARING_HEADROOM:
                            this.updateClearingHeadroom(player, level);
                            break;
                        case DISABLING_FLIGHT:
                            this.updateDisablingFlight(player);
                            break;
                        case ENABLING_FLIGHT:
                            this.updateMiningDebris(player, level);
                            break;
                        case MINING_DEBRIS:
                            this.updateCollectingDrops(player);
                            break;
                        case COLLECTING_DROPS:
                            this.updateEnablingFlight(player);
                            break;
                        case IDLE:
                            this.clip(new Vec3(this.position.x, this.voidY, this.position.z), State.EXPLORING);
                            if (this.state == State.EXPLORING) {
                                this.clearTarget();
                            }
                    }
                    if (this.position != null) {
                        player.setPos(this.position);
                        player.setDeltaMovement(Vec3.ZERO);
                        player.fallDistance = 0.0;
                    }
                }
            }
        }
    }

    private String debrisKey(BlockPos pos) {
        return "debris:" + pos.getX() + ":" + pos.getY() + ":" + pos.getZ();
    }

    public TeleportAncientDebrisModule() {
        super("TeleportAncientDebris", "Ищет древние обломки в аду под бедроком и добывает их", ModuleCategory.PLAYER, -1);
        this.pauseOnRollback = this.register(new NumberSetting("Rollback Pause", 1.5, 0.5, 4.0, 0.1, "s"));
        this.returnOnDisable = this.register(new BooleanSetting("Return On Disable", true));
        this.notifyChat = this.register(new BooleanSetting("Chat Notify", true));
        this.handledTargets = new HashSet<>();
        this.visitedChunks = new HashSet<>();
        this.scannedChunks = new HashSet<>();
        this.clusterQueue = new ArrayDeque<>();
        this.state = State.IDLE;
        this.driftDirX = 1.0;
        this.driftDirZ = 1.0;
        this.directionX = 1;
        this.directionZ = 0;
        this.legLength = 1;
        this.legProgress = 0;
        this.completedLegs = 0;
        this.unloadedChunkWaitTicks = 0;
    }

    private void updateEnablingFlight(LocalPlayer player) {
        if (player.getAbilities().mayfly && !player.getAbilities().flying) {
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
        }
        this.state = State.DESCENDING_TO_VOID;
        this.chargeTicks = packetsFor(this.position.y - this.voidY) + 2;
    }

    private void clip(Vec3 position, State state) {
        if (this.chargeTicks-- <= 0) {
            int var3 = packetsFor(Math.abs(position.y - this.position.y));
            for (int index = 1; index < var3; index++) {
                send(this.position);
            }
            send(position);
            this.position = position;
            this.state = state;
        }
    }

    @Override
    public void onEnable() {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        ClientLevel level = client.level;
        if (player != null && level != null) {
            if (level.dimension() != Level.NETHER) {
                ChatMessages.error(this.isRu() ? "TeleportAncientDebris работает только в Аду (Nether)!" : "TeleportAncientDebris only works in the Nether!");
                this.setEnabled(false);
            } else if (!player.getAbilities().mayfly && !player.isCreative()) {
                ChatMessages.error(this.isRu() ? "Нужен /fly для работы TeleportAncientDebris." : "/fly is required for TeleportAncientDebris.");
                this.setEnabled(false);
            } else {
                if (!player.getAbilities().flying) {
                    player.getAbilities().flying = true;
                    player.onUpdateAbilities();
                }
                this.loadHandledTargets();
                this.visitedChunks.clear();
                this.scannedChunks.clear();
                this.clusterQueue.clear();
                this.startPos = player.position();
                this.position = player.position();
                this.voidY = level.getMinY() - player.getDimensions(Pose.STANDING).height() - 0.5;
                this.stopCooldown = 0;
                this.rollbackPauseTicks = 0;
                this.clearTarget();
                this.originChunkX = SectionPos.blockToSectionCoord(player.getBlockX());
                this.originChunkZ = SectionPos.blockToSectionCoord(player.getBlockZ());
                this.driftAccumX = 0.0;
                this.driftAccumZ = 0.0;
                this.computeDriftDirection(player);
                this.spiralX = 0;
                this.spiralZ = 0;
                this.directionX = 1;
                this.directionZ = 0;
                this.legLength = 1;
                this.legProgress = 0;
                this.completedLegs = 0;
                this.unloadedChunkWaitTicks = 0;
                this.exploreDestination = null;
                this.chargeTicks = packetsFor(this.position.y - this.voidY) + 2;
                this.state = State.STARTING_CLIP;
                if (this.notifyChat.getValue()) {
                    ChatMessages.info(String.format(Locale.ROOT, this.isRu() ? "TeleportAncientDebris включен. Известных обломков: %d. Спуск под бедрок (Y=%.1f)..." : "TeleportAncientDebris enabled. Known debris: %d. Descending under bedrock (Y=%.1f)...", this.handledTargets.size(), this.voidY));
                }
            }
        } else {
            this.setEnabled(false);
        }
    }

    private void clipImmediate(Vec3 position) {
        int var2 = packetsFor(Math.abs(position.y - this.position.y));
        for (int index = 1; index < var2; index++) {
            send(this.position);
        }
        send(position);
        this.position = position;
    }

    private void updateDisablingFlight(LocalPlayer player) {
        if (player.getAbilities().flying) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            player.setOnGround(true);
        }
        this.currentMiningBlock = this.primaryDebris;
        this.miningTicks = 0;
        this.debrisMinedCount = 0;
        this.state = State.MINING_DEBRIS;
        if (this.notifyChat.getValue()) {
            ChatMessages.info(this.isRu() ? "Флай отключен. Добыча обломка на максимальной скорости..." : "Fly disabled. Mining debris at max speed...");
        }
    }

    private void advanceSpiral() {
        this.spiralX = this.spiralX + this.directionX * 6;
        this.spiralZ = this.spiralZ + this.directionZ * 6;
        this.legProgress++;
        if (this.legProgress >= this.legLength) {
            this.legProgress = 0;
            int directionZ = this.directionX;
            this.directionX = -this.directionZ;
            this.directionZ = directionZ;
            this.completedLegs++;
            if ((this.completedLegs & 1) == 0) {
                this.legLength++;
            }
            if (this.completedLegs % 4 == 0) {
                this.driftAccumX = this.driftAccumX + this.driftDirX * 4.0;
                this.driftAccumZ = this.driftAccumZ + this.driftDirZ * 4.0;
            }
        }
    }

    private void loadHandledTargets() {
        this.handledTargets.clear();
        this.loadTargetsFromFile(LOOTED_FILE);
        this.loadTargetsFromFile(ALT_LOOTED_FILE);
    }

    private void loadTargetsFromFile(Path path) {
        try {
            if (Files.exists(path)) {
                for (String var3 : Files.readAllLines(path, StandardCharsets.UTF_8)) {
                    String var4 = var3.trim();
                    if (!var4.isEmpty()) {
                        this.handledTargets.add(var4);
                    }
                }
            }
        } catch (Exception failure) {
        }
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.setEnabled(false);
    }

    private void enqueueNearbyClusterDebris(ClientLevel level, BlockPos pos) {
        if (pos != null) {
            MutableBlockPos pos2 = new MutableBlockPos();
            for (int index = -2; index <= 2; index++) {
                for (int index2 = -2; index2 <= 2; index2++) {
                    for (int index3 = -2; index3 <= 2; index3++) {
                        pos2.set(pos.getX() + index, pos.getY() + index2, pos.getZ() + index3);
                        if (level.getBlockState(pos2).is(Blocks.ANCIENT_DEBRIS)) {
                            String var7 = this.debrisKey(pos2);
                            if (!this.handledTargets.contains(var7)) {
                                this.clusterQueue.addLast(pos2.immutable());
                            }
                        }
                    }
                }
            }
        }
    }

    private void selectHotbarSlot(int var1) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && var1 >= 0 && var1 <= 8) {
            if (player.getInventory().getSelectedSlot() != var1) {
                player.getInventory().setSelectedSlot(var1);
            }
        }
    }

    private void updateAscendingToDebris(LocalPlayer player) {
        if (this.targetPosition == null) {
            this.state = State.EXPLORING;
        } else {
            if (this.chargeTicks < 0) {
                this.chargeTicks = packetsFor(this.targetPosition.y - this.voidY) + 2;
            }
            this.clip(this.targetPosition, State.CLEARING_HEADROOM);
            if (this.state == State.CLEARING_HEADROOM) {
                this.miningTicks = 0;
                if (this.notifyChat.getValue()) {
                    ChatMessages.info(this.isRu() ? "Прибыли под обломок. Расчищаем место..." : "Arrived under debris. Clearing space...");
                }
            }
        }
    }

    private void updateExploring(ClientLevel level) {
        BlockPos nearestUnhandledDebris = this.findNearestUnhandledDebris(level);
        if (nearestUnhandledDebris != null) {
            this.beginTargetDebris(nearestUnhandledDebris);
        } else {
            if (this.exploreDestination == null || this.horizontalDistance(this.position, this.exploreDestination) < 2.0) {
                this.exploreDestination = this.nextSpiralChunkDestination();
            }
            if (this.exploreDestination != null) {
                if (this.stepDelay.getValue() > 0.0 && this.stopCooldown > 0) {
                    this.stopCooldown--;
                } else {
                    double var3 = this.exploreDestination.x - this.position.x;
                    double var5 = this.exploreDestination.z - this.position.z;
                    double var7 = Math.hypot(var3, var5);
                    if (var7 < 0.001) {
                        this.exploreDestination = null;
                    } else {
                        double var9 = Math.min(9.5, var7);
                        double var11 = var9 / var7;
                        Vec3 position = new Vec3(this.position.x + var3 * var11, this.voidY, this.position.z + var5 * var11);
                        if (!level.hasChunk(SectionPos.blockToSectionCoord(position.x), SectionPos.blockToSectionCoord(position.z))) {
                            this.unloadedChunkWaitTicks++;
                            if (this.unloadedChunkWaitTicks > 60) {
                                this.unloadedChunkWaitTicks = 0;
                                this.exploreDestination = null;
                            }
                        } else {
                            this.unloadedChunkWaitTicks = 0;
                            send(position);
                            this.position = position;
                            this.stopCooldown = (int) this.stepDelay.getValue().doubleValue();
                        }
                    }
                }
            }
        }
    }

    private void markTargetHandled(BlockPos pos) {
        if (pos != null) {
            String var2 = this.debrisKey(pos);
            if (this.handledTargets.add(var2)) {
                this.saveHandledTargets();
            }
        }
    }

    private double horizontalDistanceSq(Vec3 vector, Vec3 vector2) {
        double var3 = vector2.x - vector.x;
        double var5 = vector2.z - vector.z;
        return var3 * var3 + var5 * var5;
    }

    private void updateMiningDebris(LocalPlayer player, ClientLevel level) {
        if (this.currentMiningBlock == null) {
            if (this.clusterQueue.isEmpty()) {
                this.state = State.COLLECTING_DROPS;
                this.collectWaitTicks = 6;
                return;
            }
            this.currentMiningBlock = this.clusterQueue.removeFirst();
            this.miningTicks = 0;
        }
        BlockState blockState = level.getBlockState(this.currentMiningBlock);
        if (!blockState.is(Blocks.ANCIENT_DEBRIS)) {
            this.stopDeklaifmvping();
            this.markTargetHandled(this.currentMiningBlock);
            this.debrisMinedCount++;
            this.enqueueNearbyClusterDebris(level, this.currentMiningBlock);
            if (!this.clusterQueue.isEmpty()) {
                this.currentMiningBlock = this.clusterQueue.removeFirst();
                this.miningTicks = 0;
            } else {
                this.currentMiningBlock = null;
                this.state = State.COLLECTING_DROPS;
                this.collectWaitTicks = 6;
            }
        } else {
            this.breakBlock(this.currentMiningBlock, true);
            this.miningTicks++;
            if (this.miningTicks > 120) {
                this.stopDeklaifmvping();
                this.markTargetHandled(this.currentMiningBlock);
                this.currentMiningBlock = null;
                this.state = State.COLLECTING_DROPS;
                this.collectWaitTicks = 4;
            }
        }
    }

    private boolean isRu() {
        return Language.isRussian();
    }

    private void clearTarget() {
        this.primaryDebris = null;
        this.currentMiningBlock = null;
        this.headroomBlock = null;
        this.targetPosition = null;
        this.clusterQueue.clear();
    }

    private void updateCollectingDrops(LocalPlayer player) {
        if (this.collectWaitTicks > 0) {
            this.collectWaitTicks--;
        } else {
            this.state = State.ENABLING_FLIGHT;
        }
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        this.setEnabled(false);
    }

    @Subscribe
    public void onPacketSend(PacketSendEvent event) {
        if (this.state != State.IDLE) {
            if (event.getPhase() == klodovka.klaifmvp.event.network.PacketSendEvent.Phase.PRE && 
                (event.getPacket() instanceof ServerboundMovePlayerPacket || 
                event.getPacket() instanceof ServerboundClientTickEndPacket)) {
                event.cancel();
            }
        }
    }

    static enum State {

        IDLE,
        STARTING_CLIP,
        EXPLORING,
        TRAVELING_TO_DEBRIS,
        ASCENDING_TO_DEBRIS,
        CLEARING_HEADROOM,
        DISABLING_FLIGHT,
        MINING_DEBRIS,
        COLLECTING_DROPS,
        ENABLING_FLIGHT,
        DESCENDING_TO_VOID
    }
}
