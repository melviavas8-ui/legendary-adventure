package klodovka.klaifmvp.module.impl.pve;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Predicate;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.automation.AuctionLore;
import klodovka.klaifmvp.automation.AuctionPricing;
import klodovka.klaifmvp.automation.AutomationCoordinator;
import klodovka.klaifmvp.automation.AutomationCoordinator.RevocationReason;
import klodovka.klaifmvp.automation.AutomationModule;
import klodovka.klaifmvp.automation.AutomationPriority;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.automation.CombatTagTracker;
import klodovka.klaifmvp.automation.ServerIdentity;
import klodovka.klaifmvp.automation.loot.ChestApproach;
import klodovka.klaifmvp.automation.loot.ChestLoadState;
import klodovka.klaifmvp.automation.loot.ChestLoadState.Transfer;
import klodovka.klaifmvp.automation.loot.LootFilter;
import klodovka.klaifmvp.automation.loot.LootInventory;
import klodovka.klaifmvp.automation.loot.LootServerActions;
import klodovka.klaifmvp.automation.loot.LootServerText;
import klodovka.klaifmvp.automation.loot.LootSessionStats;
import klodovka.klaifmvp.automation.loot.LootSessionStats.Snapshot;
import klodovka.klaifmvp.automation.loot.LootStateMachine;
import klodovka.klaifmvp.automation.loot.LootTargetScheduler;
import klodovka.klaifmvp.automation.loot.LootTelegramLink;
import klodovka.klaifmvp.automation.loot.LootWorldScanner;
import klodovka.klaifmvp.automation.loot.LootWorldScanner.ChestObservation;
import klodovka.klaifmvp.automation.loot.LootWorldScanner.StorageChest;
import klodovka.klaifmvp.automation.loot.LootWorldScanner.StorageKind;
import klodovka.klaifmvp.automation.loot.WardenAggression;
import klodovka.klaifmvp.automation.navigation.NavigationPolicy;
import klodovka.klaifmvp.automation.navigation.NavigationService;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.event.Render3DEvent;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.DisconnectEvent;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldJoinEvent;
import klodovka.klaifmvp.event.input.KeyboardMovementEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.render.Render2DEvent;
import klodovka.klaifmvp.friend.FriendManager;
import klodovka.klaifmvp.inventory.ContainerInventory;
import klodovka.klaifmvp.inventory.InventoryClicks;
import klodovka.klaifmvp.inventory.ItemUseTransaction;
import klodovka.klaifmvp.module.ModuleEnableException;
import klodovka.klaifmvp.render.AccentColors.Colors;
import klodovka.klaifmvp.render.font.FontWeight;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.server.ServerAdapter;
import klodovka.klaifmvp.server.ServerAdapters;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ButtonSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.Setting;
import klodovka.klaifmvp.setting.StringSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gizmos.Gizmo;
import net.minecraft.gizmos.GizmoPrimitives;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.Gizmos.TemporaryCollection;
import net.minecraft.gizmos.SimpleGizmoCollector;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

public final class AutoWardenModule extends AutomationModule implements MinecraftAccess {

    public final StringSetting lootAnarchies;

    private long tick;

    private int targetAnarchy;

    private long phaseActionTick;

    private static final float ZONE_LINE_WIDTH = 1.4F;

    private final StringSetting sellSign;

    private static final int OPEN_RETRY_TICKS = 30;

    private long lastTargetRefreshTick;

    private volatile Vec3 lastWardenSignalPosition;

    private boolean navigationActive;

    private int phaseSubstep;

    private static final int COMMAND_SETTLE_TICKS = 80;

    private boolean pendingTransferToPlayer;

    private int configuredHomeAnarchy;

    private final ItemUseTransaction consumable;

    private ItemStack sellStack;

    private final NavigationService navigator;

    private int sellPagesScanned;

    private boolean resourcesHeld;

    private boolean deathRecoverPending;

    private final BooleanSetting needInvisibility;

    private final NumberSetting autoReconnectDelay;

    private long lastRespawnTick;

    private long lastLootOpenMillis;

    private final LootSessionStats stats;

    private ItemStack pendingLoot;

    private final ButtonSetting scoutNow;

    public final BooleanSetting needSpeed;

    private final ConcurrentLinkedQueue<ContainerUpdate> containerUpdates;

    private final BooleanSetting emptyHand;

    private int pendingLootSlot;

    private volatile long lastWardenSignalMillis;

    private final LootWorldScanner scanner;

    private volatile int lastWardenSignalEntity;

    private long bestAuctionPrice;

    private final NumberSetting sellMarkup;

    private long lastScoutTick;

    private List<Integer> configuredLootAnarchies;

    private final BooleanSetting avoidCrowded;

    private final Set<BlockPos> exhaustedStorage;

    public final StringSetting storageHome;

    public final ModeSetting lootPriority;

    private int chestLoot;

    private long lastContainerOpenTick;

    private long sellPrice;

    private final NumberSetting homeWaitThreshold;

    private boolean keepLootAnarchy;

    private final NumberSetting minFood;

    private long firstLootOpenMillis;

    private final NumberSetting homeScanRadius;

    private BlockPos storageCenter;

    public final StringSetting cityHome;

    private BlockPos cityCenter;

    private final NumberSetting teleportCooldown;

    private String lastAttacker;

    private final Set<String> reportedAttackers;

    private static final int ZONE_COLOR = -871038977;

    private BlockPos targetChest;

    private final BooleanSetting autoSell;

    private final ChestLoadState lootSession;

    private final NumberSetting fallbackSellPrice;

    private final StringSetting restockSign;

    private final NumberSetting minSpeed;

    private int depositedThisCycle;

    private final NumberSetting minLootPerCycle;

    private int sellStep;

    private int sellSourceSlot;

    private final ButtonSetting telegramConnect;

    private final BooleanSetting autoReporter;

    private final NumberSetting chestGrace;

    private BlockPos activeStorageChest;

    private long storageRetryUntil;

    private AbstractContainerMenu ownedContainer;

    private static final int INVENTORY_FULL_FREE_SLOTS = 2;

    public final BooleanSetting showStats;

    private int cycleLoot;

    private final NumberSetting minInvisibility;

    private final NumberSetting sellMaxPages;

    private LootTelegramLink telegram;

    private static final int ACTION_INTERVAL_TICKS = 4;

    private int currentAnarchy;

    private final BooleanSetting telegramNotifications;

    private ServerData reconnectServer;

    private long lastConsumeTick;

    private boolean wasDead;

    private final NumberSetting investPercent;

    private final LootStateMachine workflow;

    private boolean phaseActionStarted;

    private int patrolIndex;

    private klodovka.klaifmvp.automation.loot.LootStateMachine.Phase interruptedPhase;

    private long combatHoldUntilMillis;

    private final NumberSetting returnBuffer;

    private final LootTargetScheduler rotation;

    private int openAttempts;

    private final BooleanSetting needFood;

    private final BooleanSetting showZone;

    private long expectedChestOpenTick;

    private BlockPos pendingContainer;

    private final NumberSetting preOpenSeconds;

    private final BooleanSetting scoutCities;

    private final BooleanSetting fleeWarden;

    private ChestObservation targetObservation;

    private long reconnectAtMillis;

    private boolean reconnectAttempted;

    public final StringSetting homeAnarchy = this.register(new StringSetting("Home Anarchy", "0", 3));

    private final NumberSetting crowdPenalty;

    private final BooleanSetting autoReconnect;

    private final NumberSetting maxChestWait;

    private final NumberSetting crowdRadius;

    private LootServerActions contract;

    private boolean openContainer(LocalPlayer player, BlockPos pos) {
        if (mc.gameMode != null && 
            pos != null && 
            player.containerMenu == player.inventoryMenu && 
            player.inventoryMenu.getCarried()
            .isEmpty() && 
            !this.consumable.isActive()) {
            BlockHitResult blockHitResult = ChestApproach.visibleHit(mc.level, player, pos);
            if (blockHitResult == null) {
                return false;
            } else {
                Vec3 vector = blockHitResult.getLocation().subtract(player.getEyePosition());
                player.setYRot((float) Math.toDegrees(Math.atan2(vector.z, vector.x)) - 90.0F);
                player.setXRot((float) (-Math.toDegrees(Math.atan2(vector.y, vector.horizontalDistance()))));
                player.connection.send(new Rot(player.getYRot(), player.getXRot(), player.onGround(), player.horizontalCollision));
                this.pendingContainer = pos.immutable();
                mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, blockHitResult);
                player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                return true;
            }
        } else {
            return false;
        }
    }

    private Optional<String> configuredStorageHomeCommand() {
        String var1 = this.storageHome.getValue().trim();
        return this.contract.home(var1.isBlank() ? PveManagerModule.INSTANCE.resolvedHomeName() : var1);
    }

    private boolean inCombat() {
        return CombatTagTracker.INSTANCE.isActive() || System.currentTimeMillis() < this.combatHoldUntilMillis;
    }

    private void printScoutRecommendation() {
        if (this.configuredLootAnarchies.isEmpty()) {
            ChatMessages.error("Configure loot anarchies first");
        } else {
            long var1 = System.currentTimeMillis();
            int var3 = this.configuredLootAnarchies.stream()
                .max(Comparator.comparingDouble(var3x -> this.rotation.score(var3x, this.crowdPenalty.getValue(), var1)))
                .orElse(-1);
            ChatMessages.info(var3 < 0 ? "No Warden city is currently available" : "Recommended Warden city: anarchy " + var3);
            this.lastScoutTick = this.tick;
        }
    }

    private void failCurrentPhase(String var1) {
        if (this.workflow.phase() != klodovka.klaifmvp.automation.loot.LootStateMachine.Phase.GO_TO_STORAGE && 
            this.workflow.phase() != klodovka.klaifmvp.automation.loot.LootStateMachine.Phase.DEPOSIT_LOOT && 
            this.workflow.phase() != klodovka.klaifmvp.automation.loot.LootStateMachine.Phase.RESTOCK) {
            this.rotation.onFailedCycle(this.targetAnarchy);
            this.scanner.markFailed(this.targetChest, System.currentTimeMillis());
            this.cancelNavigation();
            this.closeOwnedContainer(mc.player);
            this.resetSellOperation();
            this.workflow.rotateAnarchy(this.tick);
            if (this.workflow.phase() != klodovka.klaifmvp.automation.loot.LootStateMachine.Phase.ENSURE_ANARCHY) {
                this.workflow.failSafe(var1, this.tick);
            }
            this.phaseChanged();
        } else {
            this.cancelNavigation();
            this.delayStorageRetry(var1);
        }
    }

    private LootTelegramLink ensureTelegram() {
        if (this.telegram == null) {
            this.telegram = new LootTelegramLink();
        }
        return this.telegram;
    }

    private void tickPatrol(LocalPlayer player, ClientLevel level) {
        long lastSeenAt = System.currentTimeMillis();
        var optional = this.scanner.selectBest(
            this.scanner.scanLootChests(
            level, 
            player, 
            64, 
            this.crowdRadius.getValue()
            .intValue(), 
            lastSeenAt), 
            player.position(), 
            this.chestSelectMaxWaitSeconds(), 
            this.avoidCrowded.getValue(), 
            this.crowdPenalty.getValue(), 
            lastSeenAt);
        if (optional.isPresent()) {
            this.selectChest((ChestObservation) optional.get());
            this.workflow.chestSelected(((ChestObservation) optional.get()).remainingSeconds(lastSeenAt), this.homeWaitThreshold.getValue()
                .intValue(), this.tick);
            this.phaseChanged();
        } else {
            if (!this.navigator.isPathing() || this.phaseActionElapsed(200L)) {
                BlockPos pos = this.cityCenter == null ? player.blockPosition() : this.cityCenter;
                int[][] matrix = new int[][] { { 24, 0 }, { 0, 24 }, { -24, 0 }, { 0, -24 }, { 16, 16 }, { -16, 16 }, { -16, -16 }, { 16, -16 } };
                int[] values = matrix[Math.floorMod(this.patrolIndex++, matrix.length)];
                this.pathTo(pos.offset(values[0], 0, values[1]), 3);
                this.startPhaseAction();
            }
        }
    }

    private void requestSafeStorage(String var1) {
        if (this.inCombat()) {
            this.interruptedPhase = klodovka.klaifmvp.automation.loot.LootStateMachine.Phase.GO_TO_STORAGE;
            this.workflow.dangerDetected(this.tick);
        } else {
            this.workflow.requestStorage(var1, this.tick);
        }
    }

    public boolean stocksSpeed() {
        return this.needSpeed.getValue();
    }

    private void tickSell(LocalPlayer player, ClientLevel level) {
        StorageChest storageChest = this.scanStorage(level)
            .stream()
            .filter(storageChest2 -> storageChest2.kind() == StorageKind.SELL)
            .findFirst()
            .orElse(null);
        if (storageChest == null) {
            this.completeCycle();
        } else if (this.sellStep == 0) {
            if (this.ensureStorageOpen(player, storageChest.position())) {
                AbstractContainerMenu abstractContainerMenu = this.currentForeignMenu(player);
                if (abstractContainerMenu != null && this.actionReady()) {
                    int first = ContainerInventory.findFirst(abstractContainerMenu, LootInventory::isValuable);
                    if (first < 0) {
                        this.closeOwnedContainer(player);
                        this.completeCycle();
                    } else {
                        this.sellStack = abstractContainerMenu.getSlot(first).getItem().copy();
                        ContainerInventory.quickMoveFirst(abstractContainerMenu, stack -> ItemStack.isSameItemSameComponents(stack, this.sellStack));
                        this.phaseActionTick = this.tick;
                        this.sellStep = 1;
                    }
                }
            }
        } else if (this.sellStep == 1) {
            this.closeOwnedContainer(player);
            this.sellSourceSlot = InventoryClicks.findPlayerMenuSlot(player, stack2 -> ItemStack.isSameItemSameComponents(stack2, this.sellStack));
            if (this.sellSourceSlot < 0) {
                this.resetSellOperation();
            } else {
                this.contract.auction()
                    .ifPresent(var2x -> this.contractAdapter()
                    .sendCommand(player, var2x + " " + itemQuery(this.sellStack)));
                this.phaseActionTick = this.tick;
                this.sellStep = 2;
            }
        } else if (this.sellStep == 2) {
            AbstractContainerMenu abstractContainerMenu2 = this.currentForeignMenu(player);
            if (abstractContainerMenu2 != null && this.actionReady()) {
                AuctionPricing.competitivePrice(abstractContainerMenu2, this.sellStack.getItem(), this.sellStack.getHoverName()
                    .getString(), this.sellStack.getCount())
                    .ifPresent(var1x -> this.bestAuctionPrice = this.bestAuctionPrice == 0L ? var1x : Math.min(this.bestAuctionPrice, var1x));
                this.sellPagesScanned++;
                if (this.sellPagesScanned < this.sellMaxPages.getValue().intValue()) {
                    int first2 = ContainerInventory.findFirst(abstractContainerMenu2, stack3 -> AuctionLore.containsAny(
                        stack3, 
                        "next page", 
                        "следующая страница", 
                        "вперед", 
                        "далее"));
                    if (first2 >= 0) {
                        InventoryClicks.clickSlot(first2, 0, ContainerInput.PICKUP);
                        this.phaseActionTick = this.tick;
                        return;
                    }
                }
                long var10 = this.bestAuctionPrice > 0L ? this.bestAuctionPrice : this.fallbackSellPrice.getValue().longValue();
                this.sellPrice = Math.max(1L, Math.round(var10 * (1.0 + this.sellMarkup.getValue() / 100.0)));
                this.closeOwnedContainer(player);
                this.selectSellStack(player);
                this.contract.sell(this.sellPrice).ifPresent(var2x -> this.contractAdapter().sendCommand(player, var2x));
                long var7 = Math.round(this.sellPrice * this.investPercent.getValue() / 100.0);
                this.contract.invest(var7).ifPresent(var2x -> this.contractAdapter().sendCommand(player, var2x));
                this.phaseActionTick = this.tick;
                this.sellStep = 3;
            }
        } else {
            if (this.phaseActionElapsed(40L)) {
                this.resetSellOperation();
            }
        }
    }

    private void rememberServer(Minecraft client) {
        ServerData reconnectServer = client == null ? null : client.getCurrentServer();
        if (reconnectServer != null && !reconnectServer.isLan() && !reconnectServer.isRealm()) {
            this.reconnectServer = reconnectServer;
        }
    }

    @Override
    protected void validatePveEnable() {
        ServerAdapter serverAdapter = ServerAdapters.current();
        this.contract = new LootServerActions(serverAdapter);
        if (!this.contract.supported()) {
            throw new ModuleEnableException("AutoWarden requires a FunTime server profile");
        } else {
            this.configuredHomeAnarchy = LootServerText.parseHomeAnarchy(this.homeAnarchy.getValue()).orElse(-1);
            this.configuredLootAnarchies = LootServerText.parseLootAnarchies(this.lootAnarchies.getValue(), this.configuredHomeAnarchy);
            if (this.configuredHomeAnarchy < 0 || this.configuredLootAnarchies.isEmpty()) {
                throw new ModuleEnableException("configure one home anarchy and at least one loot anarchy");
            } else if (!this.navigator.isAvailable()) {
                throw new ModuleEnableException("Baritone is unavailable");
            }
        }
    }

    private boolean canTeleport() {
        return !this.inCombat();
    }

    private void tickEnsureAnarchy(LocalPlayer player) {
        if (!this.phaseActionStarted) {
            if (this.canTeleport()) {
                if (!this.keepLootAnarchy || this.targetAnarchy < 0 || !this.configuredLootAnarchies.contains(this.targetAnarchy)) {
                    this.targetAnarchy = this.rotation.pickNext(this.configuredLootAnarchies, this.crowdPenalty.getValue(), System.currentTimeMillis());
                }
                this.keepLootAnarchy = false;
                if (this.targetAnarchy < 0) {
                    this.failCurrentPhase("No loot anarchy is available");
                } else {
                    this.stats.activeAnarchy(this.targetAnarchy);
                    if (this.currentAnarchy != this.targetAnarchy) {
                        this.contract.switchAnarchy(this.targetAnarchy).ifPresent(var2 -> this.contractAdapter().sendCommand(player, var2));
                    }
                    this.startPhaseAction();
                }
            }
        } else {
            if (this.anarchyArrived(this.targetAnarchy)) {
                this.workflow.anarchyReady(this.tick);
                this.phaseChanged();
            } else if (this.currentAnarchy >= 0 && 
                this.currentAnarchy != this.targetAnarchy && 
                this.phaseActionElapsed(this.commandSettleTicks()) && 
                this.canTeleport()) {
                this.contract.switchAnarchy(this.targetAnarchy).ifPresent(var2 -> this.contractAdapter().sendCommand(player, var2));
                this.phaseActionTick = this.tick;
            }
        }
    }

    private void retryLootLater(LocalPlayer player) {
        this.closeOwnedContainer(player);
        this.scanner.markFailed(this.targetChest, System.currentTimeMillis(), 5000L);
        this.workflow.continueSearching(this.tick);
        this.phaseChanged();
    }

    private Optional<String> configuredCityHomeCommand() {
        String var1 = this.cityHome.getValue().trim();
        if (var1.isBlank()) {
            var1 = PveManagerModule.INSTANCE.resolvedHomeName();
        }
        if (var1.isBlank()) {
            var1 = "warden";
        }
        return this.contract.home(var1);
    }

    public Snapshot getStats() {
        return this.stats.snapshot(System.currentTimeMillis());
    }

    private List<StorageChest> scanStorage(ClientLevel level) {
        BlockPos pos = this.storageCenter == null ? mc.player.blockPosition() : this.storageCenter;
        return this.scanner.scanStorage(
            level, 
            pos, 
            this.homeScanRadius.getValue()
            .intValue(), 
            this.restockSign.getValue(), 
            this.sellSign.getValue());
    }

    private boolean waitForTransfer(LocalPlayer player, AbstractContainerMenu abstractContainerMenu, long var3) {
        if (!this.lootSession.pending()) {
            return false;
        } else {
            ItemStack item = abstractContainerMenu.getSlot(this.pendingLootSlot).getItem();
            int var6 = ItemStack.isSameItemSameComponents(item, this.pendingLoot) ? item.getCount() : 0;
            int var7 = this.pendingTransferToPlayer ? LootInventory.matchingCount(player, this.pendingLoot) : LootInventory.matchingContainerCount(abstractContainerMenu, this.pendingLoot);
            Transfer transfer = this.lootSession.settle(var6, var7, var3, this.lootSettleMillis(player));
            if (transfer == Transfer.WAITING) {
                return true;
            } else {
                if (transfer == Transfer.MOVED) {
                    if (this.workflow.phase() == klodovka.klaifmvp.automation.loot.LootStateMachine.Phase.OPEN_AND_LOOT) {
                        this.cycleLoot++;
                        this.chestLoot++;
                    } else if (this.workflow.phase() == klodovka.klaifmvp.automation.loot.LootStateMachine.Phase.DEPOSIT_LOOT) {
                        this.depositedThisCycle++;
                    }
                } else if (this.lootSession.failures() >= 3) {
                    if (this.workflow.phase() == klodovka.klaifmvp.automation.loot.LootStateMachine.Phase.OPEN_AND_LOOT) {
                        this.retryLootLater(player);
                    } else {
                        if (this.activeStorageChest != null) {
                            this.exhaustedStorage.add(this.activeStorageChest);
                        }
                        this.closeOwnedContainer(player);
                    }
                    return true;
                }
                return false;
            }
        }
    }

    private boolean dangerNearby(LocalPlayer player, ClientLevel level) {
        var optional = this.nearestDanger(player, level);
        if (optional.isPresent()) {
            this.combatHoldUntilMillis = Math.max(this.combatHoldUntilMillis, System.currentTimeMillis() + 10000L);
            return true;
        } else {
            return this.workflow.phase() == klodovka.klaifmvp.automation.loot.LootStateMachine.Phase.PVP_HIDE && this.inCombat();
        }
    }

    public boolean managesHotbar() {
        return this.workflow.phase() != klodovka.klaifmvp.automation.loot.LootStateMachine.Phase.IDLE;
    }

    private long lootSettleMillis(LocalPlayer player) {
        PlayerInfo playerInfo = player.connection.getPlayerInfo(player.getUUID());
        int var3 = playerInfo == null ? 150 : playerInfo.getLatency();
        return Math.clamp(var3 * 2L + 100L, 200L, 1000L);
    }

    private long commandSettleTicks() {
        return Math.max(80, Math.round(this.teleportCooldown.getValue().floatValue() * 20.0F));
    }

    private static String itemQuery(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
    }

    @Subscribe
    public void onWorldJoin(WorldJoinEvent event) {
        this.lootSession.reset();
        this.containerUpdates.clear();
        this.pendingLoot = ItemStack.EMPTY;
        this.pendingLootSlot = -1;
        this.reconnectAtMillis = 0L;
        this.reconnectAttempted = false;
        if (this.isEnabled()) {
            this.currentAnarchy = -1;
            this.scanner.clearWorld();
            this.pendingContainer = null;
            this.ownedContainer = null;
            this.lastWardenSignalMillis = 0L;
            this.combatHoldUntilMillis = 0L;
            if (this.ensureResources()) {
                this.navigator.begin(PveManagerModule.INSTANCE.configureNavigation(NavigationPolicy.walking()));
                this.navigationActive = true;
                switch(this.workflow.phase()) {
                    case ENSURE_ANARCHY:
                        break;
                    case HOME_TO_WARDEN_CITY:
                    case HOME_WAIT:
                    case RETURN_TO_CITY:
                    case GO_TO_STORAGE:
                        this.phaseActionStarted = false;
                        this.phaseSubstep = 0;
                        break;
                    case SEARCH_CHEST:
                    case PATROL_CITY:
                    case MOVE_TO_CHEST:
                    case OPEN_AND_LOOT:
                    case PVP_HIDE:
                        if (!this.deathRecoverPending && !this.wasDead) {
                            this.workflow.returnToCityHome(this.tick);
                            this.phaseChanged();
                        }
                        break;
                    default:
                        if (!this.deathRecoverPending && !this.wasDead) {
                            this.workflow.failSafe("Connection restored", this.tick);
                            this.phaseChanged();
                        }
                }
            }
        }
    }

    private boolean isFarming() {
        return switch(this.workflow.phase()) {
            case HOME_TO_WARDEN_CITY, SEARCH_CHEST, PATROL_CITY, MOVE_TO_CHEST, OPEN_AND_LOOT ->
                true;
            default ->
                false;
        };
    }

    private ServerAdapter contractAdapter() {
        return ServerAdapters.current();
    }

    private AbstractContainerMenu currentForeignMenu(LocalPlayer player) {
        if (player == null || !(player.containerMenu instanceof ChestMenu)) {
            return null;
        } else if (this.ownedContainer == player.containerMenu) {
            return this.ownedContainer;
        } else if (this.pendingContainer == null && 
            (this.workflow.phase() != klodovka.klaifmvp.automation.loot.LootStateMachine.Phase.SELL_ITEMS || 
            this.sellStep != 2)) {
            return null;
        } else {
            this.ownedContainer = player.containerMenu;
            this.lootSession.open(player.containerMenu.containerId, System.currentTimeMillis());
            this.pendingLoot = ItemStack.EMPTY;
            this.pendingLootSlot = -1;
            this.pendingContainer = null;
            return this.ownedContainer;
        }
    }

    private void phaseChanged() {
        this.cancelNavigation();
        if (this.workflow.phase() != klodovka.klaifmvp.automation.loot.LootStateMachine.Phase.MOVE_TO_CHEST || 
            !Objects.equals(this.pendingContainer, this.targetChest)) {
            this.pendingContainer = null;
        }
        this.phaseActionStarted = false;
        this.phaseSubstep = 0;
        this.phaseActionTick = this.tick;
        this.lastContainerOpenTick = -4611686018427387904L;
        this.activeStorageChest = null;
        this.openAttempts = 0;
        this.firstLootOpenMillis = this.lastLootOpenMillis = 0L;
        this.lastTargetRefreshTick = -1L;
        this.exhaustedStorage.clear();
        this.expectedChestOpenTick = this.tick + (this.targetObservation == null ? 0L : this.targetObservation.remainingSeconds(System.currentTimeMillis()) * 20L);
        this.stats.phase(this.workflow.phase(), this.workflow.lastReason());
    }

    private void recordCycleComplete() {
        this.stats.cycleComplete();
        this.notifyTelegram("AutoWarden cycle complete: " + this.stats.snapshot(System.currentTimeMillis()).widgetData());
        this.scanner.clearLootedCycle();
        this.cycleLoot = 0;
        this.depositedThisCycle = 0;
    }

    public klodovka.klaifmvp.automation.loot.LootStateMachine.Phase getPhase() {
        return this.workflow.phase();
    }

    private void completeCycle() {
        this.workflow.sellFinished(this.tick);
        this.recordCycleComplete();
        this.phaseChanged();
    }

    private void connectTelegram() {
        this.ensureTelegram()
            .reloadAndVerify()
            .thenAccept(linkStatus -> Minecraft.getInstance()
            .execute(() -> ChatMessages.info("Telegram: " + linkStatus.name()
            .toLowerCase(Locale.ROOT))));
    }

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPhase() == klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase.PRE) {
            if (event.getPacket() instanceof ClientboundContainerSetContentPacket clientboundContainerSetContentPacket) {
                this.enqueueContainerUpdate(clientboundContainerSetContentPacket.containerId(), true);
            } else if (event.getPacket() instanceof ClientboundContainerSetSlotPacket clientboundContainerSetSlotPacket) {
                this.enqueueContainerUpdate(clientboundContainerSetSlotPacket.getContainerId(), false);
            } else {
                if (event.getPacket() instanceof ClientboundSoundPacket clientboundSoundPacket && 
                    WardenAggression.isAggressionSound(clientboundSoundPacket.getSound()
                    .value()
                    .location()
                    .getPath())) {
                    this.lastWardenSignalPosition = new Vec3(clientboundSoundPacket.getX(), clientboundSoundPacket.getY(), clientboundSoundPacket.getZ());
                    this.lastWardenSignalEntity = -1;
                    this.lastWardenSignalMillis = System.currentTimeMillis();
                } else if (event.getPacket() instanceof ClientboundSoundEntityPacket clientboundSoundEntityPacket && 
                    WardenAggression.isAggressionSound(clientboundSoundEntityPacket.getSound()
                    .value()
                    .location()
                    .getPath())) {
                    this.lastWardenSignalPosition = null;
                    this.lastWardenSignalEntity = clientboundSoundEntityPacket.getId();
                    this.lastWardenSignalMillis = System.currentTimeMillis();
                }
                if (event.getPacket() instanceof ClientboundSystemChatPacket clientboundSystemChatPacket) {
                    String string = clientboundSystemChatPacket.content().getString();
                    LootServerText.parseCombatHoldMillis(string).ifPresent(var1x -> {
                        this.combatHoldUntilMillis = Math.max(this.combatHoldUntilMillis, System.currentTimeMillis() + var1x);
                        CombatTagTracker.INSTANCE.markCombatFor(var1x);
                    });
                    LootServerText.parseAttacker(string).ifPresent(lastAttacker -> this.lastAttacker = lastAttacker);
                    LootServerText.parseAnarchy(string).ifPresent(currentAnarchy -> this.currentAnarchy = currentAnarchy);
                    if (LootServerText.indicatesFullAnarchy(string) && this.targetAnarchy >= 0) {
                        this.rotation.avoidFor(this.targetAnarchy, 120000L, System.currentTimeMillis());
                        this.workflow.rotateAnarchy(this.tick);
                        this.phaseChanged();
                    }
                }
            }
        }
    }

    private void updateCurrentAnarchy() {
        OptionalInt optionalInt = OptionalInt.empty();
        if (mc.level != null) {
            Scoreboard scoreboard = mc.level.getScoreboard();
            Objective displayObjective = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
            if (displayObjective != null) {
                optionalInt = LootServerText.parseAnarchy(displayObjective.getDisplayName().getString());
                if (optionalInt.isEmpty()) {
                    for (PlayerScoreEntry playerScoreEntry : scoreboard.listPlayerScores(displayObjective)) {
                        if (!playerScoreEntry.isHidden()) {
                            Object var6 = playerScoreEntry.display() == null ? Component.literal(playerScoreEntry.owner()) : playerScoreEntry.display();
                            optionalInt = LootServerText.parseAnarchy(PlayerTeam.formatNameForTeam(scoreboard.getPlayersTeam(playerScoreEntry.owner()), (Component) var6)
                                .getString());
                            if (optionalInt.isPresent()) {
                                break;
                            }
                        }
                    }
                }
            }
        }
        if (optionalInt.isEmpty()) {
            optionalInt = LootServerText.parseAnarchy(ServerIdentity.tabHeader(mc));
        }
        optionalInt.ifPresent(currentAnarchy -> this.currentAnarchy = currentAnarchy);
    }

    private void enqueueContainerUpdate(int id, boolean full) {
        if (this.containerUpdates.size() >= 256) {
            this.containerUpdates.poll();
        }
        this.containerUpdates.offer(new ContainerUpdate(id, full, System.currentTimeMillis()));
    }

    private void tickHomeToCity(LocalPlayer player) {
        if (this.suppliesMissing(player)) {
            this.workflow.requestStorage("Supplies are below the configured minimum", this.tick);
            this.phaseChanged();
        } else if (!this.phaseActionStarted) {
            if (this.canTeleport()) {
                if (this.currentAnarchy >= 0 && this.targetAnarchy >= 0 && this.currentAnarchy != this.targetAnarchy) {
                    this.contract.switchAnarchy(this.targetAnarchy).ifPresent(var2 -> this.contractAdapter().sendCommand(player, var2));
                    this.phaseSubstep = 0;
                } else {
                    this.configuredCityHomeCommand().ifPresent(var2 -> this.contractAdapter().sendCommand(player, var2));
                    this.phaseSubstep = 1;
                }
                this.startPhaseAction();
            }
        } else if (this.phaseSubstep == 0 && this.anarchyArrived(this.targetAnarchy) && this.canTeleport()) {
            this.configuredCityHomeCommand().ifPresent(var2 -> this.contractAdapter().sendCommand(player, var2));
            this.phaseSubstep = 1;
            this.phaseActionTick = this.tick;
        } else {
            if (this.phaseSubstep == 1 && this.phaseActionElapsed(this.commandSettleTicks())) {
                this.cityCenter = player.blockPosition();
                this.deathRecoverPending = false;
                this.workflow.cityReady(this.tick);
                this.phaseChanged();
            }
        }
    }

    private void cleanupRuntime(boolean var1) {
        this.consumable.cancel(mc, mc.player);
        this.endNavigation();
        this.closeOwnedContainer(mc.player);
        this.resourcesHeld = false;
        this.workflow.reset(this.tick);
        this.scanner.clearWorld();
        this.resetSellOperation();
        if (var1 && this.telegram != null) {
            this.telegram.close();
            this.telegram = null;
        }
    }

    private void updateSupplies(LocalPlayer player) {
        this.stats.supplies(LootInventory.countInvisibility(player), LootInventory.countFood(player), LootInventory.countSpeed(player));
    }

    private void keepSafeHand(LocalPlayer player) {
        if (!player.isUsingItem() && this.currentForeignMenu(player) == null) {
            int selectedSlot = player.getInventory().getSelectedSlot();
            if (!player.getMainHandItem().isEmpty()) {
                int emptyHotbarSlot = LootInventory.findEmptyHotbarSlot(player, selectedSlot);
                if (emptyHotbarSlot >= 0) {
                    player.getInventory().setSelectedSlot(emptyHotbarSlot);
                }
            }
        }
    }

    private Optional<Vec3> nearestDanger(LocalPlayer player, ClientLevel level) {
        ArrayList<Vec3> vectors = new ArrayList();
        if (this.fleeWarden.getValue()) {
            for (Warden warden : level.getEntitiesOfClass(Warden.class, player.getBoundingBox().inflate(32.0))) {
                Vec3 vector = player.position().subtract(warden.position());
                double var7 = Math.toDegrees(Math.atan2(vector.z, vector.x)) - 90.0;
                Vec3 vector2 = this.lastWardenSignalPosition;
                boolean var10 = this.lastWardenSignalEntity == warden.getId() || 
                    vector2 != null && 
                    vector2.distanceToSqr(warden.position()) < 64.0;
                if (var10 && 
                    WardenAggression.isAggressive(System.currentTimeMillis() - this.lastWardenSignalMillis, vector.lengthSqr(), Mth.wrapDegrees(var7 - warden.yBodyRot), warden.getDeltaMovement()
                    .dot(vector.normalize()))) {
                    vectors.add(warden.position());
                }
            }
        }
        for (Player player2 : level.players()) {
            if (player2 != player && 
                player2.isAlive() && 
                !player2.isCreative() && 
                !player2.isSpectator() && 
                !FriendManager.INSTANCE.isFriend(player2.getGameProfile()
                .name())) {
                double var13 = player.hasEffect(MobEffects.GLOWING) ? 32.0 : 16.0;
                if ((player.hasEffect(MobEffects.GLOWING) || 
                    CombatTagTracker.INSTANCE.isActive()) && 
                    player.distanceToSqr(player2) <= var13 * var13) {
                    vectors.add(player2.position());
                }
            }
        }
        return vectors.stream().min(Comparator.comparingDouble(player.position()::distanceToSqr));
    }

    private void refreshSelectedChest() {
        if (this.targetChest != null && mc.level != null && this.lastTargetRefreshTick != this.tick) {
            this.lastTargetRefreshTick = this.tick;
            this.targetObservation = this.scanner.refreshTarget(mc.level, this.targetChest, System.currentTimeMillis()).orElse(null);
        }
    }

    private void pathTo(BlockPos pos, int var2) {
        if (!this.navigationActive) {
            this.navigator.begin(PveManagerModule.INSTANCE.configureNavigation(NavigationPolicy.walking()));
            this.navigationActive = true;
        }
        this.navigator.pathTo(pos, var2);
    }

    public AutoWardenModule() {
        super("AutoWarden", "Automates Warden-city chest routes, storage, supplies and selling", -1, AutomationPriority.BOT, AutomationResource.MOVEMENT, AutomationResource.ROTATION, AutomationResource.INVENTORY, AutomationResource.SCREEN, AutomationResource.CHAT, AutomationResource.NAVIGATION);
        this.storageHome = this.register(new StringSetting("Storage Home", "", 32));
        this.cityHome = this.register(new StringSetting("City Home", "warden", 32));
        this.lootAnarchies = this.register(new StringSetting("Loot Anarchies", "", 64));
        this.lootPriority = this.register(new ModeSetting("Loot Priority", "Low", "Low", "Medium", "High"));
        this.maxChestWait = internal(new NumberSetting("Max Chest Wait", 600.0, 0.0, 7200.0, 5.0, " s"));
        this.minLootPerCycle = internal(new NumberSetting("Min Loot", 8.0, 1.0, 36.0, 1.0, " items"));
        this.homeWaitThreshold = internal(new NumberSetting("Home Wait Threshold", 3600.0, 0.0, 3600.0, 10.0, " s"));
        this.returnBuffer = internal(new NumberSetting("Return Buffer", 12.0, 1.0, 120.0, 1.0, " s"));
        this.preOpenSeconds = internal(new NumberSetting("Before Opening", 0.0, 0.0, 20.0, 1.0, " s"));
        this.chestGrace = internal(new NumberSetting("Chest Open Delay", 1.0, 0.0, 10.0, 0.5, " s"));
        this.teleportCooldown = internal(new NumberSetting("Teleport Cooldown", 8.0, 1.0, 30.0, 1.0, " s"));
        this.needInvisibility = internal(new BooleanSetting("Require Invisibility", true));
        this.needFood = internal(new BooleanSetting("Require Food", true));
        this.needSpeed = this.register(new BooleanSetting("Require Speed", false));
        this.minInvisibility = internal(new NumberSetting(
            "Min Invisibility", 
            1.0, 
            0.0, 
            64.0, 
            1.0, 
            "").visibleWhen(this.needInvisibility::getValue));
        this.minFood = internal(new NumberSetting("Min Food", 3.0, 0.0, 256.0, 1.0, "").visibleWhen(this.needFood::getValue));
        this.minSpeed = internal(new NumberSetting("Min Speed", 1.0, 0.0, 64.0, 1.0, "").visibleWhen(this.needSpeed::getValue));
        this.homeScanRadius = internal(new NumberSetting("Home Scan Radius", 24.0, 4.0, 48.0, 1.0, " blocks"));
        this.restockSign = internal(new StringSetting("Restock Sign", "", 64));
        this.avoidCrowded = internal(new BooleanSetting("Avoid Crowded Chests", true));
        this.crowdRadius = internal(new NumberSetting("Crowd Radius", 12.0, 0.0, 64.0, 1.0, " blocks"));
        this.crowdPenalty = internal(new NumberSetting("Crowd Penalty", 20.0, 0.0, 500.0, 1.0, ""));
        this.fleeWarden = internal(new BooleanSetting("Flee From Warden", true));
        this.emptyHand = internal(new BooleanSetting("Keep Hand Empty", false));
        this.autoReconnect = internal(new BooleanSetting("Auto Reconnect", true));
        this.autoReconnectDelay = internal(new NumberSetting(
            "Reconnect Delay", 
            5.0, 
            1.0, 
            120.0, 
            1.0, 
            " s").visibleWhen(this.autoReconnect::getValue));
        this.autoReporter = internal(new BooleanSetting("Auto Reporter", false));
        this.scoutCities = internal(new BooleanSetting("Scout Warden Cities", false));
        this.scoutNow = internal(new ButtonSetting("Scout Now", "Scout", this::printScoutRecommendation).visibleWhen(this.scoutCities::getValue));
        this.telegramNotifications = internal(new BooleanSetting("Telegram Notifications", false));
        this.telegramConnect = internal(new ButtonSetting("Connect Telegram", "Connect", this::connectTelegram).visibleWhen(this.telegramNotifications::getValue));
        this.autoSell = internal(new BooleanSetting("Auto Sell", false));
        this.sellSign = internal(new StringSetting("Sell Sign", "продажа", 64).visibleWhen(this.autoSell::getValue));
        this.sellMarkup = internal(new NumberSetting("Sell Markup", 0.0, -50.0, 200.0, 1.0, "%").visibleWhen(this.autoSell::getValue));
        this.fallbackSellPrice = internal(new NumberSetting(
            "Fallback Sell Price", 
            1000.0, 
            1.0, 
            1.0E8, 
            100.0, 
            "").visibleWhen(this.autoSell::getValue));
        this.investPercent = internal(new NumberSetting(
            "Invest Into Clan", 
            100.0, 
            0.0, 
            100.0, 
            1.0, 
            "%").visibleWhen(this.autoSell::getValue));
        this.sellMaxPages = internal(new NumberSetting("Pages To Parse", 3.0, 1.0, 10.0, 1.0, "").visibleWhen(this.autoSell::getValue));
        this.showZone = internal(new BooleanSetting("Show Warden Zone", false));
        this.showStats = this.register(new BooleanSetting("Show Statistics", true));
        this.workflow = new LootStateMachine();
        this.rotation = new LootTargetScheduler();
        this.stats = new LootSessionStats();
        this.scanner = new LootWorldScanner();
        this.lootSession = new ChestLoadState();
        this.containerUpdates = new ConcurrentLinkedQueue<>();
        this.consumable = new ItemUseTransaction();
        this.navigator = NavigationService.INSTANCE;
        this.reportedAttackers = new HashSet<>();
        this.exhaustedStorage = new HashSet<>();
        this.configuredLootAnarchies = List.of();
        this.configuredHomeAnarchy = -1;
        this.currentAnarchy = -1;
        this.targetAnarchy = -1;
        this.sellSourceSlot = -1;
        this.sellStack = ItemStack.EMPTY;
        this.lastWardenSignalEntity = -1;
        this.pendingLoot = ItemStack.EMPTY;
        this.pendingLootSlot = -1;
        this.lastTargetRefreshTick = -1L;
    }

    private void finishDeposit(LocalPlayer player) {
        this.closeOwnedContainer(player);
        this.stats.stored(this.depositedThisCycle);
        this.rotation.onDeposited(this.targetAnarchy, this.depositedThisCycle);
        boolean var2 = this.suppliesMissing(player);
        this.workflow.depositFinished(var2, this.autoSell.getValue(), this.tick);
        if (!var2 && !this.autoSell.getValue()) {
            this.recordCycleComplete();
        }
        this.phaseChanged();
    }

    @Subscribe
    public void onInput(KeyboardMovementEvent event) {
        if (this.consumable.isActive() || this.currentForeignMenu(mc.player) != null) {
            event.clearMovement(false, true);
        }
    }

    private void tickReturnToCity(LocalPlayer player) {
        if (!this.phaseActionStarted) {
            if (this.canTeleport()) {
                this.contract.switchAnarchy(this.targetAnarchy).ifPresent(var2 -> this.contractAdapter().sendCommand(player, var2));
                this.startPhaseAction();
            }
        } else if (this.phaseSubstep == 0 && this.anarchyArrived(this.targetAnarchy) && this.canTeleport()) {
            this.configuredCityHomeCommand().ifPresent(var2 -> this.contractAdapter().sendCommand(player, var2));
            this.phaseSubstep = 1;
            this.phaseActionTick = this.tick;
        } else {
            if (this.phaseSubstep == 1 && this.phaseActionElapsed(this.commandSettleTicks())) {
                this.workflow.move(klodovka.klaifmvp.automation.loot.LootStateMachine.Phase.MOVE_TO_CHEST, "Returned for chest opening", this.tick);
                this.phaseChanged();
            }
        }
    }

    @Override
    protected void onPveDisable() {
        this.cleanupRuntime(true);
    }

    private void beginDeathRecovery(LocalPlayer player) {
        this.deathRecoverPending = false;
        boolean var2 = player != null && this.suppliesMissing(player);
        boolean keepLootAnarchy = this.targetAnarchy >= 0 && this.configuredLootAnarchies.contains(this.targetAnarchy);
        this.keepLootAnarchy = keepLootAnarchy;
        this.workflow.recoverFromDeath(var2, keepLootAnarchy, this.tick);
        this.phaseChanged();
    }

    @Subscribe
    public void onRender2D(Render2DEvent event) {
        if (this.showStats.getValue()) {
            Snapshot snapshot = this.stats.snapshot(System.currentTimeMillis());
            float x = 12.0F;
            float y = 92.0F;
            for (Entry entry : snapshot.widgetData().entrySet()) {
                GuiRenderer.text(x, y, 10.0F, (String) entry.getKey() + ": " + (String) entry.getValue())
                    .style(FontWeight.MEDIUM)
                    .color(Colors.TEXT_TEXT)
                    .outline(-1342177280, 0.7F)
                    .draw();
                y += 12.0F;
            }
        }
    }

    private boolean ensureStorageOpen(LocalPlayer player, BlockPos activeStorageChest) {
        AbstractContainerMenu abstractContainerMenu = this.currentForeignMenu(player);
        if (abstractContainerMenu != null && activeStorageChest.equals(this.activeStorageChest)) {
            long var6 = System.currentTimeMillis();
            if (this.lootSession.loadTimedOut(var6)) {
                this.exhaustedStorage.add(activeStorageChest);
                this.closeOwnedContainer(player);
                return false;
            } else {
                return this.lootSession.ready(var6);
            }
        } else if (player.containerMenu != player.inventoryMenu && abstractContainerMenu == null) {
            return false;
        } else if (ChestApproach.visibleHit(mc.level, player, activeStorageChest) == null) {
            if (!this.navigator.isPathing()) {
                BlockPos pos = ChestApproach.standPosition(mc.level, player, activeStorageChest);
                if (pos != null) {
                    this.pathTo(pos, 0);
                }
            }
            return false;
        } else {
            this.cancelNavigation();
            if (this.tick - this.lastContainerOpenTick < 30L) {
                return false;
            } else {
                this.activeStorageChest = activeStorageChest;
                this.lastContainerOpenTick = this.tick;
                this.openContainer(player, activeStorageChest);
                return false;
            }
        }
    }

    private void closeOwnedContainer(LocalPlayer player) {
        if (player != null && this.currentForeignMenu(player) != null) {
            player.closeContainer();
        }
        this.activeStorageChest = null;
        this.pendingContainer = null;
        this.ownedContainer = null;
        this.lootSession.reset();
        this.pendingLoot = ItemStack.EMPTY;
        this.pendingLootSlot = -1;
        this.containerUpdates.clear();
    }

    private void tickHide(LocalPlayer player, ClientLevel level) {
        var optional = this.nearestDanger(player, level);
        if (!optional.isEmpty()) {
            if (!this.navigator.isPathing() || this.phaseActionElapsed(100L)) {
                ArrayList<Vec3> vectors = new ArrayList();
                vectors.add((Vec3) optional.get());
                for (Warden warden : level.getEntitiesOfClass(Warden.class, player.getBoundingBox().inflate(48.0))) {
                    vectors.add(warden.position());
                }
                for (Player player2 : level.players()) {
                    if (player2 != player && 
                        player2.isAlive() && 
                        !player2.isSpectator() && 
                        !FriendManager.INSTANCE.isFriend(player2.getGameProfile()
                        .name())) {
                        vectors.add(player2.position());
                    }
                }
                BlockPos pos = ChestApproach.escapePosition(level, player, vectors);
                if (pos != null) {
                    this.pathTo(pos, 1);
                }
                this.startPhaseAction();
            }
        }
    }

    private void tickOpenAndLoot(LocalPlayer player) {
        long firstLootOpenMillis = System.currentTimeMillis();
        AbstractContainerMenu abstractContainerMenu = this.currentForeignMenu(player);
        if (abstractContainerMenu == null) {
            this.refreshSelectedChest();
            if (this.targetObservation != null && this.targetObservation.canOpen(firstLootOpenMillis)) {
                long var12 = Math.clamp(this.lootSettleMillis(player), 250L, 750L);
                if (firstLootOpenMillis - this.lastLootOpenMillis >= var12) {
                    if (this.firstLootOpenMillis != 0L && firstLootOpenMillis - this.firstLootOpenMillis >= 8000L) {
                        this.retryLootLater(player);
                    } else if (ChestApproach.visibleHit(mc.level, player, this.targetChest) == null) {
                        this.workflow.move(klodovka.klaifmvp.automation.loot.LootStateMachine.Phase.MOVE_TO_CHEST, "Repositioning to open chest", this.tick);
                        this.phaseChanged();
                    } else {
                        if (this.openContainer(player, this.targetChest)) {
                            if (this.firstLootOpenMillis == 0L) {
                                this.firstLootOpenMillis = firstLootOpenMillis;
                            }
                            this.lastLootOpenMillis = firstLootOpenMillis;
                        }
                    }
                }
            } else {
                this.firstLootOpenMillis = 0L;
                this.openAttempts = 0;
                if (this.tick % 20L == 0L) {
                    var optional = this.scanner.selectBest(
                        this.scanner.scanLootChests(
                        mc.level, 
                        player, 
                        64, 
                        12, 
                        firstLootOpenMillis), 
                        player.position(), 
                        this.chestSelectMaxWaitSeconds(), 
                        true, 
                        20.0, 
                        firstLootOpenMillis);
                    if (optional.isPresent() && 
                        !((ChestObservation) optional.get()).position()
                        .equals(this.targetChest) && 
                        (((ChestObservation) optional.get()).canOpen(firstLootOpenMillis) || 
                        this.targetObservation == null || 
                        ((ChestObservation) optional.get()).remainingSeconds(firstLootOpenMillis) + 8 < this.targetObservation.remainingSeconds(firstLootOpenMillis))) {
                        this.selectChest((ChestObservation) optional.get());
                        this.workflow.move(klodovka.klaifmvp.automation.loot.LootStateMachine.Phase.MOVE_TO_CHEST, "A better chest is available", this.tick);
                        this.phaseChanged();
                    }
                }
            }
        } else if (!this.lootSession.ready(firstLootOpenMillis)) {
            if (this.lootSession.loadTimedOut(firstLootOpenMillis)) {
                this.retryLootLater(player);
            }
        } else if (abstractContainerMenu.getCarried().isEmpty()) {
            if (!this.waitForTransfer(player, abstractContainerMenu, firstLootOpenMillis)) {
                Predicate<ItemStack> predicate = stack -> LootInventory.isLoot(stack, this.lootPriority.getValue());
                int pendingLootSlot = LootInventory.transferableLootSlot(abstractContainerMenu, predicate);
                if (pendingLootSlot >= 0) {
                    this.beginTransfer(player, abstractContainerMenu, pendingLootSlot, true, firstLootOpenMillis);
                } else {
                    boolean var7 = ContainerInventory.findFirst(abstractContainerMenu, predicate) >= 0;
                    if (var7) {
                        this.closeOwnedContainer(player);
                        this.requestSafeStorage("Inventory has no room for remaining chest loot");
                        this.phaseChanged();
                    } else if (this.lootSession.drained(false, firstLootOpenMillis)) {
                        this.closeOwnedContainer(player);
                        this.scanner.markLooted(this.targetChest);
                        if (this.chestLoot > 0) {
                            this.stats.chestLooted(this.chestLoot);
                            this.rotation.onChestLooted(this.targetAnarchy);
                            this.notifyTelegram("Looted chest on anarchy " + this.targetAnarchy + ": " + this.chestLoot + " stacks");
                        }
                        int var8 = 36 - LootInventory.freeSlots(player);
                        int var9 = LootFilter.inventoryLimit(this.minLootPerCycle.getValue().intValue(), this.lootPriority.getValue());
                        boolean var10 = this.cycleLoot >= var9 && 
                            !this.inCombat() || 
                            var8 >= LootFilter.inventoryLimit(20, this.lootPriority.getValue()) || 
                            LootInventory.freeSlots(player) <= 2 || 
                            this.suppliesMissing(player);
                        if (var10) {
                            this.requestSafeStorage("Loot or supplies require storage");
                        } else {
                            this.workflow.continueSearching(this.tick);
                        }
                        this.phaseChanged();
                    }
                }
            }
        }
    }

    private boolean suppliesMissing(LocalPlayer player) {
        if (this.isOnLootAnarchy()) {
            MobEffectInstance effect = player.getEffect(MobEffects.INVISIBILITY);
            MobEffectInstance effect2 = player.getEffect(MobEffects.SPEED);
            return this.needInvisibility.getValue() && 
                this.minInvisibility.getValue() > 0.0 && 
                LootInventory.countInvisibility(player) == 0 && 
                !player.hasEffect(MobEffects.GLOWING) && 
                (effect == null || 
                effect.getDuration() < 400) || 
                this.needFood.getValue() && 
                this.minFood.getValue() > 0.0 && 
                LootInventory.countFood(player) == 0 && 
                player.getFoodData()
                .getFoodLevel() < 8 || 
                this.needSpeed.getValue() && 
                this.minSpeed.getValue() > 0.0 && 
                LootInventory.countSpeed(player) == 0 && 
                (effect2 == null || 
                effect2.getDuration() < 100);
        } else {
            return this.needInvisibility.getValue() && 
                LootInventory.countInvisibility(player) < this.minInvisibility.getValue()
                .intValue() || 
                this.needFood.getValue() && 
                LootInventory.countFood(player) < this.minFood.getValue()
                .intValue() || 
                this.needSpeed.getValue() && 
                LootInventory.countSpeed(player) < this.minSpeed.getValue()
                .intValue();
        }
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        this.rememberServer(event.getClient());
        if (this.autoReconnect.getValue() && this.reconnectServer != null) {
            this.scheduleReconnect();
        }
    }

    private boolean hasDepositItems(LocalPlayer player) {
        for (int index = 0; index < 36; index++) {
            if (this.shouldDeposit(player, player.getInventory().getItem(index))) {
                return true;
            }
        }
        return false;
    }

    public boolean isOnLootAnarchy() {
        return this.configuredLootAnarchies.contains(this.currentAnarchy);
    }

    private boolean tickConsumables(LocalPlayer player) {
        if (this.isOnLootAnarchy() && 
            this.isFarming() && 
            player.containerMenu == player.inventoryMenu && 
            !player.isUsingItem() && 
            this.tick - this.lastConsumeTick >= 20L) {
            Predicate<ItemStack> predicate = null;
            MobEffectInstance effect = player.getEffect(MobEffects.INVISIBILITY);
            MobEffectInstance effect2 = player.getEffect(MobEffects.SPEED);
            if (this.needFood.getValue() && player.getFoodData().getFoodLevel() <= 16) {
                predicate = LootInventory::isRestockableFood;
            } else if (!this.needInvisibility.getValue() || 
                player.hasEffect(MobEffects.GLOWING) || 
                effect != null && 
                effect.getDuration() >= 400) {
                if (this.needSpeed.getValue() && (effect2 == null || effect2.getDuration() < 100)) {
                    predicate = LootInventory::isSpeedPotion;
                }
            } else {
                predicate = LootInventory::isInvisibilityPotion;
            }
            if (predicate == null) {
                return false;
            } else {
                int playerMenuSlot = LootInventory.findPlayerMenuSlot(player, predicate);
                if (playerMenuSlot < 0) {
                    return false;
                } else {
                    this.cancelNavigation();
                    this.lastConsumeTick = this.tick;
                    return this.consumable.startFromInventory(mc, player, playerMenuSlot);
                }
            }
        } else {
            return false;
        }
    }

    private void cancelNavigation() {
        if (this.navigationActive) {
            this.navigator.cancel();
        }
    }

    private void endNavigation() {
        if (this.navigationActive) {
            this.navigator.end();
            this.navigationActive = false;
        }
    }

    private void selectChest(ChestObservation targetObservation) {
        this.chestLoot = 0;
        this.targetObservation = targetObservation;
        this.targetChest = targetObservation.position();
        this.stats.target(targetObservation.position()
            .getX() + ", " + targetObservation.position()
            .getY() + ", " + targetObservation.position()
            .getZ());
    }

    private void tickRestock(LocalPlayer player, ClientLevel level) {
        long emptySince = System.currentTimeMillis();
        AbstractContainerMenu abstractContainerMenu = this.currentForeignMenu(player);
        if (abstractContainerMenu == null || !this.waitForTransfer(player, abstractContainerMenu, emptySince)) {
            if (!this.suppliesMissing(player)) {
                if (abstractContainerMenu == null || this.lootSession.drained(false, emptySince)) {
                    this.closeOwnedContainer(player);
                    this.workflow.restockFinished(this.autoSell.getValue(), this.tick);
                    if (!this.autoSell.getValue()) {
                        this.recordCycleComplete();
                    }
                    this.phaseChanged();
                }
            } else {
                StorageChest storageChest = this.scanStorage(level)
                    .stream()
                    .filter(storageChest2 -> storageChest2.kind() == StorageKind.RESTOCK)
                    .filter(storageChest3 -> !this.exhaustedStorage.contains(storageChest3.position()))
                    .findFirst()
                    .orElse(null);
                if (storageChest == null) {
                    this.delayStorageRetry("No supply chest contains the required stock; check supplies and inventory space");
                } else if (this.ensureStorageOpen(player, storageChest.position())) {
                    abstractContainerMenu = this.currentForeignMenu(player);
                    if (abstractContainerMenu != null && abstractContainerMenu.getCarried().isEmpty()) {
                        int pendingLootSlot = LootInventory.transferableLootSlot(abstractContainerMenu, stack -> this.needInvisibility.getValue() && 
                            LootInventory.countInvisibility(player) < 1 && 
                            LootInventory.isInvisibilityPotion(stack) || 
                            this.needFood.getValue() && 
                            LootInventory.countFood(player) < 3 && 
                            LootInventory.isRestockableFood(stack) || 
                            this.needSpeed.getValue() && 
                            LootInventory.countSpeed(player) < 1 && 
                            LootInventory.isSpeedPotion(stack));
                        if (pendingLootSlot >= 0) {
                            this.beginTransfer(player, abstractContainerMenu, pendingLootSlot, true, emptySince);
                        } else if (this.lootSession.drained(false, emptySince)) {
                            this.exhaustedStorage.add(storageChest.position());
                            this.closeOwnedContainer(player);
                        }
                    }
                }
            }
        }
    }

    private boolean actionReady() {
        return this.tick - this.phaseActionTick >= 4L;
    }

    @Subscribe
    public void onRender3D(Render3DEvent event) {
        if (this.showZone.getValue() && mc.level != null && mc.levelRenderer != null) {
            SimpleGizmoCollector simpleGizmoCollector = new SimpleGizmoCollector();
            try (TemporaryCollection temporaryCollection = Gizmos.withCollector(simpleGizmoCollector)) {
                for (Warden warden : mc.level.getEntitiesOfClass(Warden.class, mc.player == null ? new AABB(BlockPos.ZERO) : mc.player.getBoundingBox()
                    .inflate(96.0))) {
                    Gizmos.addGizmo(new ZoneGizmo(warden.getBoundingBox().inflate(16.0, 4.0, 16.0))).setAlwaysOnTop();
                }
            }
            event.getClient().levelRenderer.addMainThreadGizmos(simpleGizmoCollector.drainGizmos());
        }
    }

    @Override
    protected void onPveEnable() {
        Minecraft client = Minecraft.getInstance();
        this.resetRuntime();
        this.resourcesHeld = true;
        this.navigator.begin(PveManagerModule.INSTANCE.configureNavigation(NavigationPolicy.walking()));
        this.navigationActive = true;
        this.stats.start(System.currentTimeMillis());
        this.rememberServer(client);
        if (this.telegramNotifications.getValue()) {
            this.ensureTelegram().reloadAndVerify();
        }
    }

    private void tickDeposit(LocalPlayer player, ClientLevel level) {
        long emptySince = System.currentTimeMillis();
        AbstractContainerMenu abstractContainerMenu = this.currentForeignMenu(player);
        if (abstractContainerMenu == null || !this.waitForTransfer(player, abstractContainerMenu, emptySince)) {
            if (!this.hasDepositItems(player)) {
                if (abstractContainerMenu == null || this.lootSession.drained(false, emptySince)) {
                    this.finishDeposit(player);
                }
            } else {
                StorageChest storageChest = this.scanStorage(level)
                    .stream()
                    .filter(storageChest2 -> storageChest2.kind() == StorageKind.DEPOSIT)
                    .filter(storageChest3 -> !this.exhaustedStorage.contains(storageChest3.position()))
                    .findFirst()
                    .orElse(null);
                if (storageChest == null) {
                    this.delayStorageRetry("No available deposit chest: add a chest with a hopper or free storage space");
                } else if (this.ensureStorageOpen(player, storageChest.position())) {
                    abstractContainerMenu = this.currentForeignMenu(player);
                    if (abstractContainerMenu != null && abstractContainerMenu.getCarried().isEmpty()) {
                        int pendingLootSlot = LootInventory.transferablePlayerSlot(abstractContainerMenu, stack -> this.shouldDeposit(player, stack));
                        if (pendingLootSlot >= 0) {
                            this.beginTransfer(player, abstractContainerMenu, pendingLootSlot, false, emptySince);
                        } else if (this.lootSession.drained(false, emptySince)) {
                            this.exhaustedStorage.add(storageChest.position());
                            this.closeOwnedContainer(player);
                        }
                    }
                }
            }
        }
    }

    private void tickReconnect(Minecraft client) {
        if (this.isEnabled() && 
            this.autoReconnect.getValue() && 
            this.reconnectServer != null && 
            this.reconnectAtMillis != 0L && 
            !this.reconnectAttempted && 
            System.currentTimeMillis() >= this.reconnectAtMillis) {
            this.reconnectAttempted = true;
            ConnectScreen.startConnecting(
                new TitleScreen(), 
                client, 
                ServerAddress.parseString(this.reconnectServer.ip), 
                this.reconnectServer, 
                false, 
                null);
        }
    }

    private boolean anarchyArrived(int var1) {
        if (var1 < 0) {
            return false;
        } else {
            return this.currentAnarchy == var1 ? this.phaseActionStarted : this.currentAnarchy < 0 && 
                this.phaseActionElapsed(this.commandSettleTicks());
        }
    }

    @Override
    protected void onPvePreempted(RevocationReason revocationReason) {
        this.resourcesHeld = false;
        this.consumable.cancel(mc, mc.player);
        this.endNavigation();
        this.closeOwnedContainer(mc.player);
        if ((revocationReason == RevocationReason.DISCONNECT || 
            revocationReason == RevocationReason.WORLD_CHANGE) && 
            this.autoReconnect.getValue() && 
            this.reconnectServer != null) {
            this.scheduleReconnect();
        }
    }

    private void beginTransfer(
        LocalPlayer player, 
        AbstractContainerMenu abstractContainerMenu, 
        int pendingLootSlot, 
        boolean pendingTransferToPlayer, 
        long pendingSince) {
        this.pendingLoot = abstractContainerMenu.getSlot(pendingLootSlot).getItem().copy();
        this.pendingLootSlot = pendingLootSlot;
        this.pendingTransferToPlayer = pendingTransferToPlayer;
        int inventoryBefore = pendingTransferToPlayer ? LootInventory.matchingCount(player, this.pendingLoot) : LootInventory.matchingContainerCount(abstractContainerMenu, this.pendingLoot);
        if (InventoryClicks.quickMoveSlot(pendingLootSlot)) {
            this.lootSession.begin(this.pendingLoot.getCount(), inventoryBefore, pendingSince);
        }
    }

    private void tickSearchChest(LocalPlayer player, ClientLevel level) {
        long lastSeenAt = System.currentTimeMillis();
        var chestObservations = this.scanner.scanLootChests(level, player, 64, this.crowdRadius.getValue().intValue(), lastSeenAt);
        var optional = this.scanner.selectBest(
            chestObservations, 
            player.position(), 
            this.chestSelectMaxWaitSeconds(), 
            this.avoidCrowded.getValue(), 
            this.crowdPenalty.getValue(), 
            lastSeenAt);
        if (optional.isEmpty()) {
            this.workflow.noChestFound(this.tick);
            this.phaseChanged();
        } else {
            this.selectChest((ChestObservation) optional.get());
            int var7 = ((ChestObservation) optional.get()).remainingSeconds(lastSeenAt);
            this.workflow.chestSelected(var7, this.homeWaitThreshold.getValue().intValue(), this.tick);
            this.phaseChanged();
        }
    }

    public int activeLootAnarchy() {
        return this.targetAnarchy;
    }

    private void resetSellOperation() {
        this.sellStep = 0;
        this.sellSourceSlot = -1;
        this.sellStack = ItemStack.EMPTY;
        this.sellPrice = 0L;
        this.bestAuctionPrice = 0L;
        this.sellPagesScanned = 0;
    }

    private void tickGoStorage(LocalPlayer player) {
        if (!this.phaseActionStarted) {
            if (this.canTeleport()) {
                if (this.currentAnarchy != this.configuredHomeAnarchy) {
                    this.contract.switchAnarchy(this.configuredHomeAnarchy)
                        .ifPresent(var2 -> this.contractAdapter()
                        .sendCommand(player, var2));
                    this.phaseSubstep = 0;
                } else {
                    this.configuredStorageHomeCommand().ifPresent(var2 -> this.contractAdapter().sendCommand(player, var2));
                    this.phaseSubstep = 1;
                }
                this.startPhaseAction();
            }
        } else if (this.phaseSubstep == 0 && this.anarchyArrived(this.configuredHomeAnarchy) && this.canTeleport()) {
            this.configuredStorageHomeCommand().ifPresent(var2 -> this.contractAdapter().sendCommand(player, var2));
            this.phaseSubstep = 1;
            this.phaseActionTick = this.tick;
        } else {
            if (this.phaseSubstep == 1 && this.phaseActionElapsed(this.commandSettleTicks())) {
                this.storageCenter = player.blockPosition();
                this.workflow.storageReady(this.tick);
                this.phaseChanged();
            }
        }
    }

    @Override
    protected boolean disableAfterRevocation(RevocationReason revocationReason) {
        boolean var2 = revocationReason == RevocationReason.DISCONNECT || revocationReason == RevocationReason.WORLD_CHANGE;
        return !var2 || !this.autoReconnect.getValue() || this.reconnectServer == null;
    }

    private int chestSelectMaxWaitSeconds() {
        return this.maxChestWait.getValue().intValue();
    }

    private void startPhaseAction() {
        this.phaseActionStarted = true;
        this.phaseActionTick = this.tick;
    }

    private void handleDeath(LocalPlayer player) {
        boolean deadOrDying = player.isDeadOrDying();
        if (deadOrDying && !this.wasDead) {
            this.wasDead = true;
            this.deathRecoverPending = true;
            this.consumable.cancel(mc, player);
            this.cancelNavigation();
            this.closeOwnedContainer(player);
            this.stats.died();
            this.rotation.onDeath(this.targetAnarchy);
            this.combatHoldUntilMillis = Math.max(this.combatHoldUntilMillis, System.currentTimeMillis() + Math.round(this.teleportCooldown.getValue() * 1000.0) + 8000L);
            this.notifyTelegram("AutoWarden died on anarchy " + this.targetAnarchy);
            if (this.autoReporter.getValue() && this.lastAttacker != null && this.reportedAttackers.add(this.lastAttacker)) {
                this.contract.report(this.lastAttacker).ifPresent(var2x -> this.contractAdapter().sendCommand(player, var2x));
            }
        } else if (!deadOrDying && this.wasDead) {
            this.wasDead = false;
            this.cycleLoot = 0;
            this.depositedThisCycle = 0;
            this.beginDeathRecovery(player);
        }
        if (deadOrDying && player.deathTime >= 5 && mc.gui.screen() instanceof DeathScreen && this.tick - this.lastRespawnTick >= 20L) {
            this.lastRespawnTick = this.tick;
            player.respawn();
            mc.gui.setScreen(null);
        }
    }

    private void tickMoveToChest(LocalPlayer player) {
        if (this.currentForeignMenu(player) != null) {
            this.workflow.chestReached(this.tick);
            this.phaseChanged();
        } else {
            this.refreshSelectedChest();
            if (this.targetChest == null) {
                this.workflow.continueSearching(this.tick);
                this.phaseChanged();
            } else if (ChestApproach.visibleHit(mc.level, player, this.targetChest) != null) {
                this.cancelNavigation();
                this.workflow.chestReached(this.tick);
                this.phaseChanged();
            } else {
                if (!this.navigator.isPathing()) {
                    BlockPos pos = ChestApproach.standPosition(mc.level, player, this.targetChest);
                    if (pos == null) {
                        this.scanner.markFailed(this.targetChest, System.currentTimeMillis());
                        this.workflow.continueSearching(this.tick);
                        this.phaseChanged();
                    } else {
                        this.pathTo(pos, 0);
                    }
                }
            }
        }
    }

    private void updateStatsPhase() {
        this.stats.phase(this.workflow.phase(), this.workflow.lastReason());
    }

    private void delayStorageRetry(String var1) {
        this.closeOwnedContainer(mc.player);
        this.storageRetryUntil = this.tick + 1200L;
        this.workflow.failSafe(var1, this.tick);
        ChatMessages.error(var1);
        this.notifyTelegram(var1);
        this.phaseChanged();
    }

    private boolean shouldDeposit(LocalPlayer player, ItemStack stack) {
        if (LootInventory.isValuable(stack)) {
            return true;
        } else if (LootInventory.isInvisibilityPotion(stack)) {
            return LootInventory.countInvisibility(player) - stack.getCount() >= 1;
        } else {
            return LootInventory.isSpeedPotion(stack) ? LootInventory.countSpeed(player) - stack.getCount() >= (this.needSpeed.getValue() ? 1 : 0) : LootInventory.isRestockableFood(stack) && 
                LootInventory.countFood(player) - stack.getCount() >= 3;
        }
    }

    private void resetRuntime() {
        this.lootSession.reset();
        this.containerUpdates.clear();
        this.pendingLoot = ItemStack.EMPTY;
        this.pendingLootSlot = -1;
        this.firstLootOpenMillis = this.lastLootOpenMillis = 0L;
        this.lastTargetRefreshTick = -1L;
        this.exhaustedStorage.clear();
        this.chestLoot = 0;
        this.pendingContainer = null;
        this.ownedContainer = null;
        this.lastWardenSignalMillis = 0L;
        this.lastWardenSignalPosition = null;
        this.lastWardenSignalEntity = -1;
        this.lastConsumeTick = -20L;
        this.lastRespawnTick = -20L;
        this.interruptedPhase = null;
        this.openAttempts = 0;
        this.tick = 0L;
        this.phaseActionTick = 0L;
        this.reconnectAtMillis = 0L;
        this.combatHoldUntilMillis = 0L;
        this.lastContainerOpenTick = -4611686018427387904L;
        this.lastScoutTick = 0L;
        this.storageRetryUntil = 0L;
        this.phaseActionStarted = false;
        this.phaseSubstep = 0;
        this.reconnectAttempted = false;
        this.currentAnarchy = -1;
        this.targetAnarchy = -1;
        this.lastAttacker = null;
        this.cityCenter = null;
        this.targetChest = null;
        this.targetObservation = null;
        this.storageCenter = null;
        this.activeStorageChest = null;
        this.patrolIndex = 0;
        this.cycleLoot = 0;
        this.depositedThisCycle = 0;
        this.wasDead = false;
        this.deathRecoverPending = false;
        this.keepLootAnarchy = false;
        this.reportedAttackers.clear();
        this.scanner.clearWorld();
        this.rotation.reset();
        this.workflow.reset(0L);
        this.resetSellOperation();
    }

    private void scheduleReconnect() {
        this.reconnectAtMillis = System.currentTimeMillis() + Math.round(this.autoReconnectDelay.getValue() * 1000.0);
        this.reconnectAttempted = false;
    }

    private boolean phaseActionElapsed(long var1) {
        return this.phaseActionStarted && this.tick - this.phaseActionTick >= Math.max(0L, var1);
    }

    private boolean ensureResources() {
        if (this.resourcesHeld) {
            return true;
        } else {
            this.resourcesHeld = AutomationCoordinator.INSTANCE.acquire(this, AutomationPriority.BOT, Set.of(
                AutomationResource.MOVEMENT, 
                AutomationResource.ROTATION, 
                AutomationResource.INVENTORY, 
                AutomationResource.SCREEN, 
                AutomationResource.CHAT, 
                AutomationResource.NAVIGATION));
            return this.resourcesHeld;
        }
    }

    private static <S extends Setting<?>> S internal(S var0) {
        return (S) var0;
    }

    private void tickIdle(LocalPlayer player) {
        if (this.tick >= this.storageRetryUntil) {
            boolean var2 = LootInventory.carryingValuables(player) || this.suppliesMissing(player);
            if (this.workflow.start(true, var2, this.tick)) {
                this.phaseChanged();
            }
        }
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        this.rememberServer(client);
        if (client.player == null || client.level == null || client.gameMode == null) {
            this.tickReconnect(client);
        } else if (this.ensureResources()) {
            LocalPlayer player = client.player;
            this.tick++;
            if (client.gui.screen() == null && client.options.keyShift.isDown() && client.options.keyJump.isDown()) {
                this.setEnabled(false);
            } else {
                this.updateCurrentAnarchy();
                this.updateSupplies(player);
                if (this.scoutCities.getValue() && this.tick - this.lastScoutTick >= 6000L) {
                    this.printScoutRecommendation();
                }
                this.handleDeath(player);
                if (!player.isDeadOrDying()) {
                    if (this.deathRecoverPending) {
                        this.beginDeathRecovery(player);
                    }
                    AbstractContainerMenu abstractContainerMenu = this.currentForeignMenu(player);
                    ContainerUpdate containerUpdate;
                    if (abstractContainerMenu != null) {
                        while ((containerUpdate = this.containerUpdates.poll()) != null) {
                            this.lootSession.content(containerUpdate.id(), containerUpdate.full(), containerUpdate.receivedAt());
                        }
                    } else if (this.pendingContainer == null) {
                        this.containerUpdates.clear();
                    }
                    if (this.emptyHand.getValue() && !this.consumable.isActive()) {
                        this.keepSafeHand(player);
                    }
                    if (this.dangerNearby(player, client.level)) {
                        if (this.workflow.phase() != klodovka.klaifmvp.automation.loot.LootStateMachine.Phase.PVP_HIDE) {
                            this.interruptedPhase = this.workflow.phase();
                            this.consumable.cancel(client, player);
                            this.closeOwnedContainer(player);
                            this.cancelNavigation();
                            this.workflow.dangerDetected(this.tick);
                            this.phaseChanged();
                        }
                    } else if (this.workflow.phase() == klodovka.klaifmvp.automation.loot.LootStateMachine.Phase.PVP_HIDE && 
                        System.currentTimeMillis() >= this.combatHoldUntilMillis && 
                        !CombatTagTracker.INSTANCE.isActive()) {
                        this.cancelNavigation();
                        if (this.currentAnarchy != this.configuredHomeAnarchy && 
                            this.interruptedPhase != klodovka.klaifmvp.automation.loot.LootStateMachine.Phase.GO_TO_STORAGE && 
                            this.interruptedPhase != klodovka.klaifmvp.automation.loot.LootStateMachine.Phase.DEPOSIT_LOOT && 
                            this.interruptedPhase != klodovka.klaifmvp.automation.loot.LootStateMachine.Phase.RESTOCK) {
                            this.workflow.dangerCleared(LootInventory.carryingValuables(player), this.tick);
                        } else {
                            this.workflow.requestStorage("Resuming storage after danger", this.tick);
                        }
                        this.phaseChanged();
                    }
                    if (!this.consumable.tick(client, player) && !this.tickConsumables(player)) {
                        if (this.isFarming() && this.suppliesMissing(player)) {
                            this.closeOwnedContainer(player);
                            this.cancelNavigation();
                            this.requestSafeStorage("Farm supplies exhausted");
                            this.phaseChanged();
                        }
                        long var7 = this.workflow.phase() == klodovka.klaifmvp.automation.loot.LootStateMachine.Phase.HOME_WAIT ? Math.round((this.chestSelectMaxWaitSeconds() + this.teleportCooldown.getValue() * 3.0) * 20.0) : -1L;
                        if (this.workflow.phase() == klodovka.klaifmvp.automation.loot.LootStateMachine.Phase.OPEN_AND_LOOT) {
                            var7 = Math.max(600L, this.expectedChestOpenTick - this.workflow.enteredTick() + 600L);
                        }
                        if (this.workflow.timedOut(this.tick, var7)) {
                            this.failCurrentPhase("Phase timed out");
                        }
                        this.dispatchPhase(player, client.level);
                        this.updateStatsPhase();
                    }
                }
            }
        }
    }

    private void notifyTelegram(String var1) {
        if (this.telegramNotifications.getValue()) {
            this.ensureTelegram().send(var1);
        }
    }

    private void dispatchPhase(LocalPlayer player, ClientLevel level) {
        switch(this.workflow.phase()) {
            case ENSURE_ANARCHY:
                this.tickEnsureAnarchy(player);
                break;
            case HOME_TO_WARDEN_CITY:
                this.tickHomeToCity(player);
                break;
            case HOME_WAIT:
                this.tickHomeWait(player);
                break;
            case RETURN_TO_CITY:
                this.tickReturnToCity(player);
                break;
            case GO_TO_STORAGE:
                this.tickGoStorage(player);
                break;
            case SEARCH_CHEST:
                this.tickSearchChest(player, level);
                break;
            case PATROL_CITY:
                this.tickPatrol(player, level);
                break;
            case MOVE_TO_CHEST:
                this.tickMoveToChest(player);
                break;
            case OPEN_AND_LOOT:
                this.tickOpenAndLoot(player);
                break;
            case PVP_HIDE:
                this.tickHide(player, level);
                break;
            case IDLE:
                this.tickIdle(player);
                break;
            case DEPOSIT_LOOT:
                this.tickDeposit(player, level);
                break;
            case RESTOCK:
                this.tickRestock(player, level);
                break;
            case SELL_ITEMS:
                this.tickSell(player, level);
        }
    }

    private void selectSellStack(LocalPlayer player) {
        if (this.sellSourceSlot >= 0) {
            int selectedSlot = player.getInventory().getSelectedSlot();
            int var3 = 36 + selectedSlot;
            if (this.sellSourceSlot >= 36 && this.sellSourceSlot <= 44) {
                player.getInventory().setSelectedSlot(this.sellSourceSlot - 36);
            } else if (this.sellSourceSlot != var3) {
                InventoryClicks.swapWithHotbar(this.sellSourceSlot, selectedSlot);
            }
        }
    }

    private void tickHomeWait(LocalPlayer player) {
        if (!this.phaseActionStarted) {
            if (this.canTeleport()) {
                if (this.currentAnarchy != this.configuredHomeAnarchy) {
                    this.contract.switchAnarchy(this.configuredHomeAnarchy)
                        .ifPresent(var2x -> this.contractAdapter()
                        .sendCommand(player, var2x));
                    this.phaseSubstep = 0;
                } else {
                    this.configuredStorageHomeCommand().ifPresent(var2x -> this.contractAdapter().sendCommand(player, var2x));
                    this.phaseSubstep = 1;
                }
                this.startPhaseAction();
            }
        } else if (this.phaseSubstep == 0 && this.anarchyArrived(this.configuredHomeAnarchy) && this.canTeleport()) {
            this.configuredStorageHomeCommand().ifPresent(var2x -> this.contractAdapter().sendCommand(player, var2x));
            this.phaseSubstep = 1;
            this.phaseActionTick = this.tick;
        } else if (this.phaseSubstep != 0 && this.phaseActionElapsed(this.commandSettleTicks())) {
            int var2 = this.targetObservation == null ? 0 : this.targetObservation.remainingSeconds(System.currentTimeMillis());
            int var3 = this.returnBuffer.getValue().intValue() + this.preOpenSeconds.getValue().intValue();
            this.stats.homeWaitSeconds(var2);
            if (var2 <= var3) {
                this.workflow.returnWindowReached(this.tick);
                this.phaseChanged();
            }
        }
    }

    record ContainerUpdate(int id, boolean full, long receivedAt) {
    }

    record ZoneGizmo(AABB box) implements Gizmo {

        @Override
        public void emit(GizmoPrimitives gizmoPrimitives, float var2) {
            Vec3 vector = new Vec3(this.box.minX, this.box.minY, this.box.minZ);
            Vec3 vector2 = new Vec3(this.box.minX, this.box.minY, this.box.maxZ);
            Vec3 vector3 = new Vec3(this.box.minX, this.box.maxY, this.box.minZ);
            Vec3 vector4 = new Vec3(this.box.minX, this.box.maxY, this.box.maxZ);
            Vec3 vector5 = new Vec3(this.box.maxX, this.box.minY, this.box.minZ);
            Vec3 vector6 = new Vec3(this.box.maxX, this.box.minY, this.box.maxZ);
            Vec3 vector7 = new Vec3(this.box.maxX, this.box.maxY, this.box.minZ);
            Vec3 vector8 = new Vec3(this.box.maxX, this.box.maxY, this.box.maxZ);
            gizmoPrimitives.addLine(vector, vector2, -871038977, 1.4F);
            gizmoPrimitives.addLine(vector, vector3, -871038977, 1.4F);
            gizmoPrimitives.addLine(vector, vector5, -871038977, 1.4F);
            gizmoPrimitives.addLine(vector2, vector4, -871038977, 1.4F);
            gizmoPrimitives.addLine(vector2, vector6, -871038977, 1.4F);
            gizmoPrimitives.addLine(vector3, vector4, -871038977, 1.4F);
            gizmoPrimitives.addLine(vector3, vector7, -871038977, 1.4F);
            gizmoPrimitives.addLine(vector5, vector6, -871038977, 1.4F);
            gizmoPrimitives.addLine(vector5, vector7, -871038977, 1.4F);
            gizmoPrimitives.addLine(vector6, vector8, -871038977, 1.4F);
            gizmoPrimitives.addLine(vector4, vector8, -871038977, 1.4F);
            gizmoPrimitives.addLine(vector7, vector8, -871038977, 1.4F);
        }
    }
}
