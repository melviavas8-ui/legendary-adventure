package klodovka.klaifmvp.combat;

import klodovka.klaifmvp.api.MinecraftAccess;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class PlayerAimPosition implements MinecraftAccess {

    private PlayerAimPosition() {
    }

    public static double getStrictDistance(Entity entity) {
        return getClosestVec(entity).length();
    }

    public static Vec3 getClosestVec(Vec3 vector, Entity entity) {
        return getClosestVec(vector, entity.getBoundingBox());
    }

    public static Vec3 getClosestVec(Entity entity) {
        if (mc.player == null) {
            return Vec3.ZERO;
        } else {
            Vec3 eyePosition = mc.player.getEyePosition();
            return getClosestVec(eyePosition, entity).subtract(eyePosition);
        }
    }

    public static Direction getFacingFromVector(Vec3 vector) {
        if (Math.abs(vector.x) > Math.abs(vector.y)) {
            if (Math.abs(vector.x) > Math.abs(vector.z)) {
                return vector.x > 0.0 ? Direction.EAST : Direction.WEST;
            } else {
                return vector.z > 0.0 ? Direction.SOUTH : Direction.NORTH;
            }
        } else if (Math.abs(vector.y) > Math.abs(vector.z)) {
            return vector.y > 0.0 ? Direction.UP : Direction.DOWN;
        } else {
            return vector.z > 0.0 ? Direction.SOUTH : Direction.NORTH;
        }
    }

    public static Vec3 getVector(Entity entity) {
        if (mc.player == null) {
            return Vec3.ZERO;
        } else {
            Vec3 eyePosition = mc.player.getEyePosition();
            double var2 = Mth.clamp(eyePosition.distanceTo(entity.position()
                .add(0.0, entity.getEyeHeight(entity.getPose()), 0.0)) / 3.0, 0.0, 1.0);
            AABB boundingBox = entity.getBoundingBox();
            double var5 = Mth.lerp(var2, boundingBox.minY, Mth.clamp(eyePosition.y, boundingBox.minY, boundingBox.maxY));
            Vec3 vector = new Vec3(entity.getX(), var5, entity.getZ());
            Vec3 vector2 = vector.subtract(eyePosition);
            return vector2.normalize().scale(eyePosition.distanceTo(entity.getEyePosition()));
        }
    }

    public static Vec3 getClosestVec(Vec3 vector, AABB bounds) {
        return new Vec3(Mth.clamp(vector.x, bounds.minX, bounds.maxX), Mth.clamp(vector.y, bounds.minY, bounds.maxY), Mth.clamp(vector.z, bounds.minZ, bounds.maxZ));
    }
}
