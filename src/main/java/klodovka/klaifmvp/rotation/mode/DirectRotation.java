package klodovka.klaifmvp.rotation.mode;

import java.util.concurrent.ThreadLocalRandom;
import klodovka.klaifmvp.rotation.RotationManager;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class DirectRotation implements RotationMode {

    private static final float MAX_PITCH_SPEED = 30.0F;

    private static final float MAX_YAW_SPEED = 45.0F;

    @Override
    public void tick(LocalPlayer player, LivingEntity entity, Vec3 vector, boolean var4) {
        if (entity != null && entity.isAlive()) {
            Vec3 vector2 = vector.subtract(player.getEyePosition());
            double var6 = Math.sqrt(vector2.x * vector2.x + vector2.z * vector2.z);
            float var8 = (float) Math.toDegrees(Math.atan2(vector2.z, vector2.x)) - 90.0F;
            float var9 = (float) (-Math.toDegrees(Math.atan2(vector2.y, var6)));
            float var10 = RotationManager.isActive() ? RotationManager.getServerYaw() : player.getYRot();
            float var11 = RotationManager.isActive() ? RotationManager.getServerPitch() : player.getXRot();
            float var12 = Mth.wrapDegrees(var8 - var10);
            float var13 = var9 - var11;
            float var14 = Mth.clamp(var12, -45.0F, 45.0F);
            float var15 = Mth.clamp(var13, -30.0F, 30.0F);
            ThreadLocalRandom random = ThreadLocalRandom.current();
            float var17 = (float) random.nextDouble(-0.35, 0.35);
            float var18 = (float) random.nextDouble(-0.25, 0.25);
            RotationManager.setRotation(var10 + var14 + var17, Mth.clamp(var11 + var15 + var18, -90.0F, 90.0F));
        } else {
            RotationManager.clear();
        }
    }
}
