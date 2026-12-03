package klodovka.klaifmvp.module.impl.pve;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import klodovka.klaifmvp.automation.AutomationCoordinator;
import klodovka.klaifmvp.automation.AutomationCoordinator.RevocationReason;
import klodovka.klaifmvp.automation.AutomationModule;
import klodovka.klaifmvp.automation.AutomationPriority;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.automation.SafeCommand;
import klodovka.klaifmvp.automation.StateMachine;
import klodovka.klaifmvp.automation.mining.BulldozerLevel;
import klodovka.klaifmvp.automation.mining.MineProfiles;
import klodovka.klaifmvp.automation.mining.MineProfiles.Profile;
import klodovka.klaifmvp.automation.mining.MineServerAdapter;
import klodovka.klaifmvp.automation.mining.MineServerAdapters;
import klodovka.klaifmvp.automation.mining.MiningConfiguration;
import klodovka.klaifmvp.automation.mining.MiningConfiguration.GridPoint;
import klodovka.klaifmvp.automation.mining.MiningInventory;
import klodovka.klaifmvp.automation.mining.MiningTransitions;
import klodovka.klaifmvp.automation.mining.MiningTransitions.Signal;
import klodovka.klaifmvp.automation.mining.MiningTransitions.State;
import klodovka.klaifmvp.automation.mining.SavedViewRotation;
import klodovka.klaifmvp.automation.navigation.NavigationPolicy;
import klodovka.klaifmvp.automation.navigation.NavigationService;
import klodovka.klaifmvp.automation.navigation.Navigator;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.i18n.Translations;
import klodovka.klaifmvp.inventory.InventoryClicks;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.server.ServerProfile;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.StringSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AutoMineModule extends AutomationModule {

    private long arenaEntryStartedTick;

    private static final int DIAGNOSTIC_INTERVAL_TICKS = 100;

    private long sessionEndedMillis;

    public final StringSetting depositPosition;

    private int consecutiveMineFailures;

    private BlockPos configuredDeposit;

    private boolean depositResourcesHeld;

    public final StringSetting targets;

    private BulldozerLevel toolProfile;

    private static final int PROFILE_UPDATE_INTERVAL_TICKS = 20;

    public final ModeSetting mineProfile = this.register(new ModeSetting("Mine Profile", "Auto", "Auto", "FunTime", "HolyWorld", "None"));

    private boolean openedDepositContainer;

    private static final Logger LOGGER = LoggerFactory.getLogger(AutoMineModule.class);

    private static final int MAX_LOGGED_TARGETS = 16;

    private static final String DEFAULT_TARGETS = String.join(
        ",", 
        "coal_ore", 
        "deepslate_coal_ore", 
        "iron_ore", 
        "deepslate_iron_ore", 
        "copper_ore", 
        "deepslate_copper_ore", 
        "gold_ore", 
        "deepslate_gold_ore", 
        "nether_gold_ore", 
        "redstone_ore", 
        "deepslate_redstone_ore", 
        "lapis_ore", 
        "deepslate_lapis_ore", 
        "diamond_ore", 
        "deepslate_diamond_ore", 
        "emerald_ore", 
        "deepslate_emerald_ore", 
        "nether_quartz_ore", 
        "ancient_debris");

    private String pauseReason;

    private List<BlockPos> routePoints;

    public final NumberSetting depositAtFreeSlots;

    private static final int ARENA_ENTRY_TIMEOUT_TICKS = 1200;

    private boolean safetyPaused;

    private State resumeState;

    private boolean externalInventoryPaused;

    public final ModeSetting depositMode;

    private int routeIndex;

    private long sessionStartedMillis;

    private long tick;

    private int minedOres;

    private List<Block> targetBlocks;

    private Profile activeMineProfile;

    private long nextMineProfileUpdateTick;

    private boolean stateActionStarted;

    private final StateMachine<State> machine;

    private BlockPos arenaEntryGoal;

    private boolean enteringArena;

    public final NumberSetting routeRadius;

    private final Set<BlockPos> observedTargetBlocks;

    private static final int OPEN_TIMEOUT_TICKS = 240;

    private String depositTravelCommand;

    private final Navigator navigator;

    private int mineInvocationCount;

    public final StringSetting depositItems;

    private Set<String> depositItemIds;

    public final StringSetting depositCommand;

    public final StringSetting route;

    private BlockPos activeDeposit;

    private boolean fullInventoryWarningLogged;

    private static final String DEFAULT_DEPOSIT_ITEMS = String.join(
        ",", 
        "coal", 
        "raw_iron", 
        "raw_copper", 
        "raw_gold", 
        "gold_nugget", 
        "redstone", 
        "lapis_lazuli", 
        "diamond", 
        "emerald", 
        "nether_quartz", 
        "amethyst_shard", 
        "ancient_debris");

    private Set<Block> targetBlockSet;

    private static final int TELEPORT_SETTLE_TICKS = 80;

    private static final int NAVIGATION_TIMEOUT_TICKS = 1200;

    private final SavedViewRotation snapshot;

    private MineServerAdapter adapter;

    private String lastSafetyReason;

    private long nonSafetyRetryAtTick;

    private void releaseDepositResources() {
        if (this.depositResourcesHeld) {
            this.release(AutomationResource.INVENTORY, AutomationResource.SCREEN);
            this.depositResourcesHeld = false;
            this.logInfo("deposit resources released");
        }
    }

    private void logWarn(String var1, Object... values) {
        if (PveManagerModule.INSTANCE.debugLogging.getValue()) {
            LOGGER.warn("[AutoMine] " + var1, values);
        }
    }

    private void updateMineProfile(ServerProfile serverProfile, LocalPlayer player, boolean var3) {
        Profile activeMineProfile = MineProfiles.select(this.mineProfile.getValue(), serverProfile, player == null ? null : player.blockPosition())
            .orElse(null);
        if (var3 || !Objects.equals(this.activeMineProfile, activeMineProfile)) {
            Profile profile = this.activeMineProfile;
            this.activeMineProfile = activeMineProfile;
            this.enteringArena = false;
            this.arenaEntryGoal = null;
            this.consecutiveMineFailures = 0;
            if (activeMineProfile == null) {
                this.navigator.setMineBounds(null, null);
            } else {
                this.navigator.setMineBounds(activeMineProfile.min(), activeMineProfile.max());
                this.navigator.setMineRenderColor(AccentColors.getAccent());
            }
            if (!var3) {
                this.navigator.cancel();
                if (!this.machine.is(State.WARPING)) {
                    this.stateActionStarted = false;
                }
            }
            this.logInfo("mine profile changed previous={} selected={} bounds={}", profile == null ? "none" : profile.id(), activeMineProfile == null ? "none" : activeMineProfile.id(), activeMineProfile == null ? "unbounded" : activeMineProfile.min() + " -> " + activeMineProfile.max());
        }
    }

    private BlockPos findArenaEntry(ClientLevel level, LocalPlayer player) {
        BlockPos pos = this.activeMineProfile.min();
        BlockPos pos2 = this.activeMineProfile.max();
        int var5 = pos2.getY() + 1;
        ArrayList<BlockPos> posList = new ArrayList();
        for (int index = pos.getX() - 4; index <= pos2.getX() + 4; index++) {
            for (int index2 = pos.getZ() - 4; index2 <= pos2.getZ() + 4; index2++) {
                BlockPos pos3 = null;
                for (int index3 = pos.getY() - 2; index3 <= pos2.getY() + 3; index3++) {
                    BlockPos pos4 = new BlockPos(index, index3, index2);
                    if (level.getBlockState(pos4).is(Blocks.LADDER)) {
                        pos3 = pos4;
                    } else if (pos3 != null) {
                        posList.add(pos3);
                        pos3 = null;
                    }
                }
                if (pos3 != null) {
                    posList.add(pos3);
                }
            }
        }
        BlockPos pos5 = new BlockPos(Math.clamp((long) player.getBlockX(), pos.getX(), pos2.getX()), var5, Math.clamp((long) player.getBlockZ(), pos.getZ(), pos2.getZ()));
        BlockPos pos6 = pos5;
        double var18 = Double.POSITIVE_INFINITY;
        for (int index4 = pos.getX(); index4 <= pos2.getX(); index4++) {
            for (int index5 = pos.getZ(); index5 <= pos2.getZ(); index5++) {
                BlockPos pos7 = new BlockPos(index4, var5, index5);
                if (level.getBlockState(pos7).isAir() && level.getBlockState(pos7.above()).isAir()) {
                    double var14 = posList.isEmpty() ? player.distanceToSqr(Vec3.atCenterOf(pos7)) : posList.stream()
                        .mapToDouble(pos8 -> pos8.distSqr(pos7))
                        .min()
                        .orElse(Double.POSITIVE_INFINITY) + player.distanceToSqr(Vec3.atCenterOf(pos7)) * 0.01;
                    if (var14 < var18) {
                        pos6 = pos7;
                        var18 = var14;
                    }
                }
            }
        }
        return pos6;
    }

    @Override
    protected void onPveDisable() {
        this.logInfo(
            "disable state={} stateTicks={} mineInvocations={} navigator={}", 
            this.machine.state(), 
            this.machine.ticksInState(this.tick), 
            this.mineInvocationCount, 
            this.navigator.diagnostics());
        this.cleanup();
    }

    private void logDiagnostics(Minecraft client, LocalPlayer player, String var3) {
        if (client.level != null) {
            LocalTargetScan localTargetScan = this.scanNearbyTargets(client.level, player);
            this.observeTargets(localTargetScan.targetPositions());
            if (PveManagerModule.INSTANCE.debugLogging.getValue()) {
                var posList = this.navigator.miningTargets();
                int var6 = MiningInventory.bestPickaxeSlot(player);
                ItemStack stack = var6 < 0 ? ItemStack.EMPTY : player.getInventory().getItem(var6);
                String var8 = stack.isEmpty() ? "missing" : MiningInventory.itemId(stack) + "@slot" + var6 + " durability=" + String.format(Locale.ROOT, "%.1f%%", MiningInventory.durabilityPercent(stack));
                LOGGER.info("[AutoMine][diag] cause={} tick={} state={} stateTicks={} player=({},{},{}) health={}/{} freeSlots={} safety={} pickaxe={} mineInvocations={} movementOwner={} navigationOwner={} inventoryOwner={} screenOwner={} depositResourcesHeld={}", new Object[] { 
                    var3, this.tick, this.machine.state(), this.machine.ticksInState(this.tick), player.getBlockX(), player.getBlockY(), player.getBlockZ(), String.format(Locale.ROOT, "%.1f", player.getHealth()), 
                    String.format(Locale.ROOT, "%.1f", player.getMaxHealth()), MiningInventory.freeSlots(player), this.safetyReason(client, player), var8, this.mineInvocationCount, AutomationCoordinator.INSTANCE.ownerId(AutomationResource.MOVEMENT), AutomationCoordinator.INSTANCE.ownerId(AutomationResource.NAVIGATION), AutomationCoordinator.INSTANCE.ownerId(AutomationResource.INVENTORY), 
                    AutomationCoordinator.INSTANCE.ownerId(AutomationResource.SCREEN), this.depositResourcesHeld });
                LOGGER.info("[AutoMine][scan] radius={} scannedLoadedBlocks={} configuredTargets={} diamondsVisible={} counts={} nearest={} baritoneKnownTargets={} baritoneTargetSample={} profile={}", new Object[] { 
                    localTargetScan.radius(), localTargetScan.scannedLoadedBlocks(), localTargetScan.configuredTargetCount(), localTargetScan.diamondCount(), localTargetScan.counts(), localTargetScan.nearestDescription(), posList.size(), posList.stream()
                    .limit(16L)
                    .toList(), 
                    this.profileDescription() });
                LOGGER.info("[AutoMine][view] crosshair={} navigator={}", this.crosshairDescription(client), this.navigator.diagnostics());
            }
        }
    }

    public Status currentStatus() {
        long var1 = this.isEnabled() ? System.currentTimeMillis() : this.sessionEndedMillis;
        long elapsedMillis = this.sessionStartedMillis > 0L && var1 > 0L ? Math.max(0L, var1 - this.sessionStartedMillis) : 0L;
        return new Status(
            this.isEnabled(), 
            this.currentPhaseName(), 
            this.minedOres, 
            elapsedMillis, 
            this.navigator.miningTargets()
            .size(), 
            this.activeMineProfile == null ? "None" : this.activeMineProfile.id(), 
            this.toolProfile.displayName());
    }

    private void tickArenaEntry(ClientLevel level, LocalPlayer player) {
        if (this.activeMineProfile == null) {
            this.enteringArena = false;
            this.arenaEntryGoal = null;
        } else if (!this.enteringArena) {
            this.navigator.cancel();
            this.arenaEntryGoal = this.findArenaEntry(level, player);
            this.arenaEntryStartedTick = this.tick;
            this.enteringArena = true;
            this.stateActionStarted = false;
            this.logInfo("arena entry start player={} goal={} profile={}", player.blockPosition(), this.arenaEntryGoal, this.activeMineProfile.id());
            this.navigator.pathTo(this.arenaEntryGoal, 0);
        } else {
            boolean var3 = !this.isOutsideMine(player) && player.getBlockY() >= this.activeMineProfile.max().getY() + 1;
            if (var3) {
                this.logInfo("arena entry reached player={} goal={}", player.blockPosition(), this.arenaEntryGoal);
                this.navigator.cancel();
                this.enteringArena = false;
                this.arenaEntryGoal = null;
                this.stateActionStarted = false;
                this.consecutiveMineFailures = 0;
            } else {
                if (!this.navigator.isPathing() && (this.tick - this.arenaEntryStartedTick) % 20L == 0L) {
                    this.navigator.pathTo(this.arenaEntryGoal, 0);
                }
                if (this.tick - this.arenaEntryStartedTick > 1200L) {
                    this.logWarn("arena entry timed out player={} goal={}; retrying mining", player.blockPosition(), this.arenaEntryGoal);
                    this.navigator.cancel();
                    this.enteringArena = false;
                    this.arenaEntryGoal = null;
                    this.stateActionStarted = false;
                }
            }
        }
    }

    public String currentPhaseName() {
        return switch((State) this.machine.state()) {
            case IDLE ->
                "Idle";
            case PAUSED ->
                "Paused: " + (this.pauseReason == null ? "safety" : this.pauseReason);
            case ERROR ->
                "Error";
            case WARPING ->
                "Warp to mine";
            case ROUTING ->
                "Following route";
            case MINING ->
                "Mining";
            case TO_DEPOSIT ->
                "Going to deposit";
            case OPENING_DEPOSIT ->
                "Opening deposit";
            case DEPOSITING ->
                "Depositing ore";
            case RETURNING ->
                "Returning";
        };
    }

    private void observeAoeTargets(ClientLevel level, List<BlockPos> posList) {
        if (this.toolProfile != BulldozerLevel.STANDARD) {
            MutableBlockPos pos = new MutableBlockPos();
            for (BlockPos pos2 : posList) {
                for (int index = -1; index <= 1; index++) {
                    for (int index2 = -1; index2 <= 1; index2++) {
                        for (int index3 = -1; index3 <= 1; index3++) {
                            pos.set(pos2.getX() + index, pos2.getY() + index2, pos2.getZ() + index3);
                            if (this.targetBlockSet.contains(level.getBlockState(pos).getBlock())) {
                                this.observedTargetBlocks.add(pos.immutable());
                            }
                        }
                    }
                }
            }
        }
    }

    private void tickMining(ClientLevel level, LocalPlayer player) {
        if (!this.enteringArena && !this.isOutsideMine(player)) {
            if (!this.stateActionStarted) {
                this.mineInvocationCount++;
                this.logInfo("mine start invocation={} targets={} navigatorBefore={}", this.mineInvocationCount, this.resolvedTargetIds(), this.navigator.diagnostics());
                this.navigator.mine(0, this.targetBlocks.toArray(Block[]::new));
                this.stateActionStarted = true;
            }
            int values = MiningInventory.freeSlots(player);
            if (values <= this.depositAtFreeSlots.getValue().intValue()) {
                if (!this.hasDeposit()) {
                    if (!this.fullInventoryWarningLogged) {
                        this.logWarn("inventory threshold reached freeSlots={} but deposit is not configured; continuing to mine", values);
                        this.fullInventoryWarningLogged = true;
                    }
                } else if (this.acquireDepositResources()) {
                    this.logInfo("inventory threshold reached freeSlots={} -> deposit", values);
                    this.signal(Signal.INVENTORY_FULL);
                    return;
                }
            } else {
                this.fullInventoryWarningLogged = false;
            }
            if (!this.navigator.isMining() && 
                this.machine.ticksInState(this.tick) > 0L && 
                this.machine.ticksInState(this.tick) % 10L == 0L) {
                this.consecutiveMineFailures++;
                if (this.shouldRecoverViaSurface(player)) {
                    this.logWarn("mine path failed {} times; routing through ladder top", this.consecutiveMineFailures);
                    this.enteringArena = false;
                    this.tickArenaEntry(level, player);
                    return;
                }
                this.mineInvocationCount++;
                this.logInfo("mine retry invocation={} stateTicks={} navigatorBefore={}", this.mineInvocationCount, this.machine.ticksInState(this.tick), this.navigator.diagnostics());
                this.navigator.mine(0, this.targetBlocks.toArray(Block[]::new));
            }
        } else {
            this.tickArenaEntry(level, player);
        }
    }

    private static BlockPos nearestContainer(Minecraft client, BlockPos pos, int var2) {
        BlockPos pos2 = null;
        double var4 = Double.MAX_VALUE;
        for (int index = pos.getX() - var2; index <= pos.getX() + var2; index++) {
            for (int index2 = pos.getY() - var2; index2 <= pos.getY() + var2; index2++) {
                for (int index3 = pos.getZ() - var2; index3 <= pos.getZ() + var2; index3++) {
                    BlockPos pos3 = new BlockPos(index, index2, index3);
                    if (isContainer(client, pos3)) {
                        double var10 = pos3.distSqr(pos);
                        if (var10 < var4) {
                            pos2 = pos3;
                            var4 = var10;
                        }
                    }
                }
            }
        }
        return pos2;
    }

    private boolean isOutsideMine(LocalPlayer player) {
        if (this.activeMineProfile == null) {
            return false;
        } else {
            BlockPos pos = player.blockPosition();
            BlockPos pos2 = this.activeMineProfile.min();
            BlockPos pos3 = this.activeMineProfile.max();
            return pos.getX() < pos2.getX() || 
                pos.getX() > pos3.getX() || 
                pos.getZ() < pos2.getZ() || 
                pos.getZ() > pos3.getZ() || 
                pos.getY() < pos2.getY() || 
                pos.getY() > pos3.getY() + 1;
        }
    }

    private void observeTargets(List<BlockPos> posList) {
        for (BlockPos pos : posList) {
            this.observedTargetBlocks.add(pos.immutable());
        }
    }

    private boolean hasDeposit() {
        return this.depositMode.is("Chest") && (this.configuredDeposit != null || this.depositTravelCommand != null);
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        this.tick++;
        Minecraft client = event.getClient();
        LocalPlayer player = client.player;
        if (player != null && client.level != null && client.gameMode != null) {
            this.snapshot.capture(player);
            var posList = this.navigator.miningTargets();
            this.observeTargets(posList);
            this.observeAoeTargets(client.level, posList);
            this.updateObservedTargets(client.level);
            if (this.activeMineProfile != null) {
                this.navigator.setMineRenderColor(AccentColors.getAccent());
            }
            if (this.tick >= this.nextMineProfileUpdateTick) {
                ServerProfile serverProfile = PveManagerModule.INSTANCE.resolveServerProfile(client);
                this.updateMineProfile(serverProfile, player, false);
                this.updateToolProfile(serverProfile, player, false);
                this.nextMineProfileUpdateTick = this.tick + 20L;
            }
            boolean claimedByOther = AutomationCoordinator.INSTANCE.isClaimedByOther(this, AutomationResource.INVENTORY);
            if (claimedByOther) {
                if (!this.externalInventoryPaused) {
                    this.externalInventoryPaused = true;
                    this.navigator.cancel();
                    if (!this.machine.is(State.WARPING)) {
                        this.stateActionStarted = false;
                    }
                    this.logInfo("Baritone paused for external inventory action owner={}", AutomationCoordinator.INSTANCE.ownerId(AutomationResource.INVENTORY));
                }
            } else {
                if (this.externalInventoryPaused) {
                    this.externalInventoryPaused = false;
                    this.consecutiveMineFailures = 0;
                    if (!this.machine.is(State.WARPING)) {
                        this.stateActionStarted = false;
                    }
                    this.logInfo("external inventory action settled; resuming state={}", this.machine.state());
                }
                if (this.tick % 100L == 0L) {
                    this.logDiagnostics(client, player, "periodic");
                }
                if (this.machine.is(State.PAUSED) && !this.safetyPaused) {
                    if (this.tick < this.nonSafetyRetryAtTick) {
                        return;
                    }
                    State state = MiningTransitions.resume(this.resumeState, this.hasRoute(), false);
                    this.logInfo("retrying non-safety pause reason={} next={}", this.pauseReason, state);
                    this.transition(state);
                }
                String lastSafetyReason = this.safetyReason(client, player);
                if (lastSafetyReason != null) {
                    if (!lastSafetyReason.equals(this.lastSafetyReason)) {
                        this.logWarn("safety pause reason={} state={}", lastSafetyReason, this.machine.state());
                        this.notifySafetyPause(player, lastSafetyReason);
                        this.logDiagnostics(client, player, "safety-pause");
                        this.lastSafetyReason = lastSafetyReason;
                    }
                    this.pauseForSafety(lastSafetyReason);
                } else {
                    if (this.lastSafetyReason != null) {
                        this.logInfo("safety cleared previousReason={}", this.lastSafetyReason);
                        this.lastSafetyReason = null;
                    }
                    if (this.machine.is(State.PAUSED)) {
                        if (!this.safetyPaused) {
                            return;
                        }
                        this.transition(MiningTransitions.resume(this.resumeState, this.hasRoute(), false));
                        this.logInfo("safety resume state={}", this.machine.state());
                    }
                    switch((State) this.machine.state()) {
                        case IDLE:
                        case PAUSED:
                        case ERROR:
                        default:
                            break;
                        case WARPING:
                            this.signal(Signal.TELEPORT_DONE);
                            break;
                        case ROUTING:
                            this.tickRoute(player, false);
                            break;
                        case MINING:
                            this.tickMining(client.level, player);
                            break;
                        case TO_DEPOSIT:
                            this.tickToDeposit(player);
                            break;
                        case OPENING_DEPOSIT:
                            this.tickOpenDeposit(client, player);
                            break;
                        case DEPOSITING:
                            this.tickDeposit(player);
                            break;
                        case RETURNING:
                            this.tickRoute(player, true);
                    }
                }
            }
        } else {
            if (this.tick % 100L == 0L) {
                this.logInfo("tick skipped: player/level/gameMode missing");
            }
        }
    }

    private String resolveDepositCommand() {
        if (!this.depositMode.is("Chest")) {
            return null;
        } else {
            var optional = SafeCommand.normalize(this.depositCommand.getValue());
            return optional.isPresent() ? (String) optional.get() : this.adapter.homeCommand(PveManagerModule.INSTANCE.resolvedHomeName())
                .orElse(null);
        }
    }

    private void notifySafetyPause(LocalPlayer player, String var2) {
        if ("pickaxe durability".equals(var2)) {
            int var3 = MiningInventory.bestPickaxeSlot(player);
            double var4 = var3 < 0 ? 0.0 : MiningInventory.durabilityPercent(player.getInventory().getItem(var3));
            ChatMessages.info(String.format(
                Locale.ROOT, 
                Translations.localized("AutoMine: paused — pickaxe durability %.1f%%, limit %.1f%% + reserve %d blocks (%s)", "AutoMine: пауза — прочность кирки %.1f%%, лимит %.1f%% + запас %d блоков (%s)"), 
                var4, 
                PveManagerModule.INSTANCE.minimumToolDurability.getValue(), 
                this.toolProfile.maximumBlocksPerBreak(), 
                this.toolProfile.displayName()));
        } else {
            ChatMessages.info(Translations.localized("AutoMine: paused — ", "AutoMine: пауза — ") + Translations.ui(var2));
        }
    }

    private void tickRoute(LocalPlayer player, boolean var2) {
        if (this.routePoints.isEmpty()) {
            this.signal(Signal.ARRIVED);
        } else {
            int values = var2 ? this.routePoints.size() - 1 : this.routeIndex;
            BlockPos pos = this.routePoints.get(values);
            if (!this.stateActionStarted) {
                this.logInfo("route target index={} returning={} pos={} radius={}", values, var2, pos, this.routeRadius.getValue());
                this.navigator.pathTo(pos, this.routeRadius.getValue().intValue());
                this.stateActionStarted = true;
            }
            if (this.navigator.isMining() && this.navigator.isPathing()) {
                this.consecutiveMineFailures = 0;
            }
            if (player.blockPosition().distSqr(pos) <= square(this.routeRadius.getValue() + 0.75)) {
                if (!var2 && ++this.routeIndex < this.routePoints.size()) {
                    this.stateActionStarted = false;
                } else {
                    this.signal(Signal.ARRIVED);
                }
            } else {
                if (this.machine.ticksInState(this.tick) > 1200L) {
                    this.fail();
                }
            }
        }
    }

    private boolean acquireDepositResources() {
        if (this.depositResourcesHeld) {
            return true;
        } else {
            AutomationCoordinator automationCoordinator = AutomationCoordinator.INSTANCE;
            if (!automationCoordinator.isClaimedByOther(this, AutomationResource.INVENTORY) && 
                !automationCoordinator.isClaimedByOther(this, AutomationResource.SCREEN)) {
                this.depositResourcesHeld = this.claim(AutomationResource.INVENTORY, AutomationResource.SCREEN);
                if (this.depositResourcesHeld) {
                    this.logInfo("deposit resources acquired");
                }
                return this.depositResourcesHeld;
            } else {
                if (this.tick % 100L == 0L) {
                    this.logInfo("waiting for deposit resources inventoryOwner={} screenOwner={}", automationCoordinator.ownerId(AutomationResource.INVENTORY), automationCoordinator.ownerId(AutomationResource.SCREEN));
                }
                return false;
            }
        }
    }

    private static boolean isDepositState(State state) {
        return state == State.TO_DEPOSIT || state == State.OPENING_DEPOSIT || state == State.DEPOSITING;
    }

    private void pause(String pauseReason, boolean safetyPaused) {
        if (!this.machine.is(State.PAUSED)) {
            this.resumeState = this.machine.state();
        }
        if (!this.machine.is(State.PAUSED) || !Objects.equals(this.pauseReason, pauseReason) || this.safetyPaused != safetyPaused) {
            this.logWarn(
                "pause reason={} safety={} state={} navigator={}", 
                pauseReason, 
                safetyPaused, 
                this.machine.state(), 
                this.navigator.diagnostics());
        }
        this.pauseReason = pauseReason;
        this.safetyPaused = safetyPaused;
        this.nonSafetyRetryAtTick = safetyPaused ? 0L : this.tick + 100L;
        this.navigator.cancel();
        this.transition(State.PAUSED);
    }

    private String crosshairDescription(Minecraft client) {
        if (client.hitResult instanceof BlockHitResult blockHitResult && blockHitResult.getType() == Type.BLOCK && client.level != null) {
            Block block = client.level.getBlockState(blockHitResult.getBlockPos()).getBlock();
            return BuiltInRegistries.BLOCK.getKey(block) + "@" + blockHitResult.getBlockPos() + " configuredTarget=" + this.targetBlockSet.contains(block);
        } else {
            return "none";
        }
    }

    private String safetyReason(Minecraft client, LocalPlayer player) {
        PveManagerModule pveManagerModule = PveManagerModule.INSTANCE;
        if (player.isAlive() && !(player.getHealth() + player.getAbsorptionAmount() < pveManagerModule.minimumHealth.getValue())) {
            if (!player.isCreative()) {
                int var4 = MiningInventory.bestPickaxeSlot(player);
                if (var4 < 0) {
                    return "pickaxe missing";
                }
                ItemStack item = player.getInventory().getItem(var4);
                if (MiningInventory.remainingDurability(item) <= this.toolProfile.durabilityReserve(item, pveManagerModule.minimumToolDurability.getValue())) {
                    return "pickaxe durability";
                }
            }
            double var10 = pveManagerModule.playerRadius.getValue();
            if (pveManagerModule.pauseNearPlayers.getValue() && var10 > 0.0) {
                double var6 = var10 * var10;
                for (Player player2 : client.level.players()) {
                    if (player2 != player && player2.isAlive() && !player2.isSpectator() && player2.distanceToSqr(player) <= var6) {
                        return "nearby player";
                    }
                }
            }
            return player.containerMenu != player.inventoryMenu && 
                !this.machine.is(State.DEPOSITING) && 
                !this.machine.is(State.OPENING_DEPOSIT) ? "unexpected screen" : null;
        } else {
            return "low health";
        }
    }

    private void transition(State state) {
        State state2 = this.machine.state();
        long var3 = this.machine.ticksInState(this.tick);
        if (this.machine.transition(state, this.tick)) {
            if (isDepositState(state2) && !isDepositState(state)) {
                this.releaseDepositResources();
            }
            this.logInfo("transition {} -> {} tick={} previousStateTicks={}", state2, state, this.tick, var3);
            this.stateActionStarted = false;
            if (state != State.PAUSED) {
                this.pauseReason = null;
                this.safetyPaused = false;
                this.nonSafetyRetryAtTick = 0L;
            }
            if (state == State.MINING) {
                this.activeDeposit = null;
            }
        }
    }

    @Override
    protected void onPveEnable() {
        this.sessionStartedMillis = System.currentTimeMillis();
        this.sessionEndedMillis = 0L;
        this.minedOres = 0;
        this.toolProfile = BulldozerLevel.STANDARD;
        this.observedTargetBlocks.clear();
        this.enteringArena = false;
        this.arenaEntryGoal = null;
        this.arenaEntryStartedTick = 0L;
        this.consecutiveMineFailures = 0;
        this.tick = 0L;
        this.routeIndex = 0;
        this.openedDepositContainer = false;
        this.mineInvocationCount = 0;
        this.lastSafetyReason = null;
        this.depositResourcesHeld = false;
        this.fullInventoryWarningLogged = false;
        this.nonSafetyRetryAtTick = 0L;
        this.externalInventoryPaused = false;
        this.activeMineProfile = null;
        this.nextMineProfileUpdateTick = 0L;
        this.snapshot.capture(Minecraft.getInstance().player);
        ServerProfile serverProfile = PveManagerModule.INSTANCE.resolveServerProfile(Minecraft.getInstance());
        this.adapter = MineServerAdapters.forProfile(serverProfile);
        this.targetBlocks = MiningInventory.resolveBlocks(MiningConfiguration.identifiers(this.targets.getValue()));
        this.targetBlockSet = Set.copyOf(this.targetBlocks);
        if (this.targetBlocks.isEmpty()) {
            throw new IllegalStateException("AutoMine has no valid target blocks");
        } else {
            this.routePoints = MiningConfiguration.route(this.route.getValue()).stream().map(GridPoint::toBlockPos).toList();
            this.depositItemIds = MiningConfiguration.identifiers(this.depositItems.getValue());
            this.configuredDeposit = MiningConfiguration.point(this.depositPosition.getValue()).map(GridPoint::toBlockPos).orElse(null);
            this.depositTravelCommand = this.resolveDepositCommand();
            if (!this.navigator.isAvailable()) {
                throw new IllegalStateException("Baritone is unavailable");
            } else {
                this.navigator.begin(PveManagerModule.INSTANCE.configureNavigation(NavigationPolicy.breakingOnly()));
                LocalPlayer player = Minecraft.getInstance().player;
                this.updateMineProfile(serverProfile, player, true);
                this.updateToolProfile(serverProfile, player, true);
                if (this.activeMineProfile != null) {
                    this.navigator.setMineRenderColor(AccentColors.getAccent());
                }
                this.logConfiguration(serverProfile);
                this.machine.reset(this.tick);
                State state = MiningTransitions.next(this.machine.state(), Signal.START, this.hasRoute(), this.hasDeposit(), false);
                this.logInfo("signal=START state={} next={}", this.machine.state(), state);
                this.transition(state);
            }
        }
    }

    private void logConfiguration(ServerProfile serverProfile) {
        PveManagerModule pveManagerModule = PveManagerModule.INSTANCE;
        if (pveManagerModule.debugLogging.getValue()) {
            LOGGER.info("[AutoMine][settings] mineProfileMode={} selectedProfile={} profileBounds={} detectedServer={} adapter={} routeRadius={} depositMode={} depositPos={} depositCommandSet={} homeName={} freeSlotThreshold={} minHealth={} minDurability={} pauseNearPlayers={} avoidPlayersRadius={}", new Object[] { 
                this.mineProfile.getValue(), this.activeMineProfile == null ? "none" : this.activeMineProfile.id(), this.profileDescription(), serverProfile, this.adapter.getClass()
                .getSimpleName(), this.routeRadius.getValue(), this.depositMode.getValue(), this.configuredDeposit, 
                this.depositTravelCommand != null, pveManagerModule.resolvedHomeName(), this.depositAtFreeSlots.getValue(), pveManagerModule.minimumHealth.getValue(), pveManagerModule.minimumToolDurability.getValue(), pveManagerModule.pauseNearPlayers.getValue(), pveManagerModule.playerRadius.getValue() });
            LOGGER.info("[AutoMine][settings] targetsRaw={} resolvedTargets={} routeRaw={} routePoints={} depositItemsRaw={} resolvedDepositItems={}", new Object[] { this.targets.getValue(), this.resolvedTargetIds(), this.route.getValue(), this.routePoints, this.depositItems.getValue(), this.depositItemIds });
            LOGGER.info("[AutoMine][settings] strictProfile={}", this.navigator.diagnostics());
        }
    }

    private void updateToolProfile(ServerProfile serverProfile, LocalPlayer player, boolean var3) {
        int var4 = player == null ? -1 : MiningInventory.bestPickaxeSlot(player);
        ItemStack stack = var4 < 0 ? ItemStack.EMPTY : player.getInventory().getItem(var4);
        BulldozerLevel toolProfile = BulldozerLevel.detect(serverProfile, stack);
        if (var3 || toolProfile != this.toolProfile) {
            BulldozerLevel bulldozerLevel = this.toolProfile;
            this.toolProfile = toolProfile;
            this.consecutiveMineFailures = 0;
            this.navigator.setMineAoeLevel(toolProfile.bulldozerLevel());
            this.logInfo("tool profile changed previous={} selected={} maxBlocksPerBreak={}", bulldozerLevel.displayName(), toolProfile.displayName(), toolProfile.maximumBlocksPerBreak());
            if (!var3 && this.machine.is(State.MINING)) {
                this.navigator.cancel();
                this.stateActionStarted = false;
            }
        }
    }

    private static boolean isContainer(Minecraft client, BlockPos pos) {
        return client.level != null && 
            client.level.hasChunkAt(pos) && 
            client.level.getBlockState(pos)
            .hasBlockEntity() && 
            isContainerPath(client.level.getBlockState(pos)
            .getBlock()
            .getDescriptionId());
    }

    private void signal(Signal signal) {
        State state = this.machine.state();
        State state2 = MiningTransitions.next(state, signal, this.hasRoute(), this.hasDeposit(), false);
        this.logInfo(
            "signal={} state={} next={} hasRoute={} hasDeposit={} serverWarp={}", 
            signal, 
            state, 
            state2, 
            this.hasRoute(), 
            this.hasDeposit(), 
            false);
        this.transition(state2);
    }

    private List<String> resolvedTargetIds() {
        return this.targetBlocks.stream().map(block -> BuiltInRegistries.BLOCK.getKey(block).toString()).sorted().toList();
    }

    public AutoMineModule() {
        this(NavigationService.INSTANCE);
    }

    public Optional<Profile> getActiveMineProfile() {
        return Optional.ofNullable(this.activeMineProfile);
    }

    AutoMineModule(Navigator navigator) {
        super("AutoMine", "Runs configurable Baritone mining routes with safe deposits", -1, AutomationPriority.BOT, AutomationResource.MOVEMENT, AutomationResource.ROTATION, AutomationResource.NAVIGATION);
        this.targets = this.register(new StringSetting("Targets", DEFAULT_TARGETS, 1024));
        this.route = this.register(new StringSetting("Route", "", 1024));
        this.routeRadius = this.register(new NumberSetting("Route Radius", 2.0, 0.0, 12.0, 1.0, " blocks"));
        this.depositMode = this.register(new ModeSetting("Deposit Mode", "None", "None", "Chest"));
        this.depositPosition = this.register(new StringSetting("Deposit Position", "", 64));
        this.depositCommand = this.register(new StringSetting("Deposit Command", "", 64));
        this.depositItems = this.register(new StringSetting("Deposit Items", DEFAULT_DEPOSIT_ITEMS, 512));
        this.depositAtFreeSlots = this.register(new NumberSetting("Deposit At Free Slots", 2.0, 0.0, 12.0, 1.0, ""));
        this.snapshot = new SavedViewRotation();
        this.machine = new StateMachine<>(State.IDLE);
        this.targetBlocks = List.of();
        this.targetBlockSet = Set.of();
        this.routePoints = List.of();
        this.depositItemIds = Set.of();
        this.resumeState = State.MINING;
        this.observedTargetBlocks = new HashSet<>();
        this.toolProfile = BulldozerLevel.STANDARD;
        this.navigator = navigator;
    }

    public State getState() {
        return this.machine.state();
    }

    private boolean hasRoute() {
        return !this.routePoints.isEmpty();
    }

    private String profileDescription() {
        return this.activeMineProfile == null ? "none" : this.activeMineProfile.id() + " min=" + this.activeMineProfile.min() + " max=" + this.activeMineProfile.max();
    }

    private static void sendCommand(LocalPlayer player, String var1) {
        if (player != null && var1 != null && !var1.isBlank()) {
            player.connection.sendCommand(var1.charAt(0) == '/' ? var1.substring(1) : var1);
        }
    }

    private void updateObservedTargets(ClientLevel level) {
        var iterator = this.observedTargetBlocks.iterator();
        while (iterator.hasNext()) {
            BlockPos pos = (BlockPos) iterator.next();
            if (level.hasChunkAt(pos) && !this.targetBlockSet.contains(level.getBlockState(pos).getBlock())) {
                iterator.remove();
                this.minedOres++;
            }
        }
    }

    @Override
    protected void onPvePreempted(RevocationReason revocationReason) {
        this.logInfo("preempted reason={} state={}", revocationReason, this.machine.state());
        this.cleanup();
    }

    private void fail() {
        this.logWarn("fail state={} stateTicks={} navigator={}", this.machine.state(), this.machine.ticksInState(this.tick), this.navigator.diagnostics());
        this.navigator.cancel();
        this.transition(State.ERROR);
    }

    private boolean shouldRecoverViaSurface(LocalPlayer player) {
        if (this.activeMineProfile != null && player.getBlockY() < this.activeMineProfile.max().getY()) {
            boolean var2 = this.observedTargetBlocks.stream().anyMatch(pos -> pos.getY() > player.getBlockY() + 1);
            return this.consecutiveMineFailures >= 4 || this.consecutiveMineFailures >= 2 && var2;
        } else {
            return false;
        }
    }

    private LocalTargetScan scanNearbyTargets(ClientLevel level, LocalPlayer player) {
        int radius = NavigationPolicy.breakingOnly().mineSearchRadius();
        int var4 = radius * radius;
        BlockPos pos = player.blockPosition();
        LinkedHashMap<String, Integer> map = new LinkedHashMap();
        ArrayList<TargetHit> targetHits = new ArrayList();
        int scannedLoadedBlocks = 0;
        int configuredTargetCount = 0;
        int diamondCount = 0;
        MutableBlockPos pos2 = new MutableBlockPos();
        for (int index = -radius; index <= radius; index++) {
            for (int index2 = -radius; index2 <= radius; index2++) {
                for (int index3 = -radius; index3 <= radius; index3++) {
                    if (index * index + index2 * index2 + index3 * index3 <= var4) {
                        pos2.set(pos.getX() + index, pos.getY() + index2, pos.getZ() + index3);
                        if (level.hasChunkAt(pos2)) {
                            scannedLoadedBlocks++;
                            Block block = level.getBlockState(pos2).getBlock();
                            boolean configured = this.targetBlockSet.contains(block);
                            boolean diamond = block == Blocks.DIAMOND_ORE || block == Blocks.DEEPSLATE_DIAMOND_ORE;
                            if (configured || diamond) {
                                String id = BuiltInRegistries.BLOCK.getKey(block).toString();
                                map.merge(id, 1, Integer::sum);
                                if (configured) {
                                    configuredTargetCount++;
                                }
                                if (diamond) {
                                    diamondCount++;
                                }
                                BlockPos pos3 = pos2.immutable();
                                targetHits.add(new TargetHit(
                                    id, 
                                    pos3, 
                                    Math.sqrt(player.position()
                                    .distanceToSqr(Vec3.atCenterOf(pos3))), 
                                    configured, 
                                    diamond));
                            }
                        }
                    }
                }
            }
        }
        targetHits.sort(Comparator.comparingDouble(TargetHit::distance));
        String nearestDescription = targetHits.isEmpty() ? "none" : targetHits.stream()
            .limit(16L)
            .map(TargetHit::description)
            .reduce((var0, var1x) -> var0 + "; " + var1x)
            .orElse("none") + (targetHits.size() > 16 ? "; +" + (targetHits.size() - 16) + " more" : "");
        return new LocalTargetScan(
            radius, 
            scannedLoadedBlocks, 
            configuredTargetCount, 
            diamondCount, 
            Map.copyOf(map), 
            nearestDescription, 
            targetHits.stream()
            .filter(TargetHit::configured)
            .map(TargetHit::position)
            .toList());
    }

    private boolean sendCommandWithClaim(LocalPlayer player, String var2) {
        AutomationCoordinator automationCoordinator = AutomationCoordinator.INSTANCE;
        if (!automationCoordinator.isClaimedByOther(this, AutomationResource.CHAT) && this.claim(AutomationResource.CHAT)) {
            boolean var4;
            try {
                sendCommand(player, var2);
                var4 = true;
            } finally {
                this.release(AutomationResource.CHAT);
            }
            return var4;
        } else {
            return false;
        }
    }

    private static double square(double var0) {
        return var0 * var0;
    }

    private void cleanup() {
        Minecraft client = Minecraft.getInstance();
        if (this.sessionStartedMillis > 0L) {
            this.sessionEndedMillis = System.currentTimeMillis();
        }
        this.observedTargetBlocks.clear();
        try {
            this.navigator.end();
        } catch (RuntimeException | LinkageError failure) {
        }
        if (client.gameMode != null) {
            client.gameMode.stopDeklaifmvpBlock();
        }
        if (this.openedDepositContainer && client.player != null && client.player.containerMenu != client.player.inventoryMenu) {
            client.player.closeContainer();
        }
        this.releaseDepositResources();
        this.openedDepositContainer = false;
        this.targetBlockSet = Set.of();
        this.externalInventoryPaused = false;
        this.activeMineProfile = null;
        this.nextMineProfileUpdateTick = 0L;
        this.enteringArena = false;
        this.arenaEntryGoal = null;
        this.consecutiveMineFailures = 0;
        this.machine.reset(this.tick);
        this.stateActionStarted = false;
        this.snapshot.restore(client);
    }

    private static boolean isContainerPath(String var0) {
        return var0 != null && 
            (var0.endsWith(".chest") || 
            var0.endsWith(".trapped_chest") || 
            var0.endsWith(".barrel") || 
            var0.contains("shulker_box"));
    }

    private void tickOpenDeposit(Minecraft client, LocalPlayer player) {
        if (this.acquireDepositResources()) {
            if (player.containerMenu != player.inventoryMenu) {
                this.openedDepositContainer = true;
                this.signal(Signal.CONTAINER_OPEN);
            } else {
                if (this.activeDeposit == null || !isContainer(client, this.activeDeposit)) {
                    this.activeDeposit = nearestContainer(client, player.blockPosition(), 6);
                }
                if (this.activeDeposit == null) {
                    if (this.machine.ticksInState(this.tick) > 240L) {
                        this.logWarn("deposit container not found near player={}", player.blockPosition());
                        this.pause("No deposit container found", false);
                    }
                } else if (player.blockPosition().distSqr(this.activeDeposit) > 25.0) {
                    if (!this.stateActionStarted) {
                        this.navigator.pathTo(this.activeDeposit, 3);
                        this.stateActionStarted = true;
                    }
                } else {
                    if (!this.stateActionStarted || this.machine.ticksInState(this.tick) % 20L == 0L) {
                        this.logInfo("opening deposit container pos={}", this.activeDeposit);
                        client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(this.activeDeposit), Direction.UP, this.activeDeposit, false));
                        this.stateActionStarted = true;
                    }
                    if (this.machine.ticksInState(this.tick) > 240L) {
                        this.pause("Deposit container did not open", false);
                    }
                }
            }
        }
    }

    private void logInfo(String var1, Object... values) {
        if (PveManagerModule.INSTANCE.debugLogging.getValue()) {
            LOGGER.info("[AutoMine] " + var1, values);
        }
    }

    private void pauseForSafety(String pauseReason) {
        if (!this.machine.is(State.PAUSED)) {
            this.resumeState = this.machine.state();
        }
        this.pause(pauseReason, true);
    }

    private void tickToDeposit(LocalPlayer player) {
        if (this.acquireDepositResources()) {
            if (!this.stateActionStarted) {
                this.navigator.cancel();
                this.activeDeposit = this.configuredDeposit;
                this.logInfo("deposit travel start configuredPos={} commandConfigured={}", this.activeDeposit, this.depositTravelCommand != null);
                if (this.activeDeposit != null) {
                    this.navigator.pathTo(this.activeDeposit, 3);
                } else {
                    if (this.depositTravelCommand == null) {
                        this.fail();
                        return;
                    }
                    if (!this.sendCommandWithClaim(player, this.depositTravelCommand)) {
                        return;
                    }
                }
                this.stateActionStarted = true;
            }
            if (this.activeDeposit != null) {
                if (player.blockPosition().distSqr(this.activeDeposit) <= 16.0) {
                    this.signal(Signal.ARRIVED);
                } else if (this.machine.ticksInState(this.tick) > 1200L) {
                    this.fail();
                }
            } else {
                if (this.machine.ticksInState(this.tick) >= 80L) {
                    this.signal(Signal.ARRIVED);
                }
            }
        }
    }

    private void tickDeposit(LocalPlayer player) {
        if (this.acquireDepositResources()) {
            AbstractContainerMenu abstractContainerMenu = player.containerMenu;
            if (abstractContainerMenu == player.inventoryMenu) {
                this.pause("Deposit container closed", false);
            } else if (this.machine.ticksInState(this.tick) > 600L) {
                this.pause("Deposit container is full or unresponsive", false);
            } else if (this.machine.ticksInState(this.tick) % 3L == 0L) {
                int var3 = Math.max(0, abstractContainerMenu.slots.size() - 36);
                for (int index = var3; index < abstractContainerMenu.slots.size(); index++) {
                    ItemStack item = abstractContainerMenu.getSlot(index).getItem();
                    if (MiningInventory.isDepositItem(item, this.depositItemIds)) {
                        InventoryClicks.quickMoveSlot(index);
                        return;
                    }
                }
                player.closeContainer();
                this.openedDepositContainer = false;
                this.routeIndex = 0;
                this.signal(Signal.DEPOSIT_DONE);
            }
        }
    }

    record LocalTargetScan(int radius, int scannedLoadedBlocks, int configuredTargetCount, int diamondCount, Map<String, Integer> counts, String nearestDescription, List<BlockPos> targetPositions) {
    }

    public record Status(boolean active, String phase, int minedOres, long elapsedMillis, int knownTargets, String profile, String toolProfile) {
    }

    record TargetHit(String id, BlockPos position, double distance, boolean configured, boolean diamond) {

        private String description() {
            return this.id + "@" + this.position.getX() + "," + this.position.getY() + "," + this.position.getZ() + " d=" + String.format(Locale.ROOT, "%.2f", this.distance) + " selected=" + this.configured + " diamond=" + this.diamond;
        }
    }
}
