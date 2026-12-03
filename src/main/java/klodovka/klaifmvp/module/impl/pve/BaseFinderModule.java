package klodovka.klaifmvp.module.impl.pve;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import klodovka.klaifmvp.automation.AutomationCoordinator.RevocationReason;
import klodovka.klaifmvp.automation.AutomationModule;
import klodovka.klaifmvp.automation.AutomationPriority;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.automation.StateMachine;
import klodovka.klaifmvp.automation.mining.BlockScan;
import klodovka.klaifmvp.automation.mining.MineServerAdapter;
import klodovka.klaifmvp.automation.mining.MineServerAdapters;
import klodovka.klaifmvp.automation.mining.MiningConfiguration;
import klodovka.klaifmvp.automation.mining.MiningConfiguration.GridPoint;
import klodovka.klaifmvp.automation.mining.MiningInventory;
import klodovka.klaifmvp.automation.mining.MiningResume;
import klodovka.klaifmvp.automation.mining.MiningResume.Signal;
import klodovka.klaifmvp.automation.mining.MiningResume.State;
import klodovka.klaifmvp.automation.mining.SavedViewRotation;
import klodovka.klaifmvp.automation.navigation.NavigationPolicy;
import klodovka.klaifmvp.automation.navigation.NavigationService;
import klodovka.klaifmvp.automation.navigation.Navigator;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.StringSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

public final class BaseFinderModule extends AutomationModule {

    public final BooleanSetting serverTransfer;

    private boolean usesServerTransfer;

    private Set<Block> targetBlocks;

    public final NumberSetting scanRadius;

    private static final int TRANSFER_WAIT_TICKS = 80;

    private int bypassSide;

    private final BlockScan scanner;

    private MineServerAdapter adapter;

    private int transferStage;

    private BlockPos foundPosition;

    private long tick;

    private int smartHeight;

    private String pauseReason;

    private long transferStartedTick;

    public final NumberSetting minContainers;

    public final NumberSetting segmentLength;

    public final StringSetting route;

    private final StateMachine<State> machine;

    private BlockPos segmentGoal;

    private int currentAnarchy;

    public final ModeSetting rtpMode;

    private boolean stateActionStarted;

    private static final String DEFAULT_TARGETS = String.join(
        ",", 
        "chest", 
        "trapped_chest", 
        "barrel", 
        "shulker_box", 
        "white_shulker_box", 
        "orange_shulker_box", 
        "magenta_shulker_box", 
        "light_blue_shulker_box", 
        "yellow_shulker_box", 
        "lime_shulker_box", 
        "pink_shulker_box", 
        "gray_shulker_box", 
        "light_gray_shulker_box", 
        "cyan_shulker_box", 
        "purple_shulker_box", 
        "blue_shulker_box", 
        "brown_shulker_box", 
        "green_shulker_box", 
        "red_shulker_box", 
        "black_shulker_box", 
        "ender_chest", 
        "hopper", 
        "spawner", 
        "trial_spawner");

    public final NumberSetting transferInterval;

    private State resumeState;

    private long nextScanTick;

    public final NumberSetting searchHeight;

    public final StringSetting targets = this.register(new StringSetting("Targets", DEFAULT_TARGETS, 512));

    private BlockPos lastProgressPosition;

    private float headingYaw;

    private static final int RTP_WAIT_TICKS = 120;

    public final ModeSetting heightMode;

    private boolean safetyPaused;

    private final SavedViewRotation snapshot;

    private BlockPos lastScanCenter;

    private static final int STUCK_CHECK_TICKS = 160;

    private int routeIndex;

    private long searchStartedTick;

    private final Navigator navigator;

    private long lastProgressTick;

    private List<BlockPos> routePoints;

    private static final int SCAN_BUDGET_PER_TICK = 2048;

    @Subscribe
    public void onTick(GameTickEvent event) {
        this.tick++;
        Minecraft client = event.getClient();
        LocalPlayer player = client.player;
        if (player != null && client.level != null && client.gameMode != null) {
            this.snapshot.capture(player);
            String pauseReason = this.safetyReason(client, player);
            if (pauseReason != null) {
                this.pauseForSafety(pauseReason);
            } else {
                if (this.machine.is(State.PAUSED)) {
                    if (!this.safetyPaused) {
                        return;
                    }
                    this.transition(MiningResume.resume(this.resumeState, this.usesServerTransfer));
                }
                if (this.shouldTransferAgain()) {
                    this.transition(State.SERVER_TRANSFER);
                }
                if (this.machine.state() != State.IDLE && 
                    this.machine.state() != State.ERROR && 
                    this.machine.state() != State.FOUND && 
                    this.machine.state() != State.SERVER_TRANSFER) {
                    this.tickScanner(client, player);
                    if (this.machine.is(State.FOUND)) {
                        return;
                    }
                }
                switch((State) this.machine.state()) {
                    case IDLE:
                    case FOUND:
                    case PAUSED:
                    case ERROR:
                    default:
                        break;
                    case SERVER_TRANSFER:
                        this.tickServerTransfer(player);
                        break;
                    case DESCENDING:
                        this.tickDescend(player);
                        break;
                    case SEARCHING:
                        this.tickSearch(player);
                        break;
                    case BYPASSING:
                        this.tickBypass(player);
                }
            }
        }
    }

    private void transition(State state) {
        if (this.machine.transition(state, this.tick)) {
            this.stateActionStarted = false;
            this.segmentGoal = null;
            if (state != State.PAUSED) {
                this.safetyPaused = false;
                this.pauseReason = null;
            }
            if (state == State.SEARCHING) {
                this.searchStartedTick = this.tick;
            }
        }
    }

    private void pauseForSafety(String pauseReason) {
        if (!this.machine.is(State.PAUSED)) {
            this.resumeState = this.machine.state();
        }
        this.pauseReason = pauseReason;
        this.safetyPaused = true;
        this.navigator.cancel();
        this.transition(State.PAUSED);
    }

    private BlockPos nextSearchGoal(LocalPlayer player) {
        if (!this.routePoints.isEmpty()) {
            return this.routePoints.get(this.routeIndex);
        } else {
            Vec3 vector = horizontalDirection(this.headingYaw);
            Vec3 vector2 = player.position().add(vector.scale(this.segmentLength.getValue()));
            return BlockPos.containing(vector2.x, this.currentSearchHeight(), vector2.z);
        }
    }

    @Override
    protected void onPveEnable() {
        Minecraft client = Minecraft.getInstance();
        this.tick = 0L;
        this.foundPosition = null;
        this.segmentGoal = null;
        this.routeIndex = 0;
        this.currentAnarchy = PveManagerModule.INSTANCE.resolvedAnarchy();
        this.transferStage = 0;
        this.bypassSide = 1;
        this.smartHeight = -60;
        this.headingYaw = client.player == null ? 0.0F : client.player.getYRot();
        this.adapter = MineServerAdapters.forProfile(PveManagerModule.INSTANCE.resolveServerProfile(client));
        this.targetBlocks = Set.copyOf(MiningInventory.resolveBlocks(MiningConfiguration.identifiers(this.targets.getValue())));
        if (this.targetBlocks.isEmpty()) {
            throw new IllegalStateException("BaseFinder has no valid scan targets");
        } else {
            this.routePoints = MiningConfiguration.route(this.route.getValue()).stream().map(GridPoint::toBlockPos).toList();
            this.usesServerTransfer = this.serverTransfer.getValue() && 
                this.adapter.anarchyCommand(this.currentAnarchy)
                .isPresent() && 
                this.adapter.randomTeleportCommand(this.rtpMode.getValue())
                .isPresent();
            if (!this.navigator.isAvailable()) {
                throw new IllegalStateException("Baritone is unavailable");
            } else {
                this.snapshot.capture(client.player);
                this.navigator.begin(PveManagerModule.INSTANCE.configureNavigation(NavigationPolicy.mining()));
                this.scanner.reset();
                this.machine.reset(this.tick);
                this.transition(MiningResume.next(this.machine.state(), Signal.START, this.usesServerTransfer));
            }
        }
    }

    private void tickBypass(LocalPlayer player) {
        if (!this.stateActionStarted) {
            Vec3 vector = horizontalDirection(this.headingYaw);
            Vec3 vector2 = new Vec3(-vector.z, 0.0, vector.x).scale(16.0 * this.bypassSide);
            Vec3 vector3 = player.position().add(vector.scale(24.0)).add(vector2);
            this.segmentGoal = BlockPos.containing(vector3.x, this.currentSearchHeight(), vector3.z);
            this.navigator.pathTo(this.segmentGoal, 2);
            this.stateActionStarted = true;
            this.resetProgress(player);
        }
        if (player.blockPosition().distSqr(this.segmentGoal) <= 9.0 || this.machine.ticksInState(this.tick) > 400L) {
            this.bypassSide *= -1;
            this.headingYaw += 90.0F;
            this.signal(Signal.BYPASS_DONE);
        }
    }

    private boolean stuck(LocalPlayer player) {
        if (this.tick - this.lastProgressTick < 160L) {
            return false;
        } else {
            BlockPos lastProgressPosition = player.blockPosition();
            boolean var3 = this.lastProgressPosition != null && lastProgressPosition.distSqr(this.lastProgressPosition) < 4.0;
            this.lastProgressPosition = lastProgressPosition;
            this.lastProgressTick = this.tick;
            return var3;
        }
    }

    private boolean shouldTransferAgain() {
        return this.usesServerTransfer && 
            this.machine.is(State.SEARCHING) && 
            this.tick - this.searchStartedTick >= this.transferInterval.getValue()
            .longValue() * 60L * 20L;
    }

    private void tickSearch(LocalPlayer player) {
        if (!this.stateActionStarted) {
            this.segmentGoal = this.nextSearchGoal(player);
            this.navigator.pathTo(this.segmentGoal, 2);
            this.stateActionStarted = true;
            this.resetProgress(player);
        }
        if (player.blockPosition().distSqr(this.segmentGoal) <= 9.0) {
            if (!this.routePoints.isEmpty()) {
                this.routeIndex = (this.routeIndex + 1) % this.routePoints.size();
            }
            if (this.heightMode.is("Smart") && this.routePoints.isEmpty()) {
                this.smartHeight += 15;
                if (this.smartHeight > 30) {
                    this.smartHeight = -60;
                }
            }
            this.stateActionStarted = false;
        } else {
            if (this.stuck(player)) {
                this.signal(Signal.PATH_STUCK);
            }
        }
    }

    private void tickServerTransfer(LocalPlayer player) {
        if (!this.stateActionStarted) {
            this.navigator.cancel();
            this.transferStage = 0;
            this.transferStartedTick = this.tick;
            var optional = this.adapter.anarchyCommand(this.currentAnarchy);
            if (optional.isEmpty()) {
                this.signal(Signal.TRANSFER_DONE);
            } else {
                sendCommand(player, (String) optional.get());
                this.stateActionStarted = true;
            }
        } else if (this.transferStage == 0 && this.tick - this.transferStartedTick >= 80L) {
            var optional2 = this.adapter.randomTeleportCommand(this.rtpMode.getValue());
            if (optional2.isEmpty()) {
                this.signal(Signal.TRANSFER_DONE);
            } else {
                sendCommand(player, (String) optional2.get());
                this.transferStage = 1;
                this.transferStartedTick = this.tick;
            }
        } else {
            if (this.transferStage == 1 && this.tick - this.transferStartedTick >= 120L) {
                this.headingYaw = player.getYRot();
                this.currentAnarchy = this.currentAnarchy >= 999 ? 1 : this.currentAnarchy + 1;
                this.signal(Signal.TRANSFER_DONE);
            }
        }
    }

    private void signal(Signal signal) {
        this.transition(MiningResume.next(this.machine.state(), signal, this.usesServerTransfer));
    }

    private void resetProgress(LocalPlayer player) {
        this.lastProgressPosition = player.blockPosition();
        this.lastProgressTick = this.tick;
    }

    BaseFinderModule(Navigator navigator) {
        super("BaseFinder", "Searches configurable routes for container clusters", -1, AutomationPriority.BOT, AutomationResource.MOVEMENT, AutomationResource.ROTATION, AutomationResource.INVENTORY, AutomationResource.CHAT, AutomationResource.NAVIGATION);
        this.route = this.register(new StringSetting("Route", "", 1024));
        this.scanRadius = this.register(new NumberSetting("Scan Radius", 24.0, 12.0, 48.0, 1.0, " blocks"));
        this.minContainers = this.register(new NumberSetting("Minimum Containers", 4.0, 1.0, 32.0, 1.0, ""));
        this.heightMode = this.register(new ModeSetting("Height Mode", "Fixed", "Fixed", "Smart"));
        this.searchHeight = this.register(new NumberSetting("Search Height", -32.0, -60.0, 30.0, 1.0, "Y"));
        this.segmentLength = this.register(new NumberSetting("Tunnel Segment", 48.0, 12.0, 128.0, 4.0, " blocks"));
        this.serverTransfer = this.register(new BooleanSetting("Server Transfer", false));
        this.rtpMode = this.register(new ModeSetting("RTP Mode", "Big", "Small", "Big"));
        this.transferInterval = this.register(new NumberSetting("Transfer Interval", 20.0, 2.0, 120.0, 1.0, "min"));
        this.snapshot = new SavedViewRotation();
        this.scanner = new BlockScan();
        this.machine = new StateMachine<>(State.IDLE);
        this.targetBlocks = Set.of();
        this.routePoints = List.of();
        this.bypassSide = 1;
        this.smartHeight = -60;
        this.resumeState = State.DESCENDING;
        this.navigator = navigator;
    }

    private BlockPos descentTarget(LocalPlayer player) {
        if (!this.routePoints.isEmpty()) {
            BlockPos first = this.routePoints.getFirst();
            return new BlockPos(first.getX(), first.getY(), first.getZ());
        } else {
            return new BlockPos(player.getBlockX(), this.currentSearchHeight(), player.getBlockZ());
        }
    }

    private void cleanup() {
        Minecraft client = Minecraft.getInstance();
        try {
            this.navigator.end();
        } catch (RuntimeException | LinkageError failure) {
        }
        if (client.gameMode != null) {
            client.gameMode.stopDeklaifmvpBlock();
        }
        this.scanner.reset();
        this.machine.reset(this.tick);
        this.stateActionStarted = false;
        this.segmentGoal = null;
        this.snapshot.restore(client);
    }

    private void tickScanner(Minecraft client, LocalPlayer player) {
        if (!this.scanner.isRunning() && 
            this.tick >= this.nextScanTick && 
            (this.lastScanCenter == null || 
            this.lastScanCenter.distSqr(player.blockPosition()) >= square(Math.max(4, this.scanRadius.getValue()
            .intValue() / 3)))) {
            this.lastScanCenter = player.blockPosition();
            this.scanner.begin(this.lastScanCenter, this.scanRadius.getValue().intValue(), this.targetBlocks);
        }
        this.scanner.scan(client.level, 2048).ifPresent(result -> {
            this.scanner.reset();
            this.nextScanTick = this.tick + 40L;
            if (result.matches().size() >= this.minContainers.getValue().intValue()) {
                this.foundPosition = result.nearestTo(player.blockPosition()).orElse(result.scanCenter());
                this.navigator.cancel();
                ChatMessages.info("Container cluster found near " + this.foundPosition.getX() + ", " + this.foundPosition.getY() + ", " + this.foundPosition.getZ());
                this.signal(Signal.CLUSTER_FOUND);
                client.execute(() -> {
                    if (this.isEnabled()) {
                        this.setEnabled(false);
                    }
                });
            }
        });
    }

    public State getState() {
        return this.machine.state();
    }

    @Override
    protected void onPveDisable() {
        this.cleanup();
    }

    private String safetyReason(Minecraft client, LocalPlayer player) {
        PveManagerModule pveManagerModule = PveManagerModule.INSTANCE;
        if (!this.machine.is(State.FOUND) && !this.machine.is(State.ERROR) && !this.machine.is(State.IDLE)) {
            if (player.isAlive() && !(player.getHealth() + player.getAbsorptionAmount() < pveManagerModule.minimumHealth.getValue())) {
                if (!player.isCreative()) {
                    int var4 = MiningInventory.bestPickaxeSlot(player);
                    if (var4 < 0) {
                        return "pickaxe missing";
                    }
                    if (MiningInventory.durabilityPercent(player.getInventory()
                        .getItem(var4)) <= pveManagerModule.minimumToolDurability.getValue()) {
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
                return null;
            } else {
                return "low health";
            }
        } else {
            return null;
        }
    }

    private static void sendCommand(LocalPlayer player, String var1) {
        if (player != null && var1 != null && !var1.isBlank()) {
            player.connection.sendCommand(var1.charAt(0) == '/' ? var1.substring(1) : var1);
        }
    }

    private int currentSearchHeight() {
        return this.heightMode.is("Smart") ? this.smartHeight : this.searchHeight.getValue().intValue();
    }

    private static Vec3 horizontalDirection(float var0) {
        double var1 = Math.toRadians(var0);
        return new Vec3(-Math.sin(var1), 0.0, Math.cos(var1)).normalize();
    }

    public BaseFinderModule() {
        this(NavigationService.INSTANCE);
    }

    private void tickDescend(LocalPlayer player) {
        BlockPos segmentGoal = this.descentTarget(player);
        if (!this.stateActionStarted) {
            this.navigator.pathTo(segmentGoal, 1);
            this.segmentGoal = segmentGoal;
            this.stateActionStarted = true;
            this.resetProgress(player);
        }
        if (player.blockPosition().distSqr(segmentGoal) <= 4.0) {
            this.searchStartedTick = this.tick;
            this.routeIndex = 0;
            this.signal(Signal.DESCENT_DONE);
        } else {
            if (this.stuck(player)) {
                this.signal(Signal.PATH_STUCK);
            }
        }
    }

    private static long square(int var0) {
        return (long) var0 * var0;
    }

    public Optional<BlockPos> getFoundPosition() {
        return Optional.ofNullable(this.foundPosition);
    }

    @Override
    protected void onPvePreempted(RevocationReason revocationReason) {
        this.cleanup();
    }
}
