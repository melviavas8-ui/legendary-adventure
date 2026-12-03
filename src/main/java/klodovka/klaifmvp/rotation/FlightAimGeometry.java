package klodovka.klaifmvp.rotation;

import java.util.Optional;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class FlightAimGeometry {

    public static final double FLIGHT_SPEED = Double.longBitsToDouble(4608038102729217802L);

    public static Vec3 attackPosition(Vec3 vector, double var1, Vec3 vector2, AABB bounds, double var5, double var7) {
        Vec3 vector3 = vector2.subtract(vector).normalize();
        Vec3 vector4 = bounds.clip(vector, vector2).orElse(vector2);
        Vec3 vector5 = vector4.subtract(vector3.scale(var5)).subtract(0.0, var1, 0.0);
        return new Vec3(vector5.x, Math.max(var7, vector5.y), vector5.z);
    }

    private FlightAimGeometry() {
    }

    public static Vec3 flightVelocity(double var0, int var2, int var3, int var4) {
        if (Double.isFinite(var0) && (var2 != 0 || var3 != 0 || var4 != 0)) {
            double var5 = Math.toRadians(var0);
            double var7 = var3 * Math.cos(var5) - var2 * Math.sin(var5);
            double var9 = var2 * Math.cos(var5) + var3 * Math.sin(var5);
            double var11 = FLIGHT_SPEED / Math.sqrt(var7 * var7 + var4 * var4 + var9 * var9);
            return new Vec3(var7 * var11, var4 * var11, var9 * var11);
        } else {
            return Vec3.ZERO;
        }
    }

    public static Vec3 stepTowards(Vec3 vector, Vec3 vector2, double var2) {
        if (Double.isFinite(var2) && !(var2 <= 0.0)) {
            Vec3 vector3 = vector2.subtract(vector);
            int var5 = Math.max(1, (int) Math.ceil(vector3.length() / var2));
            return vector.add(vector3.scale(1.0 / var5));
        } else {
            throw new IllegalArgumentException("Invalid movement step");
        }
    }

    public static Optional<Vec3> rayHit(Vec3 vector, Vec3 vector2, AABB bounds) {
        if (vector2.lengthSqr() == 0.0) {
            return Optional.empty();
        } else {
            double var3 = vector.distanceTo(bounds.getCenter()) + new Vec3(bounds.getXsize(), bounds.getYsize(), bounds.getZsize()).length() + 1.0;
            return bounds.clip(vector, vector.add(vector2.normalize().scale(var3)));
        }
    }
}
