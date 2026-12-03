package klodovka.klaifmvp.combat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.combat.elytra.ElytraPrediction;
import klodovka.klaifmvp.combat.elytra.TargetIntercept;
import klodovka.klaifmvp.module.impl.combat.ElytraTargetModule;
import klodovka.klaifmvp.rotation.RotationManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.Setting;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

public final class AuraAimOptions implements MinecraftAccess {

    public final NumberSetting y;

    private float jitterPitch;

    public final ModeSetting leaveMode;

    public final ModeSetting forwardMode;

    private int tick;

    public final NumberSetting xz;

    public final NumberSetting rise;

    public final BooleanSetting jitter;

    public final BooleanSetting resolver;

    public final BooleanSetting antiSwap;

    public final BooleanSetting smart;

    private Vec3 flyingVelocity;

    private double speed;

    public final NumberSetting jitterPower;

    public final BooleanSetting predict;

    private Object world;

    private Vec3 remembered;

    public final NumberSetting extra;

    private final ElytraTargetModule owner;

    private Vec3 point;

    public final NumberSetting x;

    private int jitterTick;

    public final NumberSetting range;

    public final NumberSetting z;

    private Vec3 leave;

    private float jitterYaw;

    private Vec3 lastLeave;

    private LivingEntity sampled;

    private boolean evading;

    private int slowTicks;

    private int grace;

    public final BooleanSetting centerY;

    public final NumberSetting stiffness;

    private final TargetIntercept math = new TargetIntercept();

    private boolean moving;

    private List<Vec3> offsets(LivingEntity entity) {
        Vec3 deltaMovement = entity.getDeltaMovement();
        Vec3 vector = new Vec3(deltaMovement.x, 0.0, deltaMovement.z);
        if (vector.lengthSqr() < 1.0E-4) {
            Vec3 lookAngle = entity.getLookAngle();
            vector = new Vec3(lookAngle.x, 0.0, lookAngle.z);
        }
        Vec3 vector2 = vector.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 0.0, 1.0) : vector.normalize();
        Vec3 vector3 = new Vec3(-vector2.z, 0.0, vector2.x);
        double var5 = entity.isFallFlying() ? this.extra.getValue() : 0.0;
        double var7 = this.leaveMode.is("Кастом") ? this.x.getValue() : this.xz.getValue() + var5;
        double var9 = this.leaveMode.is("Кастом") ? this.z.getValue() + var5 : (this.leaveMode.is("Диагональный") ? var7 / Math.sqrt(2.0) : 0.0);
        if (this.leaveMode.is("Диагональный")) {
            var7 = var9;
        }
        double var11 = this.leaveMode.is("Кастом") ? this.y.getValue() : this.rise.getValue();
        ArrayList<Vec3> vectors = new ArrayList();
        if (this.leaveMode.is("Горизонтальный")) {
            vectors.add(vector3.scale(var7).add(0.0, var11, 0.0));
            vectors.add(vector3.scale(-var7).add(0.0, var11, 0.0));
            vectors.add(vector2.scale(-var7).add(0.0, var11, 0.0));
            vectors.add(vector2.scale(var7).add(0.0, var11, 0.0));
        } else {
            vectors.add(vector3.scale(var7).add(vector2.scale(var9)).add(0.0, var11, 0.0));
            vectors.add(vector3.scale(-var7).add(vector2.scale(-var9)).add(0.0, var11, 0.0));
            vectors.add(vector3.scale(-var7).add(vector2.scale(var9)).add(0.0, var11, 0.0));
            vectors.add(vector3.scale(var7).add(vector2.scale(-var9)).add(0.0, var11, 0.0));
        }
        if (entity.isFallFlying()) {
            for (Vec3 vector4 : List.copyOf(vectors)) {
                if (Math.abs(vector4.y) > 0.01) {
                    vectors.add(new Vec3(vector4.x, -Math.max(1.0, Math.abs(vector4.y) * 0.65), vector4.z));
                }
            }
        }
        return vectors;
    }

    public boolean canHit(LivingEntity entity) {
        this.sample(entity);
        Vec3 vector = ElytraPrediction.closest(mc.player.getEyePosition(), entity.getBoundingBox());
        return !this.evading && 
            !mc.player.isUsingItem() && 
            mc.player.getAttackStrengthScale(1.5F) >= 0.97F && 
            vector.distanceTo(mc.player.getEyePosition()) <= 3.0 && 
            mc.level.clip(new ClipContext(
            mc.player.getEyePosition(), 
            vector, 
            Block.COLLIDER, 
            Fluid.NONE, 
            mc.player))
            .getType() == Type.MISS;
    }

    private void sample(LivingEntity sampled) {
        if (this.sampled != sampled || this.world != mc.level) {
            this.reset();
            this.sampled = sampled;
            this.world = mc.level;
        }
        if (this.tick != mc.player.tickCount) {
            this.tick = mc.player.tickCount;
            Vec3 vector = sampled.position().subtract(sampled.xo, sampled.yo, sampled.zo);
            double speed = vector.length() * 20.0;
            if (sampled.isFallFlying()) {
                Vec3 flyingVelocity = sampled.getDeltaMovement();
                this.remembered = (flyingVelocity.lengthSqr() > 1.0E-6 ? flyingVelocity : sampled.getLookAngle()).normalize();
                this.flyingVelocity = flyingVelocity;
                this.speed = speed;
                this.grace = 70;
            } else if (this.grace > 0) {
                this.grace--;
            }
            if (!(speed > 20.0) && (sampled.isFallFlying() || !this.antiSwap.getValue() || this.grace <= 0)) {
                if (++this.slowTicks >= 3) {
                    this.moving = false;
                    this.slowTicks = 0;
                }
            } else {
                this.moving = true;
                this.slowTicks = 0;
            }
            float attackStrengthScale = mc.player.getAttackStrengthScale(1.5F);
            if (mc.player.isUsingItem() || attackStrengthScale <= 0.9F) {
                this.evading = true;
            } else if (attackStrengthScale >= 0.97F) {
                this.evading = false;
            }
        }
    }

    public AuraAimOptions(ElytraTargetModule owner) {
        this.tick = Integer.MIN_VALUE;
        this.remembered = Vec3.ZERO;
        this.flyingVelocity = Vec3.ZERO;
        this.lastLeave = Vec3.ZERO;
        this.jitterTick = Integer.MIN_VALUE;
        this.owner = owner;
        this.predict = this.add(new BooleanSetting("ElytraPredict", true));
        this.smart = this.add(new BooleanSetting("Smart Predict", true));
        this.stiffness = this.add(new NumberSetting("Сила Smart Predict", 1.5, 1.0, 15.0, 0.1));
        this.forwardMode = this.add(new ModeSetting("Мод перегона", "Легитный", "Легитный", "Полный Rage"));
        this.range = this.add(new NumberSetting("Дистанция на элитрах", 30.0, 5.0, 100.0, 5.0));
        this.resolver = this.add(new BooleanSetting("ElytraAura", true));
        this.leaveMode = this.add(new ModeSetting("Мод отлёта", "Горизонтальный", "Горизонтальный", "Диагональный", "Кастом"));
        this.x = this.add(new NumberSetting("X Дистанция", 7.0, 0.0, 20.0, 1.0));
        this.y = this.add(new NumberSetting("Y Дистанция", 7.0, 0.0, 20.0, 1.0));
        this.z = this.add(new NumberSetting("Z Дистанция", 7.0, 0.0, 20.0, 1.0));
        this.xz = this.add(new NumberSetting("Дистанция XZ", 7.0, 5.0, 20.0, 1.0));
        this.rise = this.add(new NumberSetting("Дистанция Y", 7.0, 0.0, 20.0, 1.0));
        this.extra = this.add(new NumberSetting("Доп. Дистанция", 2.0, 0.0, 10.0, 1.0));
        this.jitter = this.add(new BooleanSetting("Джиттер", false));
        this.jitterPower = this.add(new NumberSetting("Сила джиттера", 1.0, 0.0, 5.0, 1.0));
        this.antiSwap = this.add(new BooleanSetting("Antiswap", false));
        this.centerY = this.add(new BooleanSetting("predict", false));
    }

    public void reset() {
        this.sampled = null;
        this.world = null;
        this.tick = Integer.MIN_VALUE;
        this.grace = this.slowTicks = 0;
        this.moving = this.evading = false;
        this.leave = this.point = null;
        this.remembered = this.flyingVelocity = this.lastLeave = Vec3.ZERO;
        this.jitterYaw = this.jitterPitch = 0.0F;
        this.jitterTick = Integer.MIN_VALUE;
        this.math.reset();
    }

    private <S extends Setting<?>> S add(S setting) {
        setting.configKey("Bravo/" + setting.getName());
        setting.visibleWhen(this.owner::isBravo);
        return this.owner.addBravo((S) setting);
    }

    public Vec3 aimPoint(LivingEntity entity) {
        if (this.active() && entity != null && entity.isAlive() && entity.level() == mc.level) {
            this.sample(entity);
            if (this.resolver.getValue()) {
                if (this.evading && this.leave == null) {
                    for (Vec3 lastLeave : this.offsets(entity)) {
                        Vec3 leave = entity.getEyePosition().add(lastLeave);
                        if (leave.y > -64.0 && leave.y < 400.0 && !lastLeave.equals(this.lastLeave)) {
                            this.leave = leave;
                            this.lastLeave = lastLeave;
                            break;
                        }
                    }
                }
                if (!this.evading) {
                    this.leave = null;
                }
                return this.evading && 
                    this.leave != null ? (this.point = this.leave) : (this.point = new Vec3(entity.getX() + Mth.clamp(mc.player.getX() - entity.getX(), (double) (-entity.getBbWidth() / 2.0F), (double) (entity.getBbWidth() / 2.0F)), entity.getEyeY(), entity.getZ() + Mth.clamp(mc.player.getZ() - entity.getZ(), (double) (-entity.getBbWidth() / 2.0F), (double) (entity.getBbWidth() / 2.0F))));
            } else {
                boolean var2 = entity.isFallFlying() || this.antiSwap.getValue() && this.grace > 0;
                if (this.predict.getValue() && this.moving && var2) {
                    Vec3 vector = !entity.isFallFlying() && 
                        this.grace > 0 && 
                        this.antiSwap.getValue() ? this.remembered : (this.forwardMode.is("Легитный") ? entity.getLookAngle() : LivingEntity.calculateViewVector(ElytraPrediction.pitch(entity), ElytraPrediction.yaw(entity)));
                    Vec3 eyePosition = entity.getEyePosition();
                    if (this.smart.getValue()) {
                        Vec3 vector2 = !entity.isFallFlying() ? this.flyingVelocity : entity.position()
                            .subtract(entity.xo, entity.yo, entity.zo);
                        this.point = this.math.point(
                            mc.player.getEyePosition(), 
                            eyePosition, 
                            vector2, 
                            vector.normalize(), 
                            this.speed, 
                            mc.player.getDeltaMovement()
                            .length(), 
                            this.stiffness.getValue(), 
                            this.owner.bravoStrength.getValue(), 
                            mc.player.tickCount);
                    } else {
                        this.point = eyePosition.add(vector.normalize()
                            .scale(this.owner.bravoStrength.getValue() + 2.0))
                            .add(0.0, mc.player.getEyeHeight(), 0.0);
                    }
                    if (this.centerY.getValue()) {
                        this.point = new Vec3(this.point.x, entity.getY() + entity.getBbHeight() / 2.0F, this.point.z);
                    }
                    return this.point;
                } else {
                    return this.point = entity.getBoundingBox().getCenter();
                }
            }
        } else {
            this.reset();
            return null;
        }
    }

    public boolean active() {
        return this.owner.isEnabled() && this.owner.isBravo() && mc.player != null && mc.level != null && mc.player.isFallFlying();
    }

    public void rotate(LivingEntity entity) {
        Vec3 vector = this.aimPoint(entity);
        if (vector != null) {
            Vec3 vector2 = vector.subtract(mc.player.getEyePosition());
            float var4 = (float) Math.toDegrees(Math.atan2(vector2.z, vector2.x)) - 90.0F;
            float var5 = (float) (-Math.toDegrees(Math.atan2(vector2.y, Math.hypot(vector2.x, vector2.z))));
            float var6 = RotationManager.isActive() ? RotationManager.getServerYaw() : mc.player.getYRot();
            float var7 = RotationManager.isActive() ? RotationManager.getServerPitch() : mc.player.getXRot();
            if (this.jitterTick != mc.player.tickCount) {
                this.jitterTick = mc.player.tickCount;
                if (this.jitter.getValue() && entity.isFallFlying() && this.jitterPower.getValue() > 0.0) {
                    double var8 = this.jitterPower.getValue();
                    this.jitterYaw = this.jitterYaw + ((float) ThreadLocalRandom.current()
                        .nextDouble(-var8, var8) - this.jitterYaw) * 0.45F;
                    this.jitterPitch = this.jitterPitch + ((float) ThreadLocalRandom.current()
                        .nextDouble(-var8 * 0.65, var8 * 0.65) - this.jitterPitch) * 0.45F;
                } else {
                    this.jitterYaw = this.jitterPitch = 0.0F;
                }
            }
            RotationManager.setRotation(var6 + Mth.clamp(Mth.wrapDegrees(var4 - var6), -180.0F, 180.0F) + this.jitterYaw, Mth.clamp(var7 + Mth.clamp(Mth.wrapDegrees(var5 - var7), -90.0F, 90.0F), -89.9F, 89.9F) + this.jitterPitch);
        }
    }
}
