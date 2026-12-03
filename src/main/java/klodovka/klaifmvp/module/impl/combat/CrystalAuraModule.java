package klodovka.klaifmvp.module.impl.combat;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.combat.AttackKnockback;
import klodovka.klaifmvp.combat.BlockRaycastCache;
import klodovka.klaifmvp.combat.BlockReservations;
import klodovka.klaifmvp.combat.CombatAimGeometry;
import klodovka.klaifmvp.combat.CrystalActionOverlay;
import klodovka.klaifmvp.combat.CrystalActionPlanner;
import klodovka.klaifmvp.combat.CrystalActionPlanner.ActionType;
import klodovka.klaifmvp.combat.CrystalActionPlanner.SolverContext;
import klodovka.klaifmvp.combat.CrystalActionPlanner.SolverParams;
import klodovka.klaifmvp.combat.CrystalActionPlanner.TargetPlan;
import klodovka.klaifmvp.combat.CrystalActionRanking;
import klodovka.klaifmvp.combat.CrystalActionRanking.Choice;
import klodovka.klaifmvp.combat.CrystalPlacement;
import klodovka.klaifmvp.combat.DamageLimits;
import klodovka.klaifmvp.combat.ExplosionActionState.Action;
import klodovka.klaifmvp.combat.ExplosionDamage;
import klodovka.klaifmvp.combat.ExplosionDamage.PlacementFace;
import klodovka.klaifmvp.combat.ExplosionPacing;
import klodovka.klaifmvp.combat.ExplosionPriority;
import klodovka.klaifmvp.combat.FailedPlacementCache;
import klodovka.klaifmvp.combat.InteractionBudget;
import klodovka.klaifmvp.combat.MiningController;
import klodovka.klaifmvp.combat.MiningController.State;
import klodovka.klaifmvp.combat.MovementPredictor;
import klodovka.klaifmvp.combat.MovementPredictor.SimulatedPlayerInput;
import klodovka.klaifmvp.combat.PendingCrystalAttacks;
import klodovka.klaifmvp.combat.PendingPlacements;
import klodovka.klaifmvp.combat.PlacementDelay;
import klodovka.klaifmvp.combat.PlacementRotations;
import klodovka.klaifmvp.combat.PlacementRotations.MatrixPlacement;
import klodovka.klaifmvp.combat.RotationTelemetry;
import klodovka.klaifmvp.combat.TargetPositionHistory;
import klodovka.klaifmvp.event.EventBus;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.DisconnectEvent;
import klodovka.klaifmvp.event.input.KeyboardMovementEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import klodovka.klaifmvp.event.player.PlayerPositionSentEvent;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.event.screen.ScreenOpenEvent;
import klodovka.klaifmvp.friend.FriendManager;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.combat.AnchorAuraModule.Plan;
import klodovka.klaifmvp.render.world.CrystalAuraEspRenderer;
import klodovka.klaifmvp.render.world.WorldRenderContext;
import klodovka.klaifmvp.rotation.RotationManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.MultiSelectSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPickItemFromBlockPacket;
import net.minecraft.network.protocol.game.ServerboundPickItemFromEntityPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector2f;

public final class CrystalAuraModule extends Module implements MinecraftAccess {

    private final TargetPositionHistory velocityTracker;

    private BlockPos visualPlanPos;

    private klodovka.klaifmvp.combat.CrystalActionOverlay.Type visualPlanType;

    private final PendingCrystalAttacks attackCooldown;

    public final MultiSelectSetting safety;

    public final NumberSetting targetRange = this.register(new NumberSetting("Радиус цели", 8.0, 4.0, 12.0, 0.5, " м"));

    private final Deque<PendingDamage> pendingDamage;

    private Item pendingPlacementItem;

    public final NumberSetting minDamage;

    private Vec3 networkFeet;

    public final BooleanSetting megaSpeed;

    private final InteractionBudget actionWindow;

    private BlockPos currentTargetBase;

    private Vec3 attackPosition;

    private final Map<BlockPos, Integer> solidSince;

    private int lastPlacedCrystalTick;

    private int lastPlaceTick;

    public final BooleanSetting renderESP;

    private int knockbackUpdateTick;

    private BlockPos anchorInteractPos;

    private final Map<BlockPos, PendingVisual> pendingVisuals;

    public final BooleanSetting autoObsidian;

    private int noPlanTicks;

    private long lastActionTime;

    private int pendingAttackTick;

    private BlockPos placementAimBase;

    private Player crystalCombatTarget;

    public final BooleanSetting throughWalls;

    private Object activePlayer;

    private EndCrystal aimedCrystal;

    private int digCandidateTicks;

    public final NumberSetting maxSelfDamage;

    public final NumberSetting tickDelay;

    private boolean screenPaused;

    private BlockPos digCandidate;

    private PlacementFace placementAimFace;

    private float networkYaw;

    private Vec3 heldCrystalAim;

    private Plan pendingAnchor;

    public final NumberSetting breakRange;

    private BlockPos lastPlacedCrystalPos;

    private int committedTick;

    private final Map<Integer, Integer> optimizedCrystalRemovals;

    private MatrixPlacement anchorPlacement;

    private final Map<BlockPos, Integer> obsidianHistory;

    private boolean anchorCombatTurn;

    private final PendingPlacements pendingCrystals;

    public final BooleanSetting autoDig;

    private int lastAttackTick;

    private float networkPitch;

    private Object activeLevel;

    public final NumberSetting placeRange = this.register(new NumberSetting("Дальность установки", 4.5, 3.0, 6.0, 0.1, " м"));

    private final CrystalActionOverlay esp;

    private int lastInteractionTick;

    private BlockPos pendingPlacementPos;

    private MovementPredictor knockbackSimulation;

    private Player meleeTarget;

    private PlacementFace pendingPlacementFace;

    private final ExplosionPacing meleeCycle;

    private final Map<BlockPos, BlockState> cachedBlockUpdates;

    private Vec3 anchorInteractAim;

    private float networkEyeHeight;

    private double knockbackSpeed;

    private Vec3 knockbackDirection;

    private boolean networkReady;

    private float attackYaw;

    private boolean attackBlocked;

    private final Map<BlockPos, Integer> placementTicks;

    private final FailedPlacementCache failedPlacements;

    private int activeTicks;

    private int knockbackStartTick;

    private volatile int lastHealthChangeTick;

    private volatile long stateGeneration;

    private final PlacementDelay crystalPlacementCooldown;

    private Vec3 placementAimPoint;

    private Plan anchorAimPlan;

    private int awaitTicks;

    private final Map<BlockPos, Integer> blacklist;

    private int pendingPlacementTick;

    private EndCrystal pendingAttack;

    private float attackKnockback;

    private Player pendingMeleeTarget;

    private final ExplosionPriority combatTurn;

    private Item placementAimItem;

    public final NumberSetting predictTicks;

    private boolean executeExplode(EndCrystal aimedCrystal) {
        this.visualPlanPos = null;
        this.visualPlanType = null;
        if (aimedCrystal == null || 
            aimedCrystal.isRemoved() || 
            !aimedCrystal.isAlive() || 
            this.lastAttackTick == mc.player.tickCount || 
            this.attackCooldown.pending(mc.player.tickCount)
            .contains(aimedCrystal.getId())) {
            return false;
        } else if (!this.safeCrystalExplosion(aimedCrystal)) {
            return false;
        } else if (!this.isActionReady()) {
            return false;
        } else {
            AutoTotemModule enabled = ModuleManager.INSTANCE.getEnabled(AutoTotemModule.class);
            if (enabled != null && 
                enabled.hasPendingTotemSwap() && 
                ExplosionDamage.calculateDamage(aimedCrystal.position(), mc.player) > 0.0F) {
                return false;
            } else {
                float var3 = this.attackRange();
                Vec3 eyePosition = mc.player.getEyePosition();
                if (ExplosionDamage.distanceSquaredToBox(eyePosition, aimedCrystal.getBoundingBox()) > var3 * var3) {
                    return false;
                } else {
                    Vec3 vector = this.aimedCrystal == aimedCrystal && 
                        this.heldCrystalAim != null && 
                        aimedCrystal.getBoundingBox()
                        .deflate(0.05)
                        .contains(this.heldCrystalAim) && 
                        eyePosition.distanceToSqr(this.heldCrystalAim) <= var3 * var3 && 
                        ExplosionDamage.isRayClearOfBlocks(eyePosition, this.heldCrystalAim, null, List.of()) ? this.heldCrystalAim : null;
                    if (vector == null) {
                        vector = this.matrixMode() ? ExplosionDamage.getCrystalAimPoint(aimedCrystal, eyePosition, var3, true) : ExplosionDamage.getBestCrystalAimPoint(aimedCrystal, eyePosition, var3, this.allowThroughWalls());
                    }
                    if (vector == null) {
                        return false;
                    } else {
                        Vec3 heldCrystalAim = CombatAimGeometry.insetAim(aimedCrystal.getBoundingBox(), vector);
                        Vector2f vector2 = this.matrixMode() ? PlacementRotations.INSTANCE.calculateCrystalRotation(aimedCrystal, heldCrystalAim, var3) : PlacementRotations.calculateRotationToPoint(eyePosition, heldCrystalAim);
                        if (vector2 != null && RotationTelemetry.INSTANCE.rotateTo(vector2.x, vector2.y, this.matrixMode())) {
                            this.heldCrystalAim = heldCrystalAim;
                            this.aimedCrystal = aimedCrystal;
                            this.pendingAttack = aimedCrystal;
                            this.pendingAttackTick = mc.player.tickCount;
                            return true;
                        } else {
                            return false;
                        }
                    }
                }
            }
        }
    }

    private boolean validPlacementAim(BlockPos pos, Item item) {
        if (pos.equals(this.placementAimBase) && item == this.placementAimItem && this.placementAimPoint != null) {
            if (item == Items.END_CRYSTAL ? ExplosionDamage.isPlaceableSupport(mc.level.getBlockState(pos)) : this.placementAimFace != null) {
                Vec3 eyePosition = mc.player.getEyePosition();
                Vector2f vector = PlacementRotations.quantizeRotation(PlacementRotations.calculateRotationToPoint(eyePosition, this.placementAimPoint), mc.player.getYRot(), mc.player.getXRot());
                BlockPos pos2 = item == Items.END_CRYSTAL ? pos : this.placementAimFace.neighbor();
                if (item != Items.END_CRYSTAL && mc.level.getBlockState(pos2).is(Blocks.RESPAWN_ANCHOR)) {
                    return false;
                } else {
                    BlockHitResult blockHitResult = this.tracePlacement(
                        pos2, 
                        eyePosition, 
                        vector.x, 
                        vector.y, 
                        this.placementRange(), 
                        this.allowThroughWalls());
                    return blockHitResult != null && 
                        this.visibleInteractionFace(blockHitResult) && 
                        (item == Items.END_CRYSTAL || 
                        blockHitResult.getBlockPos()
                        .relative(blockHitResult.getDirection())
                        .equals(pos));
                }
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private AABB predictTargetBox(Player player) {
        int var2 = this.predictTicks.getValue().intValue();
        AABB boundingBox = player.getBoundingBox();
        if (BlockPos.betweenClosedStream(boundingBox).anyMatch(pos -> mc.level.getBlockState(pos).is(Blocks.COBWEB))) {
            return boundingBox;
        } else if (!this.hasKnockbackPrediction(player)) {
            if (var2 <= 0) {
                return boundingBox;
            } else {
                AABB bounds = MovementPredictor.predict(player, var2).boundingBox;
                return bounds != null ? bounds : boundingBox;
            }
        } else {
            MovementPredictor movementPredictor = this.knockbackSimulation.copy();
            for (int index = 0; index < Math.max(var2, 3); index++) {
                movementPredictor.tick();
            }
            return movementPredictor.boundingBox != null ? movementPredictor.boundingBox : boundingBox;
        }
    }

    static boolean canTargetWithCrystals(Player player) {
        return player != null && 
            player.isAlive() && 
            !player.isBlocking() && 
            (!player.isUsingItem() || 
            !player.getUseItem()
            .is(Items.SHIELD));
    }

    private long webHoldMillis() {
        PlayerInfo playerInfo = mc.player.connection.getPlayerInfo(mc.player.getUUID());
        int var2 = playerInfo == null ? 0 : Math.max(0, playerInfo.getLatency());
        return Math.clamp(var2 + 100L, 150L, 400L);
    }

    private boolean allowThroughWalls() {
        return this.throughWalls.getValue();
    }

    private boolean runAnchorAura() {
        AnchorAuraModule enabled = ModuleManager.INSTANCE.getEnabled(AnchorAuraModule.class);
        if (enabled == null) {
            return false;
        } else {
            Plan anchorAimPlan = enabled.plan(this.pendingSelfDamage());
            if (anchorAimPlan == null) {
                return false;
            } else {
                boolean var3 = anchorAimPlan.action() == Action.PLACE;
                double range = enabled.range(anchorAimPlan.action() == Action.EXPLODE);
                Vector2f vector;
                if (var3) {
                    boolean var7 = anchorAimPlan.equals(this.anchorAimPlan) && 
                        this.anchorPlacement != null && 
                        !mc.level.getBlockState(this.anchorPlacement.neighbor())
                        .canBeReplaced() && 
                        this.anchorPlacement.neighbor()
                        .relative(this.anchorPlacement.side())
                        .equals(anchorAimPlan.pos()) && 
                        mc.player.getEyePosition()
                        .distanceToSqr(this.anchorPlacement.aim()) <= range * range;
                    if (!var7) {
                        this.anchorPlacement = PlacementRotations.INSTANCE.findPlacementTarget(anchorAimPlan.pos(), range, enabled.allowThroughWalls());
                        this.anchorAimPlan = anchorAimPlan;
                    }
                    if (this.anchorPlacement == null) {
                        enabled.rejectCurrent();
                        return false;
                    }
                    vector = PlacementRotations.calculateRotationToPoint(mc.player.getEyePosition(), this.anchorPlacement.aim());
                } else {
                    if (anchorAimPlan.pos().equals(this.anchorInteractPos) && this.anchorInteractAim != null) {
                        Vector2f vector2 = PlacementRotations.calculateRotationToPoint(mc.player.getEyePosition(), this.anchorInteractAim);
                        if (this.tracePlacement(
                            anchorAimPlan.pos(), 
                            mc.player.getEyePosition(), 
                            vector2.x, 
                            vector2.y, 
                            range, 
                            enabled.allowThroughWalls()) == null) {
                            this.anchorInteractAim = null;
                        }
                    }
                    if (!anchorAimPlan.pos()
                        .equals(this.anchorInteractPos) || 
                        this.anchorInteractAim == null || 
                        mc.player.getEyePosition()
                        .distanceToSqr(this.anchorInteractAim) > range * range) {
                        Vector2f blockRotation = PlacementRotations.INSTANCE.findBlockRotation(anchorAimPlan.pos(), range, enabled.allowThroughWalls());
                        BlockHitResult blockHitResult = blockRotation == null ? null : this.tracePlacement(
                            anchorAimPlan.pos(), 
                            mc.player.getEyePosition(), 
                            blockRotation.x, 
                            blockRotation.y, 
                            range, 
                            enabled.allowThroughWalls());
                        this.anchorInteractPos = anchorAimPlan.pos();
                        this.anchorInteractAim = blockHitResult == null ? null : blockHitResult.getLocation();
                    }
                    vector = this.anchorInteractAim == null ? null : PlacementRotations.calculateRotationToPoint(mc.player.getEyePosition(), this.anchorInteractAim);
                }
                if (vector == null) {
                    enabled.rejectCurrent();
                    return false;
                } else if (!RotationTelemetry.INSTANCE.rotateTo(vector.x, vector.y, enabled.matrixMode())) {
                    return false;
                } else {
                    this.pendingAnchor = anchorAimPlan;
                    this.anchorCombatTurn = true;
                    this.combatTurn.anchorPrepared();
                    BlockReservations.reserve(this, anchorAimPlan.pos());
                    if (enabled.renderESP.getValue()) {
                        this.visualPlanPos = anchorAimPlan.pos();
                        this.visualPlanType = klodovka.klaifmvp.combat.CrystalActionOverlay.Type.ANCHOR;
                    }
                    return true;
                }
            }
        }
    }

    private void disengageIfIdle() {
        if (!this.screenPaused && mc.gui.screen() == null) {
            AnchorAuraModule enabled = ModuleManager.INSTANCE.getEnabled(AnchorAuraModule.class);
            if (enabled != null && enabled.keepsAim()) {
                if (RotationManager.isActive() && !RotationManager.isClientOnly()) {
                    RotationTelemetry.INSTANCE.rotateTo(RotationManager.getServerYaw(), RotationManager.getServerPitch(), enabled.matrixMode());
                }
            } else if (!this.holdCrystalAim()) {
                this.heldCrystalAim = null;
                RotationManager.beginDisengage();
            }
        }
    }

    private boolean runWebTrap() {
        return this.runWebTrap(false);
    }

    @Subscribe(priority = -1000)
    public void onScreenOpen(ScreenOpenEvent event) {
        if (event.getScreen() != null) {
            this.pauseForScreen();
        }
    }

    private void updateKnockbackPrediction() {
        if (this.knockbackSimulation != null) {
            int knockbackUpdateTick = mc.player.tickCount;
            int var2 = knockbackUpdateTick - this.knockbackStartTick;
            if (var2 < 0 || var2 > 10 || this.knockbackSimulation.player.isRemoved()) {
                this.knockbackSimulation = null;
            } else if (this.knockbackUpdateTick != knockbackUpdateTick) {
                this.knockbackUpdateTick = knockbackUpdateTick;
                Player player = this.knockbackSimulation.player;
                double var4 = (player.getX() - player.xo) * this.knockbackDirection.x + (player.getZ() - player.zo) * this.knockbackDirection.z;
                if (!(var4 < this.knockbackSpeed * 0.5) || var2 > 1 && this.knockbackSimulation.onGround) {
                    this.knockbackSimulation = null;
                } else {
                    this.knockbackSimulation.tick();
                }
            }
        }
    }

    private List<ItemEntity> getProtectedItems() {
        return this.safety.isSelected("Ресурсы") && 
            mc.level != null && 
            mc.player != null ? mc.level.getEntitiesOfClass(ItemEntity.class, mc.player.getBoundingBox()
            .inflate(24.0), itemEntity -> itemEntity.isAlive() && 
            isProtectedItem(itemEntity.getItem())) : List.of();
    }

    public CrystalAuraModule() {
        super("CrystalAura", "Автоматически ставит и взрывает кристаллы края с обходами Matrix/Grim", ModuleCategory.COMBAT, 0);
        this.breakRange = this.register(new NumberSetting("Дальность взрыва", 3.0, 1.0, 6.0, 0.1, " м"));
        this.minDamage = this.register(new NumberSetting("Мин. урон врагу", 3.0, 1.0, 20.0, 0.5, ""));
        this.maxSelfDamage = this.register(new NumberSetting("Макс. урон себе", 8.0, 0.0, 20.0, 0.5, ""));
        this.tickDelay = this.register(new NumberSetting("Задержка в тиках", 0.0, 0.0, 5.0, 1.0, " тиков"));
        this.megaSpeed = this.register(new BooleanSetting("Мега скорость", false));
        this.predictTicks = this.register(new NumberSetting("Предикт тиков", 2.0, 0.0, 4.0, 1.0, " тика"));
        this.autoObsidian = this.register(new BooleanSetting("Ставить обсидиан", true));
        this.autoDig = this.register(new BooleanSetting("Авто подкоп", true));
        this.throughWalls = this.register(new BooleanSetting("Бахать через стены", true));
        this.renderESP = this.register(new BooleanSetting("Визуализация", true));
        this.safety = this.register(new MultiSelectSetting("Не взрывать", List.of("Друзей"), "Друзей", "Ресурсы"));
        this.pendingVisuals = new HashMap<>();
        this.pendingCrystals = new PendingPlacements();
        this.blacklist = new HashMap<>();
        this.obsidianHistory = new HashMap<>();
        this.placementTicks = new ConcurrentHashMap<>();
        this.optimizedCrystalRemovals = new HashMap<>();
        this.cachedBlockUpdates = new ConcurrentHashMap<>();
        this.velocityTracker = new TargetPositionHistory();
        this.esp = new CrystalActionOverlay();
        this.solidSince = new HashMap<>();
        this.pendingDamage = new ArrayDeque<>();
        this.lastInteractionTick = -100;
        this.committedTick = -100;
        this.knockbackDirection = Vec3.ZERO;
        this.failedPlacements = new FailedPlacementCache();
        this.lastAttackTick = -100;
        this.lastPlaceTick = -100;
        this.lastHealthChangeTick = -100;
        this.lastPlacedCrystalTick = -100;
        this.actionWindow = new InteractionBudget();
        this.attackCooldown = new PendingCrystalAttacks();
        this.crystalPlacementCooldown = new PlacementDelay();
        this.networkFeet = Vec3.ZERO;
        this.pendingPlacementTick = -100;
        this.meleeCycle = new ExplosionPacing();
        this.pendingAttackTick = -100;
        this.combatTurn = new ExplosionPriority();
    }

    private boolean runSnowTrap() {
        return this.runSnowTrap(false);
    }

    private int findHotbarSlot(Item item) {
        if (mc.player == null) {
            return -1;
        } else {
            for (int index = 0; index < 9; index++) {
                ItemStack item2 = mc.player.getInventory().getItem(index);
                if (!item2.isEmpty() && item2.is(item)) {
                    return index;
                }
            }
            return -1;
        }
    }

    public Player getCurrentTarget() {
        if (mc.player != null && mc.level != null && this.activeLevel == mc.level && this.activePlayer == mc.player) {
            AnchorAuraModule enabled = ModuleManager.INSTANCE.getEnabled(AnchorAuraModule.class);
            Player player = enabled == null ? null : enabled.getCurrentTarget();
            if (this.anchorCombatTurn && player != null) {
                return player;
            } else {
                return this.isEnabled() && 
                    this.hasCrystalItems() && 
                    this.crystalCombatTarget != null && 
                    this.crystalCombatTarget.isAlive() && 
                    !this.crystalCombatTarget.isRemoved() && 
                    this.crystalCombatTarget.level() == mc.level && 
                    !this.crystalCombatTarget.isSpectator() && 
                    ExplosionDamage.distanceSquaredToBox(mc.player.getEyePosition(), this.crystalCombatTarget.getBoundingBox()) <= this.targetRange.getValue() * this.targetRange.getValue() ? this.crystalCombatTarget : player;
            }
        } else {
            return null;
        }
    }

    private void prepareTick(PlayerTickEvent event) {
        this.pendingMeleeTarget = null;
        this.anchorCombatTurn = false;
        this.crystalCombatTarget = null;
        this.pendingAnchor = null;
        this.visualPlanPos = null;
        this.visualPlanType = null;
        this.clearPendingPlacement();
        this.pendingAttack = null;
        this.pendingAttackTick = -100;
        if (this.activeLevel != mc.level || this.activePlayer != mc.player) {
            MiningController.INSTANCE.stopMining(this);
            this.resetState();
        }
        if (mc.player != null && mc.level != null && mc.gameMode != null && !mc.player.isSpectator()) {
            int var2 = mc.player.tickCount;
            this.optimizedCrystalRemovals.entrySet().removeIf(entry -> {
                if (var2 < entry.getValue()) {
                    return false;
                } else {
                    if (mc.level.getEntity(entry.getKey()) instanceof EndCrystal endCrystal) {
                        mc.level.removeEntity(endCrystal.getId(), RemovalReason.DISCARDED);
                    }
                    return true;
                }
            });
            if (mc.gui.screen() == null && mc.mouseHandler.isMouseGrabbed()) {
                this.screenPaused = false;
                if (!this.hasCrystalItems()) {
                    this.heldCrystalAim = null;
                    this.aimedCrystal = null;
                    MiningController.INSTANCE.stopMining(this);
                }
                AnchorAuraModule enabled = ModuleManager.INSTANCE.getEnabled(AnchorAuraModule.class);
                if (enabled != null && !enabled.hasRequiredItems()) {
                    enabled.reset();
                }
                WebTrapModule enabled2 = ModuleManager.INSTANCE.getEnabled(WebTrapModule.class);
                boolean var5 = enabled2 != null && enabled2.wantsPlacement();
                SnowTrapModule enabled3 = ModuleManager.INSTANCE.getEnabled(SnowTrapModule.class);
                boolean var7 = enabled3 != null && enabled3.needsExecutor();
                if (!this.hasCrystalItems() && (enabled == null || !enabled.hasRequiredItems()) && !var5 && !var7) {
                    this.pauseForScreen();
                } else if (this.actionWindow.canAct() && !this.manualInteraction()) {
                    this.cleanExpiredData();
                    this.updateVisualConfirmations();
                    this.updateKnockbackPrediction();
                    MiningController.INSTANCE.updateMiningTick();
                    this.updateMiningConfirmation();
                    if (!this.runWebTrap(true) && !this.runSnowTrap(true)) {
                        if (this.runMeleeCombo()) {
                            MiningController.INSTANCE.stopMining(this);
                        } else if (!this.hasCrystalItems()) {
                            if (!this.runAnchorAura() && !this.runWebTrap() && !this.runSnowTrap()) {
                                this.disengageIfIdle();
                            }
                        } else if (this.combatTurn.anchorFirst(enabled != null && enabled.prefersWaterCombat()) && this.runAnchorAura()) {
                            MiningController.INSTANCE.stopMining(this);
                        } else {
                            var nearbyEnemies = this.getNearbyEnemies();
                            if (nearbyEnemies.isEmpty()) {
                                this.velocityTracker.reset();
                                this.knockbackSimulation = null;
                                MiningController.INSTANCE.stopMining(this);
                                if (!this.runAnchorAura() && !this.runWebTrap() && !this.runSnowTrap()) {
                                    this.disengageIfIdle();
                                }
                            } else {
                                Vec3 eyePosition = mc.player.getEyePosition();
                                float selfHealthLimit = Math.max(0.0F, mc.player.getHealth() + mc.player.getAbsorptionAmount() - DamageLimits.healthReserve(this.hasOffhandTotem()) - this.pendingSelfDamage());
                                SolverParams solverParams = new SolverParams(
                                    this.placementRange(), 
                                    this.attackRange(), 
                                    this.minDamage.getValue()
                                    .floatValue(), 
                                    this.maxSelfDamage.getValue()
                                    .floatValue(), 
                                    selfHealthLimit, 
                                    this.findHotbarSlot(Items.END_CRYSTAL) != -1, 
                                    this.autoObsidian.getValue() && 
                                    this.findHotbarSlot(Items.OBSIDIAN) != -1, 
                                    this.allowThroughWalls(), 
                                    this.allowThroughWalls() && 
                                    (!this.matrixMode() || 
                                    MiningController.canDigThroughMatrixWalls()), 
                                    this.allowThroughWalls(), 
                                    this.getNearbyFriends(), 
                                    this.matrixMode(), 
                                    this.currentTargetBase, 
                                    this, 
                                    this.getProtectedItems());
                                boolean actionReady = this.isActionReady();
                                Player crystalCombatTarget = (Player) nearbyEnemies.getFirst();
                                TargetPlan targetPlan = null;
                                TargetPlan targetPlan2 = null;
                                Choice choice = null;
                                HashSet<BlockPos> posList = new HashSet<>(this.placementTicks.keySet());
                                this.pendingVisuals.forEach((pos, pendingVisual) -> {
                                    if (pendingVisual.type() == klodovka.klaifmvp.combat.CrystalActionOverlay.Type.OBSIDIAN) {
                                        posList.add(pos);
                                    }
                                });
                                HashSet set = new HashSet<>(this.blacklist.keySet());
                                set.addAll(this.pendingCrystals.blockedBases());
                                HashMap<Player, AABB> map = new HashMap();
                                HashMap<Player, TargetPlan> map2 = new HashMap();
                                for (int index = 0; index < Math.min(3, nearbyEnemies.size()); index++) {
                                    Player player = (Player) nearbyEnemies.get(index);
                                    AABB bounds = this.predictTargetBox(player);
                                    map.put(player, bounds);
                                    if (actionReady) {
                                        TargetPlan existingCrystalExplodeExcluding = CrystalActionPlanner.findExistingCrystalExplodeExcluding(
                                            player, 
                                            bounds, 
                                            eyePosition, 
                                            solverParams, 
                                            this.attackCooldown.pending(mc.player.tickCount));
                                        if (existingCrystalExplodeExcluding != null) {
                                            map2.put(player, existingCrystalExplodeExcluding);
                                        }
                                    }
                                }
                                for (int index2 = 0; index2 < Math.min(3, nearbyEnemies.size()); index2++) {
                                    Player player2 = (Player) nearbyEnemies.get(index2);
                                    if (map2.isEmpty() || map2.containsKey(player2)) {
                                        boolean tracking = this.velocityTracker.isTracking(player2);
                                        if (tracking) {
                                            this.velocityTracker.update(player2);
                                        }
                                        SolverContext solverContext = new SolverContext(
                                            this.autoDig.getValue() && 
                                            !this.hasKnockbackPrediction(player2), 
                                            set, 
                                            this.obsidianHistory.keySet(), 
                                            MiningController.INSTANCE.isMining(this) ? MiningController.INSTANCE.getMiningPos() : null, 
                                            MiningController.INSTANCE.isMining(this) ? MiningController.INSTANCE.getBreakProgress() : 0.0F, 
                                            tracking ? this.velocityTracker.getAverageSpeed() : 0.0F, 
                                            this.currentTargetBase, 
                                            posList, 
                                            this.awaitTicks);
                                        AABB bounds2 = (AABB) map.get(player2);
                                        TargetPlan targetPlan3 = (TargetPlan) map2.get(player2);
                                        TargetPlan targetPlan4 = targetPlan3 == null ? CrystalActionPlanner.solvePlacementPlanPreferImmediate(
                                            player2, 
                                            bounds2, 
                                            eyePosition, 
                                            solverParams, 
                                            solverContext) : null;
                                        TargetPlan targetPlan5 = targetPlan3 != null ? targetPlan3 : targetPlan4;
                                        if (targetPlan5 != null) {
                                            BlockPos pos2 = targetPlan5.base() != null ? targetPlan5.base() : targetPlan5.pos();
                                            Vec3 vector = targetPlan5.crystal() != null ? targetPlan5.crystal()
                                                .position() : (pos2 == null ? player2.position() : ExplosionDamage.getCrystalPosition(pos2));
                                            boolean inAttackRange = ExplosionDamage.distanceSquaredToCrystal(eyePosition, vector) <= solverParams.explodeRange() * solverParams.explodeRange();
                                            boolean preferred = this.currentTargetBase != null && 
                                                (this.currentTargetBase.equals(targetPlan5.pos()) || 
                                                this.currentTargetBase.equals(targetPlan5.base()));
                                            Choice choice2 = new Choice(
                                                targetPlan5, 
                                                CrystalActionPlanner.scoreDamage(
                                                targetPlan5.enemyDamage(), 
                                                targetPlan5.selfDamage(), 
                                                player2, 
                                                bounds2, 
                                                vector), 
                                                inAttackRange, 
                                                preferred, 
                                                eyePosition.distanceToSqr(vector));
                                            Choice choice3 = CrystalActionRanking.best(choice, choice2);
                                            if (choice3 == choice2) {
                                                choice = choice2;
                                                crystalCombatTarget = player2;
                                                targetPlan = targetPlan3;
                                                targetPlan2 = targetPlan4;
                                            }
                                        }
                                    }
                                }
                                this.crystalCombatTarget = crystalCombatTarget;
                                if (!this.velocityTracker.isTracking(crystalCombatTarget)) {
                                    this.velocityTracker.update(crystalCombatTarget);
                                }
                                if (targetPlan != null) {
                                    if (actionReady) {
                                        MiningController.INSTANCE.stopMining(this);
                                        this.executeExplode(targetPlan.crystal());
                                    }
                                } else if (!actionReady || !this.tryLastPlacedCrystal(crystalCombatTarget, solverParams)) {
                                    boolean canPlace = CrystalPlacement.canPlace(targetPlan2 == null ? null : targetPlan2.action(), this.findHotbarSlot(Items.END_CRYSTAL) >= 0 && 
                                        this.isPlacementReady(Items.END_CRYSTAL), this.findHotbarSlot(Items.OBSIDIAN) >= 0 && 
                                        this.isPlacementReady(Items.OBSIDIAN));
                                    if (!canPlace && this.runAnchorAura()) {
                                        MiningController.INSTANCE.stopMining(this);
                                    } else if (!actionReady || 
                                        targetPlan2 != null && 
                                        targetPlan2.action() == ActionType.DIG || 
                                        MiningController.INSTANCE.isMining(this) || 
                                        !this.checkAndPlaceDefensiveObsidian(crystalCombatTarget)) {
                                        if (targetPlan2 == null) {
                                            if (++this.noPlanTicks <= 6 && 
                                                !this.hasKnockbackPrediction(crystalCombatTarget) && 
                                                MiningController.INSTANCE.isMining(this)) {
                                                BlockPos miningPos = MiningController.INSTANCE.getMiningPos();
                                                if (!this.blacklist.containsKey(miningPos) && 
                                                    ExplosionDamage.isSolidBreakableBlock(mc.level.getBlockState(miningPos)) && 
                                                    !ExplosionDamage.hasWaterAround(miningPos) && 
                                                    ExplosionDamage.distanceSquaredToBlock(eyePosition, miningPos) <= this.placeRange.getValue() * this.placeRange.getValue()) {
                                                    this.executeDig(miningPos);
                                                    return;
                                                }
                                            }
                                            MiningController.INSTANCE.stopMining(this);
                                            if (!this.runWebTrap() && !this.runSnowTrap()) {
                                                this.disengageIfIdle();
                                            }
                                        } else {
                                            this.noPlanTicks = 0;
                                            if (targetPlan2.action() == ActionType.AWAIT) {
                                                this.awaitTicks++;
                                                this.activeTicks = 0;
                                                this.currentTargetBase = targetPlan2.clears() != null ? targetPlan2.clears() : targetPlan2.base();
                                                this.committedTick = mc.player.tickCount;
                                                if (targetPlan2.base() != null) {
                                                    BlockReservations.reserve(this, targetPlan2.base());
                                                }
                                                MiningController.INSTANCE.stopMining(this);
                                                this.digCandidate = null;
                                                this.digCandidateTicks = 0;
                                            } else {
                                                if (++this.activeTicks >= 20) {
                                                    this.awaitTicks = 0;
                                                }
                                                this.currentTargetBase = targetPlan2.clears() != null ? targetPlan2.clears() : targetPlan2.base();
                                                this.committedTick = mc.player.tickCount;
                                                switch(targetPlan2.action()) {
                                                    case PLACE_CRYSTAL:
                                                    case PLACE_OBSIDIAN:
                                                        if (targetPlan2.action() != ActionType.PLACE_CRYSTAL || 
                                                            this.canPlaceCrystal(targetPlan2.pos())) {
                                                            this.showPlacementPlan(targetPlan2.pos(), targetPlan2.action() == ActionType.PLACE_CRYSTAL ? Items.END_CRYSTAL : Items.OBSIDIAN);
                                                            MiningController.INSTANCE.stopMining(this);
                                                            this.digCandidate = null;
                                                            this.digCandidateTicks = 0;
                                                            Item item = targetPlan2.action() == ActionType.PLACE_CRYSTAL ? Items.END_CRYSTAL : Items.OBSIDIAN;
                                                            if (this.isPlacementReady(item)) {
                                                                this.executePlace(targetPlan2.pos(), item);
                                                            }
                                                        }
                                                        break;
                                                    case DIG:
                                                        if (!targetPlan2.pos().equals(this.digCandidate)) {
                                                            this.digCandidate = targetPlan2.pos();
                                                            this.digCandidateTicks = 1;
                                                        } else {
                                                            this.digCandidateTicks++;
                                                        }
                                                        this.executeDig(targetPlan2.pos());
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        MiningController.INSTANCE.stopMining(this);
                    }
                }
            } else {
                this.pauseForScreen();
            }
        } else {
            MiningController.INSTANCE.stopMining(this);
            this.velocityTracker.reset();
        }
    }

    public static boolean controlsBlockBreaking() {
        return MiningController.INSTANCE.isMiningAny();
    }

    static boolean isProtectedItem(ItemStack stack) {
        return !stack.isEmpty() && 
            (stack.is(Items.TOTEM_OF_UNDYING) || 
            stack.is(Items.ENCHANTED_GOLDEN_APPLE) || 
            stack.is(Items.NETHERITE_CHESTPLATE) || 
            stack.is(Items.NETHERITE_HELMET) || 
            stack.is(Items.NETHERITE_LEGGINGS) || 
            stack.is(Items.NETHERITE_BOOTS) || 
            stack.is(Items.ELYTRA) || 
            stack.is(Items.NETHERITE_INGOT) || 
            stack.is(Items.NETHERITE_SCRAP) || 
            stack.is(Items.ANCIENT_DEBRIS) || 
            stack.is(ItemTags.SHULKER_BOXES));
    }

    private void executeAnchorAction() {
        AnchorAuraModule enabled = ModuleManager.INSTANCE.getEnabled(AnchorAuraModule.class);
        Plan plan = this.pendingAnchor;
        if (enabled != null && 
            enabled.hasRequiredItems() && 
            plan != null && 
            enabled.safeCurrent(this.pendingSelfDamage()) && 
            !mc.player.isShiftKeyDown()) {
            boolean var3 = plan.action() == Action.PLACE;
            BlockState blockState = mc.level.getBlockState(plan.pos());
            if (var3 ? AnchorAuraModule.canReplaceWithAnchor(blockState) : blockState.is(Blocks.RESPAWN_ANCHOR)) {
                if (plan.action() != Action.CHARGE || AnchorAuraModule.charges(blockState) == 0) {
                    if (plan.action() != Action.EXPLODE || AnchorAuraModule.charges(blockState) >= 1) {
                        int var5 = var3 ? this.findHotbarSlot(Items.RESPAWN_ANCHOR) : (plan.action() == Action.CHARGE ? this.findHotbarSlot(Items.GLOWSTONE) : enabled.detonationSlot());
                        if (var5 >= 0) {
                            BlockPos pos = var3 ? this.anchorPlacement.neighbor() : plan.pos();
                            double var7 = enabled.range(plan.action() == Action.EXPLODE);
                            BlockHitResult blockHitResult = this.tracePlacement(
                                pos, 
                                mc.player.getEyePosition(), 
                                mc.player.getYRot(), 
                                mc.player.getXRot(), 
                                var7, 
                                enabled.allowThroughWalls());
                            BlockHitResult blockHitResult2 = this.tracePlacement(
                                pos, 
                                this.networkEye(), 
                                this.networkYaw, 
                                this.networkPitch, 
                                var7, 
                                enabled.allowThroughWalls());
                            if (blockHitResult != null && 
                                blockHitResult2 != null && 
                                (!var3 || 
                                blockHitResult2.getBlockPos()
                                .relative(blockHitResult2.getDirection())
                                .equals(plan.pos()))) {
                                int selectedSlot = mc.player.getInventory().getSelectedSlot();
                                long lastActionTime = this.lastActionTime;
                                long var14 = this.actionWindow.blockUsesSent();
                                mc.player.getInventory().setSelectedSlot(var5);
                                try {
                                    this.interactWithBlock(blockHitResult2);
                                } finally {
                                    mc.player.getInventory().setSelectedSlot(selectedSlot);
                                    this.lastActionTime = lastActionTime;
                                }
                                if (this.actionWindow.blockUsesSent() == var14) {
                                    enabled.alignmentFailed();
                                } else {
                                    this.combatTurn.anchorSent(plan.action() == Action.EXPLODE);
                                    enabled.sent(plan);
                                    BlockRaycastCache.INSTANCE.invalidate();
                                    if (enabled.renderESP.getValue()) {
                                        this.esp.confirmed(plan.pos(), klodovka.klaifmvp.combat.CrystalActionOverlay.Type.ANCHOR, System.currentTimeMillis());
                                    }
                                    if (plan.action() == Action.EXPLODE) {
                                        this.meleeCycle.explosionSent();
                                        float damage = AnchorAuraModule.damage(plan.pos(), mc.player, mc.player.getBoundingBox());
                                        if (damage > 0.0F) {
                                            this.pendingDamage.addLast(new PendingDamage(mc.player.tickCount, damage));
                                        }
                                    }
                                }
                            } else {
                                enabled.alignmentFailed();
                            }
                        }
                    }
                }
            }
        }
    }

    @Subscribe
    public void onMotionPost(PlayerPositionSentEvent event) {
        if (event.isMovementAllowed() && 
            mc.player != null && 
            mc.gui.screen() == null && 
            mc.mouseHandler.isMouseGrabbed() && 
            !RotationManager.isClientOnly()) {
            RotationTelemetry.INSTANCE.observe(mc.player.getYRot(), mc.player.getXRot(), System.currentTimeMillis());
        }
    }

    private BlockHitResult traceSnowPickup(float var1, float var2) {
        Vec3 eyePosition = mc.player.getEyePosition();
        Vec3 vector = eyePosition.add(PlacementRotations.getLookVector(var2, var1).scale(mc.player.blockInteractionRange()));
        return mc.level.clip(new ClipContext(eyePosition, vector, Block.OUTLINE, Fluid.SOURCE_ONLY, mc.player));
    }

    private boolean acceptableSelfDamage(Vec3 vector, float var2) {
        if (DamageLimits.withinLimit(var2, this.maxSelfDamage.getValue().floatValue())) {
            return true;
        } else {
            for (Player player : this.getNearbyEnemies()) {
                float var5 = ExplosionDamage.calculateDamage(vector, player, this.predictTargetBox(player));
                if (var5 > var2) {
                    return true;
                }
            }
            return false;
        }
    }

    private void handlePlacementResult(BlockPos pos, boolean var2) {
        if (var2) {
            this.failedPlacements.confirmed(pos);
            this.blacklist.remove(pos);
        } else {
            if (this.failedPlacements.failed(pos, mc.player.tickCount)) {
                this.blacklist.put(pos.immutable(), mc.player.tickCount + 40);
                if (pos.equals(this.currentTargetBase)) {
                    this.currentTargetBase = null;
                }
            }
        }
    }

    private EndCrystal getCrystalAt(BlockPos pos) {
        if (mc.level != null && pos != null) {
            AABB crystalBoundingBox = ExplosionDamage.getCrystalBoundingBox(pos);
            var entitiesOfClass = mc.level.getEntitiesOfClass(EndCrystal.class, crystalBoundingBox, endCrystal -> endCrystal.isAlive() && 
                !endCrystal.isRemoved());
            return entitiesOfClass.isEmpty() ? null : (EndCrystal) entitiesOfClass.get(0);
        } else {
            return null;
        }
    }

    private boolean tryLastPlacedCrystal(Player player, SolverParams solverParams) {
        if (this.lastPlacedCrystalPos == null) {
            return false;
        } else {
            int var3 = mc.player.tickCount - this.lastPlacedCrystalTick;
            EndCrystal crystalAt = this.getCrystalAt(this.lastPlacedCrystalPos);
            if (var3 >= 0 && var3 <= 40 && (crystalAt != null || var3 < Math.max(4, this.serverResponseTicks()))) {
                if (crystalAt == null) {
                    return false;
                } else {
                    float var5 = this.selfDamageAtExecution(crystalAt.position());
                    float var6 = ExplosionDamage.calculateDamage(crystalAt.position(), player, this.predictTargetBox(player));
                    if (!CrystalActionPlanner.isDamageAcceptable(var5, var6, solverParams, this.lastPlacedCrystalPos.below())) {
                        this.lastPlacedCrystalPos = null;
                        return false;
                    } else {
                        return this.executeExplode(crystalAt);
                    }
                }
            } else {
                this.lastPlacedCrystalPos = null;
                return false;
            }
        }
    }

    private void pauseForScreen() {
        if (!this.screenPaused) {
            this.screenPaused = true;
            this.heldCrystalAim = null;
            this.aimedCrystal = null;
            this.clearPendingPlacement();
            this.pendingAnchor = null;
            this.pendingAttack = null;
            this.pendingAttackTick = -100;
            this.visualPlanPos = null;
            this.visualPlanType = null;
            MiningController.INSTANCE.stopMining(this);
            RotationTelemetry rotationTelemetry = RotationTelemetry.INSTANCE;
            boolean var2 = rotationTelemetry.ownsAppliedRotation(RotationManager.getServerYaw(), RotationManager.getServerPitch()) || 
                rotationTelemetry.hasAppliedRotation() && 
                RotationManager.isDisengaging();
            if (var2 && RotationManager.isActive() && !RotationManager.isClientOnly()) {
                RotationManager.clearToFreeLook();
            }
            rotationTelemetry.reset();
        }
    }

    private List<Player> getNearbyFriends() {
        if (mc.player != null && mc.level != null && this.safety.isSelected("Друзей")) {
            double var1 = Math.max(this.placeRange.getValue(), this.breakRange.getValue()) + 14.0;
            Vec3 eyePosition = mc.player.getEyePosition();
            ArrayList<Player> players = new ArrayList();
            for (Player player : mc.level.players()) {
                if (player != mc.player && 
                    player.isAlive() && 
                    !player.isSpectator() && 
                    FriendManager.INSTANCE.isFriend(player.getGameProfile()
                    .name()) && 
                    eyePosition.distanceTo(player.position()) <= var1) {
                    players.add(player);
                }
            }
            return players;
        } else {
            return List.of();
        }
    }

    public void afterMeleeAttack(Player player) {
        Vec3 vector = this.attackPosition;
        this.attackPosition = null;
        AuraModule enabled = ModuleManager.INSTANCE.getEnabled(AuraModule.class);
        if (vector != null && !this.attackBlocked && enabled != null && !AuraModule.isCombatSuppressed() && AuraModule.target == player) {
            MovementPredictor knockbackSimulation = MovementPredictor.fromPlayer(player, SimulatedPlayerInput.guessInput(player));
            Vec3 vector2 = knockbackSimulation.velocity;
            knockbackSimulation.velocity = AttackKnockback.applyAttack(
                player, 
                vector2, 
                knockbackSimulation.onGround, 
                vector, 
                this.attackYaw, 
                this.attackKnockback);
            Vec3 vector3 = new Vec3(knockbackSimulation.velocity.x - vector2.x / 2.0, 0.0, knockbackSimulation.velocity.z - vector2.z / 2.0);
            this.knockbackSpeed = vector3.horizontalDistance();
            this.knockbackDirection = this.knockbackSpeed > 0.0 ? vector3.scale(1.0 / this.knockbackSpeed) : Vec3.ZERO;
            this.knockbackSimulation = knockbackSimulation;
            this.knockbackStartTick = this.knockbackUpdateTick = mc.player.tickCount;
        }
    }

    @Subscribe
    public void onPlayerTick(PlayerTickEvent event) {
        if (event.getPhase() == klodovka.klaifmvp.event.player.PlayerTickEvent.Phase.PRE) {
            ExplosionDamage.beginPlanning();
            try {
                this.prepareTick(event);
            } finally {
                ExplosionDamage.endPlanning();
            }
            if (this.pendingMeleeTarget == null) {
                this.holdCrystalAim();
            }
            this.executePreparedActions();
        }
    }

    private boolean safeCrystalExplosion(EndCrystal endCrystal) {
        if (!canTargetWithCrystals(this.crystalCombatTarget)) {
            return false;
        } else {
            float var2 = this.selfDamageAtExecution(endCrystal.position());
            AutoTotemModule enabled = ModuleManager.INSTANCE.getEnabled(AutoTotemModule.class);
            return DamageLimits.survives(
                var2, 
                this.pendingSelfDamage(), 
                mc.player.getHealth(), 
                mc.player.getAbsorptionAmount(), 
                this.hasOffhandTotem()) && 
                this.acceptableSelfDamage(endCrystal.position(), var2) && 
                (var2 <= 0.0F || 
                this.hasOffhandTotem() || 
                enabled == null || 
                !enabled.hasPendingTotemSwap()) && 
                !this.protectedExplosion(endCrystal.position());
        }
    }

    private void showPlacementPlan(BlockPos pos, Item item) {
        this.visualPlanType = item == Items.END_CRYSTAL ? klodovka.klaifmvp.combat.CrystalActionOverlay.Type.CRYSTAL : (item == Items.OBSIDIAN ? klodovka.klaifmvp.combat.CrystalActionOverlay.Type.OBSIDIAN : null);
        this.visualPlanPos = this.visualPlanType == null ? null : (item == Items.END_CRYSTAL ? pos.above().immutable() : pos.immutable());
    }

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPhase() == klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase.POST) {
            if (event.getPacket() instanceof ClientboundSetHealthPacket || 
                event.getPacket() instanceof ClientboundPlayerPositionPacket || 
                event.getPacket() instanceof ClientboundBlockUpdatePacket || 
                event.getPacket() instanceof ClientboundSectionBlocksUpdatePacket) {
                ClientLevel level = mc.level;
                long var3 = this.stateGeneration;
                mc.execute(() -> {
                    if (this.stateGeneration == var3 && 
                        mc.player != null && 
                        mc.level == level && 
                        mc.getConnection() != null && 
                        mc.getConnection()
                        .getConnection() == event.getConnection()) {
                        this.handleReceivedPacket(event);
                    }
                });
            }
        }
    }

    private void updateMiningConfirmation() {
        MiningController miningController = MiningController.INSTANCE;
        if (miningController.isMining(this) && miningController.getState() == State.BROKEN) {
            BlockPos pos = miningController.getMiningPos().immutable();
            miningController.stopMining(this);
            BlockState blockState = this.cachedBlockUpdates.remove(pos);
            if (blockState == null || ExplosionDamage.isSolidBreakableBlock(blockState)) {
                this.placementTicks.put(pos, mc.player.tickCount);
                if (blockState != null) {
                    this.cachedBlockUpdates.put(pos, blockState);
                }
            }
        }
        int var4 = mc.player.tickCount;
        this.placementTicks.entrySet().removeIf(entry -> {
            BlockPos key = entry.getKey();
            BlockState blockState2 = this.cachedBlockUpdates.remove(key);
            if (blockState2 == null) {
                BlockState blockState3 = mc.level.getBlockState(key);
                if (ExplosionDamage.isSolidBreakableBlock(blockState3)) {
                    if (var4 - this.solidSince.computeIfAbsent(key, pos2 -> var4) >= 2) {
                        blockState2 = blockState3;
                    }
                } else {
                    this.solidSince.remove(key);
                }
            }
            int var6 = var4 - entry.getValue();
            if (blockState2 == null && var6 >= 0 && var6 <= 20) {
                return false;
            } else {
                this.solidSince.remove(key);
                if (blockState2 != null && ExplosionDamage.isSolidBreakableBlock(blockState2)) {
                    this.blacklist.put(key, var4 + 40);
                }
                return true;
            }
        });
    }

    private void handleBlockStateUpdate(BlockPos pos, BlockState blockState) {
        WebTrapModule enabled = ModuleManager.INSTANCE.getEnabled(WebTrapModule.class);
        if (enabled != null) {
            enabled.confirm(pos, blockState.is(Blocks.COBWEB), System.currentTimeMillis());
        }
        SnowTrapModule enabled2 = ModuleManager.INSTANCE.getEnabled(SnowTrapModule.class);
        if (enabled2 != null) {
            enabled2.confirm(pos, blockState.is(Blocks.POWDER_SNOW), System.currentTimeMillis());
        }
        AnchorAuraModule enabled3 = ModuleManager.INSTANCE.getEnabled(AnchorAuraModule.class);
        if (enabled3 != null) {
            enabled3.confirm(pos, blockState);
        }
        PendingVisual pendingVisual = this.pendingVisuals.get(pos);
        if (pendingVisual != null && pendingVisual.type() == klodovka.klaifmvp.combat.CrystalActionOverlay.Type.OBSIDIAN) {
            this.pendingVisuals.remove(pos);
            if (!blockState.is(Blocks.OBSIDIAN)) {
                this.obsidianHistory.remove(pos);
                this.handlePlacementResult(pos, false);
            }
            if (blockState.is(Blocks.OBSIDIAN) && System.currentTimeMillis() <= pendingVisual.deadline()) {
                this.handlePlacementResult(pos, true);
                this.esp.confirmed(pos, pendingVisual.type(), System.currentTimeMillis());
            }
        }
        if (this.placementTicks.containsKey(pos) || pos.equals(MiningController.INSTANCE.getMiningPos())) {
            this.cachedBlockUpdates.put(pos.immutable(), blockState);
        }
    }

    private TargetPlan findPlacementAfterMelee(Player player, Vec3 vector, SolverParams solverParams, SolverContext solverContext) {
        AuraModule enabled = ModuleManager.INSTANCE.getEnabled(AuraModule.class);
        if (enabled != null && 
            !AuraModule.isCombatSuppressed() && 
            AuraModule.target == player && 
            !player.isBlocking() && 
            !this.hasKnockbackPrediction(player) && 
            !(ExplosionDamage.distanceSquaredToBox(vector, player.getBoundingBox()) > enabled.attackRange.getValue() * enabled.attackRange.getValue()) && 
            !BlockPos.betweenClosedStream(player.getBoundingBox())
            .anyMatch(pos -> mc.level.getBlockState(pos)
            .is(Blocks.COBWEB))) {
            MovementPredictor movementPredictor = MovementPredictor.fromPlayer(player, SimulatedPlayerInput.guessInput(player));
            Vec3 vector2 = mc.player.position();
            movementPredictor.velocity = AttackKnockback.applyAttack(
                player, 
                movementPredictor.velocity, 
                movementPredictor.onGround, 
                vector2, 
                AttackKnockback.yawToTarget(vector2, player), 
                AttackKnockback.strength(mc.player.isSprinting()));
            for (int index = 0; index < Math.max(3, this.predictTicks.getValue().intValue()); index++) {
                movementPredictor.tick();
            }
            if (movementPredictor.boundingBox == null) {
                return null;
            } else {
                SolverContext solverContext2 = new SolverContext(
                    false, 
                    solverContext.blacklist(), 
                    solverContext.obsidianHistory(), 
                    solverContext.miningPos(), 
                    solverContext.digProgress(), 
                    0.0F, 
                    solverContext.preferredBase(), 
                    solverContext.pendingPlacements(), 
                    solverContext.awaitTicks());
                TargetPlan targetPlan = CrystalActionPlanner.solvePlacementPlan(
                    player, 
                    movementPredictor.boundingBox, 
                    vector, 
                    solverParams, 
                    solverContext2);
                return targetPlan == null || 
                    targetPlan.action() != ActionType.PLACE_OBSIDIAN && 
                    targetPlan.action() != ActionType.PLACE_CRYSTAL ? null : targetPlan;
            }
        } else {
            return null;
        }
    }

    private boolean canPlaceCrystal(BlockPos pos) {
        return !this.pendingCrystals.blocks(pos) && 
            ExplosionDamage.isPlaceableSupport(mc.level.getBlockState(pos)) && 
            mc.level.getBlockState(pos.above())
            .isAir() && 
            !ExplosionDamage.isEntityBlocking(pos.above());
    }

    private BlockHitResult tracePlacement(BlockPos pos, Vec3 vector, float var3, float var4, double var5, boolean var7) {
        Vec3 vector2 = vector.add(PlacementRotations.getLookVector(var4, var3).scale(var5));
        BlockHitResult blockHitResult = var7 ? mc.level.getBlockState(pos)
            .getShape(mc.level, pos)
            .clip(vector, vector2, pos) : mc.level.clip(new ClipContext(
            vector, 
            vector2, 
            Block.OUTLINE, 
            Fluid.NONE, 
            mc.player));
        return blockHitResult != null && 
            blockHitResult.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK && 
            blockHitResult.getBlockPos()
            .equals(pos) ? blockHitResult : null;
    }

    private boolean visibleInteractionFace(BlockHitResult blockHitResult) {
        if (!this.networkReady) {
            return false;
        } else {
            VoxelShape shape = mc.level.getBlockState(blockHitResult.getBlockPos()).getShape(mc.level, blockHitResult.getBlockPos());
            if (shape.isEmpty()) {
                return false;
            } else {
                AABB bounds = shape.bounds().move(blockHitResult.getBlockPos());
                return CombatAimGeometry.visibleFace(bounds, blockHitResult.getDirection(), this.networkEye()) && 
                    CombatAimGeometry.visibleFace(bounds, blockHitResult.getDirection(), mc.player.getEyePosition());
            }
        }
    }

    private void resetState() {
        this.meleeCycle.reset();
        this.pendingMeleeTarget = null;
        this.meleeTarget = null;
        this.anchorCombatTurn = false;
        this.crystalCombatTarget = null;
        this.screenPaused = false;
        this.combatTurn.reset();
        this.pendingAnchor = null;
        this.anchorPlacement = null;
        this.anchorAimPlan = null;
        this.anchorInteractPos = null;
        this.anchorInteractAim = null;
        this.placementAimBase = null;
        this.placementAimItem = null;
        this.placementAimFace = null;
        this.placementAimPoint = null;
        this.stateGeneration++;
        RotationTelemetry.INSTANCE.reset();
        this.pendingAttack = null;
        this.pendingAttackTick = -100;
        this.actionWindow.tickEnded();
        this.attackCooldown.reset();
        this.crystalPlacementCooldown.reset();
        this.networkReady = false;
        this.networkFeet = mc.player == null ? Vec3.ZERO : mc.player.position();
        this.activeLevel = mc.level;
        this.activePlayer = mc.player;
        BlockReservations.release(this);
        BlockRaycastCache.INSTANCE.invalidate();
        this.pendingDamage.clear();
        this.solidSince.clear();
        this.awaitTicks = this.activeTicks = this.digCandidateTicks = 0;
        this.digCandidate = null;
        this.noPlanTicks = 0;
        this.lastActionTime = 0L;
        this.knockbackSimulation = null;
        this.attackPosition = null;
        this.lastInteractionTick = this.committedTick = -100;
        this.blacklist.clear();
        this.obsidianHistory.clear();
        this.placementTicks.clear();
        this.optimizedCrystalRemovals.clear();
        this.cachedBlockUpdates.clear();
        this.velocityTracker.reset();
        this.esp.clear();
        this.visualPlanPos = null;
        this.visualPlanType = null;
        this.pendingVisuals.clear();
        this.pendingCrystals.reset();
        this.heldCrystalAim = null;
        this.aimedCrystal = null;
        this.currentTargetBase = null;
        this.failedPlacements.reset();
        this.lastAttackTick = -100;
        this.lastPlaceTick = -100;
        this.lastHealthChangeTick = -100;
        this.lastPlacedCrystalPos = null;
        this.lastPlacedCrystalTick = -100;
        this.pendingPlacementPos = null;
        this.pendingPlacementItem = null;
        this.pendingPlacementFace = null;
        this.pendingPlacementTick = -100;
    }

    public void releaseCombatExecutor() {
        if (!this.isEnabled() && 
            ModuleManager.INSTANCE.getEnabled(WebTrapModule.class) == null && 
            ModuleManager.INSTANCE.getEnabled(SnowTrapModule.class) == null && 
            ModuleManager.INSTANCE.getEnabled(AnchorAuraModule.class) == null) {
            EventBus.unsubscribe(this);
            MiningController.INSTANCE.stopMining(this);
            this.resetState();
            RotationManager.beginDisengage();
        }
    }

    private boolean hasKnockbackPrediction(Player player) {
        return this.knockbackSimulation != null && this.knockbackSimulation.player == player;
    }

    @Override
    public void onDisable() {
        MiningController.INSTANCE.stopMining(this);
        this.resetState();
        RotationManager.beginDisengage();
    }

    private boolean isActionReady() {
        if (this.megaSpeed.getValue()) {
            return !this.matrixMode() || this.knockbackSimulation != null;
        } else {
            long var1 = this.tickDelay.getValue().intValue() * 50L;
            return this.matrixMode() && this.knockbackSimulation != null || System.currentTimeMillis() - this.lastActionTime >= var1;
        }
    }

    public void renderWorld(CrystalAuraEspRenderer crystalAuraEspRenderer, WorldRenderContext worldRenderContext) {
        AnchorAuraModule enabled = ModuleManager.INSTANCE.getEnabled(AnchorAuraModule.class);
        if ((this.isEnabled() && 
            this.renderESP.getValue() || 
            enabled != null && 
            enabled.renderESP.getValue()) && 
            mc.level != null && 
            this.activeLevel == mc.level) {
            this.esp.render(
                crystalAuraEspRenderer, 
                mc.gameRenderer.mainRenderTarget(), 
                worldRenderContext, 
                this.visualPlanPos, 
                this.visualPlanType, 
                System.currentTimeMillis());
        } else {
            this.esp.clear();
            crystalAuraEspRenderer.release();
        }
    }

    private void placeCrystalDirectly(BlockPos pos) {
        if (this.canPlaceCrystal(pos) && this.safeCrystalPlacement(pos)) {
            if (!this.protectedExplosion(Vec3.atBottomCenterOf(pos.above())) && this.isPlacementReady(Items.END_CRYSTAL)) {
                if (this.lastInteractionTick != mc.player.tickCount) {
                    int hotbarSlot = this.findHotbarSlot(Items.END_CRYSTAL);
                    if (hotbarSlot != -1) {
                        BlockHitResult blockHitResult = this.calculateCrystalHitResult(pos);
                        if (blockHitResult == null) {
                            this.handlePlacementResult(pos, false);
                        } else if (!this.visibleInteractionFace(blockHitResult)) {
                            this.placementAimPoint = null;
                        } else {
                            int selectedSlot = mc.player.getInventory().getSelectedSlot();
                            mc.player.getInventory().setSelectedSlot(hotbarSlot);
                            long var5 = this.actionWindow.blockUsesSent();
                            boolean var7;
                            try {
                                var7 = this.interactWithBlock(blockHitResult);
                            } finally {
                                mc.player.getInventory().setSelectedSlot(selectedSlot);
                            }
                            if (!var7 && this.actionWindow.blockUsesSent() == var5) {
                                this.handlePlacementResult(pos, false);
                            } else {
                                this.lastInteractionTick = mc.player.tickCount;
                                this.lastActionTime = System.currentTimeMillis();
                                this.pendingCrystals.sent(pos, mc.player.tickCount, this.serverResponseTicks());
                                this.crystalPlacementCooldown.placed(mc.player.tickCount);
                                this.combatTurn.crystalPrepared();
                                this.lastPlaceTick = mc.player.tickCount;
                                this.lastPlacedCrystalPos = pos.above().immutable();
                                this.lastPlacedCrystalTick = mc.player.tickCount;
                                if (pos.equals(this.currentTargetBase)) {
                                    this.currentTargetBase = null;
                                }
                                this.pendingVisuals.put(pos.immutable(), new PendingVisual(klodovka.klaifmvp.combat.CrystalActionOverlay.Type.CRYSTAL, System.currentTimeMillis() + 2000L));
                                BlockRaycastCache.INSTANCE.invalidate();
                            }
                        }
                    }
                }
            }
        }
    }

    public static boolean controlsRotation() {
        return mc.player != null && 
            mc.gui.screen() == null && 
            mc.mouseHandler.isMouseGrabbed() && 
            RotationTelemetry.INSTANCE.ownsTick(mc.player.tickCount);
    }

    @Subscribe(priority = -1000)
    public void onInput(KeyboardMovementEvent event) {
        if (mc.gui.screen() != null || !mc.mouseHandler.isMouseGrabbed()) {
            this.pauseForScreen();
        } else if (mc.player != null && 
            RotationTelemetry.INSTANCE.ownsTick(mc.player.tickCount) && 
            RotationManager.isActive() && 
            !RotationManager.isClientOnly()) {
            Vec2 vector = RotationTelemetry.correctMovement(RotationManager.getFreeYaw(), mc.player.getYRot(), event.getMoveVector());
            Input keyPresses = event.getKeyPresses();
            event.setMoveVector(vector);
            event.setKeyPresses(new Input(
                vector.y > 0.0F, 
                vector.y < 0.0F, 
                vector.x > 0.0F, 
                vector.x < 0.0F, 
                keyPresses.jump(), 
                keyPresses.shift(), 
                keyPresses.sprint()));
        }
    }

    private boolean runMeleeCombo() {
        AuraModule enabled = ModuleManager.INSTANCE.getEnabled(AuraModule.class);
        Player meleeTarget = AuraModule.target instanceof Player player ? player : null;
        if (this.meleeTarget != meleeTarget) {
            this.meleeTarget = meleeTarget;
            this.meleeCycle.reset();
        }
        boolean var8 = managesMelee() && 
            enabled != null && 
            meleeTarget != null && 
            enabled.canExplosiveComboAttack(meleeTarget) && 
            !BowAimbotModule.controlsRotation();
        if (!this.meleeCycle.request(mc.player.tickCount, var8)) {
            return false;
        } else {
            Vec3 eyePosition = mc.player.getEyePosition();
            AABB bounds = meleeTarget.getBoundingBox().deflate(0.05);
            Vec3 vector = new Vec3(Math.clamp(eyePosition.x, bounds.minX, bounds.maxX), Math.clamp(eyePosition.y, bounds.minY, bounds.maxY), Math.clamp(eyePosition.z, bounds.minZ, bounds.maxZ));
            Vector2f vector2 = PlacementRotations.calculateRotationToPoint(eyePosition, vector);
            if (!RotationTelemetry.INSTANCE.rotateTo(vector2.x, vector2.y, this.matrixMode())) {
                return false;
            } else {
                this.pendingMeleeTarget = meleeTarget;
                return true;
            }
        }
    }

    private boolean protectedExplosion(Vec3 vector) {
        return ExplosionDamage.calculateDamageToEntities(vector, this.getNearbyFriends()) > 0.5F || 
            CrystalActionPlanner.wouldHitResources(vector, this.getProtectedItems());
    }

    private void updateVisualConfirmations() {
        long time = System.currentTimeMillis();
        this.pendingVisuals.entrySet().removeIf(entry -> {
            PendingVisual pendingVisual = entry.getValue();
            if (time > pendingVisual.deadline()) {
                if (pendingVisual.type() == klodovka.klaifmvp.combat.CrystalActionOverlay.Type.OBSIDIAN && 
                    !mc.level.getBlockState(entry.getKey())
                    .is(Blocks.OBSIDIAN)) {
                    this.obsidianHistory.remove(entry.getKey());
                    this.handlePlacementResult(entry.getKey(), false);
                }
                return true;
            } else if (pendingVisual.type() == klodovka.klaifmvp.combat.CrystalActionOverlay.Type.CRYSTAL && 
                this.getCrystalAt(entry.getKey()
                .above()) != null) {
                this.pendingCrystals.confirmed(entry.getKey());
                this.handlePlacementResult(entry.getKey(), true);
                this.esp.confirmed(entry.getKey().above(), pendingVisual.type(), time);
                return true;
            } else {
                return false;
            }
        });
    }

    public static boolean managesMelee() {
        if (mc.player != null && 
            mc.level != null && 
            AuraModule.target instanceof Player && 
            mc.player.getMainHandItem()
            .is(ItemTags.SWORDS)) {
            CrystalAuraModule enabled = ModuleManager.INSTANCE.getEnabled(CrystalAuraModule.class);
            AnchorAuraModule enabled2 = ModuleManager.INSTANCE.getEnabled(AnchorAuraModule.class);
            return enabled != null && enabled.hasCrystalItems() || enabled2 != null && enabled2.hasRequiredItems();
        } else {
            return false;
        }
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        MiningController.INSTANCE.stopMining(this);
        this.resetState();
        RotationManager.beginDisengage();
    }

    private void executeDig(BlockPos pos) {
        if (mc.options.keyAttack.isDown()) {
            MiningController.INSTANCE.stopMining(this);
        } else if (!MiningController.INSTANCE.isMiningAny() || MiningController.INSTANCE.isMining(this)) {
            boolean throughWalls = this.allowThroughWalls() && (!this.matrixMode() || MiningController.canDigThroughMatrixWalls());
            Vec3 vector = throughWalls ? Vec3.atCenterOf(pos) : ExplosionDamage.getVisibleSupportAimPoint(pos, mc.player.getEyePosition(), this.placementRange());
            if (vector != null && ExplosionDamage.isSolidBreakableBlock(mc.level.getBlockState(pos))) {
                BlockReservations.reserve(this, pos);
                boolean var4 = MiningController.INSTANCE.startMining(this, pos, vector, this.matrixMode(), throughWalls);
                if (!var4) {
                    this.blacklist.put(pos.immutable(), mc.player.tickCount + 40);
                } else if (MiningController.INSTANCE.getState() == State.STUCK) {
                    this.blacklist.put(pos.immutable(), mc.player.tickCount + 40);
                    MiningController.INSTANCE.stopMining(this);
                } else {
                    this.esp.digging(pos, MiningController.INSTANCE.getBreakProgress(), System.currentTimeMillis());
                }
            } else {
                MiningController.INSTANCE.stopMining(this);
                this.blacklist.put(pos.immutable(), mc.player.tickCount + 10);
            }
        }
    }

    private boolean interactWithBlock(BlockHitResult blockHitResult) {
        if (blockHitResult == null || 
            this.lastInteractionTick == mc.player.tickCount || 
            !this.actionWindow.canAct() || 
            mc.gameMode == null) {
            return false;
        } else if (!this.visibleInteractionFace(blockHitResult)) {
            return false;
        } else {
            long var2 = this.actionWindow.blockUsesSent();
            InteractionResult interactionResult = mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, blockHitResult);
            if (interactionResult.consumesAction() && this.actionWindow.blockUsesSent() != var2) {
                mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                this.lastInteractionTick = mc.player.tickCount;
                this.lastActionTime = System.currentTimeMillis();
                return true;
            } else {
                return false;
            }
        }
    }

    private void cleanExpiredData() {
        int var1 = mc.player.tickCount;
        this.blacklist.values().removeIf(var1x -> var1 > var1x);
        this.obsidianHistory.values().removeIf(var1x -> var1 > var1x);
        this.failedPlacements.expire(var1);
        for (BlockPos pos : this.pendingCrystals.expire(var1)) {
            if (this.getCrystalAt(pos.above()) == null) {
                this.handlePlacementResult(pos, false);
                this.pendingVisuals.remove(pos);
                if (pos.above().equals(this.lastPlacedCrystalPos)) {
                    this.lastPlacedCrystalPos = null;
                }
            }
        }
        this.attackCooldown.pending(var1);
        if (var1 - this.committedTick > 40) {
            this.currentTargetBase = null;
        }
        int var4 = 0;
        if (mc.player.connection != null) {
            PlayerInfo playerInfo = mc.player.connection.getPlayerInfo(mc.player.getUUID());
            if (playerInfo != null) {
                var4 = Math.max(0, playerInfo.getLatency() / 50);
            }
        }
        int var6 = var4;
        this.pendingDamage.removeIf(pendingDamage -> this.lastHealthChangeTick > pendingDamage.tick() + var6 || 
            var1 - pendingDamage.tick() > var6 + 5);
        BlockReservations.cleanExpired();
    }

    boolean matrixMode() {
        return false;
    }

    private boolean runWebTrap(boolean var1) {
        WebTrapModule enabled = ModuleManager.INSTANCE.getEnabled(WebTrapModule.class);
        if (enabled == null) {
            return false;
        } else {
            enabled.refresh(System.currentTimeMillis());
            if (!enabled.wantsPlacement()) {
                return false;
            } else {
                Player target = enabled.findTarget(AuraModule.target);
                if (target == null) {
                    return false;
                } else if (this.findHotbarSlot(Items.COBWEB) == -1) {
                    return false;
                } else {
                    long var4 = System.currentTimeMillis();
                    int var6 = 0;
                    for (BlockPos pos : enabled.positions(target)) {
                        if (!var1 || new AABB(pos).intersects(target.getBoundingBox())) {
                            if (var1 && enabled.holdsExecutor(pos, var4)) {
                                return true;
                            }
                            if (enabled.canRequest() && 
                                mc.level.getBlockState(pos)
                                .canBeReplaced() && 
                                !enabled.awaiting(pos) && 
                                !BlockReservations.isReservedByOther(this, pos)) {
                                boolean var9 = pos.equals(this.placementAimBase) && this.placementAimItem == Items.COBWEB;
                                this.executePlace(pos, Items.COBWEB);
                                if (this.pendingPlacementItem == Items.COBWEB) {
                                    return true;
                                }
                                if (pos.equals(this.placementAimBase) && 
                                    this.placementAimItem == Items.COBWEB && 
                                    this.placementAimPoint == null) {
                                    enabled.rejected(pos, var4);
                                }
                                if (!var9 && ++var6 >= 2) {
                                    break;
                                }
                            }
                        }
                    }
                    return false;
                }
            }
        }
    }

    private void queuePlacement(BlockPos pendingPlacementPos, Item pendingPlacementItem, PlacementFace pendingPlacementFace) {
        this.pendingPlacementPos = pendingPlacementPos;
        this.pendingPlacementItem = pendingPlacementItem;
        this.pendingPlacementFace = pendingPlacementFace;
        this.pendingPlacementTick = mc.player.tickCount;
    }

    private boolean safeCrystalPlacement(BlockPos pos) {
        if (!canTargetWithCrystals(this.crystalCombatTarget)) {
            return false;
        } else {
            float var2 = this.selfDamageAtExecution(ExplosionDamage.getCrystalPosition(pos));
            return DamageLimits.survives(
                var2, 
                this.pendingSelfDamage(), 
                mc.player.getHealth(), 
                mc.player.getAbsorptionAmount(), 
                this.hasOffhandTotem()) && 
                this.acceptableSelfDamage(ExplosionDamage.getCrystalPosition(pos), var2);
        }
    }

    private Vec3 networkEye() {
        return this.networkFeet.add(0.0, this.networkEyeHeight, 0.0);
    }

    private float attackRange() {
        return (float) Math.max(0.0, Math.min(this.breakRange.getValue(), mc.player.entityInteractionRange()) - 0.05);
    }

    private boolean holdCrystalAim() {
        if (this.heldCrystalAim == null || 
            !this.hasCrystalItems() || 
            this.screenPaused || 
            mc.player == null || 
            mc.level == null || 
            mc.player.isSpectator() || 
            mc.gui.screen() != null || 
            !mc.mouseHandler.isMouseGrabbed() || 
            RotationManager.isClientOnly() || 
            this.manualInteraction()) {
            return false;
        } else if (this.getNearbyEnemies().isEmpty()) {
            this.heldCrystalAim = null;
            return false;
        } else {
            RotationTelemetry rotationTelemetry = RotationTelemetry.INSTANCE;
            if (rotationTelemetry.ownsTick(mc.player.tickCount)) {
                return true;
            } else {
                AnchorAuraModule enabled = ModuleManager.INSTANCE.getEnabled(AnchorAuraModule.class);
                if (enabled != null && enabled.keepsAim()) {
                    return false;
                } else if (RotationManager.isActive() && 
                    rotationTelemetry.ownsAppliedRotation(RotationManager.getServerYaw(), RotationManager.getServerPitch())) {
                    Vector2f vector = PlacementRotations.calculateRotationToPoint(mc.player.getEyePosition(), this.heldCrystalAim);
                    return rotationTelemetry.rotateTo(vector.x, vector.y, this.matrixMode());
                } else {
                    return false;
                }
            }
        }
    }

    @Subscribe
    public void onPacketSend(PacketSendEvent event) {
        if (event.getPhase() == klodovka.klaifmvp.event.network.PacketSendEvent.Phase.POST && 
            mc.player != null && 
            mc.getConnection() != null && 
            event.getConnection() == mc.getConnection()
            .getConnection()) {
            Packet packet = event.getPacket();
            if (packet instanceof ServerboundClientTickEndPacket) {
                this.actionWindow.tickEnded();
            } else if (packet instanceof ServerboundMovePlayerPacket serverboundMovePlayerPacket) {
                this.networkFeet = new Vec3(serverboundMovePlayerPacket.getX(this.networkFeet.x), serverboundMovePlayerPacket.getY(this.networkFeet.y), serverboundMovePlayerPacket.getZ(this.networkFeet.z));
                this.networkYaw = serverboundMovePlayerPacket.getYRot(this.networkReady ? this.networkYaw : mc.player.getYRot());
                this.networkPitch = serverboundMovePlayerPacket.getXRot(this.networkReady ? this.networkPitch : mc.player.getXRot());
                this.networkEyeHeight = mc.player.getEyeHeight();
                this.networkReady = true;
                this.actionWindow.movementSent();
            } else if (packet instanceof ServerboundAttackPacket) {
                this.actionWindow.attackSent();
            } else if (packet instanceof ServerboundUseItemOnPacket) {
                this.actionWindow.blockUseSent();
            } else if (packet instanceof ServerboundInteractPacket || 
                packet instanceof ServerboundUseItemPacket || 
                packet instanceof ServerboundPlayerActionPacket || 
                packet instanceof ServerboundPunchPacket || 
                packet instanceof ServerboundPlayerCommandPacket || 
                packet instanceof ServerboundPickItemFromBlockPacket || 
                packet instanceof ServerboundPickItemFromEntityPacket || 
                packet instanceof ServerboundContainerClickPacket) {
                this.actionWindow.interactionSent();
            }
        }
    }

    private boolean hasCrystalItems() {
        return this.isEnabled() && mc.player != null && this.findHotbarSlot(Items.END_CRYSTAL) >= 0;
    }

    private void clearPendingPlacement() {
        this.pendingPlacementPos = null;
        this.pendingPlacementItem = null;
        this.pendingPlacementFace = null;
        this.pendingPlacementTick = -100;
    }

    @Override
    public void onEnable() {
        this.resetState();
    }

    private BlockHitResult calculateCrystalHitResult(BlockPos pos) {
        BlockHitResult blockHitResult = this.tracePlacement(pos, this.networkEye(), this.networkYaw, this.networkPitch);
        return blockHitResult != null ? blockHitResult : this.tracePlacement(pos, mc.player.getEyePosition(), mc.player.getYRot(), mc.player.getXRot());
    }

    private boolean isPlacementReady(Item item) {
        if (this.megaSpeed.getValue()) {
            return this.isActionReady();
        } else {
            return !this.matrixMode() && 
                item == Items.END_CRYSTAL ? this.crystalPlacementCooldown.ready(mc.player.tickCount) : this.isActionReady();
        }
    }

    private int serverResponseTicks() {
        PlayerInfo playerInfo = mc.player.connection.getPlayerInfo(mc.player.getUUID());
        int var2 = playerInfo == null ? 0 : Math.max(0, playerInfo.getLatency());
        return Math.clamp((var2 + 49L) / 50L, 1, 8);
    }

    private float pendingSelfDamage() {
        return (float) this.pendingDamage.stream().mapToDouble(PendingDamage::damage).sum();
    }

    private List<Player> getNearbyEnemies() {
        if (mc.player != null && mc.level != null) {
            double var1 = this.targetRange.getValue();
            Vec3 eyePosition = mc.player.getEyePosition();
            ArrayList<Player> players = new ArrayList();
            for (Player player : mc.level.players()) {
                if (player != mc.player && 
                    canTargetWithCrystals(player) && 
                    !player.isSpectator() && 
                    !player.getAbilities().invulnerable && 
                    !AntiBotModule.isBot(player) && 
                    !FriendManager.INSTANCE.isFriend(player.getGameProfile()
                    .name()) && 
                    ExplosionDamage.distanceSquaredToBox(eyePosition, player.getBoundingBox()) <= var1 * var1) {
                    players.add(player);
                }
            }
            WebTrapModule enabled = ModuleManager.INSTANCE.getEnabled(WebTrapModule.class);
            Player player2 = enabled == null ? null : enabled.combatTarget();
            players.sort(Comparator.<Player>comparingInt(player3 -> player3 == player2 ? 0 : 1)
                .thenComparingDouble(player4 -> ExplosionDamage.distanceSquaredToBox(eyePosition, player4.getBoundingBox())));
            return players;
        } else {
            return List.of();
        }
    }

    private float placementRange() {
        return (float) Math.max(0.0, Math.min(this.placeRange.getValue(), mc.player.blockInteractionRange()) - 0.05);
    }

    private boolean manualInteraction() {
        return mc.player.isUsingItem() || 
            mc.options.keyAttack.isDown() || 
            mc.options.keyUse.isDown() || 
            mc.gui.screen() != null || 
            !mc.mouseHandler.isMouseGrabbed() || 
            !mc.player.isAlive() || 
            mc.player.isSpectator() || 
            mc.player.isPassenger();
    }

    private boolean checkAndPlaceDefensiveObsidian(Player player) {
        if (this.findHotbarSlot(Items.OBSIDIAN) == -1) {
            return false;
        } else {
            double var2 = player.getX() - mc.player.getX();
            double var4 = player.getZ() - mc.player.getZ();
            if (Math.hypot(var2, var4) > this.placeRange.getValue() + 1.5) {
                return false;
            } else if (Math.abs(player.getY() - mc.player.getY()) > 1.0) {
                return false;
            } else {
                Direction direction = Math.abs(var2) > Math.abs(var4) ? (var2 > 0.0 ? Direction.EAST : Direction.WEST) : (var4 > 0.0 ? Direction.SOUTH : Direction.NORTH);
                BlockPos pos = mc.player.blockPosition().relative(direction);
                if (mc.level.getBlockState(pos).canBeReplaced() && !ExplosionDamage.isObsidianObstructed(pos)) {
                    MiningController.INSTANCE.stopMining(this);
                    this.digCandidate = null;
                    this.digCandidateTicks = 0;
                    return this.executePlace(pos, Items.OBSIDIAN);
                } else {
                    return false;
                }
            }
        }
    }

    private void attackBeforeMovement(EndCrystal endCrystal) {
        if (mc.level != null && 
            mc.gameMode != null && 
            !endCrystal.isRemoved() && 
            endCrystal.isAlive() && 
            endCrystal.level() == mc.level && 
            this.lastAttackTick != mc.player.tickCount && 
            this.isActionReady()) {
            if (this.safeCrystalExplosion(endCrystal) && !this.attackCooldown.pending(mc.player.tickCount).contains(endCrystal.getId())) {
                float var2 = this.attackRange();
                Vec3 eyePosition = mc.player.getEyePosition();
                if (!(ExplosionDamage.distanceSquaredToBox(eyePosition, endCrystal.getBoundingBox()) > var2 * var2)) {
                    Vec3 vector = CombatAimGeometry.crystalHit(
                        endCrystal.getBoundingBox(), 
                        this.networkEye(), 
                        this.networkYaw, 
                        this.networkPitch, 
                        var2);
                    if (vector != null && 
                        (this.allowThroughWalls() || 
                        ExplosionDamage.isRayClearOfBlocks(this.networkEye(), vector, null, List.of()))) {
                        Vec3 vector2 = CombatAimGeometry.crystalHit(
                            endCrystal.getBoundingBox(), 
                            eyePosition, 
                            mc.player.getYRot(), 
                            mc.player.getXRot(), 
                            var2);
                        if (vector2 != null && 
                            (this.allowThroughWalls() || 
                            ExplosionDamage.isRayClearOfBlocks(eyePosition, vector2, null, List.of()))) {
                            if (this.matrixMode()) {
                                if (!PlacementRotations.INSTANCE.canReachCrystal(endCrystal, var2)) {
                                    return;
                                }
                            } else {
                                Vec3 vector3 = eyePosition.add(PlacementRotations.getLookVector(mc.player.getXRot(), mc.player.getYRot())
                                    .scale(var2));
                                var optional = endCrystal.getBoundingBox().clip(eyePosition, vector3);
                                if (!endCrystal.getBoundingBox().contains(eyePosition) && optional.isEmpty()) {
                                    return;
                                }
                                if (!this.allowThroughWalls() && 
                                    optional.isPresent() && 
                                    !ExplosionDamage.isRayClearOfBlocks(eyePosition, (Vec3) optional.get(), null, List.of())) {
                                    return;
                                }
                            }
                            long var9 = this.actionWindow.attacksSent();
                            mc.gameMode.attack(mc.player, endCrystal);
                            if (this.actionWindow.attacksSent() != var9) {
                                this.attackCooldown.sent(endCrystal.getId(), mc.player.tickCount, this.serverResponseTicks());
                                this.meleeCycle.explosionSent();
                                mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                                this.combatTurn.crystalSent();
                                this.lastAttackTick = mc.player.tickCount;
                                this.lastActionTime = System.currentTimeMillis();
                                if (this.matrixMode()) {
                                    RotationTelemetry.INSTANCE.attacked(mc.player.tickCount, this.lastActionTime);
                                }
                                if (this.lastPlacedCrystalPos != null && 
                                    endCrystal.getBoundingBox()
                                    .intersects(ExplosionDamage.getCrystalBoundingBox(this.lastPlacedCrystalPos))) {
                                    this.lastPlacedCrystalPos = null;
                                }
                                float damage = this.selfDamageAtExecution(endCrystal.position());
                                if (damage > 0.0F) {
                                    this.pendingDamage.addLast(new PendingDamage(mc.player.tickCount, damage));
                                }
                                this.optimizedCrystalRemovals.put(endCrystal.getId(), mc.player.tickCount + 1);
                            }
                        }
                    }
                }
            }
        }
    }

    private void pickupSnow(BlockPos pos) {
        SnowTrapModule enabled = ModuleManager.INSTANCE.getEnabled(SnowTrapModule.class);
        int hotbarSlot = this.findHotbarSlot(Items.BUCKET);
        if (enabled != null && 
            hotbarSlot != -1 && 
            enabled.canPickup(pos) && 
            mc.level.getBlockState(pos)
            .is(Blocks.POWDER_SNOW) && 
            this.lastInteractionTick != mc.player.tickCount) {
            BlockHitResult blockHitResult = this.traceSnowPickup(mc.player.getYRot(), mc.player.getXRot());
            if (blockHitResult.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK && blockHitResult.getBlockPos().equals(pos)) {
                int selectedSlot = mc.player.getInventory().getSelectedSlot();
                try {
                    mc.player.getInventory().setSelectedSlot(hotbarSlot);
                    mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
                    this.lastInteractionTick = mc.player.tickCount;
                    enabled.pickupSent(pos, System.currentTimeMillis());
                    BlockRaycastCache.INSTANCE.invalidate();
                } finally {
                    mc.player.getInventory().setSelectedSlot(selectedSlot);
                }
            }
        }
    }

    public void activateCombatExecutor() {
        if (!this.isEnabled()) {
            this.resetState();
            EventBus.subscribe(this);
        }
    }

    private boolean executePlace(BlockPos pos, Item placementAimItem) {
        if (placementAimItem != Items.END_CRYSTAL || this.canPlaceCrystal(pos) && this.safeCrystalPlacement(pos)) {
            if (placementAimItem == Items.END_CRYSTAL && this.protectedExplosion(Vec3.atBottomCenterOf(pos.above()))) {
                return false;
            } else {
                this.showPlacementPlan(pos, placementAimItem);
                if (!mc.level.getWorldBorder()
                    .isWithinBounds(pos) || 
                    mc.level.isOutsideBuildHeight(pos) || 
                    this.findHotbarSlot(placementAimItem) == -1 || 
                    this.lastInteractionTick == mc.player.tickCount || 
                    this.blacklist.containsKey(pos)) {
                    return false;
                } else if (placementAimItem != Items.COBWEB && 
                    placementAimItem != Items.POWDER_SNOW_BUCKET && 
                    !this.isPlacementReady(placementAimItem)) {
                    return false;
                } else if (!this.placementTicks.containsKey(pos) && !this.placementTicks.containsKey(pos.above())) {
                    PendingVisual pendingVisual = this.pendingVisuals.get(pos);
                    if (placementAimItem == Items.END_CRYSTAL && 
                        pendingVisual != null && 
                        pendingVisual.type() == klodovka.klaifmvp.combat.CrystalActionOverlay.Type.OBSIDIAN) {
                        return false;
                    } else {
                        if (!this.validPlacementAim(pos, placementAimItem)) {
                            this.placementAimBase = pos.immutable();
                            this.placementAimItem = placementAimItem;
                            this.placementAimFace = null;
                            this.placementAimPoint = null;
                            if (placementAimItem == Items.END_CRYSTAL) {
                                Vector2f blockRotation = PlacementRotations.INSTANCE.findBlockRotation(pos, this.placementRange(), this.allowThroughWalls());
                                BlockHitResult blockHitResult = blockRotation == null ? null : this.tracePlacement(
                                    pos, 
                                    mc.player.getEyePosition(), 
                                    blockRotation.x, 
                                    blockRotation.y, 
                                    this.placementRange(), 
                                    this.allowThroughWalls());
                                if (blockHitResult != null) {
                                    this.placementAimPoint = blockHitResult.getLocation();
                                }
                            } else {
                                MatrixPlacement placementTarget = PlacementRotations.INSTANCE.findPlacementTarget(pos, this.placementRange(), this.allowThroughWalls());
                                if (placementTarget != null && 
                                    !mc.level.getBlockState(placementTarget.neighbor())
                                    .is(Blocks.RESPAWN_ANCHOR)) {
                                    this.placementAimFace = new PlacementFace(placementTarget.neighbor(), placementTarget.side(), placementTarget.aim());
                                    this.placementAimPoint = placementTarget.aim();
                                }
                            }
                        }
                        if (this.placementAimPoint == null) {
                            this.handlePlacementResult(pos, false);
                            return false;
                        } else {
                            PlacementFace placementFace = this.placementAimFace;
                            Vector2f vector = PlacementRotations.calculateRotationToPoint(mc.player.getEyePosition(), this.placementAimPoint);
                            if (!RotationTelemetry.INSTANCE.rotateTo(vector.x, vector.y, this.matrixMode())) {
                                return false;
                            } else {
                                if (placementAimItem == Items.END_CRYSTAL || placementAimItem == Items.OBSIDIAN) {
                                    this.heldCrystalAim = this.placementAimPoint;
                                    this.aimedCrystal = null;
                                }
                                BlockReservations.reserve(this, pos);
                                BlockReservations.reserve(this, pos.above());
                                this.queuePlacement(pos, placementAimItem, placementFace);
                                return true;
                            }
                        }
                    }
                } else {
                    return false;
                }
            }
        } else {
            return false;
        }
    }

    private void placeBlockOnFace(BlockPos pos, Item item, PlacementFace placementFace) {
        if (item != Items.OBSIDIAN || mc.level.getBlockState(pos).canBeReplaced() && !ExplosionDamage.isObsidianObstructed(pos)) {
            if (this.lastInteractionTick != mc.player.tickCount) {
                int hotbarSlot = this.findHotbarSlot(item);
                if (hotbarSlot != -1) {
                    BlockHitResult blockHitResult = this.calculateCrystalHitResult(placementFace.neighbor());
                    if (blockHitResult == null) {
                        this.handlePlacementResult(pos, false);
                    } else if (!this.visibleInteractionFace(blockHitResult)) {
                        this.placementAimPoint = null;
                    } else if (!blockHitResult.getBlockPos().relative(blockHitResult.getDirection()).equals(pos)) {
                        this.handlePlacementResult(pos, false);
                    } else {
                        int selectedSlot = mc.player.getInventory().getSelectedSlot();
                        mc.player.getInventory().setSelectedSlot(hotbarSlot);
                        long var8 = this.actionWindow.blockUsesSent();
                        long lastActionTime = this.lastActionTime;
                        boolean var7;
                        try {
                            var7 = this.interactWithBlock(blockHitResult);
                        } finally {
                            mc.player.getInventory().setSelectedSlot(selectedSlot);
                        }
                        if (!var7 && this.actionWindow.blockUsesSent() == var8) {
                            this.handlePlacementResult(pos, false);
                            if (item == Items.COBWEB) {
                                WebTrapModule enabled = ModuleManager.INSTANCE.getEnabled(WebTrapModule.class);
                                if (enabled != null) {
                                    enabled.rejected(pos, System.currentTimeMillis());
                                }
                            } else if (item == Items.POWDER_SNOW_BUCKET) {
                                SnowTrapModule enabled2 = ModuleManager.INSTANCE.getEnabled(SnowTrapModule.class);
                                if (enabled2 != null) {
                                    enabled2.rejected(pos, System.currentTimeMillis());
                                }
                            }
                        } else {
                            this.lastInteractionTick = mc.player.tickCount;
                            this.lastActionTime = System.currentTimeMillis();
                            if (item != Items.COBWEB && item != Items.POWDER_SNOW_BUCKET) {
                                this.combatTurn.crystalPrepared();
                            }
                            this.lastPlaceTick = mc.player.tickCount;
                            if (item == Items.OBSIDIAN) {
                                this.obsidianHistory.put(pos.immutable(), mc.player.tickCount + 200);
                                this.pendingVisuals.put(pos.immutable(), new PendingVisual(klodovka.klaifmvp.combat.CrystalActionOverlay.Type.OBSIDIAN, System.currentTimeMillis() + 2000L));
                            } else if (item == Items.COBWEB) {
                                this.lastActionTime = lastActionTime;
                                WebTrapModule enabled3 = ModuleManager.INSTANCE.getEnabled(WebTrapModule.class);
                                if (enabled3 != null) {
                                    enabled3.placed(pos, System.currentTimeMillis(), 1000L, this.webHoldMillis());
                                }
                            } else if (item == Items.POWDER_SNOW_BUCKET) {
                                this.lastActionTime = lastActionTime;
                                SnowTrapModule enabled4 = ModuleManager.INSTANCE.getEnabled(SnowTrapModule.class);
                                if (enabled4 != null) {
                                    enabled4.placed(pos, System.currentTimeMillis(), 1000L);
                                }
                            }
                            BlockRaycastCache.INSTANCE.invalidate();
                        }
                    }
                }
            }
        } else {
            this.placementAimPoint = null;
        }
    }

    private void executePreparedActions() {
        if (mc.player == null || 
            mc.level == null || 
            mc.gameMode == null || 
            this.activeLevel != mc.level || 
            this.activePlayer != mc.player || 
            RotationManager.isClientOnly() || 
            !this.networkReady || 
            !this.actionWindow.canAct() || 
            this.manualInteraction()) {
            this.clearPendingPlacement();
            this.pendingAnchor = null;
            this.pendingAttack = null;
            this.pendingMeleeTarget = null;
        } else if (this.pendingMeleeTarget != null) {
            Player player = this.pendingMeleeTarget;
            this.pendingMeleeTarget = null;
            AuraModule enabled = ModuleManager.INSTANCE.getEnabled(AuraModule.class);
            if (enabled != null && enabled.canExplosiveComboAttack(player)) {
                double var10 = Math.min(enabled.attackRange.getValue(), mc.player.entityInteractionRange());
                Vec3 vector = CombatAimGeometry.crystalHit(
                    player.getBoundingBox(), 
                    this.networkEye(), 
                    this.networkYaw, 
                    this.networkPitch, 
                    (float) var10);
                if (vector != null && 
                    (enabled.throughWalls.getValue() || 
                    ExplosionDamage.isRayClearOfBlocks(this.networkEye(), vector, null, List.of()))) {
                    if (enabled.tryExplosiveComboAttack(player)) {
                        this.meleeCycle.meleeSent(mc.player.tickCount);
                        this.heldCrystalAim = null;
                        this.aimedCrystal = null;
                    }
                }
            }
        } else if (this.pendingAnchor != null) {
            this.executeAnchorAction();
            this.pendingAnchor = null;
        } else if (this.pendingAttack != null) {
            EndCrystal endCrystal = this.pendingAttack;
            int var8 = this.pendingAttackTick;
            this.pendingAttack = null;
            if (this.hasCrystalItems() && var8 == mc.player.tickCount) {
                this.attackBeforeMovement(endCrystal);
            }
        } else {
            if (this.pendingPlacementItem != null && mc.player != null && mc.level != null && mc.gameMode != null) {
                if (mc.player.tickCount == this.pendingPlacementTick) {
                    BlockPos pos = this.pendingPlacementPos;
                    Item item = this.pendingPlacementItem;
                    PlacementFace placementFace = this.pendingPlacementFace;
                    this.clearPendingPlacement();
                    if (item == Items.BUCKET) {
                        this.pickupSnow(pos);
                        return;
                    }
                    if (item != Items.COBWEB && item != Items.POWDER_SNOW_BUCKET && !this.hasCrystalItems()) {
                        return;
                    }
                    if (placementFace == null) {
                        this.placeCrystalDirectly(pos);
                    } else {
                        this.placeBlockOnFace(pos, item, placementFace);
                    }
                } else {
                    this.clearPendingPlacement();
                }
            }
            if (this.actionWindow.canAct()) {
                MiningController.INSTANCE.continueMiningBeforeMovement(this, this.networkEye(), this.networkYaw, this.networkPitch);
            }
        }
    }

    private void handleReceivedPacket(PacketReceiveEvent event) {
        if (event.getPacket() instanceof ClientboundPlayerPositionPacket) {
            MiningController.INSTANCE.stopMining(this);
            this.resetState();
            AnchorAuraModule enabled = ModuleManager.INSTANCE.getEnabled(AnchorAuraModule.class);
            if (enabled != null) {
                enabled.reset();
            }
            WebTrapModule enabled2 = ModuleManager.INSTANCE.getEnabled(WebTrapModule.class);
            if (enabled2 != null) {
                enabled2.serverCorrected();
            }
            SnowTrapModule enabled3 = ModuleManager.INSTANCE.getEnabled(SnowTrapModule.class);
            if (enabled3 != null) {
                enabled3.serverCorrected();
            }
        } else if (event.getPacket() instanceof ClientboundSetHealthPacket) {
            this.lastHealthChangeTick = mc.player == null ? -100 : mc.player.tickCount;
        } else if (event.getPacket() instanceof ClientboundBlockUpdatePacket clientboundBlockUpdatePacket) {
            this.handleBlockStateUpdate(clientboundBlockUpdatePacket.getPos(), clientboundBlockUpdatePacket.getBlockState());
        } else if (event.getPacket() instanceof ClientboundSectionBlocksUpdatePacket clientboundSectionBlocksUpdatePacket) {
            clientboundSectionBlocksUpdatePacket.runUpdates(this::handleBlockStateUpdate);
        }
    }

    private boolean runSnowTrap(boolean var1) {
        SnowTrapModule enabled = ModuleManager.INSTANCE.getEnabled(SnowTrapModule.class);
        if (enabled == null) {
            return false;
        } else {
            enabled.refresh(System.currentTimeMillis());
            if (this.findHotbarSlot(Items.BUCKET) != -1) {
                for (BlockPos pos : enabled.pickupPositions()) {
                    Vec3 vector = Vec3.atCenterOf(pos);
                    Vector2f vector2 = PlacementRotations.calculateRotationToPoint(mc.player.getEyePosition(), vector);
                    if (!(mc.player.getEyePosition().distanceToSqr(vector) > this.placementRange() * this.placementRange())) {
                        BlockHitResult blockHitResult = this.traceSnowPickup(vector2.x, vector2.y);
                        if (blockHitResult.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK && 
                            blockHitResult.getBlockPos()
                            .equals(pos)) {
                            if (!RotationTelemetry.INSTANCE.rotateTo(vector2.x, vector2.y, this.matrixMode())) {
                                return true;
                            }
                            this.queuePlacement(pos, Items.BUCKET, null);
                            return true;
                        }
                    }
                }
            }
            if (!enabled.wantsPlacement()) {
                return false;
            } else {
                Player target = enabled.findTarget(AuraModule.target);
                if (target == null) {
                    return false;
                } else {
                    for (BlockPos pos2 : enabled.positions(target)) {
                        if (!var1 || new AABB(pos2).intersects(target.getBoundingBox())) {
                            if (var1 && enabled.pendingAt(pos2)) {
                                return true;
                            }
                            if (enabled.canRequest() && 
                                this.findHotbarSlot(Items.POWDER_SNOW_BUCKET) != -1 && 
                                mc.level.getBlockState(pos2)
                                .canBeReplaced() && 
                                !enabled.awaiting(pos2) && 
                                !BlockReservations.isReservedByOther(this, pos2)) {
                                this.executePlace(pos2, Items.POWDER_SNOW_BUCKET);
                                if (this.pendingPlacementItem == Items.POWDER_SNOW_BUCKET) {
                                    return true;
                                }
                            }
                        }
                    }
                    return false;
                }
            }
        }
    }

    public void beforeMeleeAttack(Player player) {
        this.attackPosition = mc.player.position();
        this.attackYaw = mc.player.getYRot();
        this.attackKnockback = AttackKnockback.currentStrength();
        this.attackBlocked = player.hurtTime > 0 || player.isBlocking();
    }

    private boolean hasOffhandTotem() {
        return mc.player != null && mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
    }

    private BlockHitResult tracePlacement(BlockPos pos, Vec3 vector, float var3, float var4) {
        double var5 = this.placementRange();
        return this.tracePlacement(pos, vector, var3, var4, var5, this.allowThroughWalls());
    }

    private float selfDamageAtExecution(Vec3 vector) {
        float var2 = ExplosionDamage.calculateSelfDamage(vector, null, null);
        if (this.networkReady) {
            AABB bounds = mc.player.getBoundingBox().move(this.networkFeet.subtract(mc.player.position()));
            var2 = Math.max(var2, ExplosionDamage.calculateDamage(vector, mc.player, bounds));
        }
        return var2;
    }

    record PendingDamage(int tick, float damage) {
    }

    record PendingVisual(klodovka.klaifmvp.combat.CrystalActionOverlay.Type type, long deadline) {
    }
}
