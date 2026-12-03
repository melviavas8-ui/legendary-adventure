package klodovka.klaifmvp.rotation.mode;

import java.util.concurrent.ThreadLocalRandom;
import klodovka.klaifmvp.neuro.NeuroModels;
import klodovka.klaifmvp.neuro.RotationNetwork;
import klodovka.klaifmvp.neuro.RotationSampler;
import klodovka.klaifmvp.rotation.RotationManager;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class NeuroRotation implements RotationMode {

    private int lastTick;

    private final RotationSampler sampler = new RotationSampler();

    private int targetId;

    private final float[] step = new float[2];

    private RotationNetwork lastModel;

    @Override
    public void reset() {
        this.sampler.reset();
        this.targetId = Integer.MIN_VALUE;
        this.lastTick = Integer.MIN_VALUE;
        this.lastModel = null;
    }

    public NeuroRotation() {
        this.targetId = Integer.MIN_VALUE;
        this.lastTick = Integer.MIN_VALUE;
    }

    @Override
    public void tick(LocalPlayer player, LivingEntity target, Vec3 aimPoint, boolean canAttack) {
        if (player == null || target == null || !target.isAlive()) {
            this.reset();
            return;
        }
        if (player.tickCount == this.lastTick) {
            return;
        }
        this.lastTick = player.tickCount;
        RotationNetwork model = NeuroModels.get();
        if (model == null) {
            return;
        }
        AABB targetBox = target.getBoundingBox();
        Vec3 eyePosition = player.getEyePosition();
        Vec3 point = aimPoint != null ? aimPoint : targetBox.getCenter();
        Vec3 direction = point.subtract(eyePosition);
        double horizontalDistance = Math.max(Math.hypot(direction.x, direction.z), 0.05);
        float targetYaw = (float) Math.toDegrees(Math.atan2(direction.z, direction.x)) - 90.0F;
        float targetPitch = (float) -Math.toDegrees(Math.atan2(direction.y, horizontalDistance));
        float angularWidth = Math.max((float) Math.toDegrees(Math.atan2(targetBox.getXsize() * 0.5, horizontalDistance)), 0.5F);
        float angularHeight = Math.max((float) Math.toDegrees(Math.atan2(targetBox.getYsize() * 0.5, horizontalDistance)), 0.5F);
        double distance = distanceToBox(eyePosition, targetBox);
        float currentYaw = RotationManager.isActive() ? RotationManager.getServerYaw() : player.getYRot();
        float currentPitch = RotationManager.isActive() ? RotationManager.getServerPitch() : player.getXRot();
        if (this.targetId != target.getId() || this.lastModel != model) {
            this.sampler.initialize(model, currentYaw, currentPitch, targetYaw, targetPitch);
            this.targetId = target.getId();
            this.lastModel = model;
        }
        float desiredError = 0.45F * model.sampleError(ThreadLocalRandom.current().nextFloat());
        if (this.sampler.next(
            model, 
            currentYaw, 
            currentPitch, 
            targetYaw, 
            targetPitch, 
            angularWidth, 
            angularHeight, 
            distance, 
            desiredError, 
            0.7F, 
            4, 
            1.0F, 
            this.step)) {
            RotationManager.apply(this.step[0], this.step[1]);
        }
    }

    @Override
    public void onAttack() {
        this.sampler.onAttack();
    }

    private static double distanceToBox(Vec3 vector, AABB bounds) {
        double var2 = Math.max(Math.max(bounds.minX - vector.x, 0.0), vector.x - bounds.maxX);
        double var4 = Math.max(Math.max(bounds.minY - vector.y, 0.0), vector.y - bounds.maxY);
        double var6 = Math.max(Math.max(bounds.minZ - vector.z, 0.0), vector.z - bounds.maxZ);
        return Math.sqrt(var2 * var2 + var4 * var4 + var6 * var6);
    }
}
