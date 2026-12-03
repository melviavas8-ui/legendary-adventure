package klodovka.klaifmvp.rotation.mode;

import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;
import klodovka.klaifmvp.rotation.RotationManager;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class FunTimeRotation implements RotationMode {

    private float cachedPitch;

    private static final float ATTACK_SPEED = 220.0F;

    private final float[] yawHistory;

    private int lastUpdateTick;

    private static final float PRE_AIM_COOLDOWN = 0.75F;

    private float saccYaw;

    private boolean yawHistoryFilled;

    private double approachSm;

    private static final float RETURN_SPEED = 45.0F;

    private float wanderPitch;

    private boolean hasCache;

    private boolean historyFilled;

    private int attackCount;

    private static final long RETURN_DELAY_MS = 350L;

    private int ticksSinceAttack = 99;

    private float cachedYaw;

    private float wanderYaw;

    private final float[] pitchHistory;

    private long lastAttackAt;

    private float saccPitch;

    @Override
    public void tick(LocalPlayer player, LivingEntity target, Vec3 aimPoint, boolean canAttack) {
        if (player == null) {
            return;
        }
        if (target == null || !target.isAlive()) {
            this.reset();
            RotationManager.clear();
            return;
        }
        int tick = player.tickCount;
        if (tick == this.lastUpdateTick && this.hasCache) {
            return;
        }
        this.lastUpdateTick = tick;
        this.ticksSinceAttack++;
        float currentYaw = Mth.wrapDegrees(RotationManager.isActive() ? RotationManager.getServerYaw() : player.getYRot());
        float currentPitch = RotationManager.isActive() ? RotationManager.getServerPitch() : player.getXRot();
        float desiredYaw = targetYaw(player, aimPoint);
        float desiredPitch = targetPitch(player, aimPoint);
        if (!this.historyFilled) {
            Arrays.fill(this.pitchHistory, player.getXRot());
            this.historyFilled = true;
        }
        System.arraycopy(this.pitchHistory, 0, this.pitchHistory, 1, this.pitchHistory.length - 1);
        this.pitchHistory[0] = desiredPitch;
        if (!this.yawHistoryFilled) {
            Arrays.fill(this.yawHistory, player.getYRot());
            this.yawHistoryFilled = true;
        }
        System.arraycopy(this.yawHistory, 0, this.yawHistory, 1, this.yawHistory.length - 1);
        this.yawHistory[0] = desiredYaw;
        float charge = player.getAttackStrengthScale(0.5F);
        boolean attacking = canAttack || charge >= 0.75F;
        double time = (float) tick;
        double yawWobble = Math.sin(0.4 * time) * 3.0 + Math.sin(0.95 * time + 1.4) * 2.0;
        float pitchWobble = (float) (Math.cos(0.5 * time + 0.7) * 0.5 + Math.cos(0.78 * time + 3.1) * 1.5);
        float yaw;
        float pitch;
        if (attacking) {
            float[] limited = limitStraight(currentYaw, currentPitch, desiredYaw, desiredPitch, 220.0F);
            yaw = limited[0] + Mth.clamp((float) yawWobble, -0.05F, 0.05F);
            pitch = Mth.clamp(limited[1] + Mth.clamp(pitchWobble, -0.05F, 0.05F), -90.0F, 90.0F);
        } else {
            float slowYawNoise = (float) Math.sin(0.13 * time);
            float slowPitchNoise = (float) Math.cos(0.11 * time);
            ThreadLocalRandom random = ThreadLocalRandom.current();
            this.wanderYaw = Mth.clamp((float) (random.nextDouble(-1.0, 1.0) * 0.12) + this.wanderYaw * 0.97F, -1.2F, 1.2F);
            this.wanderPitch = Mth.clamp((float) (random.nextDouble(-1.0, 1.0) * 0.09) + this.wanderPitch * 0.97F, -0.9F, 0.9F);
            this.approachSm = Mth.clamp(this.approachSm + random.nextDouble(-0.01, 0.01), 0.22, 0.38);
            if (random.nextDouble() < 0.06) {
                double angle = random.nextDouble(Math.PI * 2.0);
                double radius = random.nextDouble(1.5, 4.0);
                this.saccYaw += (float) (Math.cos(angle) * radius);
                this.saccPitch += (float) (radius * Math.sin(angle) * 0.7);
            }
            this.saccYaw *= 0.55F;
            this.saccPitch *= 0.55F;
            float delayedYaw = this.yawHistory[Mth.clamp(2, 0, this.yawHistory.length - 1)];
            float delayedPitch = this.pitchHistory[Mth.clamp(10 - this.ticksSinceAttack, 0, this.pitchHistory.length - 1)];
            float pitchTarget = slowPitchNoise * 0.6F + (delayedPitch + 1.5F * pitchWobble) + this.wanderPitch + this.saccPitch;
            float smoothedPitch = lerpAngle(player.getXRot(), pitchTarget, this.approachSm);
            float yawTarget = (float) (delayedYaw + yawWobble + slowYawNoise * 0.8F) + this.wanderYaw + this.saccYaw;
            float smoothedYaw = lerpAngle(player.getYRot(), yawTarget, this.approachSm);
            if (this.ticksSinceAttack <= 4 && this.attackCount % 2 == 0) {
                smoothedYaw = player.getYRot();
            }
            float speed = this.timeSinceAttack() < 350L ? 22.5F : 45.0F;
            float[] limited = limitStraight(currentYaw, currentPitch, smoothedYaw, smoothedPitch, speed);
            yaw = limited[0];
            pitch = Mth.clamp((limited[1] - currentPitch) * 0.85F + currentPitch, -90.0F, 90.0F);
        }
        this.cachedYaw = yaw;
        this.cachedPitch = pitch;
        this.hasCache = true;
        RotationManager.setRotation(yaw, pitch);
    }

    @Override
    public void onAttack() {
        this.attackCount++;
        this.ticksSinceAttack = 0;
        this.lastAttackAt = System.currentTimeMillis();
    }

    @Override
    public void reset() {
        this.attackCount = 0;
        this.ticksSinceAttack = 99;
        this.lastUpdateTick = Integer.MIN_VALUE;
        this.lastAttackAt = 0L;
        this.historyFilled = false;
        this.yawHistoryFilled = false;
        this.approachSm = 0.3;
        this.wanderYaw = 0.0F;
        this.wanderPitch = 0.0F;
        this.saccYaw = 0.0F;
        this.saccPitch = 0.0F;
        this.hasCache = false;
        this.cachedYaw = 0.0F;
        this.cachedPitch = 0.0F;
    }

    public FunTimeRotation() {
        this.lastUpdateTick = Integer.MIN_VALUE;
        this.pitchHistory = new float[30];
        this.yawHistory = new float[30];
        this.approachSm = 0.3;
    }

    private static float targetYaw(LocalPlayer player, Vec3 vector) {
        Vec3 vector2 = vector.subtract(player.getEyePosition());
        return (float) Math.toDegrees(Math.atan2(vector2.z, vector2.x)) - 90.0F;
    }

    private static float[] limitStraight(float var0, float var1, float var2, float var3, float var4) {
        float var5 = Mth.wrapDegrees(var2 - var0);
        float var6 = var3 - var1;
        float var7 = (float) Math.hypot(Math.abs(var5), Math.abs(var6));
        float var8 = var7 == 0.0F ? 0.0F : Math.abs(var5 / var7) * var4;
        float var9 = var7 == 0.0F ? 0.0F : Math.abs(var6 / var7) * var4;
        return new float[] { var0 + Mth.clamp(var5, -var8, var8), var1 + Mth.clamp(var6, -var9, var9) };
    }

    private static float lerpAngle(float var0, float var1, double var2) {
        double var4 = Mth.clamp(var2, 0.0, 1.0);
        float var6 = Mth.wrapDegrees(var1 - var0);
        return Math.abs(var6) < 0.5F ? var1 : Mth.wrapDegrees((float) (var0 + var6 * var4));
    }

    private static float targetPitch(LocalPlayer player, Vec3 vector) {
        Vec3 vector2 = vector.subtract(player.getEyePosition());
        double var3 = Math.sqrt(vector2.x * vector2.x + vector2.z * vector2.z);
        return (float) (-Math.toDegrees(Math.atan2(vector2.y, var3)));
    }

    private long timeSinceAttack() {
        return this.lastAttackAt <= 0L ? Long.MAX_VALUE : Math.max(0L, System.currentTimeMillis() - this.lastAttackAt);
    }

    private static double randomRange(double var0, double var2) {
        return ThreadLocalRandom.current().nextDouble(var0, var2);
    }
}
