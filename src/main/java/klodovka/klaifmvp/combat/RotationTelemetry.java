package klodovka.klaifmvp.combat;

import java.util.Arrays;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.rotation.RotationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;
import org.joml.Vector2f;

public final class RotationTelemetry {

    private float appliedYaw;

    private float lastPitch;

    private float appliedPitch;

    public static final RotationTelemetry INSTANCE = new RotationTelemetry();

    private float pitchPressure;

    private int samples;

    private int requestTick;

    private int attackTick;

    private float lastPitchDelta;

    private final float[] pitchAcceleration;

    private float previousYawStep;

    private float lastYaw;

    private final float[] yawAcceleration = new float[20];

    private int attackWindow;

    private float currentYawStep;

    private float lastYawDelta;

    private int repetitiveSamples;

    private long lastLargePitchTime;

    public void reset() {
        this.requestTick = Integer.MIN_VALUE;
        this.appliedYaw = this.appliedPitch = Float.NaN;
        this.attackTick = -1073741824;
        this.previousYawStep = this.currentYawStep = this.lastPitch = this.lastYawDelta = this.lastPitchDelta = this.pitchPressure = 0.0F;
        this.lastYaw = Float.NaN;
        this.samples = this.repetitiveSamples = this.attackWindow = 0;
        this.lastLargePitchTime = -4611686018427387904L;
        Arrays.fill(this.yawAcceleration, 0.0F);
        Arrays.fill(this.pitchAcceleration, 0.0F);
    }

    private float yawOffset(float var1) {
        if (this.repetitiveSamples >= 5 && !Float.isNaN(this.lastYaw)) {
            float var2 = 0.0F;
            float var3 = 0.0F;
            for (float var4 = -12.3F; var4 <= 12.3F; var4 += 24.6F) {
                float var5 = Math.abs(Math.abs(Mth.wrapDegrees(var1 + var4 - this.lastYaw)) - this.lastYawDelta);
                if (var5 > var3) {
                    var3 = var5;
                    var2 = var4;
                }
            }
            return var3 >= 6.0F ? var2 : 0.0F;
        } else {
            return 0.0F;
        }
    }

    private static float mean(float[] values) {
        float var1 = 0.0F;
        for (float var5 : values) {
            var1 += var5;
        }
        return var1 / values.length;
    }

    public Vector2f step(int requestTick, float var2, float var3, float var4, float var5, float var6, boolean var7) {
        if (requestTick == this.requestTick) {
            return null;
        } else {
            if (requestTick < this.requestTick) {
                this.reset();
            }
            this.requestTick = requestTick;
            this.previousYawStep = this.currentYawStep;
            this.currentYawStep = 0.0F;
            float var8 = Mth.wrapDegrees(var4 - var2);
            if (var7 && Math.abs(var8) > 10.0F) {
                float var9 = Math.abs(var8) * 0.1F;
                var8 += Mth.clamp(this.yawOffset(var4), -var9, var9);
            }
            float var16 = Mth.clamp(var5, -90.0F, 90.0F) - var3;
            float var10 = Math.abs(var8) + Math.abs(var16);
            float var11 = var10 == 0.0F ? 0.0F : Math.abs(var8 / var10) * 180.0F;
            float var12 = var10 == 0.0F ? 0.0F : Math.abs(var16 / var10) * 180.0F;
            float var13 = quantize(Mth.clamp(var8, -var11, var11), var6);
            float var14 = quantize(Mth.clamp(var16, -var12, var12), var6);
            int var15 = requestTick - this.attackTick;
            if (var7 && 
                var15 >= 0 && 
                var15 <= 2 && 
                Math.abs(var13) > 20.0F && 
                this.previousYawStep > 20.0F && 
                Math.abs(Math.abs(var13) - this.previousYawStep) < 4.0F) {
                var13 = Mth.clamp(var13, -19.5F, 19.5F);
            }
            float var17 = Mth.clamp(var13, -180.0F, 180.0F);
            this.currentYawStep = Math.abs(var17);
            if (var7 && var15 >= 0 && var15 <= 7 && this.pitchPressure + 8.0F > 40.0F) {
                var14 = Mth.clamp(var14, -19.7F, 19.7F);
            }
            return new Vector2f(var2 + var17, Mth.clamp(var3 + var14, -90.0F, 90.0F));
        }
    }

    private static double direction(float var0, float var1, float var2) {
        if (var1 < 0.0F) {
            var0 += 180.0F;
        }
        float var3 = var1 < 0.0F ? -0.5F : (var1 > 0.0F ? 0.5F : 1.0F);
        if (var2 > 0.0F) {
            var0 -= 90.0F * var3;
        }
        if (var2 < 0.0F) {
            var0 += 90.0F * var3;
        }
        return Mth.wrapDegrees(var0);
    }

    private static float deviation(float[] values) {
        float var1 = mean(values);
        float var2 = 0.0F;
        for (float var6 : values) {
            var2 += (var6 - var1) * (var6 - var1);
        }
        return (float) Math.sqrt(var2);
    }

    public void observe(float lastYaw, float lastPitch, long lastLargePitchTime) {
        if (Float.isNaN(this.lastYaw)) {
            this.lastYaw = lastYaw;
            this.lastPitch = lastPitch;
        } else {
            if (this.attackWindow > 0) {
                this.attackWindow--;
            }
            if (lastYaw != this.lastYaw || lastPitch != this.lastPitch) {
                float lastYawDelta = Math.abs(Mth.wrapDegrees(lastYaw - this.lastYaw));
                float lastPitchDelta = Math.abs(lastPitch - this.lastPitch);
                if (lastPitchDelta > 20.0F) {
                    this.lastLargePitchTime = lastLargePitchTime;
                }
                push(this.yawAcceleration, Math.abs(lastYawDelta - this.lastYawDelta));
                push(this.pitchAcceleration, Math.abs(lastPitchDelta - this.lastPitchDelta));
                if (this.samples < 20) {
                    this.samples++;
                }
                if (this.samples >= 20 && this.attackWindow > 0) {
                    boolean var7 = lastYawDelta < 1.5F;
                    boolean var8 = mean(this.yawAcceleration) < 1.0F || mean(this.pitchAcceleration) < 1.0F && !var7;
                    boolean var9 = deviation(this.yawAcceleration) < 5.0F && deviation(this.pitchAcceleration) > 5.0F && !var7;
                    this.repetitiveSamples = var8 && var9 ? this.repetitiveSamples + 1 : Math.max(0, this.repetitiveSamples - 1);
                }
                this.lastYawDelta = lastYawDelta;
                this.lastPitchDelta = lastPitchDelta;
                this.lastYaw = lastYaw;
                this.lastPitch = lastPitch;
            }
        }
    }

    void recordAppliedRotation(float appliedYaw, float appliedPitch) {
        this.appliedYaw = appliedYaw;
        this.appliedPitch = appliedPitch;
    }

    private static float quantize(float var0, float var1) {
        return var1 > 0.0F ? Math.round(var0 / var1) * var1 : var0;
    }

    public void attacked(int attackTick, long var2) {
        this.attackTick = attackTick;
        this.attackWindow = 15;
        long var4 = var2 - this.lastLargePitchTime;
        if (var4 <= 350L) {
            this.pitchPressure = this.pitchPressure + (8.0F - Math.round((float) var4 / 50.0F));
        } else {
            this.pitchPressure = Math.max(0.0F, this.pitchPressure - 6.0F);
        }
        if (this.pitchPressure > 45.0F) {
            this.pitchPressure = Math.max(0.0F, this.pitchPressure - 30.0F);
        }
    }

    public boolean hasAppliedRotation() {
        return Float.isFinite(this.appliedYaw) && Float.isFinite(this.appliedPitch);
    }

    public boolean ownsAppliedRotation(float var1, float var2) {
        return this.hasAppliedRotation() && 
            Math.abs(Mth.wrapDegrees(var1 - this.appliedYaw)) < 0.001F && 
            Math.abs(var2 - this.appliedPitch) < 0.001F;
    }

    public RotationTelemetry() {
        this.pitchAcceleration = new float[20];
        this.requestTick = Integer.MIN_VALUE;
        this.attackTick = -1073741824;
        this.lastYaw = Float.NaN;
        this.lastLargePitchTime = -4611686018427387904L;
        this.appliedYaw = Float.NaN;
        this.appliedPitch = Float.NaN;
    }

    public boolean ownsTick(int var1) {
        return this.requestTick == var1;
    }

    private static void push(float[] values, float var1) {
        System.arraycopy(values, 1, values, 0, values.length - 1);
        values[values.length - 1] = var1;
    }

    public boolean rotateTo(float var1, float var2, boolean var3) {
        Minecraft client = MinecraftAccess.mc;
        if (client.player != null && !RotationManager.isClientOnly()) {
            double var5 = client.options.sensitivity().get();
            float var7 = (float) ((float) (Math.pow(var5 * 0.6F + 0.2F, 3.0) * 8.0) * 0.15);
            Vector2f vector = var3 ? this.step(
                client.player.tickCount, 
                client.player.getYRot(), 
                client.player.getXRot(), 
                var1, 
                var2, 
                var7, 
                true) : this.smoothStep(
                client.player.tickCount, 
                client.player.getYRot(), 
                client.player.getXRot(), 
                var1, 
                var2, 
                var7);
            if (vector == null) {
                return false;
            } else {
                float var9 = RotationManager.isActive() ? RotationManager.getServerYaw() : client.player.getYRot();
                float var10 = RotationManager.isActive() ? RotationManager.getServerPitch() : client.player.getXRot();
                RotationManager.apply(Mth.wrapDegrees(vector.x - var9), vector.y - var10);
                this.recordAppliedRotation(RotationManager.getServerYaw(), RotationManager.getServerPitch());
                return true;
            }
        } else {
            return false;
        }
    }

    public static Vec2 correctMovement(float var0, float var1, Vec2 vector) {
        if (vector.x == 0.0F && vector.y == 0.0F) {
            return Vec2.ZERO;
        } else {
            double var3 = direction(var0, vector.y, vector.x);
            Vec2 vector2 = Vec2.ZERO;
            double var6 = Double.MAX_VALUE;
            for (float var8 = -1.0F; var8 <= 1.0F; var8++) {
                for (float var9 = -1.0F; var9 <= 1.0F; var9++) {
                    if (var8 != 0.0F || var9 != 0.0F) {
                        double var10 = Math.abs(Mth.wrapDegrees(var3 - direction(var1, var8, var9)));
                        if (var10 < var6) {
                            var6 = var10;
                            vector2 = new Vec2(var9, var8);
                        }
                    }
                }
            }
            return vector2;
        }
    }

    public Vector2f smoothStep(int requestTick, float var2, float var3, float var4, float var5, float var6) {
        float var7 = Mth.wrapDegrees(var4 - var2);
        float var8 = Mth.clamp(var5, -90.0F, 90.0F) - var3;
        float var9 = Mth.clamp(Math.abs(var7) <= 8.0F ? var7 : var7 * 0.8F, -110.0F, 110.0F);
        float var10 = Mth.clamp(Math.abs(var8) <= 8.0F ? var8 : var8 * 0.8F, -65.0F, 65.0F);
        return this.step(requestTick, var2, var3, var2 + var9, var3 + var10, var6, false);
    }
}
