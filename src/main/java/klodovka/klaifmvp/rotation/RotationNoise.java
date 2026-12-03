package klodovka.klaifmvp.rotation;

import java.util.function.DoubleSupplier;
import java.util.function.LongSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public final class RotationNoise {

    private float randomYaw;

    private float randomPitch;

    private final LongSupplier clock;

    private final DoubleSupplier random;

    private long lastRandomAt;

    private int lastTick = Integer.MIN_VALUE;

    private float smoothedYaw;

    private float smoothedPitch;

    public void reset() {
        this.lastRandomAt = 0L;
        this.randomYaw = this.randomPitch = this.smoothedYaw = this.smoothedPitch = 0.0F;
        this.lastTick = Integer.MIN_VALUE;
    }

    public RotationNoise() {
        this(System::currentTimeMillis, Math::random);
    }

    Vec2 update(Vec3 vector, AABB bounds, Vec3 vector2, float var4, float var5, double var6, double var8) {
        if (bounds.contains(vector)) {
            return new Vec2(var4, var5);
        } else {
            Vec3 vector3 = vector2.subtract(vector);
            float var11 = (float) Mth.wrapDegrees(Math.toDegrees(Math.atan2(vector3.z, vector3.x)) - 90.0);
            float var12 = (float) (-Math.toDegrees(Math.atan2(vector3.y, Math.hypot(vector3.x, vector3.z))));
            float var13 = Mth.wrapDegrees(var11 - var4);
            float var14 = Mth.wrapDegrees(var12 - var5);
            boolean var15 = intersects(vector, bounds, var4, var5, var6);
            float var16 = Math.min(Math.abs(var13), var15 ? 40.2F : 50.2F);
            float var17 = Math.min(Math.abs(var14), var15 ? 0.2F : 16.2F);
            float var18 = var4 + (var4 + (var13 > 0.0F ? var16 : -var16) - var4) * 0.977F;
            float var19 = var5 + (var5 + (var14 > 0.0F ? var17 : -var17) - var5) * 0.977F;
            long lastRandomAt = this.clock.getAsLong();
            if (lastRandomAt - this.lastRandomAt > 30L) {
                this.lastRandomAt = lastRandomAt;
                this.randomYaw = (float) (this.random.getAsDouble() * 15.0 - 7.5);
                this.randomPitch = (float) (this.random.getAsDouble() * 4.0 - 2.0);
            }
            this.smoothedYaw = this.smoothedYaw + (this.randomYaw - this.smoothedYaw) * 0.7F;
            this.smoothedPitch = this.smoothedPitch + (this.randomPitch - this.smoothedPitch) * 0.7F;
            var18 += this.smoothedYaw;
            var19 = Mth.clamp(var19 + this.smoothedPitch, -90.0F, 90.0F);
            float var22 = (float) (var8 * 0.6 + 0.2);
            float var23 = (float) (var22 * var22 * var22 * 8.0F * 0.15);
            float var28 = var18 - (var18 - var4) % var23;
            float var30 = var19 - (var19 - var5) % var23;
            if (var15 && !intersects(vector, bounds, var28, var30, var6)) {
                for (float var24 = 0.5F; var24 >= 0.0625F; var24 *= 0.5F) {
                    float var25 = var4 + (var28 - var4) * var24;
                    float var26 = var5 + (var30 - var5) * var24;
                    float var31 = var25 - (var25 - var4) % var23;
                    float var32 = var26 - (var26 - var5) % var23;
                    if (intersects(vector, bounds, var31, var32, var6)) {
                        return new Vec2(var31, var32);
                    }
                }
                return new Vec2(var4, var5);
            } else {
                return new Vec2(var28, var30);
            }
        }
    }

    public void tick(LocalPlayer player, LivingEntity entity, double var3) {
        if (player != null && entity != null && this.lastTick != player.tickCount) {
            this.lastTick = player.tickCount;
            float var5 = RotationManager.isActive() ? RotationManager.getServerYaw() : player.getYRot();
            float var6 = RotationManager.isActive() ? RotationManager.getServerPitch() : player.getXRot();
            double var7 = Math.toRadians(entity.getYRot());
            double var9 = Math.toRadians(entity.getXRot());
            Vec3 vector = new Vec3(-Math.sin(var7) * Math.cos(var9), -Math.sin(var9), Math.cos(var7) * Math.cos(var9));
            Vec3 vector2 = entity.position().add(vector.scale(0.18F)).add(0.0, entity.getEyeHeight() / 1.45F, 0.0);
            Vec2 vector3 = this.update(
                player.getEyePosition(), 
                entity.getBoundingBox()
                .inflate(entity.getPickRadius()), 
                vector2, 
                var5, 
                var6, 
                var3, 
                Minecraft.getInstance().options.sensitivity()
                .get());
            RotationManager.apply(vector3.x - var5, vector3.y - var6);
        }
    }

    static boolean intersects(Vec3 vector, AABB bounds, float var2, float var3, double var4) {
        float var6 = var3 * (float) (Math.PI / 180.0);
        float var7 = -var2 * (float) (Math.PI / 180.0);
        Vec3 vector2 = new Vec3(Mth.sin(var7) * Mth.cos(var6), -Mth.sin(var6), Mth.cos(var7) * Mth.cos(var6));
        return bounds.contains(vector) || bounds.clip(vector, vector.add(vector2.scale(var4))).isPresent();
    }

    RotationNoise(LongSupplier clock, DoubleSupplier random) {
        this.clock = clock;
        this.random = random;
    }
}
