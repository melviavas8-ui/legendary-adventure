package klodovka.klaifmvp.render.world;

import net.minecraft.world.phys.Vec3;

public final class SpawnCameraAnimation {

    private long startedAt;

    private Vec3 origin;

    public static final long DURATION_NANOS = 260000000L;

    public void start(Vec3 origin, long startedAt) {
        this.origin = origin;
        this.startedAt = startedAt;
    }

    public Vec3 sample(Vec3 vector, long var2) {
        if (this.origin == null) {
            return null;
        } else {
            double var4 = Math.clamp((var2 - this.startedAt) / 2.6E8, 0.0, 1.0);
            if (var4 >= 1.0) {
                this.reset();
                return null;
            } else {
                double var6 = 1.0 - var4;
                return this.origin.lerp(vector, 1.0 - var6 * var6 * var6);
            }
        }
    }

    public void reset() {
        this.origin = null;
    }
}
