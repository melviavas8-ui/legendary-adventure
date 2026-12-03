package klodovka.klaifmvp.rotation.mode;

import java.util.concurrent.ThreadLocalRandom;
import klodovka.klaifmvp.rotation.RotationManager;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class OscillatingRotation implements RotationMode {

    private float currentPitch;

    private float currentYaw;

    private boolean initialized;

    private double oscillationTime;

    @Override
    public void tick(LocalPlayer player, LivingEntity entity, Vec3 vector, boolean var4) {
        if (entity != null && entity.isAlive()) {
            if (!this.initialized) {
                this.currentYaw = player.getYRot();
                this.currentPitch = player.getXRot();
                this.initialized = true;
            }
            Vec3 deltaMovement = entity.getDeltaMovement();
            Vec3 vector2 = vector.add(deltaMovement.x * 1.5, deltaMovement.y * 1.0, deltaMovement.z * 1.5);
            Vec3 eyePosition = player.getEyePosition();
            Vec3 vector3 = vector2.subtract(eyePosition);
            double var9 = Math.sqrt(vector3.x * vector3.x + vector3.z * vector3.z);
            float var11 = (float) Math.toDegrees(Math.atan2(vector3.z, vector3.x)) - 90.0F;
            float var12 = Mth.clamp((float) (-Math.toDegrees(Math.atan2(vector3.y, var9))), -90.0F, 90.0F);
            this.oscillationTime += 0.35;
            float var13 = (float) (Math.sin(this.oscillationTime) * 0.7);
            float var14 = (float) (Math.cos(this.oscillationTime * 0.8) * 0.4);
            var11 += var13;
            var12 = Mth.clamp(var12 + var14, -90.0F, 90.0F);
            float var15 = Mth.wrapDegrees(var11 - this.currentYaw);
            float var16 = var12 - this.currentPitch;
            float var17 = var4 ? 42.0F : 28.0F;
            float var18 = var4 ? 26.0F : 18.0F;
            ThreadLocalRandom random = ThreadLocalRandom.current();
            float var20 = (float) random.nextDouble(0.4, 0.65);
            float var21 = Mth.clamp(var15 * var20, -var17, var17);
            float var22 = Mth.clamp(var16 * var20, -var18, var18);
            this.currentYaw = Mth.wrapDegrees(this.currentYaw + var21);
            this.currentPitch = Mth.clamp(this.currentPitch + var22, -90.0F, 90.0F);
            RotationManager.setRotation(this.currentYaw, this.currentPitch);
        } else {
            this.reset();
            RotationManager.clear();
        }
    }

    @Override
    public void reset() {
        this.initialized = false;
        this.oscillationTime = 0.0;
    }
}
