package klodovka.klaifmvp.combat;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class CombatAimGeometry {

    public static Vec3 insetAim(AABB bounds, Vec3 vector) {
        AABB bounds2 = bounds.deflate(0.075);
        return new Vec3(Math.clamp(vector.x, bounds2.minX, bounds2.maxX), Math.clamp(vector.y, bounds2.minY, bounds2.maxY), Math.clamp(vector.z, bounds2.minZ, bounds2.maxZ));
    }

    public static Vec3 crystalHit(AABB bounds, Vec3 vector, float var2, float var3, double var4) {
        return finite(vector) && 
            Float.isFinite(var2) && 
            Float.isFinite(var3) ? ExplosionDamage.clipEntityRay(
            bounds.deflate(0.025), 
            vector, 
            var2, 
            var3, 
            var4) : null;
    }

    private CombatAimGeometry() {
    }

    public static boolean visibleFace(AABB bounds, Direction direction, Vec3 vector) {
        if (!finite(vector)) {
            return false;
        } else if (bounds.contains(vector)) {
            return true;
        } else {
            return switch(direction) {
                case NORTH ->
                    vector.z <= bounds.minZ;
                case SOUTH ->
                    vector.z >= bounds.maxZ;
                case WEST ->
                    vector.x <= bounds.minX;
                case EAST ->
                    vector.x >= bounds.maxX;
                case DOWN ->
                    vector.y <= bounds.minY;
                case UP ->
                    vector.y >= bounds.maxY;
            };
        }
    }

    private static boolean finite(Vec3 vector) {
        return Double.isFinite(vector.x) && Double.isFinite(vector.y) && Double.isFinite(vector.z);
    }
}
