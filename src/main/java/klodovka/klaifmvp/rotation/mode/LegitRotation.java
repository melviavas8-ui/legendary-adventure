package klodovka.klaifmvp.rotation.mode;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import klodovka.klaifmvp.combat.TargetRaycast;
import klodovka.klaifmvp.rotation.RotationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class LegitRotation implements RotationMode {

    private float wantedHeightOffset;

    private float wantedNoiseYaw;

    private long lastFrameNanos;

    private long nextPointChange;

    private float wantedLateralOffset;

    private long nextPaceChange;

    private float wantedHumanPace;

    private final BooleanSupplier pitchEnabled;

    private float pitchVelocity;

    private float yawVelocity;

    private float missPitchOffset;

    private float pitchMouseRemainder;

    private final DoubleSupplier microMovement;

    private int targetId = Integer.MIN_VALUE;

    private float sampledError;

    private float catchupStrength;

    private boolean missSwingReady;

    private final DoubleSupplier aimSpeed;

    private final BooleanSupplier throughWalls;

    private float wantedNoisePitch;

    private long nextCatchupAllowed;

    private float noisePitch;

    private long catchupUntil;

    private float noiseYaw;

    private long missStartedAt;

    private float wantedDepthOffset;

    private float lateralOffset;

    private long nextNoiseChange;

    private float humanPace;

    private float heightOffset = 0.58F;

    private long nextMissAt;

    private float depthOffset;

    private final BooleanSupplier missesEnabled;

    private final DoubleSupplier attackRange;

    private final DoubleSupplier smoothness;

    private float missYawOffset;

    private float yawMouseRemainder;

    private boolean missActive;

    private void cancelMiss() {
        this.missActive = false;
        this.missSwingReady = false;
        this.missYawOffset = 0.0F;
        this.missPitchOffset = 0.0F;
        this.missStartedAt = 0L;
    }

    private float[] applyHumanNoise(float var1, float var2, float var3, long var4) {
        if (var4 >= this.nextNoiseChange) {
            this.chooseNextNoise(false);
        }
        float var6 = 1.0F - (float) Math.exp(-5.0F * var3);
        this.noiseYaw = Mth.lerp(var6, this.noiseYaw, this.wantedNoiseYaw);
        this.noisePitch = Mth.lerp(var6, this.noisePitch, this.wantedNoisePitch);
        float var7 = Mth.clamp((float) this.microMovement.getAsDouble() / 100.0F, 0.0F, 1.0F);
        float var8 = (float) Math.sin(var4 * 0.0107) * 0.045F * var7;
        float var9 = (float) Math.sin(var4 * 0.0083 + 2.1) * 0.025F * var7;
        return new float[] { var1 + this.noiseYaw * var7 + var8, Mth.clamp(var2 + this.noisePitch * var7 + var9, -90.0F, 90.0F) };
    }

    @Override
    public void reset() {
        this.yawVelocity = 0.0F;
        this.pitchVelocity = 0.0F;
        this.targetId = Integer.MIN_VALUE;
        this.lateralOffset = 0.0F;
        this.heightOffset = 0.58F;
        this.depthOffset = 0.0F;
        this.wantedLateralOffset = 0.0F;
        this.wantedHeightOffset = 0.58F;
        this.wantedDepthOffset = 0.0F;
        this.nextPointChange = 0L;
        this.lastFrameNanos = 0L;
        this.humanPace = 0.9F;
        this.wantedHumanPace = 0.9F;
        this.catchupStrength = 1.0F;
        this.sampledError = Float.NaN;
        this.nextPaceChange = 0L;
        this.catchupUntil = 0L;
        this.nextCatchupAllowed = 0L;
        this.cancelMiss();
        this.nextMissAt = 0L;
        this.noiseYaw = 0.0F;
        this.noisePitch = 0.0F;
        this.wantedNoiseYaw = 0.0F;
        this.wantedNoisePitch = 0.0F;
        this.yawMouseRemainder = 0.0F;
        this.pitchMouseRemainder = 0.0F;
        this.nextNoiseChange = 0L;
    }

    public LegitRotation(DoubleSupplier doubleSupplier, BooleanSupplier booleanSupplier, BooleanSupplier booleanSupplier2, DoubleSupplier doubleSupplier2) {
        this(doubleSupplier, booleanSupplier, booleanSupplier2, doubleSupplier2, () -> false);
    }

    private void scheduleNextMiss(long var1) {
        this.nextMissAt = var1 + randomLong(15000L, 35000L);
    }

    private void chooseNextNoise(boolean var1) {
        this.wantedNoiseYaw = randomFloat(-0.38F, 0.38F);
        this.wantedNoisePitch = randomFloat(-0.2F, 0.2F);
        this.nextNoiseChange = System.currentTimeMillis() + randomLong(220L, 520L);
        if (var1) {
            this.noiseYaw = this.wantedNoiseYaw;
            this.noisePitch = this.wantedNoisePitch;
        }
    }

    public LegitRotation(
        DoubleSupplier aimSpeed, 
        BooleanSupplier pitchEnabled, 
        BooleanSupplier missesEnabled, 
        DoubleSupplier attackRange, 
        BooleanSupplier throughWalls, 
        DoubleSupplier smoothness, 
        DoubleSupplier microMovement) {
        this.wantedHeightOffset = 0.58F;
        this.humanPace = 0.9F;
        this.wantedHumanPace = 0.9F;
        this.catchupStrength = 1.0F;
        this.sampledError = Float.NaN;
        this.aimSpeed = aimSpeed;
        this.pitchEnabled = pitchEnabled;
        this.missesEnabled = missesEnabled;
        this.attackRange = attackRange;
        this.throughWalls = throughWalls;
        this.smoothness = smoothness;
        this.microMovement = microMovement;
    }

    @Override
    public void tick(LocalPlayer player, LivingEntity target, Vec3 aimPoint, boolean canAttack) {
        if (player == null || target == null || !target.isAlive()) {
            this.reset();
            return;
        }
        if (RotationManager.isActive() && !RotationManager.isClientOnly()) {
            RotationManager.clear();
        }
        int targetId = target.getId();
        if (targetId != this.targetId) {
            this.yawVelocity = 0.0F;
            this.pitchVelocity = 0.0F;
            this.targetId = targetId;
            this.chooseNextPoint(true);
            this.chooseNextNoise(true);
            this.cancelMiss();
            this.scheduleNextMiss(System.currentTimeMillis());
        }
        float frameSeconds = this.frameSeconds();
        long now = System.currentTimeMillis();
        float currentYaw = RotationManager.isClientOnly() ? RotationManager.getServerYaw() : player.getYRot();
        float currentPitch = RotationManager.isClientOnly() ? RotationManager.getServerPitch() : player.getXRot();
        float[] angles = this.multipointAngles(player, target, frameSeconds);
        if (angles == null) {
            this.pitchVelocity = 0.0F;
            this.yawVelocity = 0.0F;
            this.cancelMiss();
            return;
        }
        this.updateMissState(player, target, currentYaw, currentPitch, now);
        float[] noisyAngles = this.applyHumanNoise(angles[0], angles[1], frameSeconds, now);
        if (this.missActive) {
            noisyAngles[0] += this.missYawOffset;
            noisyAngles[1] = Mth.clamp(noisyAngles[1] + this.missPitchOffset, -90.0F, 90.0F);
        }
        float yawError = Mth.wrapDegrees(noisyAngles[0] - currentYaw);
        float pitchError = noisyAngles[1] - currentPitch;
        float angularError = (float) Math.hypot(yawError, pitchError);
        float tempo = this.updateHumanTempo(frameSeconds, angularError, now);
        float catchup = Mth.clamp((Math.abs(yawError) - 70.0F) / 100.0F, 0.0F, 1.0F);
        double aimSpeed = this.aimSpeed.getAsDouble();
        double smoothness = this.smoothness.getAsDouble();
        float smoothing = Mth.clamp((float) smoothness / 100.0F, 0.0F, 1.0F);
        float speed = Mth.clamp(((float) aimSpeed - 5.0F) / 95.0F, 0.0F, 1.0F);
        float speedPower = (float) Math.pow(speed, 1.3);
        float yawEase = Mth.clamp(Math.abs(yawError) / 7.0F, 0.24F, 1.0F);
        float yawGain = Mth.lerp(speed, 4.2F, 7.2F);
        tempo *= catchup * catchup * (3.0F - (catchup + catchup)) * 0.16F + 1.0F;
        float smoothingScale = 1.18F - smoothing * 0.48F;
        float maxYawSpeed = yawEase * ((95.0F + 325.0F * speedPower) * tempo) * smoothingScale;
        float wantedYawVelocity = Mth.clamp(yawGain * yawError * tempo, -maxYawSpeed, maxYawSpeed);
        float yawAcceleration = ((380.0F + 1800.0F * speedPower) * tempo) * frameSeconds;
        this.yawVelocity = approach(this.yawVelocity, wantedYawVelocity, yawAcceleration);
        float yawStep = this.yawVelocity * frameSeconds;
        if (Math.abs(yawStep) > Math.abs(yawError)) {
            this.yawVelocity *= 0.35F;
            yawStep = yawError;
        }
        boolean pitchEnabled = this.pitchEnabled.getAsBoolean();
        float pitch = currentPitch;
        if (pitchEnabled) {
            float pitchEase = Mth.clamp(Math.abs(pitchError) / 5.0F, 0.22F, 1.0F);
            float pitchGain = Mth.lerp(speed, 3.5F, 5.8F);
            float maxPitchSpeed = smoothingScale * (pitchEase * ((70.0F + 230.0F * speedPower) * tempo));
            float wantedPitchVelocity = Mth.clamp(pitchGain * pitchError * tempo, -maxPitchSpeed, maxPitchSpeed);
            float pitchAcceleration = (tempo * (280.0F + speedPower * 1250.0F)) * frameSeconds;
            this.pitchVelocity = approach(this.pitchVelocity, wantedPitchVelocity, pitchAcceleration);
            float pitchStep = frameSeconds * this.pitchVelocity;
            if (Math.abs(pitchStep) > Math.abs(pitchError)) {
                this.pitchVelocity *= 0.35F;
                pitchStep = pitchError;
            }
            pitch = Mth.clamp(currentPitch + pitchStep, -90.0F, 90.0F);
        } else {
            this.pitchVelocity = 0.0F;
        }
        this.applyAsMouseInput(player, currentYaw, currentPitch, currentYaw + yawStep, pitch, pitchEnabled);
    }

    private float frameSeconds() {
        long lastFrameNanos = System.nanoTime();
        float var3 = this.lastFrameNanos == 0L ? 0.016666668F : (float) (lastFrameNanos - this.lastFrameNanos) / 1.0E9F;
        this.lastFrameNanos = lastFrameNanos;
        return Mth.clamp(var3, 0.002F, 0.05F);
    }

    public LegitRotation(
        DoubleSupplier doubleSupplier, 
        BooleanSupplier booleanSupplier, 
        BooleanSupplier booleanSupplier2, 
        DoubleSupplier doubleSupplier2, 
        BooleanSupplier booleanSupplier3) {
        this(doubleSupplier, booleanSupplier, booleanSupplier2, doubleSupplier2, booleanSupplier3, () -> 60.0, () -> 45.0);
    }

    private float[] multipointAngles(LocalPlayer player, LivingEntity entity, float var3) {
        long var4 = System.currentTimeMillis();
        if (var4 >= this.nextPointChange) {
            this.chooseNextPoint(false);
        }
        float var6 = 1.0F - (float) Math.exp(-6.0F * var3);
        this.lateralOffset = Mth.lerp(var6, this.lateralOffset, this.wantedLateralOffset);
        this.heightOffset = Mth.lerp(var6, this.heightOffset, this.wantedHeightOffset);
        this.depthOffset = Mth.lerp(var6, this.depthOffset, this.wantedDepthOffset);
        Vec3 vector = entity.position();
        Vec3 eyePosition = player.getEyePosition();
        Vec3 vector2 = vector.subtract(eyePosition);
        double var10 = Math.hypot(vector2.x, vector2.z);
        double var12 = var10 < 1.0E-4 ? 0.0 : vector2.x / var10;
        double var14 = var10 < 1.0E-4 ? 1.0 : vector2.z / var10;
        double var16 = entity.getBbWidth() * 0.5;
        Vec3 vector3 = vector.add(-var14 * this.lateralOffset * var16 + var12 * this.depthOffset * var16, entity.getBbHeight() * this.heightOffset, var12 * this.lateralOffset * var16 + var14 * this.depthOffset * var16);
        double var19 = Math.max(this.attackRange.getAsDouble(), eyePosition.distanceTo(entity.getBoundingBox()
            .getCenter()) + entity.getBbHeight());
        Vec3 visibleAimPoint = TargetRaycast.findVisibleAimPoint(player, entity, vector3, var19, this.throughWalls.getAsBoolean());
        if (visibleAimPoint == null) {
            return null;
        } else {
            Vec3 vector4 = visibleAimPoint.subtract(eyePosition);
            double var22 = Math.hypot(vector4.x, vector4.z);
            return new float[] { (float) Math.toDegrees(Math.atan2(vector4.z, vector4.x)) - 90.0F, (float) (-Math.toDegrees(Math.atan2(vector4.y, var22))) };
        }
    }

    private void updateMissState(LocalPlayer player, LivingEntity entity, float var3, float var4, long missStartedAt) {
        if (!this.missesEnabled.getAsBoolean()) {
            this.cancelMiss();
        } else {
            boolean var7 = TargetRaycast.rotationIntersectsTarget(
                player, 
                entity, 
                var3, 
                var4, 
                this.attackRange.getAsDouble(), 
                0.0, 
                0.0, 
                this.throughWalls.getAsBoolean());
            if (this.nextMissAt == 0L) {
                this.scheduleNextMiss(missStartedAt);
            }
            if (!var7 && missStartedAt >= this.nextMissAt && !(player.getAttackStrengthScale(0.5F) < 0.9F)) {
                if (ThreadLocalRandom.current().nextFloat() > 0.38F) {
                    this.scheduleNextMiss(missStartedAt);
                } else {
                    this.missStartedAt = missStartedAt;
                    this.missActive = true;
                    this.missSwingReady = true;
                }
            }
        }
    }

    private static long randomLong(long var0, long var2) {
        return ThreadLocalRandom.current().nextLong(var0, var2);
    }

    public boolean consumeMissSwing() {
        if (!this.missSwingReady) {
            return false;
        } else {
            this.missSwingReady = false;
            this.missActive = false;
            this.missYawOffset = 0.0F;
            this.missPitchOffset = 0.0F;
            this.scheduleNextMiss(System.currentTimeMillis());
            return true;
        }
    }

    private float updateHumanTempo(float var1, float sampledError, long var3) {
        if (var3 >= this.nextPaceChange) {
            this.wantedHumanPace = randomFloat(0.93F, 1.07F);
            this.nextPaceChange = var3 + randomLong(280L, 650L);
            boolean var5 = Float.isNaN(this.sampledError) || sampledError > this.sampledError * 0.82F;
            if (sampledError > 4.0F && 
                sampledError < 30.0F && 
                var5 && 
                var3 >= this.nextCatchupAllowed && 
                ThreadLocalRandom.current()
                .nextFloat() < 0.28F) {
                this.catchupStrength = randomFloat(1.06F, 1.12F);
                this.catchupUntil = var3 + randomLong(150L, 290L);
                this.nextCatchupAllowed = var3 + randomLong(750L, 1400L);
            }
            this.sampledError = sampledError;
        }
        float var8 = 1.0F - (float) Math.exp(-2.8F * var1);
        this.humanPace = Mth.lerp(var8, this.humanPace, this.wantedHumanPace);
        float var6 = var3 < this.catchupUntil ? this.catchupStrength : 1.0F;
        float var7 = 1.0F + (float) Math.sin(var3 * 0.0061) * 0.018F + (float) Math.sin(var3 * 0.0023 + 1.7) * 0.011F;
        return this.humanPace * var6 * var7;
    }

    private void chooseNextPoint(boolean var1) {
        this.wantedLateralOffset = randomFloat(-0.52F, 0.52F);
        this.wantedHeightOffset = randomFloat(0.48F, 0.76F);
        this.wantedDepthOffset = randomFloat(-0.28F, 0.24F);
        this.nextPointChange = System.currentTimeMillis() + randomLong(500L, 1050L);
        if (var1) {
            this.lateralOffset = this.wantedLateralOffset;
            this.heightOffset = this.wantedHeightOffset;
            this.depthOffset = this.wantedDepthOffset;
        }
    }

    public void pauseFrameClock() {
        this.lastFrameNanos = 0L;
    }

    private static float sensitivityGcd() {
        double var0 = Minecraft.getInstance().options.sensitivity().get();
        double var2 = var0 * 0.6 + 0.2;
        return (float) Math.max(1.0E-4, var2 * var2 * var2 * 1.2);
    }

    private void applyAsMouseInput(LocalPlayer player, float var2, float var3, float var4, float var5, boolean var6) {
        float var7 = sensitivityGcd();
        float var8 = Mth.wrapDegrees(var4 - var2) + this.yawMouseRemainder;
        float var9 = Math.round(var8 / var7) * var7;
        this.yawMouseRemainder = var8 - var9;
        float var10 = 0.0F;
        if (var6) {
            float var11 = var5 - var3 + this.pitchMouseRemainder;
            var10 = Math.round(var11 / var7) * var7;
            this.pitchMouseRemainder = var11 - var10;
        } else {
            this.pitchMouseRemainder = 0.0F;
        }
        if (var9 != 0.0F || var10 != 0.0F) {
            if (RotationManager.isClientOnly()) {
                RotationManager.setRotation(var2 + var9, var6 ? var3 + var10 : var3);
            } else {
                player.turn(var9 / 0.15, var10 / 0.15);
            }
        }
    }

    private static float approach(float var0, float var1, float var2) {
        return var0 + Mth.clamp(var1 - var0, -var2, var2);
    }

    private static float randomFloat(float var0, float var1) {
        return var0 + ThreadLocalRandom.current().nextFloat() * (var1 - var0);
    }
}
