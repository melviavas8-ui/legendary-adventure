package klodovka.klaifmvp.rotation.mode;

import java.util.concurrent.ThreadLocalRandom;
import klodovka.klaifmvp.rotation.RotationManager;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class LerpRotation implements RotationMode {

    private float smoothedPitch;

    private float smoothedYaw;

    private static final float LERP_SPEED = 0.45F;

    private boolean initialized;

    @Override
    public void tick(LocalPlayer player, LivingEntity entity, Vec3 vector, boolean var4) {
        if (entity != null && entity.isAlive()) {
            Vec3 eyePosition = player.getEyePosition();
            Vec3 vector2 = vector.subtract(eyePosition);
            double var7 = Math.sqrt(vector2.x * vector2.x + vector2.z * vector2.z);
            float var9 = (float) Math.toDegrees(Math.atan2(vector2.z, vector2.x)) - 90.0F;
            float var10 = Mth.clamp((float) (-Math.toDegrees(Math.atan2(vector2.y, var7))), -90.0F, 90.0F);
            if (!this.initialized) {
                this.smoothedYaw = RotationManager.isActive() ? RotationManager.getServerYaw() : player.getYRot();
                this.smoothedPitch = RotationManager.isActive() ? RotationManager.getServerPitch() : player.getXRot();
                this.initialized = true;
            }
            float var11 = Mth.wrapDegrees(var9 - this.smoothedYaw);
            float var12 = var10 - this.smoothedPitch;
            this.smoothedYaw = Mth.wrapDegrees(this.smoothedYaw + var11 * 0.45F);
            this.smoothedPitch = Mth.clamp(this.smoothedPitch + var12 * 0.45F, -90.0F, 90.0F);
            ThreadLocalRandom random = ThreadLocalRandom.current();
            float var14 = (float) random.nextDouble(-3.0, 3.0);
            float var15 = (float) random.nextDouble(-2.0, 2.0);
            float var16 = this.smoothedYaw + var14;
            float var17 = Mth.clamp(this.smoothedPitch + var15, -90.0F, 90.0F);
            RotationManager.setRotation(var16, var17);
        } else {
            this.reset();
            RotationManager.clear();
        }
    }

    @Override
    public void reset() {
        this.initialized = false;
    }
}
