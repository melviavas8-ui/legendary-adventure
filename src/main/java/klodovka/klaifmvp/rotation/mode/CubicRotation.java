package klodovka.klaifmvp.rotation.mode;

import java.util.concurrent.ThreadLocalRandom;
import klodovka.klaifmvp.rotation.RotationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class CubicRotation implements RotationMode {

    private static final float MAX_PITCH_SPEED = 20.0F;

    private float smoothedYaw;

    private boolean initialized;

    private static final float MAX_YAW_SPEED = 32.0F;

    private float smoothedPitch;

    @Override
    public void reset() {
        this.initialized = false;
    }

    private static float getGcdStep() {
        double var0 = Minecraft.getInstance().options.sensitivity().get();
        double var2 = var0 * 0.6 + 0.2;
        return (float) (var2 * var2 * var2 * 1.2);
    }

    @Override
    public void tick(LocalPlayer player, LivingEntity entity, Vec3 vector, boolean var4) {
        if (entity != null && entity.isAlive()) {
            Vec3 eyePosition = player.getEyePosition();
            Vec3 vector2 = vector.subtract(eyePosition);
            double var7 = Math.sqrt(vector2.x * vector2.x + vector2.z * vector2.z);
            float var9 = (float) Math.toDegrees(Math.atan2(vector2.z, vector2.x)) - 90.0F;
            float var10 = Mth.clamp((float) (-Math.toDegrees(Math.atan2(vector2.y, var7))), -90.0F, 90.0F);
            float smoothedYaw = RotationManager.isActive() ? RotationManager.getServerYaw() : player.getYRot();
            float smoothedPitch = RotationManager.isActive() ? RotationManager.getServerPitch() : player.getXRot();
            if (!this.initialized) {
                this.smoothedYaw = smoothedYaw;
                this.smoothedPitch = smoothedPitch;
                this.initialized = true;
            }
            float var13 = Mth.wrapDegrees(var9 - this.smoothedYaw);
            float var14 = var10 - this.smoothedPitch;
            double var15 = Math.sqrt(var13 * var13 + var14 * var14);
            float var17 = (float) Math.min(1.0, Math.max(0.15, cubicEase(Math.min(1.0, var15 / 45.0))));
            float var18 = Mth.clamp(var13 * var17, -32.0F, 32.0F);
            float var19 = Mth.clamp(var14 * var17, -20.0F, 20.0F);
            ThreadLocalRandom random = ThreadLocalRandom.current();
            var18 += (float) random.nextDouble(-0.15, 0.15);
            var19 += (float) random.nextDouble(-0.1, 0.1);
            this.smoothedYaw = Mth.wrapDegrees(this.smoothedYaw + var18);
            this.smoothedPitch = Mth.clamp(this.smoothedPitch + var19, -90.0F, 90.0F);
            RotationManager.setRotation(this.smoothedYaw, this.smoothedPitch);
        } else {
            this.reset();
            RotationManager.clear();
        }
    }

    private static double cubicEase(double var0) {
        return var0 < 0.5 ? 4.0 * var0 * var0 * var0 : 1.0 - Math.pow(-2.0 * var0 + 2.0, 3.0) / 2.0;
    }
}
