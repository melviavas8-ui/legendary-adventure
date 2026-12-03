package klodovka.klaifmvp.combat;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

public final class TargetRaycast {

    private static final double EPSILON = 1.0E-7;

    private static final float PARTIAL_TICK = 1.0F;

    public static double predictedHitboxDistanceSqr(LocalPlayer player, LivingEntity entity, Vec3 vector) {
        Vec3 vector2 = vector.subtract(entity.position());
        AABB bounds = entity.getBoundingBox().move(vector2).inflate(entity.getPickRadius());
        return bounds.distanceToSqr(player.getEyePosition(1.0F));
    }

    public static boolean rotationIntersectsTarget(
        LocalPlayer player, 
        LivingEntity entity, 
        float var2, 
        float var3, 
        double var4, 
        double var6, 
        double var8, 
        boolean var10, 
        double var11) {
        Vec3 eyePosition = player.getEyePosition(1.0F);
        Vec3 vector = Vec3.directionFromRotation(var3, var2);
        double var15 = var4 + var8;
        Vec3 vector2 = eyePosition.add(vector.scale(var15));
        AABB bounds = entity.getBoundingBox().inflate(entity.getPickRadius() + Math.max(0.0, var11));
        if (bounds.distanceToSqr(eyePosition) <= 1.0E-7) {
            return var6 - var8 <= 1.0E-7;
        } else {
            var optional = bounds.clip(eyePosition, vector2);
            if (optional.isEmpty()) {
                return false;
            } else {
                Vec3 vector3 = (Vec3) optional.get();
                double var21 = vector3.distanceTo(eyePosition);
                return !(var21 > var15 + 1.0E-7) && 
                    !(var21 < var6 - var8 - 1.0E-7) ? var10 || 
                    isBlockPathClear(player, eyePosition, vector3) : false;
            }
        }
    }

    private static boolean isBlockPathClear(LocalPlayer player, Vec3 vector, Vec3 vector2) {
        BlockHitResult blockHitResult = player.level().clip(new ClipContext(vector, vector2, Block.COLLIDER, Fluid.NONE, player));
        return blockHitResult.getType() == Type.MISS || 
            blockHitResult.getLocation()
            .distanceToSqr(vector) + 1.0E-7 >= vector2.distanceToSqr(vector);
    }

    private static boolean visiblePoint(LocalPlayer player, AABB bounds, Vec3 vector, Vec3 vector2, double var4, boolean var6) {
        if (bounds.contains(vector)) {
            return true;
        } else {
            var optional = bounds.clip(vector, vector2);
            return optional.isPresent() && 
                ((Vec3) optional.get()).distanceToSqr(vector) <= var4 + 1.0E-7 && 
                (var6 || 
                isBlockPathClear(player, vector, (Vec3) optional.get()));
        }
    }

    public static boolean canSeeTarget(LocalPlayer player, LivingEntity entity, double var2) {
        return findAimPoint(player, entity, entity.position(), var2, false, Vec3.ZERO) != null;
    }

    public static boolean rotationIntersectsTarget(
        LocalPlayer player, 
        LivingEntity entity, 
        float var2, 
        float var3, 
        double var4, 
        double var6, 
        double var8, 
        boolean var10) {
        return rotationIntersectsTarget(player, entity, var2, var3, var4, var6, var8, var10, 0.0);
    }

    public static Vec3 findVisibleAimPoint(LocalPlayer player, LivingEntity entity, Vec3 vector, double var3, boolean var5) {
        AABB bounds = entity.getBoundingBox().inflate(entity.getPickRadius());
        Vec3 vector2 = new Vec3(Math.clamp(vector.x, bounds.minX, bounds.maxX), Math.clamp(vector.y, bounds.minY, bounds.maxY), Math.clamp(vector.z, bounds.minZ, bounds.maxZ));
        return findVisiblePoint(player, bounds, player.getEyePosition(1.0F), vector2, var3 * var3, var5);
    }

    private TargetRaycast() {
    }

    public static Vec3 findAimPoint(LocalPlayer player, LivingEntity entity, Vec3 vector, double var3, boolean var5, Vec3 vector2) {
        Vec3 eyePosition = player.getEyePosition(1.0F);
        Vec3 vector3 = vector.subtract(entity.position());
        AABB bounds = entity.getBoundingBox().move(vector3).inflate(entity.getPickRadius());
        double var10 = var3 * var3;
        if (bounds.distanceToSqr(eyePosition) <= 1.0E-7) {
            Vec3 center = bounds.getCenter();
            if (center.distanceToSqr(eyePosition) <= 1.0E-7) {
                center = eyePosition.add(Vec3.directionFromRotation(player.getXRot(), player.getYRot()).scale(0.01));
            }
            return center;
        } else {
            double var12 = vector.y + entity.getEyeHeight();
            double var14 = Mth.clamp(var12 - 0.15, bounds.minY + 0.1, bounds.maxY - 0.1);
            Vec3 vector4 = new Vec3((bounds.minX + bounds.maxX) * 0.5, var14, (bounds.minZ + bounds.maxZ) * 0.5);
            Vec3 vector5 = new Vec3(Mth.clamp(vector4.x + vector2.x * 0.25, bounds.minX, bounds.maxX), Mth.clamp(vector4.y + vector2.y * 0.25, bounds.minY, bounds.maxY), Mth.clamp(vector4.z + vector2.z * 0.25, bounds.minZ, bounds.maxZ));
            return findVisiblePoint(player, bounds, eyePosition, vector5, var10, var5);
        }
    }

    private static Vec3 findVisiblePoint(LocalPlayer player, AABB bounds, Vec3 vector, Vec3 vector2, double var4, boolean var6) {
        if (visiblePoint(player, bounds, vector, vector2, var4, var6)) {
            return vector2;
        } else {
            Vec3 vector3 = null;
            double var8 = Double.POSITIVE_INFINITY;
            for (int index = 0; index < 5; index++) {
                double var11 = bounds.minY + bounds.getYsize() * (0.04 + index * 0.23);
                for (int index2 = 0; index2 < 3; index2++) {
                    double var14 = bounds.minX + bounds.getXsize() * (0.04 + index2 * 0.46);
                    for (int index3 = 0; index3 < 3; index3++) {
                        double var17 = bounds.minZ + bounds.getZsize() * (0.04 + index3 * 0.46);
                        Vec3 vector4 = new Vec3(var14, var11, var17);
                        double var20 = vector2.distanceToSqr(vector4);
                        if (var20 < var8 && visiblePoint(player, bounds, vector, vector4, var4, var6)) {
                            vector3 = vector4;
                            var8 = var20;
                        }
                    }
                }
            }
            return vector3;
        }
    }
}
