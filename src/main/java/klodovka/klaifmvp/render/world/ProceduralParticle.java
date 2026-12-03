package klodovka.klaifmvp.render.world;

import java.util.Random;
import klodovka.klaifmvp.render.world.ProceduralParticleRenderer.Shape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;

public final class ProceduralParticle {

    private float rotation;

    private float rotationVelocity;

    private static final float FADE_OUT_START = 0.8F;

    private static final double Y_SLEEP_THRESHOLD = 0.010000003725784143;

    private final int lifetime;

    private final float seed;

    private double previousY;

    private static final double COLLISION_EPSILON_POSITIVE = 9.99999563509513E-5;

    private static final float ROTATION_DAMPING = 0.985F;

    private double velocityZ;

    private static final double VELOCITY_EPSILON = 1.0000000000249859E-5;

    private float age;

    private double velocityX;

    private static final double OTHER_AXIS_DAMPING = 0.8999997820741558;

    private final float phase;

    private static final float COLLISION_SPIN = 0.3F;

    private static final float FADE_IN_END = 0.2F;

    private static final double DRIFT = 0.001999998851479194;

    private static final double COLLISION_EPSILON_NEGATIVE = -9.999997135847346E-5;

    private static final double FLOOR_FRICTION = 0.75;

    private double y;

    private static final double SPAWN_VELOCITY = 0.2000000000678856;

    private static final double LIFT = 0.0030000000694913086;

    private double x;

    private static final double BOUNCE = 0.5500001584216989;

    private double z;

    private static final double DRAG = 0.9599996591960513;

    private double previousX;

    private final Shape shape;

    private static final double PI = 3.141593430080217;

    private double previousZ;

    private double velocityY;

    public ProceduralParticle(
        double x, 
        double y, 
        double z, 
        double velocityX, 
        double velocityY, 
        double velocityZ, 
        int lifetime, 
        Shape shape, 
        Random random) {
        this.previousX = this.x = x;
        this.previousY = this.y = y;
        this.previousZ = this.z = z;
        this.velocityX = velocityX;
        this.velocityY = velocityY;
        this.velocityZ = velocityZ;
        this.lifetime = lifetime;
        this.shape = shape;
        this.rotation = (float) (random.nextDouble() * 3.141593430080217 * 2.0);
        this.rotationVelocity = (float) (random.nextDouble() - 0.5) * 0.2F;
        this.seed = random.nextFloat();
        this.phase = random.nextFloat() * 100.0F;
    }

    public float normalizedLife() {
        return Math.clamp(this.age / this.lifetime, 0.0F, 1.0F);
    }

    public float phase() {
        return this.phase;
    }

    public boolean update(Level level, float var2, float var3, Random random) {
        this.age += var3;
        if (this.age >= this.lifetime) {
            return false;
        } else {
            this.previousX = this.x;
            this.previousY = this.y;
            this.previousZ = this.z;
            this.rotation = this.rotation + this.rotationVelocity * var3;
            this.rotationVelocity *= 0.985F;
            this.velocityX = this.velocityX + (random.nextDouble() - 0.5) * 0.001999998851479194 * var3;
            this.velocityZ = this.velocityZ + (random.nextDouble() - 0.5) * 0.001999998851479194 * var3;
            double var5 = Math.pow(0.9599996591960513, var3);
            this.velocityX *= var5;
            this.velocityY = this.velocityY * var5 + 0.0030000000694913086 * var3;
            this.velocityZ *= var5;
            if (Math.abs(this.velocityY) < 0.010000003725784143) {
                this.velocityY = 0.0;
            }
            double var7 = this.velocityX * var3;
            double var9 = this.velocityY * var3;
            double var11 = this.velocityZ * var3;
            AABB bounds = new AABB(this.x - var2, this.y - var2, this.z - var2, this.x + var2, this.y + var2, this.z + var2);
            double var14 = clipAxis(level, bounds, var9, Axis.Y);
            if (var14 != var9) {
                this.velocityY = -this.velocityY * 0.5500001584216989;
                this.rotationVelocity = (float) (random.nextDouble() - 0.5) * 0.3F;
                if (var9 < 0.0) {
                    this.velocityX *= 0.75;
                    this.velocityZ *= 0.75;
                }
                var14 = signedCollisionEpsilon(var14, var9);
            }
            this.y += var14;
            AABB bounds2 = bounds.move(0.0, var14, 0.0);
            double var16 = clipAxis(level, bounds2, var7, Axis.X);
            if (var16 != var7) {
                this.velocityX = -this.velocityX * 0.5500001584216989;
                this.velocityY *= 0.8999997820741558;
                this.velocityZ *= 0.8999997820741558;
                var16 = signedCollisionEpsilon(var16, var7);
            }
            this.x += var16;
            bounds = bounds2.move(var16, 0.0, 0.0);
            double var18 = clipAxis(level, bounds, var11, Axis.Z);
            if (var18 != var11) {
                this.velocityZ = -this.velocityZ * 0.5500001584216989;
                this.velocityY *= 0.8999997820741558;
                this.velocityX *= 0.8999997820741558;
                var18 = signedCollisionEpsilon(var18, var11);
            }
            this.z += var18;
            if (Math.abs(this.velocityX) < 1.0000000000249859E-5) {
                this.velocityX = 0.0;
            }
            if (Math.abs(this.velocityY) < 1.0000000000249859E-5) {
                this.velocityY = 0.0;
            }
            if (Math.abs(this.velocityZ) < 1.0000000000249859E-5) {
                this.velocityZ = 0.0;
            }
            return true;
        }
    }

    public Shape shape() {
        return this.shape;
    }

    private static double clipAxis(Level level, AABB bounds, double var2, Axis axis) {
        if (var2 == 0.0) {
            return 0.0;
        } else {
            AABB bounds2 = switch(axis) {
                case X ->
                    bounds.expandTowards(var2, 0.0, 0.0);
                case Y ->
                    bounds.expandTowards(0.0, var2, 0.0);
                case Z ->
                    bounds.expandTowards(0.0, 0.0, var2);
            };
            return Shapes.collide(axis, bounds, level.getBlockCollisions(null, bounds2), var2);
        }
    }

    private static double signedCollisionEpsilon(double var0, double var2) {
        if (Math.abs(var0) >= 9.99999563509513E-5) {
            return var0;
        } else {
            return var2 < 0.0 ? 9.99999563509513E-5 : -9.999997135847346E-5;
        }
    }

    public Vec3 interpolatedPosition(float var1) {
        return new Vec3(this.previousX + (this.x - this.previousX) * var1, this.previousY + (this.y - this.previousY) * var1, this.previousZ + (this.z - this.previousZ) * var1);
    }

    public static boolean isPositionBlocked(Level level, Vec3 vector) {
        BlockPos pos = BlockPos.containing(vector);
        BlockState blockState = level.getBlockState(pos);
        return !blockState.isAir() && !blockState.getCollisionShape(level, pos).isEmpty();
    }

    public static Vec3 randomVelocity(Random random) {
        return new Vec3((random.nextDouble() - 0.5) * 0.2000000000678856, (random.nextDouble() - 0.5) * 0.2000000000678856, (random.nextDouble() - 0.5) * 0.2000000000678856);
    }

    public float opacityEnvelope() {
        float var1 = this.normalizedLife();
        if (var1 < 0.2F) {
            return var1 / 0.2F;
        } else {
            return var1 > 0.8F ? (1.0F - var1) / 0.2F : 1.0F;
        }
    }

    public float renderRotation(float var1) {
        return this.rotation + this.rotationVelocity * var1;
    }

    public float seed() {
        return this.seed;
    }
}
