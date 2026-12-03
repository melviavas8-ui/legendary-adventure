package klodovka.klaifmvp.module.impl.combat;

import java.util.List;
import java.util.function.DoubleFunction;
import klodovka.klaifmvp.combat.ProjectileSolver;
import klodovka.klaifmvp.combat.ProjectileSolver.Solution;
import klodovka.klaifmvp.combat.ServerTickClock;
import klodovka.klaifmvp.combat.TargetHitRadius;
import klodovka.klaifmvp.combat.TargetMotion;
import klodovka.klaifmvp.combat.TargetMotion.Motion;
import klodovka.klaifmvp.combat.elytra.ElytraInterceptPlanner;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.render.Render2DEvent;
import klodovka.klaifmvp.friend.FriendManager;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.movement.PlayerMovementSimulator;
import klodovka.klaifmvp.movement.PlayerMovementSimulator.SimState;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.render.gui.GuiScale;
import klodovka.klaifmvp.rotation.RotationManager;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.MultiSelectSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

public final class BowAimbotModule extends Module {

    private boolean isAiming;

    public final NumberSetting fov;

    public final MultiSelectSetting targets;

    private Motion targetMotion;

    public final NumberSetting range;

    private float previousAimYaw = Float.NaN;

    private LivingEntity currentTarget;

    public final BooleanSetting targetRender;

    private Vec3 predictionBase;

    private float previousAimPitch = Float.NaN;

    private final TargetMotion motionTracker = new TargetMotion();

    public final BooleanSetting showFov;

    private double predictionDelay;

    public final ModeSetting mode;

    public final BooleanSetting predict;

    private boolean isTargetTypeAllowed(LivingEntity entity) {
        if (!(entity instanceof Player player)) {
            return !(entity instanceof Animal) && 
                !(entity instanceof AmbientCreature) ? this.targets.isSelected("Mobs") : this.targets.isSelected("Animals");
        } else if (!this.targets.isSelected("Players")) {
            return false;
        } else {
            return !this.targets.isSelected("Friends") && 
                FriendManager.INSTANCE.isFriend(player.getGameProfile()
                .name()) ? false : player.getArmorValue() != 0 || 
                this.targets.isSelected("Naked");
        }
    }

    public BowAimbotModule() {
        super("BowAimbot", "Predicts target movement and arrow ballistics", ModuleCategory.COMBAT, -1);
        this.targetMotion = Motion.STILL;
        this.mode = this.register(new ModeSetting("Режим", "360", "360", "FOV"));
        this.fov = this.register(new NumberSetting("FOV", 90.0, 1.0, 180.0, 1.0, "°").visibleWhen(() -> this.mode.is("FOV")));
        this.showFov = this.register(new BooleanSetting("Отображать FOV", true).visibleWhen(() -> this.mode.is("FOV")));
        this.range = this.register(new NumberSetting("Range", 50.0, 5.0, 100.0, 5.0, " blocks"));
        this.targets = this.register(new MultiSelectSetting(
            "Targets", 
            List.of("Players", "Naked"), 
            "Players", 
            "Friends", 
            "Naked", 
            "Animals", 
            "Mobs"));
        this.targetRender = this.register(new BooleanSetting("Target render", true));
        this.predict = this.register(new BooleanSetting("Предикт", true).configKey("bowaimbot.predict"));
    }

    @Subscribe(priority = 100)
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        LocalPlayer player = client.player;
        ClientLevel level = client.level;
        if (!controlsRotation()) {
            this.reset();
        } else {
            if (!this.isValidTarget(player, level, this.currentTarget)) {
                this.currentTarget = this.findClosestTarget(player, level);
                this.motionTracker.reset();
                this.targetMotion = Motion.STILL;
                this.previousAimYaw = this.previousAimPitch = Float.NaN;
            }
            if (this.currentTarget == null) {
                this.reset();
            } else {
                float var5 = ServerTickClock.INSTANCE.effectiveTps();
                double var6 = var5 > 0.0F ? 20.0 / var5 : 1.0;
                this.predictionBase = this.currentTarget.position();
                this.predictionDelay = 0.0;
                Vec3 predictionBase = networkPredictionBase(this.currentTarget);
                if (predictionBase != null) {
                    this.predictionBase = predictionBase;
                    PlayerInfo playerInfo = client.getConnection() == null ? null : client.getConnection().getPlayerInfo(player.getUUID());
                    this.predictionDelay = ProjectileSolver.networkDelayTicks(playerInfo == null ? 0 : playerInfo.getLatency(), var5);
                    Vec3 vector = this.currentTarget.position()
                        .subtract(new Vec3(this.currentTarget.xOld, this.currentTarget.yOld, this.currentTarget.zOld))
                        .scale(Math.clamp(var6, 0.5, 4.0));
                    this.targetMotion = this.motionTracker.sampleNetwork(
                        player.tickCount, 
                        this.predictionBase, 
                        vector, 
                        this.currentTarget.onGround(), 
                        this.currentTarget.getYRot(), 
                        this.currentTarget.getXRot(), 
                        glideGravity(this.currentTarget), 
                        var6);
                } else {
                    this.targetMotion = this.motionTracker.sample(
                        player.tickCount, 
                        this.predictionBase, 
                        this.currentTarget.getDeltaMovement(), 
                        this.currentTarget.onGround(), 
                        this.currentTarget.isFallFlying(), 
                        this.currentTarget.getYRot(), 
                        this.currentTarget.getXRot(), 
                        glideGravity(this.currentTarget), 
                        var6);
                }
                if (player.isUsingItem()) {
                    float powerForTime = BowItem.getPowerForTime(player.getTicksUsingItem());
                    if (powerForTime < 0.1F) {
                        this.previousAimYaw = this.previousAimPitch = Float.NaN;
                    } else {
                        Vec3 vector2 = new Vec3(player.getX(), player.getEyeY() - 0.1, player.getZ());
                        Vec3 deltaMovement = player.getDeltaMovement();
                        Vec3 vector3 = new Vec3(deltaMovement.x, player.onGround() ? 0.0 : deltaMovement.y, deltaMovement.z);
                        Vec3 center = this.currentTarget.getBoundingBox().getCenter();
                        DoubleFunction<Vec3> doubleFunction = this.predict.getValue() ? this.predictTarget(level, this.currentTarget) : var1x -> center;
                        if (this.predict.getValue()) {
                            DoubleFunction<Vec3> doubleFunction2 = this.predictShooter(level, player, vector2);
                            DoubleFunction<Vec3> targetPrediction = doubleFunction;
                            doubleFunction = var4x -> {
                                Vec3 vector4 = targetPrediction.apply(var4x);
                                Vec3 vector5 = (Vec3) doubleFunction2.apply(var4x);
                                Vec3 vector6 = vector2.add(vector3.scale(var4x));
                                return vector4.subtract(vector5.subtract(vector6));
                            };
                        }
                        Solution solution = ProjectileSolver.solve(vector2, vector3, powerForTime * 3.0, doubleFunction);
                        if (solution != null && this.isPathClear(level, player, vector2, solution)) {
                            float var20 = RotationManager.isActive() ? RotationManager.getServerYaw() : player.getYRot();
                            float var17 = RotationManager.isActive() ? RotationManager.getServerPitch() : player.getXRot();
                            RotationManager.setRotation(ProjectileSolver.trackYaw(var20, solution.yaw(), this.previousAimYaw), ProjectileSolver.trackPitch(var17, solution.pitch(), this.previousAimPitch));
                            this.previousAimYaw = solution.yaw();
                            this.previousAimPitch = solution.pitch();
                            this.isAiming = true;
                        } else {
                            this.previousAimYaw = this.previousAimPitch = Float.NaN;
                        }
                    }
                }
            }
        }
    }

    private DoubleFunction<Vec3> predictShooter(ClientLevel level, LocalPlayer player, Vec3 vector) {
        int var4 = 80 + (int) Math.ceil(this.predictionDelay) + 1;
        Vec3[] vectors = new Vec3[var4 + 1];
        SimState simState = new SimState(player).withLocalInput(player);
        boolean[] values = new boolean[] { player.isFallFlying() };
        float yRot = player.getYRot();
        float xRot = player.getXRot();
        double var10 = glideGravity(player);
        double var12 = player.getEyeHeight() - 0.1;
        vectors[0] = vector;
        int[] values2 = new int[] { 0 };
        return var13 -> {
            double var15 = Math.clamp(var13, 0.0, (double) var4);
            int index = (int) Math.floor(var15);
            int index2 = Math.min(var4, index + 1);
            while (values2[0] < index2) {
                if (values[0]) {
                    Vec3 vector2 = ElytraInterceptPlanner.glide(simState.motion, yRot, xRot, var10);
                    Vec3 vector3 = Entity.collideBoundingBox(player, vector2, simState.boundingBox, level, List.of());
                    simState.pos = simState.pos.add(vector3);
                    simState.boundingBox = simState.boundingBox.move(vector3);
                    simState.motion = new Vec3(Math.abs(vector3.x - vector2.x) > 1.0E-7 ? 0.0 : vector2.x, Math.abs(vector3.y - vector2.y) > 1.0E-7 ? 0.0 : vector2.y, Math.abs(vector3.z - vector2.z) > 1.0E-7 ? 0.0 : vector2.z);
                    if (Math.abs(vector3.y - vector2.y) > 1.0E-7) {
                        values[0] = false;
                    }
                } else {
                    PlayerMovementSimulator.simulateNextTick(simState, level);
                }
                vectors[++values2[0]] = simState.pos.add(0.0, var12, 0.0);
            }
            return vectors[index].lerp(vectors[index2], var15 - index);
        };
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.reset();
    }

    private boolean isPathClear(ClientLevel level, LocalPlayer player, Vec3 vector, Solution solution) {
        Vec3 vector2 = vector;
        for (double var6 = 1.0; var6 < solution.flightTicks() + 1.0; var6++) {
            Vec3 vector3 = ProjectileSolver.positionAt(vector, solution.launchVelocity(), Math.min(var6, solution.flightTicks()));
            if (level.clip(new ClipContext(vector2, vector3, Block.COLLIDER, Fluid.NONE, player)).getType() == Type.BLOCK) {
                return false;
            }
            vector2 = vector3;
        }
        return true;
    }

    private static double glideGravity(LivingEntity entity) {
        if (entity.isNoGravity()) {
            return 0.0;
        } else {
            double gravity = entity.getGravity();
            return entity.hasEffect(MobEffects.SLOW_FALLING) && entity.getDeltaMovement().y <= 0.0 ? Math.min(gravity, 0.01) : gravity;
        }
    }

    private void reset() {
        if (this.isAiming && !CrystalAuraModule.controlsRotation()) {
            RotationManager.clear();
        }
        this.isAiming = false;
        this.currentTarget = null;
        this.motionTracker.reset();
        this.predictionBase = null;
        this.predictionDelay = 0.0;
        this.previousAimYaw = this.previousAimPitch = Float.NaN;
        this.targetMotion = Motion.STILL;
    }

    public LivingEntity getCurrentTarget() {
        Minecraft client = Minecraft.getInstance();
        return this.isEnabled() && 
            this.currentTarget != null && 
            controlsRotation() && 
            this.currentTarget.isAlive() && 
            this.currentTarget.level() == client.level ? this.currentTarget : null;
    }

    private boolean isValidTarget(LocalPlayer player, ClientLevel level, LivingEntity entity) {
        return entity != null && 
            entity != player && 
            entity.level() == level && 
            !entity.isRemoved() && 
            entity.isAlive() && 
            entity.isAttackable() && 
            !entity.isSpectator() && 
            !(entity instanceof ArmorStand) && 
            this.isTargetTypeAllowed(entity) && 
            this.isWithinFov(player, entity) && 
            player.distanceToSqr(entity) <= this.range.getValue() * this.range.getValue() && 
            player.hasLineOfSight(entity);
    }

    public static boolean controlsRotation() {
        BowAimbotModule enabled = getEnabled();
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (enabled == null || 
            client.level == null || 
            client.gui.screen() != null || 
            ClickGuiManager.isOpen() || 
            player == null || 
            !player.isAlive() || 
            CrystalAuraModule.controlsRotation()) {
            return false;
        } else if (player.isUsingItem() && player.getUseItem().getItem() instanceof BowItem) {
            return true;
        } else {
            BowSpammerModule enabled2 = ModuleManager.INSTANCE.getEnabled(BowSpammerModule.class);
            return enabled.currentTarget != null && enabled2 != null && enabled2.isRestartingBow(player);
        }
    }

    private LivingEntity findClosestTarget(LocalPlayer player, ClientLevel level) {
        double var3 = this.range.getValue() * this.range.getValue();
        LivingEntity entity = null;
        for (Entity entity2 : level.getEntities(player, player.getBoundingBox()
            .inflate(this.range.getValue()), entity3 -> entity3 instanceof LivingEntity entity4 && 
            this.isValidTarget(player, level, entity4))) {
            double var8 = player.distanceToSqr(entity2);
            if (var8 < var3) {
                var3 = var8;
                entity = (LivingEntity) entity2;
            }
        }
        return entity;
    }

    @Subscribe
    public void onRender2D(Render2DEvent event) {
        Minecraft client = event.getClient();
        if (this.isEnabled() && 
            this.mode.is("FOV") && 
            this.showFov.getValue() && 
            client.player != null && 
            client.level != null && 
            !client.gameRenderer.gameRenderState().guiRenderState.isHudHidden && 
            client.gui.screen() == null && 
            !ClickGuiManager.isOpen() && 
            client.options.getCameraType() == CameraType.FIRST_PERSON) {
            if (client.player.getMainHandItem()
                .getItem() instanceof BowItem || 
                client.player.getOffhandItem()
                .getItem() instanceof BowItem) {
                GuiGraphicsExtractor guiGraphicsExtractor = event.getGuiGraphicsExtractor();
                float var4 = guiGraphicsExtractor.guiWidth();
                float var5 = guiGraphicsExtractor.guiHeight();
                double var6 = TargetHitRadius.radius(this.fov.getValue(), client.gameRenderer.mainCamera().getFov(), var5);
                if (Double.isFinite(var6) && !(var6 > Math.hypot(var4, var5) * 0.5 + 2.0)) {
                    float var8 = Math.max(0.5F, GuiScale.toGuiPixels(1.25F, (double) client.getWindow().getGuiScale()));
                    GuiRenderer.progressRing(var4 * 0.5F, var5 * 0.5F, (float) var6, var8, 1.0F, -2130706433);
                }
            }
        }
    }

    @Override
    public void onEnable() {
        this.reset();
    }

    public static BowAimbotModule getEnabled() {
        return ModuleManager.INSTANCE.getEnabled(BowAimbotModule.class);
    }

    private boolean isWithinFov(LocalPlayer player, LivingEntity entity) {
        if (!this.mode.is("FOV")) {
            return true;
        } else {
            float var3 = RotationManager.isActive() ? RotationManager.getFreeYaw() : player.getYRot();
            float var4 = RotationManager.isActive() ? RotationManager.getFreePitch() : player.getXRot();
            return TargetHitRadius.contains(Vec3.directionFromRotation(var4, var3), entity.getBoundingBox()
                .getCenter()
                .subtract(player.getEyePosition()), this.fov.getValue());
        }
    }

    private static Vec3 networkPredictionBase(LivingEntity entity) {
        if (entity instanceof RemotePlayer && !entity.isFallFlying()) {
            Vec3 base = entity.getPositionCodec().getBase();
            return Double.isFinite(base.x) && 
                Double.isFinite(base.y) && 
                Double.isFinite(base.z) && 
                base.distanceToSqr(entity.position()) <= 64.0 ? base : null;
        } else {
            return null;
        }
    }

    @Override
    public void onDisable() {
        this.reset();
    }

    private DoubleFunction<Vec3> predictTarget(ClientLevel level, LivingEntity entity) {
        double var3 = this.predictionDelay;
        Vec3[] vectors = new Vec3[80 + (int) Math.ceil(var3) + 1];
        SimState simState = new SimState(entity);
        if (this.predictionBase != null) {
            simState.boundingBox = simState.boundingBox.move(this.predictionBase.subtract(simState.pos));
            simState.pos = this.predictionBase;
        }
        Motion motion = this.targetMotion;
        simState.motion = motion.velocity();
        boolean[] values = new boolean[] { entity.isFallFlying() };
        boolean var9 = entity instanceof Player player && player.getAbilities().flying;
        float yRot = entity.getYRot();
        float xRot = entity.getXRot();
        double var12 = glideGravity(entity);
        double var14 = entity.getBbHeight() * 0.5;
        vectors[0] = simState.pos.add(0.0, var14, 0.0);
        int[] values2 = new int[] { 0 };
        return var16x -> {
            double var23 = Math.clamp(var16x + var3, 0.0, (double) (vectors.length - 1));
            int index = Math.min(vectors.length - 1, (int) var23);
            int index2 = Math.min(vectors.length - 1, index + 1);
            while (values2[0] < index2) {
                int var20 = values2[0] + 1;
                if (!values[0] && !var9) {
                    Vec3 vector = motion.horizontalAt(var20);
                    simState.motion = new Vec3(vector.x, simState.motion.y, vector.z);
                    PlayerMovementSimulator.simulateNextTick(simState, level);
                } else {
                    Vec3 vector2 = values[0] ? motion.glideNext(
                        simState.motion, 
                        yRot, 
                        xRot, 
                        var12, 
                        var20) : motion.horizontalAt(var20)
                        .add(0.0, motion.velocity().y, 0.0);
                    Vec3 vector3 = Entity.collideBoundingBox(entity, vector2, simState.boundingBox, level, List.of());
                    simState.pos = simState.pos.add(vector3);
                    simState.boundingBox = simState.boundingBox.move(vector3);
                    simState.onGround = vector2.y < 0.0 && Math.abs(vector3.y - vector2.y) > 1.0E-7;
                    simState.motion = new Vec3(Math.abs(vector3.x - vector2.x) > 1.0E-7 ? 0.0 : vector2.x, Math.abs(vector3.y - vector2.y) > 1.0E-7 ? 0.0 : vector2.y, Math.abs(vector3.z - vector2.z) > 1.0E-7 ? 0.0 : vector2.z);
                    if (simState.onGround) {
                        values[0] = false;
                    }
                }
                vectors[++values2[0]] = simState.pos.add(0.0, var14, 0.0);
            }
            return vectors[index].lerp(vectors[index2], var23 - index);
        };
    }
}
