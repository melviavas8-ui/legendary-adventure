package klodovka.klaifmvp.combat.elytra;

import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.combat.elytra.ElytraInterceptPlanner.Boost;
import klodovka.klaifmvp.combat.elytra.ElytraInterceptPlanner.BoostModel;
import klodovka.klaifmvp.combat.elytra.ElytraInterceptPlanner.Flight;
import klodovka.klaifmvp.combat.elytra.ElytraInterceptPlanner.Motion;
import klodovka.klaifmvp.combat.elytra.ElytraInterceptPlanner.MotionTracker;
import klodovka.klaifmvp.combat.elytra.ElytraInterceptPlanner.Plan;
import klodovka.klaifmvp.event.Render3DEvent;
import klodovka.klaifmvp.event.player.FireworkBoostEvent;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.combat.AuraModule;
import klodovka.klaifmvp.module.impl.combat.ElytraTargetModule;
import klodovka.klaifmvp.module.impl.movement.SuperFireworkModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.gizmos.Gizmo;
import net.minecraft.gizmos.GizmoPrimitives;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.Gizmos.TemporaryCollection;
import net.minecraft.gizmos.SimpleGizmoCollector;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

public final class ElytraPursuit implements MinecraftAccess {

    private static Vec3 chasePoint;

    private static Entity rocket;

    public static Vec3 leaveVec = Vec3.ZERO;

    public static LivingEntity target;

    public static double value2;

    private static LocalPlayer sampledPlayer;

    public static Vec3 lastVec = Vec3.ZERO;

    public static Vec3 pos = Vec3.ZERO;

    private static int rocketAge;

    private static LivingEntity sampledTarget;

    public static Vec3 vector = Vec3.ZERO;

    private static int boostTick;

    private static final MotionTracker MOTION = new MotionTracker();

    public static boolean blockPos;

    public static boolean defensiveActive;

    private static int solvedTick = Integer.MIN_VALUE;

    private static LocalPlayer boostedPlayer;

    private static Object sampledLevel;

    private ElytraPursuit() {
    }

    public static Vec3 getVector3d(LivingEntity entity, LivingEntity entity2) {
        ElytraTargetModule elytraTargetModule = ElytraTargetModule.INSTANCE;
        if (entity != null && entity2 != null && mc.player != null && elytraTargetModule != null && elytraTargetModule.isEnabled()) {
            boolean var3 = mc.player.isFallFlying() && entity2.isFallFlying();
            Vec3 vector;
            boolean blockPos2;
            if (var3) {
                if (elytraTargetModule.usesNewPredictor()) {
                    Vec3 chasePoint = getChasePoint(mc.player, entity2);
                    if (chasePoint == null) {
                        blockPos = false;
                        return entity2.getBoundingBox().getCenter().subtract(entity.getEyePosition());
                    }
                }
                blockPos2 = true;
                Vec3 vector2 = elytraTargetModule.usesNewPredictor() ? pos : pos.add(entity2.getViewVector(1.0F).normalize().scale(2.0));
                vector = new Vec3(vector2.x - entity.getX(), vector2.y - entity.getY(), vector2.z - entity.getZ());
            } else {
                blockPos2 = false;
                double var15 = entity2.getBbWidth() / 2.0F;
                double var8 = Mth.clamp(entity2.getEyeY() - entity2.getY(), 0.0, entity2.getBbHeight() - (mc.player.isFallFlying() ? 0.0 : 0.5));
                double var10 = Mth.clamp(mc.player.getX() - entity2.getX(), -var15, var15);
                double var12 = Mth.clamp(mc.player.getZ() - entity2.getZ(), -var15, var15);
                vector = new Vec3(entity2.getX() - mc.player.getX() + var10, entity2.getY() - mc.player.getEyeY() + var8, entity2.getZ() - mc.player.getZ() + var12);
            }
            blockPos = blockPos2;
            return vector;
        } else {
            blockPos = false;
            return Vec3.ZERO;
        }
    }

    public static void setVector(Vec3 vector2) {
        vector = vector2;
    }

    public static void renderPredictCube(Render3DEvent event, ElytraTargetModule elytraTargetModule) {
        Minecraft client = event.getClient();
        if (client.player != null && client.level != null && client.levelRenderer != null) {
            if (elytraTargetModule != null && elytraTargetModule.isEnabled()) {
                if (elytraTargetModule.predictCube.getValue()) {
                    if (client.player.isFallFlying()) {
                        AuraModule enabled = ModuleManager.INSTANCE.getEnabled(AuraModule.class);
                        if (enabled != null) {
                            LivingEntity target = enabled.getTarget();
                            if (target instanceof LivingEntity && target.isFallFlying()) {
                                if (elytraTargetModule.shouldTarget(target)) {
                                    if (!elytraTargetModule.isRwNew() || elytraTargetModule.rwNew().isPredicting(target)) {
                                        if (elytraTargetModule.usesNewPredictor()) {
                                            Vec3 chasePoint = getChasePoint(client.player, target);
                                            if (chasePoint == null) {
                                                return;
                                            }
                                            pos = elytraTargetModule.isRwNew() ? elytraTargetModule.rwNew()
                                                .renderPosition(event.getDeltaTracker()
                                                .getGameTimeDeltaPartialTick(false)) : chasePoint;
                                        }
                                        if (pos != null && !pos.equals(Vec3.ZERO)) {
                                            AABB bounds = new AABB(
                                                pos.x - 0.35, 
                                                pos.y - 0.35, 
                                                pos.z - 0.35, 
                                                pos.x + 0.35, 
                                                pos.y + 0.35, 
                                                pos.z + 0.35);
                                            int var6 = (int) elytraTargetModule.predictFillAlpha.getValue().doubleValue();
                                            int color = var6 << 24 | 65416;
                                            SimpleGizmoCollector simpleGizmoCollector = new SimpleGizmoCollector();
                                            try (TemporaryCollection temporaryCollection = Gizmos.withCollector(simpleGizmoCollector)) {
                                                Gizmos.addGizmo(new BoxGizmo(bounds, color, 1.5F)).setAlwaysOnTop();
                                            }
                                            client.levelRenderer.addMainThreadGizmos(simpleGizmoCollector.drainGizmos());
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

    public static void processTargetLogic(ElytraTargetModule elytraTargetModule) {
        if (target != null && elytraTargetModule != null) {
            if (elytraTargetModule.usesNewPredictor()) {
                Vec3 chasePoint = getChasePoint(mc.player, target);
                pos = chasePoint == null ? Vec3.ZERO : chasePoint;
                blockPos = chasePoint != null;
                if (chasePoint != null) {
                    updateDistances(chasePoint);
                }
            } else {
                resetPursuit();
                float predictDistance = elytraTargetModule.getPredictDistance();
                Vec3 eyePosition = target.getEyePosition();
                Vec3 vector = target.getViewVector(1.0F).normalize();
                pos = eyePosition.add(vector.scale(predictDistance));
                float var4 = predictDistance < 4.0F ? 0.0F : predictDistance - 3.0F;
                updateDistances(eyePosition.add(vector.scale(var4)));
            }
        }
    }

    public static void resetState() {
        resetPursuit();
        boostedPlayer = null;
        rocket = null;
        target = null;
        value2 = 0.0;
        defensiveActive = false;
        leaveVec = Vec3.ZERO;
        lastVec = Vec3.ZERO;
        pos = Vec3.ZERO;
        vector = Vec3.ZERO;
        blockPos = false;
    }

    public static void updateDistances(Vec3 vector) {
        if (mc.player != null && target != null) {
            float var1 = (float) vector.distanceTo(mc.player.getEyePosition());
            float var2 = mc.player.distanceTo(target);
            value2 = blockPos ? var1 : var2;
        }
    }

    private static void resetPursuit() {
        MOTION.reset();
        sampledTarget = null;
        sampledPlayer = null;
        sampledLevel = null;
        chasePoint = null;
        solvedTick = Integer.MIN_VALUE;
    }

    public static void observeRocket(LocalPlayer boostedPlayer2, Entity rocket2, FireworkBoostEvent event) {
        ElytraTargetModule elytraTargetModule = ElytraTargetModule.INSTANCE;
        if (elytraTargetModule != null && elytraTargetModule.isEnabled() && elytraTargetModule.usesNewPredictor()) {
            boostedPlayer = boostedPlayer2;
            rocket = rocket2;
            boostTick = boostedPlayer2.tickCount;
            rocketAge = event.getFireworkAge();
        }
    }

    public static void updateDefensiveState(LivingEntity entity) {
        defensiveActive = false;
    }

    public static Vec3 getChasePoint(LocalPlayer sampledPlayer2, LivingEntity sampledTarget2) {
        ElytraTargetModule enabled = ModuleManager.INSTANCE.getEnabled(ElytraTargetModule.class);
        SmartElytraTargeting smartElytraTargeting = SmartElytraTargeting.active();
        if (smartElytraTargeting != null) {
            return smartElytraTargeting.flightActive() && 
                sampledTarget2 != null ? smartElytraTargeting.aimPoint(sampledTarget2, sampledTarget2.getBoundingBox()
                .getCenter()) : null;
        } else if (enabled != null && enabled.isBravo()) {
            return enabled.isEnabled() && 
                sampledPlayer2 != null && 
                sampledTarget2 != null && 
                mc.level != null && 
                enabled.shouldTarget(sampledTarget2) && 
                sampledTarget2.level() == mc.level ? enabled.bravo()
                .aimPoint(sampledTarget2) : null;
        } else if (enabled != null && 
            enabled.usesNewPredictor() && 
            enabled.shouldTarget(sampledTarget2) && 
            sampledPlayer2 != null && 
            mc.level != null && 
            sampledTarget2.level() == mc.level) {
            if (sampledTarget != sampledTarget2 || sampledPlayer != sampledPlayer2 || sampledLevel != mc.level) {
                resetPursuit();
                sampledTarget = sampledTarget2;
                sampledPlayer = sampledPlayer2;
                sampledLevel = mc.level;
            }
            if (solvedTick == sampledPlayer2.tickCount) {
                return chasePoint;
            } else {
                solvedTick = sampledPlayer2.tickCount;
                Vec3 center = sampledTarget2.getBoundingBox().getCenter();
                Vec3 vector = sampledTarget2.position().subtract(new Vec3(sampledTarget2.xo, sampledTarget2.yo, sampledTarget2.zo));
                Motion motion = MOTION.sample(sampledTarget2.tickCount, center, vector);
                Vec3 eyePosition = sampledPlayer2.getEyePosition();
                double gravity = sampledPlayer2.isNoGravity() ? 0.0 : sampledPlayer2.getGravity();
                if (sampledPlayer2.hasEffect(MobEffects.SLOW_FALLING) && sampledPlayer2.getDeltaMovement().y <= 0.0) {
                    gravity = Math.min(gravity, 0.01);
                }
                boolean var10 = boostedPlayer == sampledPlayer2 && 
                    rocket != null && 
                    !rocket.isRemoved() && 
                    sampledPlayer2.tickCount >= boostTick && 
                    sampledPlayer2.tickCount - boostTick <= 2;
                SuperFireworkModule enabled2 = ModuleManager.INSTANCE.getEnabled(SuperFireworkModule.class);
                BoostModel boostModel = (var2x, var3x, var4x) -> {
                    if (var10 && var4x <= 10) {
                        FireworkBoostEvent event = new FireworkBoostEvent(1.5F, 1.5F, rocketAge + var4x);
                        if (enabled2 != null) {
                            enabled2.configureBoost(event, Mth.wrapDegrees(var2x), var3x);
                        }
                        return event.isCancelled() ? null : new Boost(event.getSpeed(), event.getYSpeed());
                    } else {
                        return null;
                    }
                };
                Plan plan = ElytraInterceptPlanner.plan(
                    new Flight(
                    eyePosition, 
                    sampledPlayer2.getDeltaMovement(), 
                    sampledPlayer2.getYRot(), 
                    sampledPlayer2.getXRot(), 
                    gravity), 
                    center, 
                    motion, 
                    boostModel, 
                    vector2 -> mc.level.clip(new ClipContext(
                    eyePosition, 
                    vector2, 
                    Block.COLLIDER, 
                    Fluid.NONE, 
                    sampledPlayer2))
                    .getType() == Type.MISS);
                chasePoint = plan.point();
                pos = chasePoint == null ? Vec3.ZERO : chasePoint;
                return chasePoint;
            }
        } else {
            resetPursuit();
            return null;
        }
    }

    public static void renderBox(Render3DEvent event, AABB bounds, int color) {
        Minecraft client = event.getClient();
        if (client.levelRenderer != null && bounds != null) {
            SimpleGizmoCollector simpleGizmoCollector = new SimpleGizmoCollector();
            try (TemporaryCollection temporaryCollection = Gizmos.withCollector(simpleGizmoCollector)) {
                Gizmos.addGizmo(new BoxGizmo(bounds, color, 1.5F)).setAlwaysOnTop();
            }
            client.levelRenderer.addMainThreadGizmos(simpleGizmoCollector.drainGizmos());
        }
    }

    public static void updateTarget(LivingEntity target2) {
        target = target2;
    }

    record BoxGizmo(AABB box, int color, float width) implements Gizmo {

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
            gizmoPrimitives.addLine(vector, vector2, this.color, this.width);
            gizmoPrimitives.addLine(vector, vector3, this.color, this.width);
            gizmoPrimitives.addLine(vector, vector5, this.color, this.width);
            gizmoPrimitives.addLine(vector2, vector4, this.color, this.width);
            gizmoPrimitives.addLine(vector2, vector6, this.color, this.width);
            gizmoPrimitives.addLine(vector3, vector4, this.color, this.width);
            gizmoPrimitives.addLine(vector3, vector7, this.color, this.width);
            gizmoPrimitives.addLine(vector5, vector6, this.color, this.width);
            gizmoPrimitives.addLine(vector5, vector7, this.color, this.width);
            gizmoPrimitives.addLine(vector6, vector8, this.color, this.width);
            gizmoPrimitives.addLine(vector4, vector8, this.color, this.width);
            gizmoPrimitives.addLine(vector7, vector8, this.color, this.width);
        }
    }
}
