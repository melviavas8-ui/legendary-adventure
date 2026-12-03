package klodovka.klaifmvp.module.impl.player;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map.Entry;
import java.util.Set;
import klodovka.klaifmvp.automation.mining.DungeonChestDetector;
import klodovka.klaifmvp.automation.mining.HalloweenAutomation;
import klodovka.klaifmvp.automation.navigation.NavigationService;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.DisconnectEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.i18n.Language;
import klodovka.klaifmvp.inventory.InventoryClicks;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleEnableException;
import klodovka.klaifmvp.movement.LavaSafety;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.MultiSelectSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.Setting;
import klodovka.klaifmvp.util.SilentPackets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundDisguisedChatPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerChatPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display.TextDisplay;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public final class KeyFinderModule extends Module {

    private int lootingWaitTicks;

    private int interactAttempts;

    private int legProgress;

    private int completedLegs;

    private Vec3 targetStandPosition;

    private final Set<Long> visitedChunks;

    private final Set<String> unsafeTargets;

    private int wantedBeforeLoot;

    private static final Path LOOTED_FILE = Path.of("Daamky", "temp", "tpkeyfinder.file");

    private static final Path ALT_LOOTED_FILE = Path.of("Daamky", "temp", "teleportkeycard.txt");

    private Vec3 exploreDestination;

    private double driftDirZ;

    private double driftDirX;

    private int spiralZ;

    public final BooleanSetting notifyChat;

    public final NumberSetting maxChestY;

    private int originChunkZ;

    private double voidY;

    public final MultiSelectSetting whatToLoot;

    private static final int SMART_STRIDE_CHUNKS = 6;

    private int chargeTicks;

    private float aimYaw;

    private int ecSlotWaitTicks;

    private final Set<String> handledTargets;

    public final NumberSetting ticks;

    private int settleTicks;

    private int legLength;

    private BlockPos targetBlockPos;

    private float aimPitch;

    private int directionZ;

    private TargetType targetType;

    private long openAttemptTime;

    public final BooleanSetting autoDepositEc;

    public final BooleanSetting smartHeight;

    private int rollbackPauseTicks;

    private int enderMenuContainerId;

    private long ecActionTime;

    private static final double SMART_DRIFT_CHUNKS = 4.0;

    private int unloadedChunkWaitTicks;

    private boolean aimArmed;

    private MinecartChest targetMinecart;

    public final ModeSetting mode = this.register(new ModeSetting("Режим", "Teleport", "Baritone", "Teleport"));

    public final NumberSetting searchHeight = this.register(new NumberSetting("Высота поиска", 32.0, -48.0, 56.0, 1.0, ""));

    private Vec3 startPos;

    public final NumberSetting stuckTimeout;

    public final MultiSelectSetting targetTypes;

    private Vec3 targetPosition;

    public final BooleanSetting returnOnDisable;

    private int directionX;

    private Vec3 position;

    private int stopCooldown;

    private static final double STEP = 9.5;

    public final NumberSetting routeDistance;

    private int spiralX;

    private int postTargetRestTicks;

    private volatile HalloweenAutomation baritoneSearch;

    private State state;

    private double driftAccumX;

    private double driftAccumZ;

    private String runningMode;

    public final NumberSetting pauseOnRollback;

    private int originChunkX;

    private int interactCooldown;

    private void updateAscendingToTarget(LocalPlayer player) {
        ClientLevel level = Minecraft.getInstance().level;
        if (this.chargeTicks >= 0 || 
            this.targetType != TargetType.CHEST || 
            this.targetBlockPos == null || 
            level != null && 
            this.isDungeonChest(level, this.targetBlockPos) && 
            !this.isClaimedOrProtected(level, this.targetBlockPos)) {
            if (this.targetStandPosition == null) {
                this.skipUnsafeTarget(player);
            } else {
                if (level == null || !this.isSafeStandPosition(player, level, this.targetStandPosition)) {
                    this.targetStandPosition = level == null ? null : (this.targetType == TargetType.CHEST && 
                        this.targetBlockPos != null ? this.calculateChestStandPosition(player, level, this.targetBlockPos) : (this.targetMinecart != null && 
                        this.targetMinecart.isAlive() ? this.calculateMinecartStandPosition(player, level, this.targetMinecart) : null));
                    if (this.targetStandPosition == null) {
                        this.skipUnsafeTarget(player);
                        return;
                    }
                }
                if (this.chargeTicks < 0) {
                    this.chargeTicks = packetsFor(this.targetStandPosition.y - this.voidY) + 2;
                }
                this.clip(this.targetStandPosition, State.OPENING_TARGET);
                if (this.state == State.OPENING_TARGET) {
                    this.openAttemptTime = System.currentTimeMillis();
                    this.settleTicks = 2;
                    this.interactCooldown = 0;
                    this.interactAttempts = 0;
                    this.wantedBeforeLoot = this.countWantedItemsInInventory();
                    if (this.notifyChat.getValue()) {
                        ChatMessages.info(this.isRu() ? "Прибыли к цели. Открываем..." : "Arrived at target. Opening...");
                    }
                }
            }
        } else {
            this.state = State.DESCENDING_TO_VOID;
            this.chargeTicks = packetsFor(this.position.y - this.voidY) + 2;
        }
    }

    private double horizontalDistance(Vec3 vector, Vec3 vector2) {
        return Math.hypot(vector2.x - vector.x, vector2.z - vector.z);
    }

    private void skipUnsafeTarget(LocalPlayer player) {
        if (this.targetBlockPos != null) {
            this.unsafeTargets.add(this.targetType == TargetType.CHEST ? this.chestKey(this.targetBlockPos) : this.minecartKey(this.targetBlockPos));
        }
        if (player != null && player.containerMenu != player.inventoryMenu) {
            player.closeContainer();
        }
        this.clearTarget();
        this.postTargetRestTicks = 0;
        this.rollbackPauseTicks = 0;
        this.chargeTicks = 0;
        this.state = this.position != null && this.position.y > this.voidY ? State.DESCENDING_TO_VOID : State.EXPLORING;
        if (this.notifyChat.getValue()) {
            ChatMessages.info(this.isRu() ? "Цель пропущена: нет безопасной точки без лавы." : "Target skipped: no safe landing away from lava.");
        }
    }

    private boolean isPrivatDenialMessage(String var1) {
        return var1.contains("приват") || 
            var1.contains("запривач") || 
            var1.contains("регион") || 
            var1.contains("чужой") || 
            var1.contains("запрещен") || 
            var1.contains("нельзя") || 
            var1.contains("не можете") || 
            var1.contains("нет прав") || 
            var1.contains("нет доступа") || 
            var1.contains("private") || 
            var1.contains("region") || 
            var1.contains("protected") || 
            var1.contains("denied") || 
            var1.contains("cannot open") || 
            var1.contains("locked") || 
            var1.contains("no permission") || 
            var1.contains("not allowed");
    }

    public KeyFinderModule() {
        super("KeyFinder", "Ищет вагонетки с сундуками через Baritone или Teleport", ModuleCategory.PLAYER, -1);
        this.smartHeight = this.register(new BooleanSetting("Умная высота", true));
        this.routeDistance = this.register(new NumberSetting("Длина маршрута", 96.0, 32.0, 256.0, 16.0, ""));
        this.stuckTimeout = this.register(new NumberSetting("Смена направления", 8.0, 4.0, 30.0, 1.0, "s"));
        this.ticks = this.register(new NumberSetting("Тики", 1.0, 1.0, 2.0, 1.0, ""));
        this.pauseOnRollback = this.register(new NumberSetting("Rollback Pause", 1.5, 0.5, 4.0, 0.1, "s"));
        this.maxChestY = this.register(new NumberSetting("Макс. Y данжей", 35.0, -40.0, 64.0, 1.0, ""));
        this.targetTypes = this.register(new MultiSelectSetting("Цели", List.of("Вагонетки", "Данжи"), "Вагонетки", "Данжи"));
        this.whatToLoot = this.register(new MultiSelectSetting(
            "Что лутать", 
            List.of("Зачарованное золотое яблоко", "Золотое яблоко", "Ключ карты"), 
            "Зачарованное золотое яблоко", 
            "Золотое яблоко", 
            "Ключ карты"));
        this.autoDepositEc = this.register(new BooleanSetting("Deposit To /ec", true));
        this.returnOnDisable = this.register(new BooleanSetting("Return On Disable", true));
        this.notifyChat = this.register(new BooleanSetting("Chat Notify", true));
        this.handledTargets = new HashSet<>();
        this.unsafeTargets = new HashSet<>();
        this.visitedChunks = new HashSet<>();
        this.state = State.IDLE;
        this.driftDirX = 1.0;
        this.driftDirZ = 1.0;
        this.directionX = 1;
        this.directionZ = 0;
        this.legLength = 1;
        this.legProgress = 0;
        this.completedLegs = 0;
        this.unloadedChunkWaitTicks = 0;
        this.enderMenuContainerId = -1;
        for (Setting setting : List.of(
            this.ticks, 
            this.pauseOnRollback, 
            this.maxChestY, 
            this.targetTypes, 
            this.autoDepositEc, 
            this.returnOnDisable)) {
            setting.visibleWhen(() -> this.mode.is("Teleport"));
        }
        for (Setting setting2 : List.of(this.searchHeight, this.smartHeight, this.routeDistance, this.stuckTimeout)) {
            setting2.visibleWhen(() -> this.mode.is("Baritone"));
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

    private void beginTargetChest(ClientLevel level, BlockPos pos) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player != null) {
            this.targetType = TargetType.CHEST;
            this.targetBlockPos = pos.immutable();
            this.targetStandPosition = this.calculateChestStandPosition(player, level, pos);
            if (this.targetStandPosition == null) {
                this.skipUnsafeTarget(player);
            } else {
                this.targetPosition = new Vec3(this.targetStandPosition.x, this.voidY, this.targetStandPosition.z);
                this.state = State.TRAVELING_TO_TARGET;
                this.stopCooldown = 0;
                this.interactAttempts = 0;
                if (this.notifyChat.getValue()) {
                    ChatMessages.info(String.format(
                        Locale.ROOT, 
                        this.isRu() ? "Найден сундук в данже на [%d, %d, %d]. Летим к нему..." : "Found dungeon chest at [%d, %d, %d]. Flying to it...", 
                        pos.getX(), 
                        pos.getY(), 
                        pos.getZ()));
                }
            }
        }
    }

    private boolean isSafeStandPosition(LocalPlayer player, ClientLevel level, Vec3 vector) {
        if (player != null && vector != null) {
            AABB bounds = player.getDimensions(Pose.STANDING).makeBoundingBox(vector);
            return LavaSafety.isLavaSafe(bounds, level::getBlockState, level::isLoaded) && level.noCollision(player, bounds);
        } else {
            return false;
        }
    }

    private void updateRequestingEnderChest(LocalPlayer player) {
        if (System.currentTimeMillis() - this.ecActionTime >= 300L) {
            if (player.connection != null) {
                player.connection.sendCommand("ec");
            }
            this.state = State.OPENING_ENDER_MENU;
            this.ecActionTime = System.currentTimeMillis();
            this.enderMenuContainerId = -1;
        }
    }

    private static int packetsFor(double var0) {
        return Math.max(1, (int) Math.ceil(var0 / 9.5));
    }

    @Override
    public void onDisable() {
        if (this.baritoneSearch != null) {
            try {
                this.baritoneSearch.stop();
            } finally {
                this.baritoneSearch = null;
                this.runningMode = null;
                this.state = State.IDLE;
            }
        } else {
            Minecraft client = Minecraft.getInstance();
            LocalPlayer player = client.player;
            if (player != null && player.containerMenu != player.inventoryMenu) {
                player.closeContainer();
            }
            if (this.returnOnDisable.getValue() && 
                this.startPos != null && 
                player != null && 
                this.position != null && 
                this.position.y < player.level()
                .getMinY()) {
                if (this.isSafeStandPosition(player, (ClientLevel) player.level(), this.startPos)) {
                    this.clipImmediate(this.startPos);
                    player.setPos(this.startPos);
                } else {
                    ChatMessages.error(this.isRu() ? "Возврат отменён: начальная точка небезопасна или не загружена." : "Return cancelled: starting position is unsafe or unloaded.");
                }
            }
            this.state = State.IDLE;
            this.clearTarget();
            this.visitedChunks.clear();
            this.rollbackPauseTicks = 0;
            this.postTargetRestTicks = 0;
            this.exploreDestination = null;
            this.driftAccumX = 0.0;
            this.driftAccumZ = 0.0;
            this.unloadedChunkWaitTicks = 0;
            if (this.notifyChat.getValue()) {
                ChatMessages.info(this.isRu() ? "KeyFinder остановлен." : "KeyFinder stopped.");
            }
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

    private void clipImmediate(Vec3 position) {
        int var2 = packetsFor(Math.abs(position.y - this.position.y));
        for (int index = 1; index < var2; index++) {
            send(this.position);
        }
        send(position);
        this.position = position;
    }

    private void beginTargetMinecart(ClientLevel level, MinecartChest targetMinecart) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        this.targetType = TargetType.MINECART;
        this.targetMinecart = targetMinecart;
        this.targetBlockPos = targetMinecart.blockPosition().immutable();
        this.targetStandPosition = this.calculateMinecartStandPosition(player, level, targetMinecart);
        if (this.targetStandPosition == null) {
            this.skipUnsafeTarget(player);
        } else {
            this.targetPosition = new Vec3(this.targetStandPosition.x, this.voidY, this.targetStandPosition.z);
            this.state = State.TRAVELING_TO_TARGET;
            this.stopCooldown = 0;
            this.interactAttempts = 0;
            if (this.notifyChat.getValue()) {
                ChatMessages.info(this.isRu() ? "Найдена вагонетка на " + this.targetBlockPos.toShortString() + ". Летим к ней..." : "Found minecart at " + this.targetBlockPos.toShortString() + ". Flying to it...");
            }
        }
    }

    private int countWantedItemsInInventory() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            return 0;
        } else {
            int var2 = 0;
            for (int index = 0; index < client.player.getInventory().getContainerSize(); index++) {
                ItemStack item = client.player.getInventory().getItem(index);
                if (this.isWantedItem(item)) {
                    var2 += item.getCount();
                }
            }
            return var2;
        }
    }

    private boolean isWantedItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        } else if (this.whatToLoot.isSelected("Зачарованное золотое яблоко") && stack.is(Items.ENCHANTED_GOLDEN_APPLE)) {
            return true;
        } else if (this.whatToLoot.isSelected("Золотое яблоко") && stack.is(Items.GOLDEN_APPLE)) {
            return true;
        } else {
            if (this.whatToLoot.isSelected("Ключ карты")) {
                String var2 = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
                if ((stack.is(Items.NAME_TAG) || 
                    stack.is(Items.TRIPWIRE_HOOK) || 
                    stack.is(Items.PAPER)) && 
                    (var2.contains("ключ") || 
                    var2.contains("key") || 
                    var2.contains("карта"))) {
                    return true;
                }
            }
            return false;
        }
    }

    private void updateOpeningTarget(LocalPlayer player) {
        if (player.containerMenu instanceof ChestMenu) {
            this.state = State.LOOTING_TARGET;
            this.lootingWaitTicks = 2;
        } else {
            long var2 = System.currentTimeMillis() - this.openAttemptTime;
            if (var2 > 2800L) {
                this.markCurrentTargetHandled();
                this.restAfterTarget();
                if (this.notifyChat.getValue()) {
                    ChatMessages.error(this.isRu() ? "Не удалось открыть цель (таймаут / запривачено). Пропускаем." : "Failed to open target (timeout / claimed). Skipping.");
                }
                this.state = State.DESCENDING_TO_VOID;
                this.chargeTicks = packetsFor(this.position.y - this.voidY) + 2;
            } else if (this.settleTicks > 0) {
                this.settleTicks--;
            } else if (this.interactCooldown > 0) {
                this.interactCooldown--;
            } else {
                Minecraft client = Minecraft.getInstance();
                if (this.targetType == TargetType.MINECART) {
                    MinecartChest validTargetMinecart = this.getValidTargetMinecart();
                    if (validTargetMinecart == null) {
                        this.markCurrentTargetHandled();
                        this.restAfterTarget();
                        this.state = State.DESCENDING_TO_VOID;
                        this.chargeTicks = packetsFor(this.position.y - this.voidY) + 2;
                        return;
                    }
                    if (this.isClaimedOrProtected((ClientLevel) player.level(), validTargetMinecart.blockPosition())) {
                        this.markCurrentTargetHandled();
                        this.restAfterTarget();
                        if (this.notifyChat.getValue()) {
                            ChatMessages.error(this.isRu() ? "Вагонетка находится в чужом привате! Пропускаем." : "Minecart is in private region! Skipping.");
                        }
                        this.state = State.DESCENDING_TO_VOID;
                        this.chargeTicks = packetsFor(this.position.y - this.voidY) + 2;
                        return;
                    }
                    Vec3 center = validTargetMinecart.getBoundingBox().getCenter();
                    this.silentSnapAndExecute(player, center, () -> {
                        if (client.gameMode != null) {
                            client.gameMode.interact(player, validTargetMinecart, new EntityHitResult(validTargetMinecart, center), InteractionHand.MAIN_HAND);
                            player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                        }
                    });
                    this.interactAttempts++;
                    this.interactCooldown = 8;
                } else if (this.targetType == TargetType.CHEST) {
                    if (this.targetBlockPos == null || client.level == null) {
                        this.markCurrentTargetHandled();
                        this.state = State.DESCENDING_TO_VOID;
                        this.chargeTicks = packetsFor(this.position.y - this.voidY) + 2;
                        return;
                    }
                    if (this.isClaimedOrProtected((ClientLevel) player.level(), this.targetBlockPos)) {
                        this.markCurrentTargetHandled();
                        this.restAfterTarget();
                        if (this.notifyChat.getValue()) {
                            ChatMessages.error(this.isRu() ? "Сундук находится в чужом привате! Пропускаем." : "Chest is in private region! Skipping.");
                        }
                        this.state = State.DESCENDING_TO_VOID;
                        this.chargeTicks = packetsFor(this.position.y - this.voidY) + 2;
                        return;
                    }
                    if (this.interactAttempts >= 2) {
                        this.markCurrentTargetHandled();
                        this.restAfterTarget();
                        this.state = State.DESCENDING_TO_VOID;
                        this.chargeTicks = packetsFor(this.position.y - this.voidY) + 2;
                        return;
                    }
                    Vec3 vector = new Vec3(this.targetBlockPos.getX() + 0.5, this.targetBlockPos.getY() + 0.875, this.targetBlockPos.getZ() + 0.5);
                    Direction direction = Direction.UP;
                    double var7 = player.getY() - (this.targetBlockPos.getY() + 0.5);
                    if (var7 < -0.1) {
                        double var9 = player.getX() - (this.targetBlockPos.getX() + 0.5);
                        double var11 = player.getZ() - (this.targetBlockPos.getZ() + 0.5);
                        direction = Math.abs(var9) > Math.abs(var11) ? (var9 > 0.0 ? Direction.EAST : Direction.WEST) : (var11 > 0.0 ? Direction.SOUTH : Direction.NORTH);
                        vector = Vec3.atCenterOf(this.targetBlockPos)
                            .add(direction.getStepX() * 0.5, direction.getStepY() * 0.5, direction.getStepZ() * 0.5);
                    }
                    Direction direction2 = direction;
                    Vec3 vector2 = vector;
                    this.silentSnapAndExecute(player, vector2, () -> {
                        if (client.gameMode != null) {
                            player.setShiftKeyDown(false);
                            BlockHitResult blockHitResult = new BlockHitResult(vector2, direction2, this.targetBlockPos, false);
                            client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, blockHitResult);
                            player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                        }
                    });
                    this.interactAttempts++;
                    this.interactCooldown = 10;
                }
            }
        }
    }

    private void clip(Vec3 position, State state) {
        if (this.chargeTicks-- <= 0) {
            send(position);
            this.position = position;
            this.state = state;
        }
    }

    private void updateLootingTarget(LocalPlayer player) {
        if (!(player.containerMenu instanceof ChestMenu chestMenu)) {
            this.finishTargetLoot(player);
        } else if (this.lootingWaitTicks > 0) {
            this.lootingWaitTicks--;
        } else {
            int var8 = chestMenu.getRowCount() * 9;
            int var4 = -1;
            for (int index = 0; index < var8; index++) {
                ItemStack item = chestMenu.getSlot(index).getItem();
                if (this.isWantedItem(item)) {
                    var4 = index;
                    break;
                }
            }
            if (var4 != -1) {
                ItemStack item2 = chestMenu.getSlot(var4).getItem();
                String string = item2.getHoverName().getString();
                int count = item2.getCount();
                InventoryClicks.quickMoveSlot(var4);
                this.lootingWaitTicks = 3;
                if (this.notifyChat.getValue()) {
                    ChatMessages.success(this.isRu() ? "Забрали: " + string + " (x" + count + ")!" : "Looted: " + string + " (x" + count + ")!");
                }
            } else {
                this.finishTargetLoot(player);
            }
        }
    }

    private void restAfterTarget() {
        this.postTargetRestTicks = 7;
    }

    private boolean isRu() {
        return Language.isRussian();
    }

    private boolean hasBaseBlocksNear(ClientLevel level, BlockPos pos, int var3) {
        for (int index = -var3; index <= var3; index++) {
            for (int index2 = -var3; index2 <= var3; index2++) {
                for (int index3 = -var3; index3 <= var3; index3++) {
                    BlockState blockState = level.getBlockState(pos.offset(index, index2, index3));
                    if (blockState.is(Blocks.CRAFTING_TABLE) || 
                        blockState.is(Blocks.FURNACE) || 
                        blockState.is(Blocks.BLAST_FURNACE) || 
                        blockState.is(Blocks.SMOKER) || 
                        blockState.is(Blocks.BARREL) || 
                        blockState.is(Blocks.HOPPER) || 
                        blockState.is(Blocks.ANVIL) || 
                        blockState.is(Blocks.CHIPPED_ANVIL) || 
                        blockState.is(Blocks.DAMAGED_ANVIL) || 
                        blockState.is(Blocks.BREWING_STAND) || 
                        blockState.is(Blocks.ENCHANTING_TABLE) || 
                        blockState.getBlock() instanceof DoorBlock || 
                        blockState.getBlock() instanceof BedBlock) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean isDungeonChest(ClientLevel level, BlockPos pos) {
        BlockState blockState = level.getBlockState(pos);
        if (!blockState.is(Blocks.CHEST) && !blockState.is(Blocks.TRAPPED_CHEST)) {
            return false;
        } else if (pos.getY() > this.maxChestY.getValue().intValue()) {
            return false;
        } else {
            BlockPos pos2 = pos.above();
            BlockState blockState2 = level.getBlockState(pos2);
            return !blockState2.getCollisionShape(level, pos2)
                .isEmpty() ? false : DungeonChestDetector.matches(pos, level::getBlockState, level::isLoaded);
        }
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.setEnabled(false);
    }

    private String extractChatMessage(Object var1) {
        if (var1 instanceof ClientboundSystemChatPacket clientboundSystemChatPacket) {
            return clientboundSystemChatPacket.content().getString();
        } else if (var1 instanceof ClientboundDisguisedChatPacket clientboundDisguisedChatPacket) {
            return clientboundDisguisedChatPacket.message().getString();
        } else {
            return var1 instanceof ClientboundPlayerChatPacket clientboundPlayerChatPacket ? clientboundPlayerChatPacket.unsignedContent()
                .map(Component::getString)
                .orElseGet(() -> clientboundPlayerChatPacket.body()
                .content()) : null;
        }
    }

    private MinecartChest getValidTargetMinecart() {
        if (this.targetMinecart != null && this.targetMinecart.isAlive()) {
            return this.targetMinecart;
        } else {
            Minecraft client = Minecraft.getInstance();
            if (client.level != null && this.targetBlockPos != null) {
                for (Entity entity : client.level.entitiesForRendering()) {
                    if (entity instanceof MinecartChest targetMinecart && 
                        targetMinecart.isAlive() && 
                        targetMinecart.blockPosition()
                        .distSqr(this.targetBlockPos) <= 9.0) {
                        this.targetMinecart = targetMinecart;
                        return targetMinecart;
                    }
                }
                return null;
            } else {
                return null;
            }
        }
    }

    private ModuleEnableException rejectBaritoneStart(String var1) {
        ChatMessages.error(var1);
        return new ModuleEnableException(var1);
    }

    private void silentSnapAndExecute(LocalPlayer player, Vec3 vector, Runnable runnable) {
        Vec3 eyePosition = player.getEyePosition();
        double var5 = vector.x - eyePosition.x;
        double var7 = vector.y - eyePosition.y;
        double var9 = vector.z - eyePosition.z;
        double var11 = Math.hypot(var5, var9);
        this.aimYaw = (float) Math.toDegrees(Math.atan2(-var5, var9));
        this.aimPitch = (float) Mth.clamp(-Math.toDegrees(Math.atan2(var7, var11)), -90.0, 90.0);
        this.aimArmed = true;
        runnable.run();
    }

    private void updateExploring(ClientLevel level) {
        MinecartChest minecartChest = this.targetTypes.isSelected("Вагонетки") ? this.findNearestUnhandledMinecart(level) : null;
        BlockPos pos = this.targetTypes.isSelected("Данжи") ? this.findNearestUnhandledDungeonChest(level) : null;
        if (minecartChest != null && pos != null) {
            double var15 = this.horizontalDistanceSq(this.position, minecartChest.position());
            double var16 = this.horizontalDistanceSq(this.position, Vec3.atCenterOf(pos));
            if (var15 <= var16) {
                this.beginTargetMinecart(level, minecartChest);
            } else {
                this.beginTargetChest(level, pos);
            }
        } else if (minecartChest != null) {
            this.beginTargetMinecart(level, minecartChest);
        } else if (pos != null) {
            this.beginTargetChest(level, pos);
        } else {
            if (this.exploreDestination == null || this.horizontalDistance(this.position, this.exploreDestination) < 2.0) {
                this.exploreDestination = this.nextSpiralChunkDestination();
            }
            if (this.exploreDestination != null) {
                if (this.stopCooldown > 0) {
                    this.stopCooldown--;
                } else {
                    double var4 = this.exploreDestination.x - this.position.x;
                    double var6 = this.exploreDestination.z - this.position.z;
                    double var8 = Math.hypot(var4, var6);
                    if (var8 < 0.001) {
                        this.exploreDestination = null;
                    } else {
                        double var10 = Math.min(9.5, var8);
                        double var12 = var10 / var8;
                        Vec3 position = new Vec3(this.position.x + var4 * var12, this.voidY, this.position.z + var6 * var12);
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
                            this.stopCooldown = Math.max(0, this.ticks.getValue().intValue() - 1);
                        }
                    }
                }
            }
        }
    }

    @Override
    public void onEnable() {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        ClientLevel level = client.level;
        if (player != null && level != null) {
            this.runningMode = this.mode.getValue();
            if (this.mode.is("Baritone")) {
                if (!NavigationService.INSTANCE.isAvailable()) {
                    throw this.rejectBaritoneStart("KeyFinder: Baritone не установлен");
                } else if (!player.getAbilities().flying && !player.isFallFlying()) {
                    this.loadHandledTargets();
                    this.state = State.IDLE;
                    this.startPos = null;
                    this.position = null;
                    this.clearTarget();
                    this.baritoneSearch = new HalloweenAutomation(
                        NavigationService.INSTANCE, 
                        this.searchHeight.getValue()
                        .intValue(), 
                        this.routeDistance.getValue()
                        .intValue(), 
                        this.stuckTimeout.getValue()
                        .intValue() * 20, 
                        this.smartHeight.getValue(), 
                        minecartChest -> this.handledTargets.contains(this.minecartKey(minecartChest.blockPosition())), 
                        minecartChest2 -> {
                        if (this.handledTargets.add(this.minecartKey(minecartChest2.blockPosition()))) {
                            this.saveHandledTargets();
                        }
                    }, this::isWantedItem, () -> this.setEnabled(false));
                    try {
                        this.baritoneSearch.start();
                    } catch (RuntimeException failure) {
                        this.baritoneSearch.stop();
                        this.baritoneSearch = null;
                        throw this.rejectBaritoneStart(failure.getMessage() == null ? "KeyFinder: не удалось запустить поиск через Baritone" : failure.getMessage());
                    }
                    if (this.notifyChat.getValue()) {
                        ChatMessages.info("KeyFinder: поиск вагонеток через Baritone");
                    }
                } else {
                    throw this.rejectBaritoneStart("KeyFinder Baritone: сначала отключите полёт");
                }
            } else if ((player.getAbilities().mayfly || player.isCreative()) && player.getAbilities().flying && !player.onGround()) {
                this.loadHandledTargets();
                this.unsafeTargets.clear();
                this.visitedChunks.clear();
                this.startPos = player.position();
                this.position = player.position();
                this.voidY = level.getMinY() - player.getDimensions(Pose.STANDING).height() - 0.05;
                this.stopCooldown = 0;
                this.rollbackPauseTicks = 0;
                this.postTargetRestTicks = 0;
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
                    if (this.targetTypes.isSelected("Данжи")) {
                        ChatMessages.error(this.isRu() ? "Осторожнее! Лут по \"Данжи\" может кикаться." : "Caution! Looting \"Dungeons\" can cause kicks.");
                    } else {
                        ChatMessages.info(String.format(Locale.ROOT, this.isRu() ? "KeyFinder включен. Загружено проверенных: %d. Поиск вагонеток (Y=%.1f)..." : "KeyFinder enabled. Loaded checked: %d. Searching minecarts (Y=%.1f)...", this.handledTargets.size(), this.voidY));
                    }
                }
            } else {
                ChatMessages.error(this.isRu() ? "Для использования нужно взлететь на /fly." : "Take off with /fly before using this feature.");
                this.setEnabled(false);
            }
        } else {
            this.setEnabled(false);
        }
    }

    private void clearTarget() {
        this.targetType = null;
        this.targetMinecart = null;
        this.targetBlockPos = null;
        this.targetPosition = null;
        this.targetStandPosition = null;
        this.aimArmed = false;
        this.enderMenuContainerId = -1;
        this.interactAttempts = 0;
        this.settleTicks = 0;
        this.interactCooldown = 0;
    }

    private String minecartKey(BlockPos pos) {
        return "minecart:" + pos.getX() + ":" + pos.getY() + ":" + pos.getZ();
    }

    private void updateOpeningEnderMenu(LocalPlayer player) {
        if (player.containerMenu instanceof ChestMenu chestMenu) {
            int var8 = chestMenu.getRowCount() * 9;
            int var4 = -1;
            for (int index = 0; index < var8; index++) {
                ItemStack item = chestMenu.getSlot(index).getItem();
                if (!item.isEmpty()) {
                    String var7 = item.getHoverName().getString().toLowerCase(Locale.ROOT);
                    if (var7.contains("открыть") || var7.contains("open")) {
                        var4 = index;
                        break;
                    }
                }
            }
            if (var4 != -1) {
                this.enderMenuContainerId = chestMenu.containerId;
                InventoryClicks.leftClickSlot(var4);
                this.state = State.WAITING_ENDER_CHEST;
                this.ecActionTime = System.currentTimeMillis();
                return;
            }
            if (System.currentTimeMillis() - this.ecActionTime >= 700L) {
                this.state = State.DEPOSITING_TO_EC;
                this.ecActionTime = System.currentTimeMillis();
                this.ecSlotWaitTicks = 2;
            }
        } else if (System.currentTimeMillis() - this.ecActionTime > 4000L) {
            this.state = State.DESCENDING_TO_VOID;
            this.chargeTicks = packetsFor(this.position.y - this.voidY) + 2;
        }
    }

    private void updateDepositingToEc(LocalPlayer player) {
        if (!(player.containerMenu instanceof ChestMenu chestMenu)) {
            this.state = State.DESCENDING_TO_VOID;
            this.chargeTicks = packetsFor(this.position.y - this.voidY) + 2;
        } else if (this.ecSlotWaitTicks > 0) {
            this.ecSlotWaitTicks--;
        } else {
            int var7 = chestMenu.getRowCount() * 9;
            int var4 = -1;
            for (int index = var7; index < chestMenu.slots.size(); index++) {
                ItemStack item = chestMenu.getSlot(index).getItem();
                if (this.isWantedItem(item)) {
                    var4 = index;
                    break;
                }
            }
            if (var4 != -1) {
                InventoryClicks.quickMoveSlot(var4);
                this.ecSlotWaitTicks = 3;
            } else {
                player.closeContainer();
                if (this.notifyChat.getValue()) {
                    ChatMessages.success(this.isRu() ? "Все найденные предметы сложены в Эндер-сундук!" : "All found items deposited into ender chest!");
                }
                this.state = State.DESCENDING_TO_VOID;
                this.chargeTicks = packetsFor(this.position.y - this.voidY) + 2;
            }
        }
    }

    private void markCurrentTargetHandled() {
        if (this.targetBlockPos != null) {
            String var1 = this.targetType == TargetType.CHEST ? this.chestKey(this.targetBlockPos) : this.minecartKey(this.targetBlockPos);
            if (this.handledTargets.add(var1)) {
                Minecraft client = Minecraft.getInstance();
                if (this.targetType == TargetType.CHEST && client.level != null) {
                    this.markOtherDoubleChestHalf(client.level, this.targetBlockPos);
                }
                this.saveHandledTargets();
            }
        }
    }

    private boolean isPrivatSign(SignBlockEntity signBlockEntity) {
        for (SignTextSlot signTextSlot : SignTextSlot.values()) {
            SignText text = signBlockEntity.getText(signTextSlot);
            for (Component text2 : text.getMessages(false)) {
                if (this.isPrivatText(text2.getString())) {
                    return true;
                }
            }
        }
        return false;
    }

    private BlockPos findNearestUnhandledDungeonChest(ClientLevel level) {
        int var2 = SectionPos.blockToSectionCoord(this.position.x);
        int var3 = SectionPos.blockToSectionCoord(this.position.z);
        BlockPos pos = null;
        double var5 = Double.MAX_VALUE;
        for (int index = -2; index <= 2; index++) {
            for (int index2 = -2; index2 <= 2; index2++) {
                int var9 = var2 + index;
                int var10 = var3 + index2;
                if (level.hasChunk(var9, var10)) {
                    LevelChunk chunk = level.getChunk(var9, var10);
                    if (chunk != null) {
                        for (Entry entry : chunk.getBlockEntities().entrySet()) {
                            BlockPos key = (BlockPos) entry.getKey();
                            BlockEntity blockEntity = (BlockEntity) entry.getValue();
                            if (blockEntity instanceof ChestBlockEntity) {
                                String var16 = this.chestKey(key);
                                if (!this.handledTargets.contains(var16) && !this.unsafeTargets.contains(var16)) {
                                    BlockState blockState = chunk.getBlockState(key);
                                    if ((blockState.is(Blocks.CHEST) || 
                                        blockState.is(Blocks.TRAPPED_CHEST)) && 
                                        this.isDungeonChest(level, key)) {
                                        if (this.isClaimedOrProtected(level, key)) {
                                            this.handledTargets.add(var16);
                                            this.saveHandledTargets();
                                        } else {
                                            double var18 = this.horizontalDistanceSq(this.position, Vec3.atCenterOf(key));
                                            if (var18 < var5) {
                                                var5 = var18;
                                                pos = key.immutable();
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return pos;
    }

    private Vec3 calculateChestStandPosition(LocalPlayer player, ClientLevel level, BlockPos pos) {
        Vec3 vector = Vec3.atCenterOf(pos);
        Vec3 vector2 = new Vec3(vector.x, pos.getY() + 1.0, vector.z);
        if (this.isSafeStandPosition(player, level, vector2)) {
            return vector2;
        } else {
            for (Direction direction : Plane.HORIZONTAL) {
                double var8 = vector.x + direction.getStepX() * 1.25;
                double var10 = vector.z + direction.getStepZ() * 1.25;
                for (double var15 : new double[] { 0.0, 0.4, 0.8, -0.4 }) {
                    Vec3 vector3 = new Vec3(var8, pos.getY() + var15, var10);
                    if (this.isSafeStandPosition(player, level, vector3)) {
                        return vector3;
                    }
                }
            }
            for (int var9 : new int[] { -1, 1 }) {
                for (int var29 : new int[] { -1, 1 }) {
                    double var30 = vector.x + var9 * 1.15;
                    double var16 = vector.z + var29 * 1.15;
                    for (double var21 : new double[] { 0.0, 0.4, 0.8 }) {
                        Vec3 vector4 = new Vec3(var30, pos.getY() + var21, var16);
                        if (this.isSafeStandPosition(player, level, vector4)) {
                            return vector4;
                        }
                    }
                }
            }
            return null;
        }
    }

    @Subscribe
    public void onPacketSend(PacketSendEvent event) {
        if (this.baritoneSearch != null) {
            if (event.getPhase() == klodovka.klaifmvp.event.network.PacketSendEvent.Phase.POST && 
                event.getPacket() instanceof ServerboundPlayerActionPacket serverboundPlayerActionPacket) {
                this.baritoneSearch.onBlockAction(serverboundPlayerActionPacket);
            }
        } else if (this.state != State.IDLE) {
            boolean var2 = this.state == State.STARTING_CLIP || 
                this.state == State.EXPLORING || 
                this.state == State.TRAVELING_TO_TARGET || 
                this.state == State.ASCENDING_TO_TARGET || 
                this.state == State.DESCENDING_TO_VOID || 
                this.rollbackPauseTicks > 0;
            if (var2 && 
                event.getPhase() == klodovka.klaifmvp.event.network.PacketSendEvent.Phase.PRE && 
                (event.getPacket() instanceof ServerboundMovePlayerPacket || 
                event.getPacket() instanceof ServerboundClientTickEndPacket)) {
                event.cancel();
            }
            if (this.aimArmed && 
                event.getPhase() == klodovka.klaifmvp.event.network.PacketSendEvent.Phase.PRE && 
                event.getPacket() instanceof ServerboundMovePlayerPacket serverboundMovePlayerPacket) {
                this.aimArmed = false;
                LocalPlayer player = Minecraft.getInstance().player;
                if (player != null) {
                    event.setPacket(new PosRot(
                        serverboundMovePlayerPacket.getX(player.getX()), 
                        serverboundMovePlayerPacket.getY(player.getY()), 
                        serverboundMovePlayerPacket.getZ(player.getZ()), 
                        this.aimYaw, 
                        this.aimPitch, 
                        serverboundMovePlayerPacket.isOnGround(), 
                        serverboundMovePlayerPacket.horizontalCollision()));
                }
            }
        }
    }

    private Vec3 calculateMinecartStandPosition(LocalPlayer player, ClientLevel level, MinecartChest minecartChest) {
        if (player == null) {
            return null;
        } else {
            Vec3 vector = minecartChest.position();
            for (Direction direction : Plane.HORIZONTAL) {
                double var7 = vector.x + direction.getStepX() * 1.25;
                double var9 = vector.z + direction.getStepZ() * 1.25;
                Vec3 vector2 = new Vec3(var7, vector.y, var9);
                if (this.isSafeStandPosition(player, level, vector2)) {
                    return vector2;
                }
            }
            return null;
        }
    }

    private boolean isClaimedOrProtected(ClientLevel level, BlockPos pos) {
        for (int index = -2; index <= 2; index++) {
            for (int index2 = -2; index2 <= 2; index2++) {
                for (int index3 = -2; index3 <= 2; index3++) {
                    BlockPos pos2 = pos.offset(index, index2, index3);
                    if (level.getBlockEntity(pos2) instanceof SignBlockEntity signBlockEntity && this.isPrivatSign(signBlockEntity)) {
                        return true;
                    }
                }
            }
        }
        boolean var10 = false;
        for (int index4 = -12; index4 <= 12; index4++) {
            for (int index5 = -6; index5 <= 6; index5++) {
                for (int index6 = -12; index6 <= 12; index6++) {
                    BlockPos pos3 = pos.offset(index4, index5, index6);
                    BlockState blockState = level.getBlockState(pos3);
                    if (blockState.is(Blocks.ANCIENT_DEBRIS) || 
                        blockState.is(Blocks.CRYING_OBSIDIAN) || 
                        blockState.is(Blocks.RESPAWN_ANCHOR) || 
                        blockState.is(Blocks.BEACON) || 
                        blockState.is(Blocks.EMERALD_ORE) || 
                        blockState.is(Blocks.DEEPSLATE_EMERALD_ORE) || 
                        blockState.is(Blocks.EMERALD_BLOCK) || 
                        blockState.is(Blocks.NETHERITE_BLOCK)) {
                        var10 = true;
                        break;
                    }
                }
                if (var10) {
                    break;
                }
            }
            if (var10) {
                break;
            }
        }
        if (var10 && this.hasBaseBlocksNear(level, pos, 10)) {
            return true;
        } else {
            AABB bounds = new AABB(pos).inflate(16.0);
            for (Entity entity : level.getEntities((Entity) null, bounds, entity2 -> entity2 instanceof ArmorStand || 
                entity2 instanceof TextDisplay)) {
                String var18 = "";
                if (entity instanceof ArmorStand armorStand && armorStand.hasCustomName() && armorStand.getCustomName() != null) {
                    var18 = armorStand.getCustomName().getString().toLowerCase(Locale.ROOT);
                } else if (entity instanceof TextDisplay textDisplay && textDisplay.getText() != null) {
                    var18 = textDisplay.getText().getString().toLowerCase(Locale.ROOT);
                }
                if (this.isPrivatText(var18)) {
                    return true;
                }
            }
            return false;
        }
    }

    private void updateTravelingToTarget(ClientLevel level) {
        if (this.targetPosition == null) {
            this.state = State.EXPLORING;
        } else {
            double var2 = this.targetPosition.x - this.position.x;
            double var4 = this.targetPosition.z - this.position.z;
            double var6 = Math.hypot(var2, var4);
            if (!(var6 < 1.0)) {
                if (this.stopCooldown > 0) {
                    this.stopCooldown--;
                } else {
                    double var13 = Math.min(9.5, var6);
                    double var10 = var13 / var6;
                    Vec3 position = new Vec3(this.position.x + var2 * var10, this.voidY, this.position.z + var4 * var10);
                    if (level.hasChunk(SectionPos.blockToSectionCoord(position.x), SectionPos.blockToSectionCoord(position.z))) {
                        send(position);
                        this.position = position;
                        this.stopCooldown = Math.max(0, this.ticks.getValue().intValue() - 1);
                    }
                }
            } else if (this.targetType != TargetType.CHEST || 
                this.targetBlockPos == null || 
                this.isDungeonChest(level, this.targetBlockPos) && 
                !this.isClaimedOrProtected(level, this.targetBlockPos)) {
                Minecraft client = Minecraft.getInstance();
                LocalPlayer player = client.player;
                if (player != null && this.targetType == TargetType.CHEST && this.targetBlockPos != null) {
                    this.targetStandPosition = this.calculateChestStandPosition(player, level, this.targetBlockPos);
                }
                this.state = State.ASCENDING_TO_TARGET;
                this.chargeTicks = -1;
            } else {
                this.clearTarget();
                this.state = State.EXPLORING;
            }
        }
    }

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        HalloweenAutomation halloweenAutomation = this.baritoneSearch;
        if (halloweenAutomation != null) {
            if (event.getPhase() == klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase.PRE) {
                if (event.getPacket() instanceof ClientboundContainerSetContentPacket clientboundContainerSetContentPacket) {
                    halloweenAutomation.onContents(clientboundContainerSetContentPacket);
                }
                String var6 = this.extractChatMessage(event.getPacket());
                if (var6 != null && HalloweenAutomation.isAccessDenied(var6)) {
                    halloweenAutomation.deny();
                }
            }
        } else if (this.state != State.IDLE) {
            if (event.getPhase() == klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase.PRE) {
                if (event.getPacket() instanceof ClientboundPlayerPositionPacket) {
                    if (this.rollbackPauseTicks <= 0 && this.notifyChat.getValue()) {
                        ChatMessages.error(String.format(Locale.ROOT, this.isRu() ? "Сервер откатил позицию (rollback). Пауза %.1f сек..." : "Server rolled back position. Pausing for %.1f s...", this.pauseOnRollback.getValue()));
                    }
                    this.rollbackPauseTicks = (int) (this.pauseOnRollback.getValue() * 20.0);
                }
                if (this.state == State.OPENING_TARGET || 
                    this.state == State.TRAVELING_TO_TARGET || 
                    this.state == State.ASCENDING_TO_TARGET) {
                    String var3 = this.extractChatMessage(event.getPacket());
                    if (var3 != null) {
                        String var4 = var3.toLowerCase(Locale.ROOT);
                        if (this.isPrivatDenialMessage(var4)) {
                            this.markCurrentTargetHandled();
                            if (this.notifyChat.getValue()) {
                                ChatMessages.error(this.isRu() ? "Сервер отклонил доступ (приват/регион)! Пропускаем цель." : "Server denied access (claim/region)! Skipping target.");
                            }
                            this.state = State.DESCENDING_TO_VOID;
                            this.chargeTicks = packetsFor(this.position.y - this.voidY) + 2;
                        }
                    }
                }
            }
        }
    }

    @Subscribe
    public void onPlayerTick(PlayerTickEvent event) {
        if (event.isPre()) {
            if (this.runningMode != null && !this.runningMode.equals(this.mode.getValue())) {
                this.setEnabled(false);
                ChatMessages.info("KeyFinder: режим изменён, включите модуль для запуска выбранного режима");
            } else if (this.baritoneSearch != null) {
                this.baritoneSearch.tick();
            } else if (this.state != State.IDLE) {
                Minecraft client = Minecraft.getInstance();
                LocalPlayer player = client.player;
                ClientLevel level = client.level;
                if (player != null && level != null && !player.isDeadOrDying()) {
                    if (this.targetStandPosition != null && 
                        this.position != null && 
                        this.position.y >= level.getMinY() && 
                        this.state != State.TRAVELING_TO_TARGET && 
                        this.state != State.ASCENDING_TO_TARGET && 
                        !LavaSafety.isLavaSafe(player.getDimensions(Pose.STANDING)
                        .makeBoundingBox(this.position), level::getBlockState, level::isLoaded)) {
                        this.skipUnsafeTarget(player);
                    }
                    if (this.rollbackPauseTicks > 0) {
                        this.rollbackPauseTicks--;
                        this.position = player.position();
                        player.setDeltaMovement(Vec3.ZERO);
                        player.fallDistance = 0.0;
                        if (this.rollbackPauseTicks == 0 && this.notifyChat.getValue()) {
                            ChatMessages.info(this.isRu() ? "Пауза отката завершена. Продолжаем полет." : "Rollback pause ended. Resuming flight.");
                        }
                    } else {
                        switch(this.state) {
                            case OPENING_ENDER_MENU:
                                this.clip(new Vec3(this.position.x, this.voidY, this.position.z), State.EXPLORING);
                                if (this.state == State.EXPLORING && this.notifyChat.getValue()) {
                                    ChatMessages.info(this.isRu() ? "Спуск завершен. Поиск целей под картой на " + this.ticks.getValue()
                                        .intValue() + " тике..." : "Descent finished. Searching for targets under bedrock on " + this.ticks.getValue()
                                        .intValue() + " tick...");
                                }
                                break;
                            case EXPLORING:
                                this.updateExploring(level);
                                break;
                            case DESCENDING_TO_VOID:
                                this.updateTravelingToTarget(level);
                                break;
                            case OPENING_TARGET:
                                this.updateAscendingToTarget(player);
                                break;
                            case LOOTING_TARGET:
                                this.updateOpeningTarget(player);
                                break;
                            case TRAVELING_TO_TARGET:
                                this.updateLootingTarget(player);
                                break;
                            case ASCENDING_TO_TARGET:
                                this.updateRequestingEnderChest(player);
                                break;
                            case DEPOSITING_TO_EC:
                                this.updateOpeningEnderMenu(player);
                                break;
                            case REQUESTING_ENDER_CHEST:
                                this.updateWaitingEnderChest(player);
                                break;
                            case STARTING_CLIP:
                                this.updateDepositingToEc(player);
                                break;
                            case IDLE:
                                if (this.postTargetRestTicks > 0) {
                                    this.postTargetRestTicks--;
                                    return;
                                }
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
                } else {
                    this.setEnabled(false);
                }
            }
        }
    }

    private MinecartChest findNearestUnhandledMinecart(ClientLevel level) {
        MinecartChest minecartChest = null;
        double var3 = Double.MAX_VALUE;
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof MinecartChest minecartChest2 && minecartChest2.isAlive()) {
                BlockPos pos = minecartChest2.blockPosition();
                String var9 = this.minecartKey(pos);
                if (!this.handledTargets.contains(var9) && !this.unsafeTargets.contains(var9)) {
                    if (this.isClaimedOrProtected(level, pos)) {
                        this.handledTargets.add(var9);
                        this.saveHandledTargets();
                    } else {
                        double var10 = this.horizontalDistanceSq(this.position, minecartChest2.position());
                        if (var10 < var3) {
                            var3 = var10;
                            minecartChest = minecartChest2;
                        }
                    }
                }
            }
        }
        return minecartChest;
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

    private void loadHandledTargets() {
        this.handledTargets.clear();
        this.loadTargetsFromFile(LOOTED_FILE);
        this.loadTargetsFromFile(ALT_LOOTED_FILE);
    }

    private void finishTargetLoot(LocalPlayer player) {
        this.markCurrentTargetHandled();
        this.restAfterTarget();
        if (player.containerMenu != player.inventoryMenu) {
            player.closeContainer();
        }
        if (this.notifyChat.getValue()) {
            ChatMessages.info(this.isRu() ? "Цель проверена." : "Target checked.");
        }
        if (this.autoDepositEc.getValue() && this.countWantedItemsInInventory() > this.wantedBeforeLoot) {
            this.state = State.REQUESTING_ENDER_CHEST;
            this.ecActionTime = System.currentTimeMillis();
            this.ecSlotWaitTicks = 4;
            if (this.notifyChat.getValue()) {
                ChatMessages.info(this.isRu() ? "Открываем Эндер-сундук (/ec)..." : "Opening ender chest (/ec)...");
            }
        } else {
            this.state = State.DESCENDING_TO_VOID;
            this.chargeTicks = packetsFor(this.position.y - this.voidY) + 2;
        }
    }

    private double horizontalDistanceSq(Vec3 vector, Vec3 vector2) {
        double var3 = vector2.x - vector.x;
        double var5 = vector2.z - vector.z;
        return var3 * var3 + var5 * var5;
    }

    private static void send(Vec3 vector) {
        SilentPackets.sendSilentPacket(new Pos(vector.x, vector.y, vector.z, false, false));
        SilentPackets.sendSilentPacket(ServerboundClientTickEndPacket.INSTANCE);
    }

    private String chestKey(BlockPos pos) {
        return "chest:" + pos.getX() + ":" + pos.getY() + ":" + pos.getZ();
    }

    private void markOtherDoubleChestHalf(ClientLevel level, BlockPos pos) {
        try {
            BlockState blockState = level.getBlockState(pos);
            if (blockState.hasProperty(ChestBlock.TYPE)) {
                ChestType chestType = blockState.getValue(ChestBlock.TYPE);
                if (chestType != ChestType.SINGLE && blockState.hasProperty(ChestBlock.FACING)) {
                    Direction direction = blockState.getValue(ChestBlock.FACING);
                    Direction direction2 = chestType == ChestType.LEFT ? direction.getClockWise() : direction.getCounterClockWise();
                    BlockPos pos2 = pos.relative(direction2);
                    this.handledTargets.add(this.chestKey(pos2));
                }
            }
        } catch (Exception failure) {
        }
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        this.setEnabled(false);
    }

    private void updateWaitingEnderChest(LocalPlayer player) {
        if (player.containerMenu instanceof ChestMenu chestMenu && chestMenu.containerId != this.enderMenuContainerId) {
            this.state = State.DEPOSITING_TO_EC;
            this.ecActionTime = System.currentTimeMillis();
            this.ecSlotWaitTicks = 2;
        } else {
            if (System.currentTimeMillis() - this.ecActionTime > 4000L) {
                if (player.containerMenu != player.inventoryMenu) {
                    player.closeContainer();
                }
                this.state = State.DESCENDING_TO_VOID;
                this.chargeTicks = packetsFor(this.position.y - this.voidY) + 2;
            }
        }
    }

    private boolean isPrivatText(String var1) {
        if (var1 != null && !var1.isBlank()) {
            String var2 = var1.toLowerCase(Locale.ROOT);
            return var2.contains("приват") || 
                var2.contains("запривач") || 
                var2.contains("private") || 
                var2.contains("замок") || 
                var2.contains("lock") || 
                var2.contains("регион") || 
                var2.contains("rg") || 
                var2.contains("владелец") || 
                var2.contains("участник") || 
                var2.contains("holyworld") || 
                var2.contains("reallyworld") || 
                var2.contains("до конца") || 
                var2.contains("сетка");
        } else {
            return false;
        }
    }

    private void saveHandledTargets() {
        try {
            Files.createDirectories(ALT_LOOTED_FILE.getParent());
            Files.write(ALT_LOOTED_FILE, this.handledTargets.stream().sorted().toList(), StandardCharsets.UTF_8);
        } catch (Exception failure) {
        }
    }

    static enum State {

        IDLE,
        STARTING_CLIP,
        EXPLORING,
        TRAVELING_TO_TARGET,
        ASCENDING_TO_TARGET,
        OPENING_TARGET,
        LOOTING_TARGET,
        REQUESTING_ENDER_CHEST,
        OPENING_ENDER_MENU,
        WAITING_ENDER_CHEST,
        DEPOSITING_TO_EC,
        DESCENDING_TO_VOID
    }

    static enum TargetType {

        MINECART, CHEST
    }
}
