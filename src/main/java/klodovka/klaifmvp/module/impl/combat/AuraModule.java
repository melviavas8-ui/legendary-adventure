package klodovka.klaifmvp.module.impl.combat;

import java.security.SecureRandom;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;
import klodovka.klaifmvp.combat.AttackBudget;
import klodovka.klaifmvp.combat.AttackPacketReceipt;
import klodovka.klaifmvp.combat.AttackPreparation;
import klodovka.klaifmvp.combat.AttackReceipts;
import klodovka.klaifmvp.combat.CombatInteractions;
import klodovka.klaifmvp.combat.CriticalAttackTiming;
import klodovka.klaifmvp.combat.SentSprintState;
import klodovka.klaifmvp.combat.ServerTickClock;
import klodovka.klaifmvp.combat.ShieldCombat;
import klodovka.klaifmvp.combat.SprintReset;
import klodovka.klaifmvp.combat.TargetRaycast;
import klodovka.klaifmvp.combat.elytra.ElytraPursuit;
import klodovka.klaifmvp.combat.elytra.SmartElytraTargeting;
import klodovka.klaifmvp.event.ModuleStateChangedEvent;
import klodovka.klaifmvp.event.Render3DEvent;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.UseItemEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.input.KeyboardMovementEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import klodovka.klaifmvp.event.player.PlayerMotionAppliedEvent;
import klodovka.klaifmvp.event.player.PlayerPositionSentEvent;
import klodovka.klaifmvp.event.player.PlayerSyncPostEvent;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.fakeplayer.FakePlayers;
import klodovka.klaifmvp.friend.FriendManager;
import klodovka.klaifmvp.inventory.InventoryActionManager;
import klodovka.klaifmvp.mixin.FirstPersonHandHeightAccessor;
import klodovka.klaifmvp.mixin.LocalPlayerSprintAccessor;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.movement.AirStuckModule;
import klodovka.klaifmvp.module.impl.movement.GuiMoveModule;
import klodovka.klaifmvp.module.impl.player.ClickPearlModule;
import klodovka.klaifmvp.rotation.RotationManager;
import klodovka.klaifmvp.rotation.RotationNoise;
import klodovka.klaifmvp.rotation.SentMovementState;
import klodovka.klaifmvp.rotation.mode.FunTimeRotation;
import klodovka.klaifmvp.rotation.mode.LegitRotation;
import klodovka.klaifmvp.rotation.mode.NeuroRotation;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.MultiSelectSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public final class AuraModule extends Module {

    public final BooleanSetting legitPitch;

    private static final long NO_COOLDOWN_MIN_INTERVAL_MS = 280L;

    private boolean combatSuspended;

    private long lastAttackMs;

    private float currentFrictionScale;

    private float currentPanicTremorScale;

    private final LegitRotation legitRotation;

    private final FunTimeRotation funTimeRotation;

    private long currentEatingBoostDuration;

    private boolean rwNewAfterMovement;

    private float strokeTargetYaw;

    public final ModeSetting correctionType;

    private float strokeTargetPitch;

    public final BooleanSetting hitRandomization;

    private final AttackReceipts shieldBreakTracker;

    private float tremorYawField;

    public final ModeSetting sortMode;

    private final SprintReset slowFallingAttack;

    private long lastEatingEndTime;

    private final AttackPacketReceipt rwNewMotionWindow;

    private final NeuroRotation neuroRotation;

    public final MultiSelectSetting checks;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    public static LivingEntity target = null;

    private float lastYaw;

    public final NumberSetting attackRange;

    public final NumberSetting legitSmoothness;

    private float muscleVelYaw;

    private float randomizedAttackCharge;

    private float driftOffsetZ;

    public final NumberSetting legitFov;

    private float muscleVelPitch;

    private float lastDeltaYaw;

    private boolean needSprintReset;

    private Vec2 controlPoint2;

    private int lastPursuitRotationTick;

    private final CriticalAttackTiming spookyCombat;

    public static double bpsTarget = 0.0;

    private final LinkedList<Vec3> targetPositionHistory;

    public final BooleanSetting onlycrit;

    private Vec3 smoothedTargetVel;

    public final NumberSetting legitAimSpeed;

    public final BooleanSetting throughWalls;

    public final BooleanSetting onlySpaceCritical;

    public boolean canCrit;

    private float overshootYaw;

    private float tremorPitchField;

    private boolean targetSearchMissedThisTick;

    private final RotationNoise spookyTimeRotation;

    private long cps;

    private boolean waterJumpPending;

    private boolean sprintResetMovementSent;

    public final MultiSelectSetting targets;

    private float strokeStartPitch;

    private float currentPlayerHealthScale;

    private LivingEntity pursuitRotationTarget;

    private int count;

    public final NumberSetting legitMicroMovement;

    private long lastTickTime;

    private Vec2 lerpRotation;

    private int counter;

    private float currentClickSyncScale;

    private int sprintWaitTicks;

    public final BooleanSetting bypassWalls;

    private Vec2 controlPoint1;

    private float driftSpeedX;

    private static final float READY_ATTACK_CHARGE = 0.9F;

    private boolean wasEating;

    private float strokeStartYaw;

    public final BooleanSetting SHEIS;

    public final BooleanSetting clientLook;

    private float bezierT;

    private float driftOffsetX;

    private final ShieldCombat shieldController;

    public final BooleanSetting legitMiss;

    private float overshootPitch;

    private float driftSpeedZ;

    private long stopWatch;

    public final BooleanSetting shielbreaker;

    public final ModeSetting componentMode = this.register(new ModeSetting(
        "Rotation Mode", 
        "Legit", 
        "Legit", 
        "Плавный", 
        "HVH", 
        "FunTime", 
        "SpookyTime", 
        "Нейро"));

    private float lastPitch;

    private boolean criticalMovementDispatch;

    private float currentPitchSpeedScale;

    public final BooleanSetting legitDisengage;

    private boolean ownsAuraRotation;

    public final NumberSetting rotateDistance;

    private final AttackBudget attackWindow;

    private int hvhRotationTick;

    private Vec2 lerpRot;

    private float currentTargetHealthScale;

    private boolean isScreenBlockingRotation() {
        return Minecraft.getInstance().gui.screen() != null && !GuiMoveModule.isInventoryScreenActive();
    }

    public static AuraModule getMarkerFeature() {
        return ModuleManager.INSTANCE.getFeature(AuraModule.class);
    }

    public double getEntityArmor(Player player) {
        return player.getArmorValue();
    }

    public static AuraModule getEnabled() {
        return isCombatSuppressed() ? null : ModuleManager.INSTANCE.getEnabled(AuraModule.class);
    }

    @Subscribe(priority = 1000)
    public void onCombatPriorityTick(GameTickEvent event) {
        this.attackWindow.beginTick();
        LocalPlayer player = Minecraft.getInstance().player;
        CriticalsModule enabled = ModuleManager.INSTANCE.getEnabled(CriticalsModule.class);
        if (enabled != null && enabled.usesSlowFallingMode(player)) {
            this.slowFallingAttack.tick();
        } else {
            this.slowFallingAttack.reset();
        }
        this.updateCombatSuspension();
    }

    private boolean isCooldownReady(LocalPlayer player) {
        if (CriticalsModule.active()) {
            return CriticalsModule.ready(
                player, 
                System.currentTimeMillis() - this.stopWatch, 
                false, 
                false, 
                this.checks.isSelected("TPSSync"));
        } else if (this.componentMode.is("SpookyTime")) {
            return this.spookyCombat.cooldownReady(player);
        } else {
            MaceHelperModule enabled = ModuleManager.INSTANCE.getEnabled(MaceHelperModule.class);
            if (enabled != null && enabled.hasPreparedMace()) {
                return enabled.canSwapForAttack(player, target);
            } else {
                float var3 = this.hitRandomization.getValue() ? this.randomizedAttackCharge : 0.9F;
                boolean var4 = player.getAttackStrengthScale(0.5F) >= var3;
                if (!var4) {
                    return false;
                } else {
                    if (this.checks.isSelected("TPSSync")) {
                        float var5 = ServerTickClock.INSTANCE.effectiveTps();
                        if (var5 <= 0.0F) {
                            return false;
                        }
                        long var6 = (long) Math.ceil(player.getCurrentItemAttackStrengthDelay() * (1000.0 / var5) * var3);
                        if (System.currentTimeMillis() - this.lastAttackMs < var6) {
                            return false;
                        }
                    }
                    if (this.hasNoAttackCooldown(player)) {
                        long var8 = System.currentTimeMillis();
                        if (var8 - this.lastAttackMs < 280L) {
                            return false;
                        }
                    }
                    return true;
                }
            }
        }
    }

    public long getLastAttackMillis() {
        return this.lastAttackMs;
    }

    private boolean rwNewFlight() {
        SmartElytraTargeting smartElytraTargeting = SmartElytraTargeting.active();
        return smartElytraTargeting != null && smartElytraTargeting.flightActive();
    }

    @Subscribe
    public void onItemUse(UseItemEvent event) {
        if (!isCombatSuppressed()) {
            if (this.shieldController.isUsePending()) {
                event.cancel();
            }
        }
    }

    private void updateAttack(boolean var1) {
        if (!isCombatSuppressed()) {
            if ((var1 || 
                !CrystalAuraModule.controlsRotation() && 
                !CrystalAuraModule.managesMelee()) && 
                !BowAimbotModule.controlsRotation()) {
                Minecraft client = Minecraft.getInstance();
                LocalPlayer player = client.player;
                if (player != null && target != null) {
                    if (!this.checkReturn()) {
                        if (this.attackWindow.canAttack(player)) {
                            if (!this.rwNewFlight() && 
                                !CriticalsModule.active() && 
                                !this.componentMode.is("SpookyTime") || 
                                this.canAttack()) {
                                boolean var4 = this.attackRayTrace() && this.attackInRange();
                                if (var4) {
                                    if (ShieldCombat.isUsingShield(player)) {
                                        if (!this.SHEIS.getValue()) {
                                            return;
                                        }
                                        this.shieldController.releaseForAttack(client, player);
                                    }
                                    if (this.throughWalls.getValue() && this.bypassWalls.getValue()) {
                                        AttackPreparation.prepareAttack(client, player, target);
                                    }
                                    long var5 = this.attackWindow.receipts();
                                    boolean var7 = target instanceof Player player2 && 
                                        this.shielbreaker.getValue() && 
                                        this.shieldController.tryBreakShield(client, player, player2);
                                    if (!var7 && !this.attackEntity(target)) {
                                        return;
                                    }
                                    if (this.rwNewFlight() && this.attackWindow.receipts() == var5 && !FakePlayers.isFakePlayer(target)) {
                                        return;
                                    }
                                    if ((var7 || 
                                        ShieldCombat.disablesBlocking(player.getMainHandItem())) && 
                                        target instanceof Player player3) {
                                        this.shieldBreakTracker.attacked(player3);
                                    }
                                    SmartElytraTargeting smartElytraTargeting = SmartElytraTargeting.active();
                                    if (smartElytraTargeting != null && smartElytraTargeting.flightActive()) {
                                        smartElytraTargeting.attacked();
                                    }
                                    this.stopWatch = System.currentTimeMillis();
                                    this.lastAttackMs = this.stopWatch;
                                    this.randomizedAttackCharge = this.hitRandomization.getValue() ? (float) random(0.9, 0.96) : 0.9F;
                                    this.count = (this.count + 1) % 2;
                                    this.counter++;
                                    this.canCrit = false;
                                    if (this.componentMode.is("SpookyTime")) {
                                        this.spookyCombat.attacked();
                                    }
                                    if (this.criticalsSlowFallingActive(player)) {
                                        this.slowFallingAttack.attacked();
                                    }
                                    this.funTimeRotation.onAttack();
                                    this.neuroRotation.onAttack();
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Subscribe
    public void onRender3D(Render3DEvent event) {
        if (!this.updateCombatSuspension()) {
            if (this.componentMode.is("Legit") && !BowAimbotModule.controlsRotation()) {
                LocalPlayer player = event.getClient().player;
                if (player == null || 
                    event.getClient().level == null || 
                    this.isScreenBlockingRotation() || 
                    this.isInventoryActionPending() || 
                    target == null || 
                    !this.isValidTarget(target)) {
                    this.legitRotation.pauseFrameClock();
                } else if (!this.rwNewFlight() && this.elytraPursuitPoint(player) == null) {
                    this.legitRotation.tick(player, target, target.getEyePosition(), this.canAttack());
                    this.ownsAuraRotation = RotationManager.isActive();
                    MaceHelperModule enabled = ModuleManager.INSTANCE.getEnabled(MaceHelperModule.class);
                    if (this.legitRotation.consumeMissSwing() && 
                        !this.isInventoryCombatPaused() && 
                        (enabled == null || 
                        !enabled.shouldWaitForSmash(player, target))) {
                        player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                    }
                } else {
                    this.legitRotation.pauseFrameClock();
                }
            } else {
                this.legitRotation.pauseFrameClock();
            }
        }
    }

    private float cooldownFromLastSwing() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player == null ? 1.0F : Math.clamp(player.getAttackStrengthScale(0.5F), 0.0F, 1.0F);
    }

    public boolean canExplosiveComboAttack(Player player) {
        LocalPlayer player2 = Minecraft.getInstance().player;
        return this.isEnabled() && 
            player2 != null && 
            target == player && 
            player.isAlive() && 
            player.hurtTime <= 5 && 
            player2.getMainHandItem()
            .is(ItemTags.SWORDS) && 
            !this.checkReturn() && 
            this.canAttack() && 
            this.getStrictDistance(player) <= this.effectiveAttackDistance();
    }

    private static AirStuckModule frozenAirStuck() {
        AirStuckModule enabled = ModuleManager.INSTANCE.getEnabled(AirStuckModule.class);
        return enabled != null && enabled.isFrozen() ? enabled : null;
    }

    private boolean isInsideLegitFov(LocalPlayer player, LivingEntity entity) {
        Vec3 vector = entity.getBoundingBox().getCenter().subtract(player.getEyePosition());
        if (vector.lengthSqr() < 1.0E-8) {
            return true;
        } else {
            float var4 = (float) (Mth.atan2(-vector.x, vector.z) * (180.0 / Math.PI));
            float var5 = Math.abs(Mth.wrapDegrees(var4 - player.getYRot()));
            return var5 <= this.legitFov.getValue().floatValue() * 0.5F;
        }
    }

    private boolean isInventoryCombatPaused() {
        return Minecraft.getInstance().gui.screen() != null && 
            !GuiMoveModule.isInventoryScreenActive() || 
            GuiMoveModule.isClickPipelineBusy();
    }

    @Subscribe
    public void onMotionPost(PlayerPositionSentEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!event.isMovementAllowed()) {
            AirStuckModule enabled = ModuleManager.INSTANCE.getEnabled(AirStuckModule.class);
            if (enabled == null || !enabled.sendsFrozenRotation()) {
                return;
            }
        }
        if (player != null && this.needSprintReset && !player.isSprinting() && !SentSprintState.isServerSprinting()) {
            this.sprintResetMovementSent = true;
            this.slowFallingAttack.sprintSynchronized();
        }
        this.dispatchCriticalAfterMovement(player);
    }

    @Subscribe
    public void onPlayerTick(PlayerTickEvent event) {
        LocalPlayer player = event.getPlayer();
        if (player == null || Minecraft.getInstance().level == null) {
            this.canCrit = false;
            this.resetSprintState();
        } else if (this.updateCombatSuspension()) {
            this.canCrit = false;
        } else if (!event.isPost()) {
            if (this.componentMode.is("SpookyTime") && !this.rwNewFlight()) {
                this.spookyCombat.tick(player);
            } else {
                this.spookyCombat.reset();
            }
            if (frozenAirStuck() != null) {
                this.canCrit = true;
            } else {
                this.canCrit = !player.onGround() && 
                    !player.onClimbable() && 
                    !player.isInWater() && 
                    !player.isInLava() && 
                    !player.isPassenger();
            }
        }
    }

    private static float lerp(float var0, float var1, double var2) {
        return (float) (var0 + var2 * (var1 - var0));
    }

    public static boolean isSprintResetPending() {
        AuraModule enabled = getEnabled();
        return enabled != null && 
            (enabled.componentMode.is("SpookyTime") ? enabled.spookyCombat.holdingSprint() : enabled.needSprintReset);
    }

    private static float randomLerp(float var0, float var1) {
        return var0 + SECURE_RANDOM.nextFloat() * (var1 - var0);
    }

    public boolean rayTrace() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && target != null) {
            ElytraTargetModule elytraTargetModule = ElytraTargetModule.active();
            if (elytraTargetModule != null && 
                elytraTargetModule.isBravo() && 
                elytraTargetModule.bravo()
                .active() && 
                elytraTargetModule.bravo().resolver.getValue()) {
                return elytraTargetModule.bravo().canHit(target);
            } else if (this.testRwOvertaking()) {
                return elytraTargetModule.testRw().canHit(target);
            } else if (this.rwNewFlight()) {
                return true;
            } else {
                float var3 = RotationManager.isActive() ? RotationManager.getServerYaw() : player.getYRot();
                float var4 = RotationManager.isActive() ? RotationManager.getServerPitch() : player.getXRot();
                return TargetRaycast.rotationIntersectsTarget(
                    player, 
                    target, 
                    var3, 
                    var4, 
                    this.effectiveAttackDistance(), 
                    0.0, 
                    0.0, 
                    this.throughWalls.getValue());
            }
        } else {
            return false;
        }
    }

    private boolean isInventoryActionPending() {
        MaceHelperModule enabled = ModuleManager.INSTANCE.getEnabled(MaceHelperModule.class);
        return InventoryActionManager.isBusy() || enabled != null && enabled.isUsingWindCharge();
    }

    private void resetSprintState() {
        this.needSprintReset = false;
        this.sprintResetMovementSent = false;
    }

    @Subscribe
    public void onRwNewMotionPost(PlayerPositionSentEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        boolean var3 = this.rwNewMotionWindow.finish(player, player != null && 
            player.connection != null ? player.connection.getConnection() : null, event.isMovementAllowed());
        if (var3 && 
            this.rwNewFlight() && 
            !isCombatSuppressed() && 
            !CrystalAuraModule.controlsRotation() && 
            !CrystalAuraModule.managesMelee() && 
            !BowAimbotModule.controlsRotation() && 
            !this.isScreenBlockingRotation() && 
            !this.isInventoryCombatPaused() && 
            !this.isInventoryActionPending() && 
            target != null && 
            this.isValidTarget(target)) {
            this.rwNewAfterMovement = true;
            try {
                this.attemptAttack(player);
            } finally {
                this.rwNewAfterMovement = false;
            }
        }
    }

    private void stopSprintForCritical(LocalPlayer player) {
        if (this.needSprintReset || player.isSprinting() || SentSprintState.isServerSprinting()) {
            if (!this.needSprintReset || player.isSprinting() || SentSprintState.isServerSprinting()) {
                this.sprintResetMovementSent = false;
            }
            this.needSprintReset = true;
            player.setSprinting(false);
            if (player.input != null) {
                Input input = player.input.keyPresses;
                player.input.keyPresses = new Input(
                    input.forward(), 
                    input.backward(), 
                    input.left(), 
                    input.right(), 
                    input.jump(), 
                    input.shift(), 
                    false);
            }
            if (player instanceof LocalPlayerSprintAccessor localPlayerSprintAccessor) {
                localPlayerSprintAccessor.daamky$setSprintTriggerTime(0);
                if (player.connection != null) {
                    if (SentSprintState.isServerSprinting()) {
                        localPlayerSprintAccessor.daamky$setWasSprinting(true);
                    }
                    localPlayerSprintAccessor.daamky$sendSprintState();
                }
            }
        }
    }

    @Subscribe(priority = 1000)
    public void onCombatFeatureToggle(ModuleStateChangedEvent event) {
        if (event.getFeature() instanceof CrystalAuraModule || 
            event.getFeature() instanceof WebTrapModule || 
            event.getFeature() instanceof AnchorAuraModule) {
            this.updateCombatSuspension();
        }
    }

    @Subscribe
    public void onRwNewMotionPreSend(PlayerMotionAppliedEvent event) {
        this.rwNewMotionWindow.clear();
        if (this.rwNewFlight() && 
            !isCombatSuppressed() && 
            target != null && 
            this.isValidTarget(target) && 
            !this.isScreenBlockingRotation() && 
            !this.isInventoryActionPending()) {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null && player.connection != null) {
                this.rwNewMotionWindow.begin(player, player.connection.getConnection());
            }
        }
    }

    public void onControlledPlayerChanged() {
        target = null;
        this.attackWindow.reset();
        this.rwNewMotionWindow.clear();
        this.rwNewAfterMovement = false;
        this.lastAttackMs = 0L;
        if (this.isEnabled()) {
            this.onEnable();
        }
    }

    public boolean shouldAutoJump(LocalPlayer player) {
        return this.isEnabled() && 
            !isCombatSuppressed() && 
            target != null && 
            this.onlycrit.getValue() && 
            !this.onlySpaceCritical.getValue() && 
            this.canCriticalInCurrentEnvironment(player);
    }

    private void moveToPosition(KeyboardMovementEvent event, Vec3 vector, float var3) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            double var5 = vector.x - player.getX();
            double var7 = vector.z - player.getZ();
            double var9 = Math.toDegrees(Math.atan2(var7, var5)) - 90.0;
            double var21 = wrapDegrees((float) var9);
            float var11 = 0.0F;
            float var12 = 0.0F;
            double var13 = Double.MAX_VALUE;
            for (float var15 = -1.0F; var15 <= 1.0F; var15++) {
                for (float var16 = -1.0F; var16 <= 1.0F; var16++) {
                    if (var15 != 0.0F || var16 != 0.0F) {
                        double var17 = Math.toDegrees(direction(var3, var15, var16));
                        double var19 = Math.abs(var21 - wrapDegrees((float) var17));
                        if (var19 < var13) {
                            var13 = var19;
                            var11 = var15;
                            var12 = var16;
                        }
                    }
                }
            }
            event.setMoveVector(new Vec2(var12, var11));
            boolean var22 = var11 > 0.0F;
            boolean var23 = var11 < 0.0F;
            boolean var24 = var12 > 0.0F;
            boolean var18 = var12 < 0.0F;
            Input keyPresses = event.getKeyPresses();
            event.setKeyPresses(new Input(var22, var23, var24, var18, keyPresses.jump(), keyPresses.shift(), keyPresses.sprint()));
        }
    }

    public static boolean isCombatSuppressed() {
        return ShieldBlockerModule.isBlockingCrystal();
    }

    // $VF: Removed empty exception range
    private void dispatchCriticalAfterMovement(LocalPlayer player) {
        if (player != null && 
            player.connection != null && 
            CriticalsModule.active() && 
            this.onlycrit.getValue() && 
            !this.rwNewFlight() && 
            target != null && 
            this.isValidTarget(target) && 
            !CriticalsModule.isInWeb(player) && 
            !this.isScreenBlockingRotation() && 
            !this.isInventoryCombatPaused() && 
            !this.isInventoryActionPending() && 
            !CrystalAuraModule.controlsRotation() && 
            !BowAimbotModule.controlsRotation()) {
            this.criticalMovementDispatch = true;
            try {
                this.attemptAttack(player);
            } finally {
                this.criticalMovementDispatch = false;
            }
        }
    }

    @Subscribe
    public void onPacketSend(PacketSendEvent event) {
        if (!isCombatSuppressed()) {
            if (event.getPhase() == klodovka.klaifmvp.event.network.PacketSendEvent.Phase.POST && 
                event.getPacket() instanceof ServerboundMovePlayerPacket) {
                LocalPlayer player = Minecraft.getInstance().player;
                if (player != null && player.connection != null) {
                    this.rwNewMotionWindow.accepted(player, event.getConnection());
                    boolean var3 = event.getPacket() instanceof Pos || event.getPacket() instanceof PosRot;
                    if (var3) {
                        this.dispatchCriticalAfterMovement(player);
                    }
                }
            }
            if (event.getPacket() instanceof ServerboundAttackPacket serverboundAttackPacket) {
                LocalPlayer player2 = Minecraft.getInstance().player;
                if (player2 != null && 
                    target != null && 
                    serverboundAttackPacket.entityId() == target.getId() && 
                    event.getPhase() == klodovka.klaifmvp.event.network.PacketSendEvent.Phase.POST) {
                    this.attackWindow.sent(player2);
                    this.lastAttackMs = System.currentTimeMillis();
                }
            }
            if (this.needSprintReset && 
                event.getPhase() == klodovka.klaifmvp.event.network.PacketSendEvent.Phase.POST && 
                event.getPacket() instanceof ServerboundMovePlayerPacket) {
                LocalPlayer player3 = Minecraft.getInstance().player;
                if (player3 != null && !player3.isSprinting() && !SentSprintState.isServerSprinting()) {
                    this.sprintResetMovementSent = true;
                    this.slowFallingAttack.sprintSynchronized();
                }
            }
            if (event.getPhase() == klodovka.klaifmvp.event.network.PacketSendEvent.Phase.POST && 
                (event.getPacket() instanceof ServerboundMovePlayerPacket || 
                event.getPacket() instanceof ServerboundClientTickEndPacket)) {
                this.shieldController.onTickBoundarySent(Minecraft.getInstance().player);
            }
        }
    }

    private void updateSmoothRotation(LocalPlayer player, Vec3 eyePosition) {
        LivingEntity currentTarget = target;
        Vec3 targetCenter = target.getBoundingBox().getCenter();
        Vec3 aimPoint = this.visibleAimPoint(player, currentTarget, targetCenter);
        if (aimPoint == null) {
            return;
        }
        Vec3 direction = aimPoint.subtract(eyePosition);
        double horizontalDistance = Math.hypot(direction.x, direction.z);
        double yawRadians = Math.atan2(-direction.x, direction.z);
        double pitchRadians = Math.atan2(direction.y, horizontalDistance);
        double desiredPitch = Math.clamp(-Math.toDegrees(pitchRadians), -90.0, 90.0);
        float currentYaw = RotationManager.isActive() ? RotationManager.getServerYaw() : player.getYRot();
        float currentPitch = RotationManager.isActive() ? RotationManager.getServerPitch() : player.getXRot();
        float yawOffset = wrapDegrees((float) Math.toDegrees(yawRadians) - currentYaw);
        float mouseStep = this.getGCDValue();
        float yawDelta = wrapDegrees(currentYaw + yawOffset - currentYaw);
        float pitchDelta = (float) desiredPitch - currentPitch + currentPitch - currentPitch;
        float quantizedYaw = currentYaw + (yawDelta - yawDelta % mouseStep);
        float quantizedPitch = Math.clamp(currentPitch + (pitchDelta - pitchDelta % mouseStep), -90.0F, 90.0F);
        RotationManager.setRotation(quantizedYaw, quantizedPitch);
        this.ownsAuraRotation = true;
    }

    public double getStrictDistance(Entity entity) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && entity != null) {
            Vec3 eyePosition = player.getEyePosition();
            AABB boundingBox = entity.getBoundingBox();
            Vec3 vector = new Vec3(Math.clamp(eyePosition.x, boundingBox.minX, boundingBox.maxX), Math.clamp(eyePosition.y, boundingBox.minY, boundingBox.maxY), Math.clamp(eyePosition.z, boundingBox.minZ, boundingBox.maxZ));
            return eyePosition.distanceTo(vector);
        } else {
            return 0.0;
        }
    }

    @Override
    public void onEnable() {
        SentMovementState.initialize();
        this.attackWindow.reset();
        this.slowFallingAttack.reset();
        this.rwNewMotionWindow.clear();
        this.rwNewAfterMovement = false;
        this.combatSuspended = false;
        this.ownsAuraRotation = false;
        this.targetSearchMissedThisTick = false;
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player != null) {
            this.lerpRotation = new Vec2(player.getYRot(), player.getXRot());
            this.lerpRot = new Vec2(player.getYRot(), player.getXRot());
        }
        this.stopWatch = System.currentTimeMillis();
        this.resetSprintState();
        this.slowFallingAttack.reset();
        this.shieldController.reset();
        this.shieldBreakTracker.reset();
        this.waterJumpPending = false;
        this.randomizedAttackCharge = 0.9F;
        this.resetLegitRotationState();
        this.updateCombatSuspension();
    }

    private boolean checkReturn() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && !this.isInventoryActionPending()) {
            boolean var2 = player.isUsingItem() && (!this.SHEIS.getValue() || !ShieldCombat.isUsingShield(player));
            MaceHelperModule enabled = ModuleManager.INSTANCE.getEnabled(MaceHelperModule.class);
            if (enabled != null && enabled.shouldWaitForSmash(player, target)) {
                return true;
            } else {
                boolean var4 = !player.getMainHandItem()
                    .is(ItemTags.AXES) && 
                    !player.getMainHandItem()
                    .is(ItemTags.SWORDS) && 
                    !player.getMainHandItem()
                    .is(Items.MACE);
                return var2 && this.checks.isSelected("Don't eat & hit") || var4 && this.checks.isSelected("Weapon only");
            }
        } else {
            return true;
        }
    }

    @Subscribe
    public void onShieldBreakPacket(PacketReceiveEvent event) {
        if (!isCombatSuppressed()) {
            if (event.getPhase() == klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase.PRE) {
                this.shieldBreakTracker.receive(Minecraft.getInstance(), event.getPacket());
            }
        }
    }

    private boolean attackInRange() {
        SmartElytraTargeting smartElytraTargeting = SmartElytraTargeting.active();
        ElytraTargetModule elytraTargetModule = ElytraTargetModule.active();
        if (elytraTargetModule != null && elytraTargetModule.isBravo() && elytraTargetModule.bravo().active()) {
            return elytraTargetModule.bravo().canHit(target);
        } else if (this.testRwOvertaking() && elytraTargetModule.testRw().unlimitedAttackRange()) {
            return true;
        } else {
            return smartElytraTargeting != null && 
                smartElytraTargeting.flightActive() ? smartElytraTargeting.attackInRange(target, this.attackRange.getValue()) : this.getStrictDistance(target) <= this.effectiveAttackDistance();
        }
    }

    public static boolean suppressesAutoToolForWallBypass() {
        if (AttackPreparation.isPreparingAttack()) {
            return true;
        } else {
            AuraModule enabled = getEnabled();
            Minecraft client = Minecraft.getInstance();
            return enabled != null && 
                enabled.throughWalls.getValue() && 
                enabled.bypassWalls.getValue() && 
                client.player != null && 
                client.level != null && 
                target != null && 
                target.isAlive() && 
                !target.isRemoved() && 
                target.level() == client.level && 
                client.player.level() == client.level && 
                enabled.getStrictDistance(target) <= enabled.effectiveAttackDistance() && 
                AttackPreparation.hasWallBetween(client, client.player, target);
        }
    }

    public double getEntityHealth(Entity entity) {
        if (entity instanceof Player player) {
            double var4 = this.getEntityArmor(player) / 20.0;
            return (player.getHealth() + player.getAbsorptionAmount()) * var4;
        } else {
            return entity instanceof LivingEntity entity2 ? entity2.getHealth() + entity2.getAbsorptionAmount() : 0.0;
        }
    }

    private void updateRotation() {
        if (isCombatSuppressed() || 
            ClickPearlModule.isRotationOverrideActive() || 
            CrystalAuraModule.controlsRotation() || 
            BowAimbotModule.controlsRotation()) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || target == null) {
            return;
        }
        ElytraTargetModule elytra = ElytraTargetModule.active();
        ElytraResolverModule resolver = ModuleManager.INSTANCE.getEnabled(ElytraResolverModule.class);
        if (elytra != null && elytra.isBravo() && elytra.bravo().active() && resolver == null) {
            elytra.bravo().rotate(target);
            this.ownsAuraRotation = RotationManager.isActive();
            return;
        }
        if (elytra != null && 
            elytra.isTestRw() && 
            elytra.testRw()
            .overtaking(target) && 
            resolver == null && 
            elytra.testRw()
            .rotate(target, player)) {
            this.ownsAuraRotation = RotationManager.isActive();
            return;
        }
        SmartElytraTargeting rwNew = SmartElytraTargeting.active();
        if (rwNew != null && rwNew.flightActive()) {
            rwNew.rotate(target);
            this.ownsAuraRotation = RotationManager.isActive();
            return;
        }
        Vec3 pursuitPoint = this.elytraPursuitPoint(player);
        if (pursuitPoint != null) {
            if (this.lastPursuitRotationTick == player.tickCount && this.pursuitRotationTarget == target) {
                return;
            }
            Vec3 direction = pursuitPoint.subtract(player.getEyePosition());
            float desiredYaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
            float desiredPitch = (float) -Math.toDegrees(Math.atan2(direction.y, Math.hypot(direction.x, direction.z)));
            float currentYaw = RotationManager.isActive() ? RotationManager.getServerYaw() : player.getYRot();
            float currentPitch = RotationManager.isActive() ? RotationManager.getServerPitch() : player.getXRot();
            float yaw = currentYaw + Mth.clamp(Mth.wrapDegrees(desiredYaw - currentYaw), -45.0F, 45.0F);
            float pitch = currentPitch + Mth.clamp(desiredPitch - currentPitch, -22.0F, 22.0F);
            RotationManager.setRotation(yaw, pitch);
            this.ownsAuraRotation = true;
            this.lastPursuitRotationTick = player.tickCount;
            this.pursuitRotationTarget = target;
            return;
        }
        this.lastPursuitRotationTick = Integer.MIN_VALUE;
        this.pursuitRotationTarget = null;
        boolean canAttack = this.canAttack();
        Vec3 eyePosition = player.getEyePosition(1.0F);
        String mode = this.componentMode.getValue();
        switch(mode) {
            case "FunTime" ->
                {
                    Vec3 aimPoint = this.visibleAimPoint(player, target, this.funTimeAimPoint(player, target));
                    if (aimPoint != null) {
                        this.funTimeRotation.tick(player, target, aimPoint, canAttack);
                        this.ownsAuraRotation = RotationManager.isActive();
                    }
                }
            case "SpookyTime" ->
                {
                    this.spookyTimeRotation.tick(player, target, this.attackRange.getValue());
                    this.ownsAuraRotation = RotationManager.isActive();
                }
            case "Нейро" ->
                {
                    Vec3 aimPoint = this.visibleAimPoint(player, target, target.getBoundingBox().getCenter());
                    if (aimPoint != null) {
                        this.neuroRotation.tick(player, target, aimPoint, canAttack);
                        this.ownsAuraRotation = RotationManager.isActive();
                    }
                }
            case "Плавный" ->
                this.updateSmoothRotation(player, eyePosition);
            case "HVH" ->
                this.updateHVHRotation(player, eyePosition);
            default ->
                {
                }
        }
    }

    private Vec3 elytraPursuitPoint(LocalPlayer player) {
        if (this.rwNewFlight()) {
            return null;
        } else {
            ElytraTargetModule enabled = ModuleManager.INSTANCE.getEnabled(ElytraTargetModule.class);
            return enabled != null && 
                enabled.usesNewPredictor() && 
                enabled.shouldTarget(target) && 
                !RotationManager.isClientOnly() && 
                !(this.getStrictDistance(target) <= this.effectiveAttackDistance() + 0.35) ? ElytraPursuit.getChasePoint(player, target) : null;
        }
    }

    private float getGCDValue() {
        float var1 = Minecraft.getInstance().options.sensitivity().get().floatValue() * 0.6F + 0.2F;
        return var1 * var1 * var1 * 8.0F * 0.15F;
    }

    private boolean prepareSprintResetForCriticalHit(LocalPlayer player) {
        if (this.rwNewFlight()) {
            this.resetSprintState();
            return true;
        } else if (this.componentMode.is("SpookyTime")) {
            return this.spookyCombat.prepareSprint(player);
        } else if (!this.requiresSprintReset(player)) {
            this.resetSprintState();
            return true;
        } else if (frozenAirStuck() != null) {
            if (player.isSprinting() || SentSprintState.isServerSprinting()) {
                this.stopSprintForCritical(player);
            }
            return !SentSprintState.isServerSprinting();
        } else {
            boolean var2 = player.isSprinting() || SentSprintState.isServerSprinting();
            if (var2) {
                this.stopSprintForCritical(player);
                return false;
            } else {
                return !this.needSprintReset || this.sprintResetMovementSent;
            }
        }
    }

    private boolean attackEntity(Entity entity) {
        if (isCombatSuppressed()) {
            return false;
        } else {
            Minecraft client = Minecraft.getInstance();
            LocalPlayer player = client.player;
            if (player != null && client.gameMode != null) {
                long var4 = this.attackWindow.receipts();
                boolean fakePlayer = FakePlayers.isFakePlayer(entity);
                Runnable runnable = () -> {
                    if (this.isEnabled() && !isCombatSuppressed() && this.attackWindow.canAttack(player)) {
                        long var5 = this.attackWindow.receipts();
                        client.gameMode.attack(player, entity);
                        if (fakePlayer || this.attackWindow.receipts() != var5) {
                            player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                        }
                    }
                };
                MaceHelperModule enabled = ModuleManager.INSTANCE.getEnabled(MaceHelperModule.class);
                if (enabled != null && enabled.hasPreparedMace()) {
                    return entity instanceof LivingEntity entity2 && enabled.performAuraAttack(player, entity2, runnable);
                } else {
                    runnable.run();
                    if (!fakePlayer && this.attackWindow.receipts() == var4) {
                        this.attackWindow.sent(player);
                        this.lastAttackMs = System.currentTimeMillis();
                    }
                    return fakePlayer || this.attackWindow.receipts() != var4;
                }
            } else {
                return false;
            }
        }
    }

    private void suppressSprintForCritical(KeyboardMovementEvent event, LocalPlayer player) {
        event.setSprint(false);
        this.stopSprintForCritical(player);
    }

    private boolean canCriticalInCurrentEnvironment(LocalPlayer player) {
        boolean inWeb = CombatInteractions.isInWeb(Minecraft.getInstance(), player);
        return !player.hasEffect(MobEffects.LEVITATION) && 
            !player.hasEffect(MobEffects.BLINDNESS) && 
            !player.isInWater() && 
            !player.isInLava() && 
            !player.getAbilities().flying && 
            !player.isFallFlying() && 
            !player.onClimbable() && 
            !player.isPassenger() && 
            (!inWeb || 
            CriticalsModule.active());
    }

    private void attemptAttack(LocalPlayer player) {
        if (!ClickPearlModule.isRotationOverrideActive()) {
            if (!this.rwNewFlight() || this.rwNewAfterMovement) {
                if (!CriticalsModule.active() || 
                    !this.onlycrit.getValue() || 
                    this.criticalMovementDispatch || 
                    CriticalsModule.isInWeb(player) || 
                    player.onGround()) {
                    if (this.attackWindow.canAttack(player)) {
                        boolean var2 = this.rwNewFlight() ? SmartElytraTargeting.active()
                            .attackReady(target, this.attackRange.getValue()) : (!CriticalsModule.active() && 
                            !this.criticalHitsRequested() && 
                            !this.onlySpaceCritical.getValue() ? this.isCooldownReady(player) : this.canAttack());
                        MaceHelperModule enabled = ModuleManager.INSTANCE.getEnabled(MaceHelperModule.class);
                        boolean var4 = enabled != null && enabled.shouldWaitForSmash(player, target);
                        if (var2 && 
                            !var4 && 
                            this.attackRayTrace() && 
                            this.attackInRange() && 
                            this.prepareSprintResetForCriticalHit(player)) {
                            this.updateAttack();
                            this.resetSprintState();
                        }
                    }
                }
            }
        }
    }

    private double getTargetSelectionRange(LivingEntity entity) {
        LocalPlayer player = Minecraft.getInstance().player;
        SmartElytraTargeting smartElytraTargeting = SmartElytraTargeting.active();
        if (smartElytraTargeting != null && smartElytraTargeting.flightActive()) {
            return smartElytraTargeting.detectionRange(this.getMaxAimRange());
        } else {
            double maxAimRange = this.getMaxAimRange();
            ElytraResolverModule enabled = ModuleManager.INSTANCE.getEnabled(ElytraResolverModule.class);
            if (enabled != null && player != null && player.isFallFlying()) {
                maxAimRange = Math.max(maxAimRange, enabled.targetDistance.getValue());
            }
            ElytraTargetModule enabled2 = ModuleManager.INSTANCE.getEnabled(ElytraTargetModule.class);
            if (enabled2 != null && 
                (enabled2.isOvertakeEnabled() || 
                enabled2.isBravo()) && 
                player != null && 
                player.isFallFlying() && 
                (entity.isFallFlying() || 
                enabled2.isTestRw() && 
                enabled2.testRw()
                .active())) {
                maxAimRange = Math.max(maxAimRange, enabled2.isBravo() ? enabled2.bravo().range.getValue() : (enabled2.isTestRw() ? enabled2.testRw()
                    .range() : enabled2.pursuitdistance.getValue()));
            }
            return maxAimRange;
        }
    }

    private void fixMovement(KeyboardMovementEvent event, float var2) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            Vec2 moveVector = event.getMoveVector();
            float var5 = moveVector.y;
            float var6 = moveVector.x;
            if (var5 != 0.0F || var6 != 0.0F) {
                double var7 = wrapDegrees((float) Math.toDegrees(direction(var2, var5, var6)));
                float var9 = RotationManager.isActive() ? RotationManager.getServerYaw() : player.getYRot();
                float var10 = 0.0F;
                float var11 = 0.0F;
                double var12 = Double.MAX_VALUE;
                for (float var14 = -1.0F; var14 <= 1.0F; var14++) {
                    for (float var15 = -1.0F; var15 <= 1.0F; var15++) {
                        if (var15 != 0.0F || var14 != 0.0F) {
                            double var16 = wrapDegrees((float) Math.toDegrees(direction(var9, var14, var15)));
                            double var18 = Math.abs(wrapDegrees((float) (var7 - var16)));
                            if (var18 < var12) {
                                var12 = var18;
                                var10 = var14;
                                var11 = var15;
                            }
                        }
                    }
                }
                event.setMoveVector(new Vec2(var11, var10));
                boolean var20 = var10 > 0.0F;
                boolean var21 = var10 < 0.0F;
                boolean var22 = var11 > 0.0F;
                boolean var17 = var11 < 0.0F;
                Input keyPresses = event.getKeyPresses();
                event.setKeyPresses(new Input(var20, var21, var22, var17, keyPresses.jump(), keyPresses.shift(), keyPresses.sprint()));
            }
        }
    }

    private static float wrapDegrees(float var0) {
        float var1 = var0 % 360.0F;
        if (var1 >= 180.0F) {
            var1 -= 360.0F;
        }
        if (var1 < -180.0F) {
            var1 += 360.0F;
        }
        return var1;
    }

    private Vec3 visibleAimPoint(LocalPlayer player, LivingEntity entity, Vec3 vector) {
        return TargetRaycast.findVisibleAimPoint(
            player, 
            entity, 
            vector, 
            this.getTargetSelectionRange(entity), 
            this.throughWalls.getValue());
    }

    private boolean updateCombatSuspension() {
        if (!isCombatSuppressed()) {
            if (this.combatSuspended) {
                this.stopWatch = System.currentTimeMillis();
            }
            this.combatSuspended = false;
            return false;
        } else {
            if (!this.combatSuspended) {
                this.combatSuspended = true;
                target = null;
                this.targetSearchMissedThisTick = true;
                this.resetSprintState();
                this.shieldController.reset();
                this.shieldBreakTracker.reset();
                this.waterJumpPending = false;
                this.canCrit = false;
                this.targetPositionHistory.clear();
                this.resetLegitRotationState();
                if (this.ownsAuraRotation && !CrystalAuraModule.controlsRotation() && !BowAimbotModule.controlsRotation()) {
                    RotationManager.clear();
                }
                this.ownsAuraRotation = false;
            }
            return true;
        }
    }

    @Override
    public void onDisable() {
        boolean var1 = this.ownsAuraRotation && 
            !this.combatSuspended && 
            !CrystalAuraModule.controlsRotation() && 
            !BowAimbotModule.controlsRotation();
        this.combatSuspended = false;
        this.ownsAuraRotation = false;
        this.targetSearchMissedThisTick = false;
        target = null;
        this.rwNewMotionWindow.clear();
        this.rwNewAfterMovement = false;
        this.resetSprintState();
        this.slowFallingAttack.reset();
        this.shieldController.reset();
        this.shieldBreakTracker.reset();
        this.waterJumpPending = false;
        this.randomizedAttackCharge = 0.9F;
        this.counter = 9;
        this.lerpRotation = Vec2.ZERO;
        this.lerpRot = Vec2.ZERO;
        this.resetLegitRotationState();
        if (var1) {
            if (this.legitDisengage.getValue()) {
                RotationManager.snapToTargetAndClear();
            } else {
                RotationManager.disengage();
            }
        }
    }

    private void updateAttack() {
        this.updateAttack(false);
    }

    private void fastRotation(float targetYaw, float targetPitch) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || target == null) {
            return;
        }
        float currentYaw = RotationManager.isActive() ? RotationManager.getServerYaw() : player.getYRot();
        float currentPitch = RotationManager.isActive() ? RotationManager.getServerPitch() : player.getXRot();
        float yawDelta = wrapDegrees(targetYaw - currentYaw);
        float pitchDelta = Math.clamp(targetPitch - currentPitch, -90.0F, 90.0F);
        float yawNoise = (float) random(-3.0, 3.0);
        float pitchNoise = (float) random(-2.0, 2.0);
        float yaw = currentYaw + yawDelta + yawNoise;
        float pitch = Math.clamp(currentPitch + pitchDelta + pitchNoise, -90.0F, 90.0F);
        RotationManager.setRotation(yaw, pitch);
        this.ownsAuraRotation = true;
    }

    private boolean attackRayTrace() {
        if (this.rwNewFlight()) {
            return true;
        } else {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player == null || target == null) {
                return false;
            } else if (this.testRwOvertaking()) {
                return ElytraTargetModule.active().testRw().canHit(target);
            } else {
                float var2 = RotationManager.isActive() ? RotationManager.getServerYaw() : player.getYRot();
                float var3 = RotationManager.isActive() ? RotationManager.getServerPitch() : player.getXRot();
                return TargetRaycast.rotationIntersectsTarget(
                    player, 
                    target, 
                    var2, 
                    var3, 
                    this.effectiveAttackDistance(), 
                    0.0, 
                    0.0, 
                    this.throughWalls.getValue(), 
                    0.12);
            }
        }
    }

    private Vec3 funTimeAimPoint(LocalPlayer player, LivingEntity entity) {
        AABB bounds = entity.getBoundingBox().inflate(entity.getPickRadius());
        double var4 = Mth.clamp(entity.getEyePosition().y - 0.15, bounds.minY + 0.1, bounds.maxY - 0.1);
        return new Vec3((bounds.minX + bounds.maxX) * 0.5, var4, (bounds.minZ + bounds.maxZ) * 0.5);
    }

    private static float wrapLerp(float var0, float var1, float var2) {
        return var1 + var0 * wrapDegrees(var2 - var1);
    }

    public AuraModule() {
        super("Aura", "Automatically attacks selected entitiess", ModuleCategory.COMBAT, -1);
        this.legitAimSpeed = this.register(new NumberSetting(
            "Скорость наводки", 
            35.0, 
            5.0, 
            100.0, 
            5.0, 
            "").visibleWhen(() -> this.componentMode.is("Legit")));
        this.legitFov = this.register(new NumberSetting(
            "FOV", 
            90.0, 
            1.0, 
            180.0, 
            1.0, 
            "°").visibleWhen(() -> this.componentMode.is("Legit")));
        this.legitSmoothness = this.register(new NumberSetting(
            "Плавность", 
            60.0, 
            0.0, 
            100.0, 
            5.0, 
            "%").visibleWhen(() -> this.componentMode.is("Legit")));
        this.legitMicroMovement = this.register(new NumberSetting(
            "Микродвижения", 
            45.0, 
            0.0, 
            100.0, 
            5.0, 
            "%").visibleWhen(() -> this.componentMode.is("Legit")));
        this.legitPitch = this.register(new BooleanSetting("Наводка по Pitch", true).visibleWhen(() -> this.componentMode.is("Legit")));
        this.legitMiss = this.register(new BooleanSetting("Промахиваться", false).visibleWhen(() -> this.componentMode.is("Legit")));
        this.checks = this.register(new MultiSelectSetting(
            "Checks", 
            List.of("Disable on death"), 
            "Disable on death", 
            "Don't eat & hit", 
            "Weapon only", 
            "TPSSync"));
        this.targets = this.register(new MultiSelectSetting(
            "Targets", 
            List.of("Players", "Naked"), 
            "Players", 
            "Friends", 
            "Naked", 
            "Animals", 
            "Mobs"));
        this.sortMode = this.register(new ModeSetting("Sort Mode", "Всему сразу", "Всему сразу", "Дистанции", "Здоровью", "Броне"));
        this.attackRange = this.register(new NumberSetting("Attack Range", 3.0, 2.5, 6.0, 0.1, " blocks"));
        this.rotateDistance = this.register(new NumberSetting("Rotate Distance", 1.5, 0.0, 3.0, 0.1, " blocks"));
        this.onlycrit = this.register(new BooleanSetting("Only Criticals", true));
        this.onlySpaceCritical = this.register(new BooleanSetting("Smart Criticals", false).visibleWhen(this.onlycrit::getValue));
        this.legitDisengage = this.register(new BooleanSetting("Легитная отводка", false));
        this.hitRandomization = this.register(new BooleanSetting("Рандомизация ударов", false));
        this.correctionType = this.register(new ModeSetting(
            "Movement Correction", 
            "Свободная", 
            "Свободная", 
            "Сфокусированная", 
            "Фулл Таргет"));
        this.shielbreaker = this.register(new BooleanSetting("Break Shield", true));
        this.SHEIS = this.register(new BooleanSetting("Unblock Shield", true));
        this.throughWalls = this.register(new BooleanSetting("Бить через стены", false));
        this.bypassWalls = this.register(new BooleanSetting("Обход RW", false).visibleWhen(() -> false).nonPersistent());
        this.clientLook = this.register(new BooleanSetting("Client Look", false));
        this.cps = 0L;
        this.counter = 0;
        this.count = 0;
        this.lastYaw = 0.0F;
        this.lastAttackMs = 0L;
        this.attackWindow = new AttackBudget();
        this.slowFallingAttack = new SprintReset();
        this.shieldController = new ShieldCombat();
        this.shieldBreakTracker = new AttackReceipts();
        this.randomizedAttackCharge = 0.9F;
        this.lastPitch = 0.0F;
        this.sprintWaitTicks = 0;
        this.wasEating = false;
        this.lastEatingEndTime = -1L;
        this.currentEatingBoostDuration = 1500L;
        this.lerpRotation = Vec2.ZERO;
        this.lerpRot = Vec2.ZERO;
        this.stopWatch = System.currentTimeMillis();
        this.bezierT = 1.0F;
        this.strokeStartYaw = 0.0F;
        this.strokeStartPitch = 0.0F;
        this.strokeTargetYaw = 0.0F;
        this.strokeTargetPitch = 0.0F;
        this.controlPoint1 = Vec2.ZERO;
        this.controlPoint2 = Vec2.ZERO;
        this.muscleVelYaw = 0.0F;
        this.muscleVelPitch = 0.0F;
        this.smoothedTargetVel = Vec3.ZERO;
        this.currentFrictionScale = 1.0F;
        this.currentClickSyncScale = 1.0F;
        this.currentPitchSpeedScale = 1.0F;
        this.currentPlayerHealthScale = 1.0F;
        this.currentPanicTremorScale = 1.0F;
        this.currentTargetHealthScale = 1.0F;
        this.lastDeltaYaw = 0.0F;
        this.targetPositionHistory = new LinkedList<>();
        this.overshootYaw = 0.0F;
        this.driftOffsetX = 0.0F;
        this.driftOffsetZ = 0.0F;
        this.driftSpeedX = 0.0F;
        this.driftSpeedZ = 0.0F;
        this.lastTickTime = 0L;
        this.tremorYawField = 0.0F;
        this.tremorPitchField = 0.0F;
        this.overshootPitch = 0.0F;
        this.legitRotation = new LegitRotation(
            () -> this.legitAimSpeed.getValue()
            .floatValue(), 
            this.legitPitch::getValue, 
            this.legitMiss::getValue, 
            this::effectiveAttackDistance, 
            this.throughWalls::getValue, 
            () -> this.legitSmoothness.getValue()
            .floatValue(), 
            () -> this.legitMicroMovement.getValue()
            .floatValue());
        this.funTimeRotation = new FunTimeRotation();
        this.spookyCombat = new CriticalAttackTiming();
        this.spookyTimeRotation = new RotationNoise();
        this.neuroRotation = new NeuroRotation();
        this.lastPursuitRotationTick = Integer.MIN_VALUE;
        this.hvhRotationTick = Integer.MIN_VALUE;
        this.rwNewMotionWindow = new AttackPacketReceipt();
    }

    private boolean requiresSprintReset(LocalPlayer player) {
        if (this.rwNewFlight()) {
            return false;
        } else {
            return frozenAirStuck() != null ? this.criticalHitsRequested() : this.criticalHitsRequested() && 
                this.canCriticalInCurrentEnvironment(player) && 
                !player.onGround();
        }
    }

    public static double direction(float var0, double var1, double var3) {
        if (var1 < 0.0) {
            var0 += 180.0F;
        }
        float var5 = 1.0F;
        if (var1 < 0.0) {
            var5 = -0.5F;
        } else if (var1 > 0.0) {
            var5 = 0.5F;
        }
        if (var3 > 0.0) {
            var0 -= 90.0F * var5;
        }
        if (var3 < 0.0) {
            var0 += 90.0F * var5;
        }
        return Math.toRadians(var0);
    }

    private boolean testRwOvertaking() {
        ElytraTargetModule elytraTargetModule = ElytraTargetModule.active();
        return elytraTargetModule != null && 
            elytraTargetModule.isTestRw() && 
            target != null && 
            elytraTargetModule.testRw()
            .overtaking(target);
    }

    private LivingEntity findTarget() {
        if (this.targetSearchMissedThisTick) {
            return null;
        } else {
            Minecraft client = Minecraft.getInstance();
            LocalPlayer player = client.player;
            if (player != null && client.level != null) {
                double maxAimRange = this.getMaxAimRange();
                ElytraResolverModule enabled = ModuleManager.INSTANCE.getEnabled(ElytraResolverModule.class);
                if (enabled != null && player.isFallFlying()) {
                    maxAimRange = Math.max(maxAimRange, enabled.targetDistance.getValue());
                }
                SmartElytraTargeting smartElytraTargeting = SmartElytraTargeting.active();
                if (smartElytraTargeting != null && smartElytraTargeting.flightActive()) {
                    maxAimRange = smartElytraTargeting.detectionRange(maxAimRange);
                }
                ElytraTargetModule enabled2 = ModuleManager.INSTANCE.getEnabled(ElytraTargetModule.class);
                if (enabled2 != null && !enabled2.isRwNew() && enabled2.isOvertakeEnabled() && player.isFallFlying()) {
                    maxAimRange = Math.max(maxAimRange, enabled2.isBravo() ? enabled2.bravo().range.getValue() : (enabled2.isTestRw() ? enabled2.testRw()
                        .range() : enabled2.pursuitdistance.getValue()));
                }
                Vec3 eyePosition = player.getEyePosition();
                AABB bounds = new AABB(eyePosition, eyePosition).inflate(maxAimRange);
                var entitiesOfClass = client.level.getEntitiesOfClass(LivingEntity.class, bounds, this::isValidTarget);
                if (entitiesOfClass.isEmpty()) {
                    this.targetSearchMissedThisTick = true;
                    return null;
                } else {
                    if (entitiesOfClass.size() > 1) {
                        String var11 = this.sortMode.getValue();
                        switch(var11) {
                            case "Всему сразу":
                                entitiesOfClass.sort(Comparator.<LivingEntity>comparingDouble(entity -> entity instanceof Player player2 ? -this.getEntityArmor(player2) : -entity.getArmorValue())
                                    .thenComparing((entity2, entity3) -> Double.compare(this.getEntityHealth(entity2), this.getEntityHealth(entity3)))
                                    .thenComparing((entity4, entity5) -> Double.compare(player.distanceTo(entity4), player.distanceTo(entity5))));
                                break;
                            case "Дистанции":
                                entitiesOfClass.sort(Comparator.comparingDouble(player::distanceTo));
                                break;
                            case "Броне":
                                entitiesOfClass.sort(Comparator.comparingDouble(entity6 -> entity6 instanceof Player player3 ? this.getEntityArmor(player3) : entity6.getArmorValue()));
                                break;
                            case "Здоровью":
                                entitiesOfClass.sort(Comparator.comparingDouble(this::getEntityHealth));
                        }
                    }
                    return (LivingEntity) entitiesOfClass.get(0);
                }
            } else {
                return null;
            }
        }
    }

    private boolean isValidTarget(LivingEntity entity) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && entity != player) {
            SmartElytraTargeting smartElytraTargeting = SmartElytraTargeting.active();
            if (smartElytraTargeting != null && smartElytraTargeting.flightActive()) {
                if (player.distanceTo(entity) > smartElytraTargeting.detectionRange(this.attackRange.getValue())) {
                    return false;
                }
                if (!this.throughWalls.getValue() && 
                    TargetRaycast.findVisibleAimPoint(
                    player, 
                    entity, 
                    entity.getBoundingBox()
                    .getCenter(), 
                    smartElytraTargeting.detectionRange(this.attackRange.getValue()), 
                    false) == null) {
                    return false;
                }
            }
            if (FakePlayers.isFakePlayer(entity)) {
                return entity.isAlive() && (this.rwNewFlight() || this.getStrictDistance(entity) < this.getTargetSelectionRange(entity));
            } else if (entity.tickCount < 3) {
                return false;
            } else if (!this.rwNewFlight() && this.getStrictDistance(entity) >= this.getTargetSelectionRange(entity)) {
                return false;
            } else if (this.componentMode.is("Legit") && !this.isInsideLegitFov(player, entity)) {
                return false;
            } else {
                if (entity instanceof Player player2) {
                    if (!this.targets.isSelected("Friends") && FriendManager.INSTANCE.isFriend(player2.getGameProfile().name())) {
                        return false;
                    }
                    if (player2.getGameProfile().name().equalsIgnoreCase(player.getGameProfile().name())) {
                        return false;
                    }
                    if (player2.getArmorValue() == 0 && !this.targets.isSelected("Naked")) {
                        return false;
                    }
                    if (!this.targets.isSelected("Players")) {
                        return false;
                    }
                } else if (!(entity instanceof Animal) && !(entity instanceof AmbientCreature)) {
                    if (!this.targets.isSelected("Mobs")) {
                        return false;
                    }
                } else if (!this.targets.isSelected("Animals")) {
                    return false;
                }
                return !entity.isInvulnerable() && entity.isAlive() && !(entity instanceof ArmorStand);
            }
        } else {
            return false;
        }
    }

    private void updateHVHRotation(LocalPlayer player, Vec3 eyePosition) {
        if (this.hvhRotationTick == player.tickCount) {
            return;
        }
        this.hvhRotationTick = player.tickCount;
        LivingEntity currentTarget = target;
        Vec3 targetCenter = target.getBoundingBox().getCenter();
        Vec3 aimPoint = this.visibleAimPoint(player, currentTarget, targetCenter);
        if (aimPoint == null) {
            return;
        }
        Vec3 direction = aimPoint.subtract(eyePosition);
        double horizontalDistance = Math.hypot(direction.x, direction.z);
        float desiredYaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
        double desiredPitch = Math.clamp(-Math.toDegrees(Math.atan2(direction.y, horizontalDistance)), -90.0, 90.0);
        float currentYaw = RotationManager.isActive() ? RotationManager.getServerYaw() : player.getYRot();
        float currentPitch = RotationManager.isActive() ? RotationManager.getServerPitch() : player.getXRot();
        float yawDelta = Mth.clamp(wrapDegrees(desiredYaw - currentYaw), -28.0F, 28.0F);
        float pitchDelta = Mth.clamp((float) desiredPitch - currentPitch, -18.0F, 18.0F);
        float mouseStep = Math.max(1.0E-4F, this.getGCDValue());
        float yawSteps = Math.round(yawDelta / mouseStep);
        float pitchSteps = Math.round(pitchDelta / mouseStep);
        float pitch = Math.clamp(currentPitch + pitchSteps * mouseStep, -90.0F, 90.0F);
        RotationManager.setRotation(currentYaw + mouseStep * yawSteps, pitch);
        this.ownsAuraRotation = true;
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.combatSuspended = false;
        this.ownsAuraRotation = false;
        this.targetSearchMissedThisTick = false;
        target = null;
        this.rwNewMotionWindow.clear();
        this.rwNewAfterMovement = false;
        this.resetSprintState();
        this.slowFallingAttack.reset();
        this.shieldController.reset();
        this.shieldBreakTracker.reset();
        this.waterJumpPending = false;
        this.randomizedAttackCharge = 0.9F;
        this.canCrit = false;
        this.targetPositionHistory.clear();
        this.resetLegitRotationState();
        RotationManager.clear();
    }

    public double attackDistance() {
        AirStuckModule enabled = ModuleManager.INSTANCE.getEnabled(AirStuckModule.class);
        if (enabled != null) {
            float killAuraDistance = enabled.getKillAuraDistance();
            if (killAuraDistance > 0.0F) {
                return killAuraDistance;
            }
        }
        return this.attackRange.getValue();
    }

    private void resetLegitRotationState() {
        this.lastPursuitRotationTick = Integer.MIN_VALUE;
        this.pursuitRotationTarget = null;
        this.bezierT = 1.0F;
        this.muscleVelYaw = 0.0F;
        this.muscleVelPitch = 0.0F;
        this.smoothedTargetVel = Vec3.ZERO;
        this.currentFrictionScale = 1.0F;
        this.currentClickSyncScale = 1.0F;
        this.currentPitchSpeedScale = 1.0F;
        this.currentPlayerHealthScale = 1.0F;
        this.currentPanicTremorScale = 1.0F;
        this.currentTargetHealthScale = 1.0F;
        this.legitRotation.reset();
        this.funTimeRotation.reset();
        this.spookyTimeRotation.reset();
        this.spookyCombat.reset();
        this.neuroRotation.reset();
    }

    @Subscribe
    public void onPlayerSyncPost(PlayerSyncPostEvent event) {
        if (event.getPlayer() == Minecraft.getInstance().player) {
            this.dispatchCriticalAfterMovement(event.getPlayer());
        }
    }

    private void reset() {
        target = null;
        this.resetSprintState();
        this.shieldController.reset();
        this.waterJumpPending = false;
        this.randomizedAttackCharge = 0.9F;
        this.canCrit = false;
        this.targetPositionHistory.clear();
        this.legitRotation.reset();
        this.funTimeRotation.reset();
        this.spookyTimeRotation.reset();
        this.spookyCombat.reset();
        this.neuroRotation.reset();
        if (this.legitDisengage.getValue()) {
            RotationManager.snapToTargetAndClear();
        } else {
            RotationManager.disengage();
        }
    }

    @Subscribe
    public void onInput(KeyboardMovementEvent event) {
        if (!this.updateCombatSuspension()) {
            Minecraft client = Minecraft.getInstance();
            LocalPlayer player = client.player;
            if (player != null && client.level != null) {
                if (!CrystalAuraModule.controlsRotation() && !BowAimbotModule.controlsRotation()) {
                    if (this.isInventoryActionPending()) {
                        this.resetSprintState();
                    } else {
                        boolean inventoryCombatPaused = this.isInventoryCombatPaused();
                        if (inventoryCombatPaused) {
                            this.resetSprintState();
                        }
                        MaceHelperModule enabled = ModuleManager.INSTANCE.getEnabled(MaceHelperModule.class);
                        if (enabled != null && enabled.shouldWaitForSmash(player, target)) {
                            this.resetSprintState();
                        }
                        if (this.componentMode.is("SpookyTime") && !this.rwNewFlight()) {
                            if (inventoryCombatPaused || target == null) {
                                this.spookyCombat.releaseSprint();
                            }
                            if (this.spookyCombat.holdingSprint()) {
                                event.setSprint(false);
                                player.setSprinting(false);
                            }
                        }
                        if (!this.componentMode.is("SpookyTime") && this.needSprintReset) {
                            if (target != null && this.requiresSprintReset(player)) {
                                this.suppressSprintForCritical(event, player);
                            } else {
                                this.resetSprintState();
                            }
                        }
                        if (target == null || !this.isValidTarget(target)) {
                            target = this.findTarget();
                        }
                        if (target == null) {
                            this.waterJumpPending = false;
                        } else {
                            boolean var6 = event.getKeyPresses().jump() || client.options.keyJump.isDown();
                            if (player.isInWater()) {
                                this.waterJumpPending = var6 && !player.isUnderWater();
                            } else if (!var6 || player.onGround()) {
                                this.waterJumpPending = false;
                            }
                            boolean var7 = this.waterJumpPending && !player.isInWater() && !player.onGround();
                            boolean var8 = !player.isInWater() && 
                                this.canCriticalInCurrentEnvironment(player) && 
                                CombatInteractions.isLowCeiling(client, player) && 
                                !CombatInteractions.isJumpBlockedByCeiling(client, player) && 
                                (var6 || 
                                !player.onGround());
                            if (!this.componentMode.is("SpookyTime") && 
                                !inventoryCombatPaused && 
                                this.criticalHitsRequested() && 
                                this.getStrictDistance(target) <= this.effectiveAttackDistance() + 0.5 && 
                                player.getAttackStrengthScale(0.5F) >= 0.7F && 
                                (var7 || 
                                var8)) {
                                this.suppressSprintForCritical(event, player);
                            }
                            boolean active = RotationManager.isActive();
                            boolean var10 = this.correctionType.is("Свободная") || this.componentMode.is("FunTime");
                            if (var10) {
                                if (active && !this.clientLook.getValue()) {
                                    this.fixMovement(event, RotationManager.getFreeYaw());
                                }
                            } else if (this.correctionType.is("Фулл Таргет")) {
                                if (!active) {
                                    this.updateRotation();
                                }
                                this.moveToPosition(event, target.position(), RotationManager.isActive() ? RotationManager.getServerYaw() : player.getYRot());
                            }
                        }
                    }
                }
            }
        }
    }

    private boolean criticalsSlowFallingActive(LocalPlayer player) {
        CriticalsModule enabled = ModuleManager.INSTANCE.getEnabled(CriticalsModule.class);
        return enabled != null && enabled.usesSlowFallingMode(player);
    }

    private double effectiveAttackDistance() {
        return this.attackDistance();
    }

    private boolean isSlowFallingHandReady(LocalPlayer player, boolean var2) {
        if (player == null) {
            return false;
        } else {
            ItemStack mainHandItem = player.getMainHandItem();
            float var4 = mainHandItem.isEmpty() ? 0.9F : (mainHandItem.is(ItemTags.SWORDS) ? 0.52F : 0.0F);
            if (var2) {
                var4 -= 0.15F;
            }
            float var5 = ((FirstPersonHandHeightAccessor) player.firstPersonHandsAndItems()).daamky$getMainHandHeight();
            return var5 > var4;
        }
    }

    public boolean canAttack() {
        if (isCombatSuppressed()) {
            return false;
        } else {
            Minecraft client = Minecraft.getInstance();
            LocalPlayer player = client.player;
            if (player != null && !this.checkReturn()) {
                MaceHelperModule enabled = ModuleManager.INSTANCE.getEnabled(MaceHelperModule.class);
                if (enabled != null && enabled.shouldWaitForSmash(player, target)) {
                    return false;
                } else if (this.rwNewFlight()) {
                    return SmartElytraTargeting.active().attackReady(target, this.attackRange.getValue());
                } else if (CriticalsModule.active()) {
                    if (frozenAirStuck() != null) {
                        return System.currentTimeMillis() - this.stopWatch >= 450L && player.getAttackStrengthScale(0.5F) > 0.9F;
                    } else {
                        boolean var7 = CriticalsModule.ready(
                            player, 
                            System.currentTimeMillis() - this.stopWatch, 
                            this.onlycrit.getValue(), 
                            this.onlySpaceCritical.getValue(), 
                            this.checks.isSelected("TPSSync"));
                        CriticalsModule enabled2 = ModuleManager.INSTANCE.getEnabled(CriticalsModule.class);
                        if (enabled2 != null && enabled2.usesSlowFallingMode(player)) {
                            float attackStrengthScale = player.getAttackStrengthScale(this.checks.isSelected("TPSSync") ? ServerTickClock.INSTANCE.reallyWorldAttackAdjustTicks() : 0.5F);
                            return var7 && 
                                this.slowFallingAttack.canAttack() && 
                                this.isSlowFallingHandReady(player, false) && 
                                attackStrengthScale >= 0.95F;
                        } else {
                            return var7;
                        }
                    }
                } else if (this.componentMode.is("SpookyTime")) {
                    return this.spookyCombat.allowsAttack(player, this.onlycrit.getValue(), this.onlySpaceCritical.getValue());
                } else if (!this.isCooldownReady(player)) {
                    return false;
                } else if (frozenAirStuck() != null) {
                    return true;
                } else if (!this.onlycrit.getValue()) {
                    return true;
                } else if (!this.canCriticalInCurrentEnvironment(player)) {
                    return !CombatInteractions.isWaterJumpCriticalAttempt(client, player);
                } else if (player.fallDistance > 0.0 && !player.onGround() && player.getDeltaMovement().y < 0.0) {
                    return true;
                } else {
                    boolean var4 = player.input != null && player.input.keyPresses.jump() || client.options.keyJump.isDown();
                    return this.onlySpaceCritical.getValue() && player.onGround() && !var4;
                }
            } else {
                return false;
            }
        }
    }

    private boolean smartCriticalsRequested() {
        return this.onlycrit.getValue() && this.onlySpaceCritical.getValue();
    }

    public LivingEntity getCurrentTarget() {
        return this.getTarget();
    }

    public LivingEntity getTarget() {
        return this.isEnabled() && !isCombatSuppressed() ? target : null;
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        if (!this.updateCombatSuspension()) {
            this.targetSearchMissedThisTick = false;
            Minecraft client = event.getClient();
            LocalPlayer player = client.player;
            this.shieldController.resumeShield(client, this.SHEIS.getValue());
            if (player == null || client.level == null) {
                this.reset();
            } else if (BowAimbotModule.controlsRotation()) {
                this.resetSprintState();
            } else {
                MaceHelperModule enabled = ModuleManager.INSTANCE.getEnabled(MaceHelperModule.class);
                if (enabled != null) {
                    enabled.prepareForTick(client);
                }
                if (this.isScreenBlockingRotation() || this.isInventoryActionPending()) {
                    this.resetSprintState();
                } else if (this.checks.isSelected("Disable on death") && player.isDeadOrDying()) {
                    this.setEnabled(false);
                } else {
                    if (target != null) {
                        Vec3 vector = target.position().subtract(new Vec3(target.xo, target.yo, target.zo));
                        bpsTarget = vector.length() * 20.0;
                    }
                    if (target == null || !this.isValidTarget(target)) {
                        target = this.findTarget();
                    }
                    if (target == null) {
                        this.reset();
                    } else if (this.isInventoryCombatPaused()) {
                        this.resetSprintState();
                        this.updateRotation();
                    } else {
                        if (this.componentMode.is("FunTime") || 
                            this.componentMode.is("HVH") || 
                            this.componentMode.is("SpookyTime") || 
                            this.rwNewFlight() || 
                            this.elytraPursuitPoint(player) != null) {
                            this.updateRotation();
                        }
                        this.targetPositionHistory.addLast(target.getDeltaMovement());
                        while (this.targetPositionHistory.size() > (int) randomLerp(5.0F, 8.0F)) {
                            this.targetPositionHistory.removeFirst();
                        }
                        MaceHelperModule enabled2 = ModuleManager.INSTANCE.getEnabled(MaceHelperModule.class);
                        boolean var6 = enabled2 != null && enabled2.shouldWaitForSmash(player, target);
                        CriticalsModule enabled3 = ModuleManager.INSTANCE.getEnabled(CriticalsModule.class);
                        if (enabled3 != null && enabled3.usesSlowFallingMode(player)) {
                            boolean var8 = enabled3.allowsAuraCritical(player) || 
                                player.fallDistance > 0.0 || 
                                !player.onGround() && 
                                player.getDeltaMovement().y < 0.0;
                            if (this.slowFallingAttack.prepareSprintReset(this.isSlowFallingHandReady(player, true), var8, player.isSprinting() || 
                                SentSprintState.isServerSprinting())) {
                                this.stopSprintForCritical(player);
                            }
                        }
                        boolean var10 = enabled3 != null && enabled3.usesSlowFallingMode(player);
                        if (!var10) {
                            if (!this.componentMode.is("SpookyTime") && 
                                !var6 && 
                                this.requiresSprintReset(player) && 
                                !this.checkReturn() && 
                                this.getStrictDistance(target) <= this.effectiveAttackDistance() + 0.5 && 
                                player.getAttackStrengthScale(0.5F) >= 0.7F) {
                                this.stopSprintForCritical(player);
                            } else {
                                this.resetSprintState();
                            }
                        }
                        this.attemptAttack(player);
                        this.updateRotation();
                    }
                }
            }
        }
    }

    public double getMaxAimRange() {
        double var1 = this.attackDistance();
        double var3 = this.rotateDistance.getValue();
        return var1 + var3;
    }

    public boolean tryExplosiveComboAttack(Player player) {
        if (!this.canExplosiveComboAttack(player)) {
            return false;
        } else {
            LocalPlayer player2 = Minecraft.getInstance().player;
            if (!this.prepareSprintResetForCriticalHit(player2)) {
                return false;
            } else {
                long var3 = this.attackWindow.receipts();
                this.updateAttack(true);
                return this.attackWindow.receipts() != var3;
            }
        }
    }

    private boolean hasNoAttackCooldown(LocalPlayer player) {
        ItemStack mainHandItem = player.getMainHandItem();
        if (mainHandItem.isEmpty()) {
            return true;
        } else {
            return mainHandItem.is(ItemTags.SWORDS) || mainHandItem.is(ItemTags.AXES) ? false : !mainHandItem.is(Items.MACE);
        }
    }

    private boolean rwNewBodyRay() {
        return this.rwNewFlight() && target != null;
    }

    private boolean criticalHitsRequested() {
        return this.onlycrit.getValue();
    }

    private static double random(double var0, double var2) {
        return var0 + Math.random() * (var2 - var0);
    }
}
