package klodovka.klaifmvp.combat;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class TargetPositionHistory {

    private int sampleCount;

    private final Vec3[] positions = new Vec3[10];

    private Entity target;

    private int writeIndex;

    private static final int BUFFER_SIZE = 10;

    public void update(Entity target) {
        if (target != this.target) {
            this.target = target;
            this.writeIndex = 0;
            this.sampleCount = 0;
        }
        this.positions[this.writeIndex] = target.position();
        this.writeIndex = (this.writeIndex + 1) % 10;
        if (this.sampleCount < 10) {
            this.sampleCount++;
        }
    }

    public void reset() {
        this.target = null;
        this.writeIndex = 0;
        this.sampleCount = 0;
    }

    public float getAverageSpeed() {
        if (this.sampleCount < 2) {
            return 0.0F;
        } else {
            Vec3 vector = this.positions[(this.writeIndex - 1 + 10) % 10];
            Vec3 vector2 = this.positions[(this.writeIndex - this.sampleCount + 10) % 10];
            return (float) (vector.distanceTo(vector2) / (this.sampleCount - 1));
        }
    }

    public boolean isTracking(Entity entity) {
        return entity != null && entity == this.target;
    }
}
