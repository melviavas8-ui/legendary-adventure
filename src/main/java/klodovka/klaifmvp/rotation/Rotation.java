package klodovka.klaifmvp.rotation;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class Rotation {

    private final float pitch;

    private final float yaw;

    public static final Rotation ZERO = new Rotation(0.0F, 0.0F);

    public float getDelta(Rotation rotation) {
        float var2 = Mth.wrapDegrees(rotation.getYaw() - this.yaw);
        float var3 = rotation.getPitch() - this.pitch;
        return (float) Math.hypot(Math.abs(var2), Math.abs(var3));
    }

    public float getYaw() {
        return this.yaw;
    }

    public Rotation(float yaw, float pitch) {
        this.yaw = yaw;
        this.pitch = pitch;
    }

    public static Rotation fromTarget(Vec3 vector, Vec3 vector2) {
        Vec3 vector3 = vector2.subtract(vector);
        float yaw = (float) Mth.wrapDegrees(Math.toDegrees(Math.atan2(vector3.z, vector3.x)) - 90.0);
        float pitch = (float) (-Math.toDegrees(Math.atan2(vector3.y, Math.hypot(vector3.x, vector3.z))));
        return new Rotation(yaw, pitch);
    }

    public float getPitch() {
        return this.pitch;
    }
}
