package klodovka.klaifmvp.render.world;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

public final class ParticleSystem {

    private final int capacity;

    public static final int HISTORY = 18;

    private final List<Particle> particles = new ArrayList<>();

    private final Random random;

    public static boolean blocked(Level level, Vec3 vector) {
        BlockPos pos = BlockPos.containing(vector);
        return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    public void tick(Level level, Vec3 vector, float var3) {
        var iterator = this.particles.iterator();
        while (iterator.hasNext()) {
            Particle particle = (Particle) iterator.next();
            if (++particle.age < particle.lifetime && !(particle.position.distanceToSqr(vector) > 2304.0)) {
                System.arraycopy(particle.history, 0, particle.history, 1, 17);
                particle.history[0] = particle.position;
                particle.historyCount = Math.min(18, particle.historyCount + 1);
                particle.previous = particle.position;
                double var6 = particle.age * var3;
                double var8 = particle.seed * Math.PI * 2.0;
                Vec3 position;
                if (particle.source == Source.RING || particle.source == Source.FLASH || particle.source == Source.PORTAL) {
                    position = particle.origin;
                } else if (particle.source == Source.TOTEM) {
                    particle.velocity = particle.velocity.scale(0.96)
                        .add(Math.sin(var6 * 0.4 + var8) * 8.0E-4, -0.006, Math.cos(var6 * 0.3 + var8) * 8.0E-4);
                    position = particle.position.add(particle.velocity.scale(var3));
                } else if (particle.source == Source.PEARL) {
                    double var11 = Math.min(1.0, var6 / particle.lifetime);
                    double var13 = 1.25 * Math.pow(1.0 - var11, 1.6);
                    double var15 = var8 + var6 * 0.15;
                    position = particle.origin.add(Math.cos(var15) * var13, Math.sin(var8 * 2.0 + var6 * 0.12) * var13 * 0.7, Math.sin(var15) * var13);
                } else if (particle.source == Source.AMBIENT) {
                    position = particle.origin.add((Math.sin(var6 * 0.035 + var8) - Math.sin(var8)) * 1.1, (Math.sin(var6 * 0.023 + var8) - Math.sin(var8)) * 0.6, (Math.cos(var6 * 0.029 + var8) - Math.cos(var8)) * 1.1);
                } else if (particle.source == Source.MOVEMENT) {
                    position = particle.position;
                } else if (particle.source == Source.CRITICAL) {
                    double var17 = Math.min(1.0, (double) particle.age / particle.lifetime);
                    double var21 = Math.sqrt(Math.max(0.0, 1.0 - var17));
                    position = particle.position.add(particle.velocity.scale(var21 * var3 * 3.0));
                    particle.velocity = new Vec3(particle.velocity.x * 0.9999, particle.velocity.y * 0.9999 - 0.0015, particle.velocity.z * 0.9999);
                } else if (particle.source == Source.PEARL_TRAIL) {
                    double var18 = Math.sin(var6 * 0.22 + var8) * 0.0028;
                    double var22 = Math.cos(var6 * 0.18 + var8) * 0.002 - 8.0E-4;
                    double var23 = Math.cos(var6 * 0.22 + var8) * 0.0028;
                    particle.velocity = particle.velocity.scale(0.92).add(var18, var22, var23);
                    position = particle.position.add(particle.velocity.scale(var3));
                } else {
                    double var19 = particle.source == Source.HIT ? -0.003 : 0.001;
                    particle.velocity = particle.velocity.scale(0.94).add(0.0, var19, 0.0);
                    position = particle.position.add(particle.velocity.scale(var3));
                }
                if (level != null && blocked(level, position)) {
                    particle.velocity = particle.velocity.scale(-0.35);
                } else {
                    particle.position = position;
                }
                if (level != null && (!particle.groundChecked || (particle.age + (int) (particle.seed * 3.0F)) % 3 == 0)) {
                    particle.groundChecked = true;
                    BlockHitResult blockHitResult = level.clip(new ClipContext(
                        particle.position, 
                        particle.position.add(0.0, -6.0, 0.0), 
                        Block.COLLIDER, 
                        Fluid.NONE, 
                        CollisionContext.empty()));
                    particle.ground = blockHitResult.getType() == Type.BLOCK && 
                        blockHitResult.getDirection() == Direction.UP ? blockHitResult.getLocation() : null;
                }
            } else {
                iterator.remove();
            }
        }
    }

    public void totemBurst(Vec3 vector, int var2, float var3, int var4, int var5) {
        int var6 = Colors.lerp(var4, -10120, 0.6F);
        this.emit(
            Source.TOTEM, 
            vector.add(0.0, 0.9, 0.0), 
            Vec3.ZERO, 
            Math.clamp((long) var2, 12, 48), 
            var3 * 0.8F, 
            var6, 
            Math.clamp((long) var5, 28, 52));
    }

    public int size() {
        return this.particles.size();
    }

    public void clear() {
        this.particles.clear();
    }

    public void criticalBurst(Level level, Vec3 vector, double var3, int var5, float var6, int var7, int var8) {
        var5 = Math.min(Math.max(0, var5), this.capacity - this.particles.size());
        int var9 = Math.clamp((long) (var8 / 3), 20, 25);
        int var10 = Math.max(20, var9 - 5);
        for (int index = 0; index < var5; index++) {
            Vec3 vector2 = vector.add(this.random.nextDouble() * 0.8 - 0.4, this.random.nextDouble() * (var3 + 0.9) - 0.5, this.random.nextDouble() * 0.8 - 0.4);
            if (level == null || !blocked(level, vector2)) {
                double var13 = (this.random.nextDouble() * 3.2 - 1.6) * 0.07;
                double var15 = (this.random.nextDouble() * 1.65 - 0.25) * 0.07;
                double var17 = (this.random.nextDouble() * 3.2 - 1.6) * 0.07;
                int lifetime = var10 + this.random.nextInt(var9 - var10 + 1);
                int color = Colors.lerp(var7, -1, this.random.nextFloat() * 0.16F);
                this.particles.add(new Particle(
                    Source.CRITICAL, 
                    vector2, 
                    new Vec3(var13, var15, var17), 
                    var6 * (0.75F + this.random.nextFloat() * 0.5F), 
                    color, 
                    lifetime, 
                    this.random.nextFloat()));
            }
        }
    }

    public ParticleSystem(int var1, Random random) {
        this.capacity = Math.max(1, var1);
        this.random = random;
    }

    private static float smooth(float var0) {
        return var0 * var0 * (3.0F - 2.0F * var0);
    }

    public void trim(int var1) {
        while (this.particles.size() > Math.max(0, var1)) {
            this.particles.removeLast();
        }
    }

    public void pearlTrail(Vec3 vector, Vec3 vector2, float var3, int var4) {
        if (this.particles.size() < Math.max(1, this.capacity - 64)) {
            if (vector.distanceToSqr(vector2) > 64.0) {
                vector = vector2;
            }
            Vec3 vector3 = vector2.subtract(vector);
            double var6 = vector3.length();
            if (var6 < 1.0E-4) {
                this.emitDirect(Source.PEARL_TRAIL, vector2, Vec3.ZERO, Math.max(0.055F, var3 * 0.85F), var4, 20);
            } else {
                int var8 = Math.clamp((long) ((int) Math.ceil(var6 / 0.24)), 1, 8);
                int var9 = Colors.lerp(var4, -6559489, 0.3F);
                Vec3 vector4 = vector3.scale(1.0 / var6);
                Vec3 vector5 = Math.abs(vector4.y) < 0.92 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
                Vec3 vector6 = vector4.cross(vector5).normalize();
                Vec3 vector7 = vector6.cross(vector4).normalize();
                for (int index = 1; index <= var8 && this.particles.size() < Math.max(1, this.capacity - 64); index++) {
                    double var15 = (double) index / var8;
                    Vec3 vector8 = vector.lerp(vector2, var15);
                    double var18 = this.random.nextDouble() * Math.PI * 2.0;
                    double var20 = (0.1 + this.random.nextDouble() * 0.28) * Math.max(0.7, var3 * 2.2);
                    Vec3 vector9 = vector6.scale(Math.cos(var18) * var20).add(vector7.scale(Math.sin(var18) * var20));
                    Vec3 vector10 = vector8.add(vector9);
                    double var24 = 0.025 + this.random.nextDouble() * 0.045;
                    Vec3 vector11 = vector9.normalize()
                        .scale(var24)
                        .add(vector4.scale(-0.015 - this.random.nextDouble() * 0.015))
                        .add(0.0, 0.006 + this.random.nextDouble() * 0.012, 0.0);
                    this.emitDirect(Source.PEARL_TRAIL, vector10, vector11, Math.max(0.055F, var3 * 0.85F), var9, 20);
                }
            }
        }
    }

    public void emit(Source source, Vec3 vector, Vec3 vector2, int var4, float var5, int var6, int var7) {
        int var17 = Math.min(Math.max(0, var4), this.capacity - this.particles.size());
        for (int index = 0; index < var17; index++) {
            double var9 = (index + this.random.nextDouble() * 0.25) / Math.max(1, var17) * Math.PI * 2.0;
            Vec3 vector3 = new Vec3(Math.cos(var9), this.random.nextDouble() * 0.8 - 0.2, Math.sin(var9));
            Vec3 vector4 = switch(source) {
                case RING ->
                    vector3.scale(0.09).add(vector2.scale(-0.18)).add(0.0, 0.06, 0.0);
                case PEARL_TRAIL ->
                    new Vec3(vector3.x * 0.055, 0.015 + this.random.nextDouble() * 0.03, vector3.z * 0.055).add(vector2.scale(-0.025));
                case TOTEM ->
                    vector3.scale(0.1 + this.random.nextDouble() * 0.07).add(0.0, 0.12 + this.random.nextDouble() * 0.12, 0.0);
                case MOVEMENT, FLASH ->
                    Vec3.ZERO;
                case CRITICAL ->
                    vector3.scale(0.007).add(vector2.scale(-0.012));
                case AMBIENT ->
                    Vec3.ZERO;
                default ->
                    vector3.scale(0.01);
            };
            int color = Colors.lerp(var6, -1, this.random.nextFloat() * 0.16F);
            Particle particle = new Particle(
                source, 
                vector, 
                vector4, 
                var5 * (0.75F + this.random.nextFloat() * 0.5F), 
                color, 
                Math.max(6, var7), 
                this.random.nextFloat());
            if (source == Source.PEARL) {
                double var15 = particle.seed * Math.PI * 2.0;
                particle.position = vector.add(Math.cos(var15) * 1.25, Math.sin(var15 * 2.0) * 0.875, Math.sin(var15) * 1.25);
                particle.previous = particle.position;
            }
            this.particles.add(particle);
        }
    }

    public List<Particle> particles() {
        return Collections.unmodifiableList(this.particles);
    }

    public void pearlBurst(Vec3 vector, int var2, float var3, int var4) {
        int var5 = Colors.lerp(var4, -7240449, 0.45F);
        Vec3 vector2 = vector.add(0.0, 0.5, 0.0);
        this.emit(Source.PORTAL, vector2, Vec3.ZERO, 1, 0.85F, var5, 25);
        this.emit(Source.PEARL, vector2, Vec3.ZERO, Math.clamp((long) var2, 10, 36), var3 * 0.45F, Colors.lerp(var5, -7608833, 0.3F), 30);
    }

    public ParticleSystem(int var1) {
        this(var1, new Random());
    }

    public void emitDirect(Source source, Vec3 vector, Vec3 vector2, float var4, int var5, int var6) {
        if (this.particles.size() < this.capacity) {
            int color = Colors.lerp(var5, -1, this.random.nextFloat() * 0.16F);
            Particle particle = new Particle(
                source, 
                vector, 
                vector2, 
                var4 * (0.75F + this.random.nextFloat() * 0.5F), 
                color, 
                Math.max(6, var6), 
                this.random.nextFloat());
            this.particles.add(particle);
        }
    }

    public static final class Particle {

        public Vec3 velocity;

        public Vec3 ground;

        public int historyCount;

        public int age;

        public final float size;

        public final int color;

        public Vec3 position;

        public final Source source;

        public final Vec3[] history = new Vec3[18];

        public final float seed;

        public final Vec3 origin;

        public int lifetime;

        private boolean groundChecked;

        public Vec3 previous;

        public float opacity(float var1) {
            float var2 = this.age + var1;
            return ParticleSystem.smooth(Math.min(1.0F, var2 / (this.source == Source.AMBIENT ? 18 : (this.source == Source.PEARL_TRAIL ? 1 : 3)))) * ParticleSystem.smooth(Math.max(0.0F, Math.min(1.0F, (this.lifetime - var2) / Math.min(24.0F, this.lifetime * 0.45F))));
        }

        private Particle(Source source, Vec3 origin, Vec3 velocity, float size, int color, int lifetime, float seed) {
            this.source = source;
            this.origin = origin;
            this.position = origin;
            this.previous = origin;
            this.velocity = velocity;
            this.size = size;
            this.color = color;
            this.lifetime = lifetime;
            this.seed = seed;
        }
    }

    public static enum Source {

        AMBIENT,
        HIT,
        CRITICAL,
        TOTEM,
        PEARL,
        PEARL_TRAIL,
        MOVEMENT,
        PORTAL,
        RING,
        FLASH
    }
}
