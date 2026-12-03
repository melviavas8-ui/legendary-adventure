package klodovka.klaifmvp.render.world;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.world.phys.Vec3;

public final class HitEffectParticles {

    private final Random random;

    private final List<Particle> view;

    private final ArrayList<Particle> particles = new ArrayList<>(384);

    public static final int CAPACITY = 384;

    public void clear() {
        this.particles.clear();
    }

    public HitEffectParticles() {
        this(new Random());
    }

    public HitEffectParticles(Random random) {
        this.view = Collections.unmodifiableList(this.particles);
        this.random = random;
    }

    public List<Particle> particles() {
        return this.view;
    }

    public int size() {
        return this.particles.size();
    }

    private void add(Particle particle) {
        if (this.particles.size() == 384) {
            this.particles.removeFirst();
        }
        this.particles.add(particle);
    }

    public void burst(Style style, Vec3 vector, Vec3 vector2, int var4, float var5, float var6, float var7, int color) {
        var4 = Math.clamp((long) var4, 1, 64);
        Vec3 vector3 = vector2.lengthSqr() > 1.0E-8 ? vector2.normalize() : new Vec3(0.0, 0.0, 1.0);
        for (int index = 0; index < var4; index++) {
            Vec3 vector4 = new Vec3(this.random.nextGaussian(), this.random.nextGaussian() * 0.65, this.random.nextGaussian());
            if (vector4.lengthSqr() > 1.0E-8) {
                vector4 = vector4.normalize();
            }
            Vec3 vector5 = vector4.scale(0.8 + this.random.nextDouble() * 2.2).add(vector3.scale(0.7 + this.random.nextDouble() * 1.8));
            Kind kind = switch(style) {
                case SPARKS ->
                    Kind.BLOOD;
                case ICE ->
                    Kind.SPARK;
                case ENERGY ->
                    Kind.ICE;
                case BLOOD ->
                    Kind.ENERGY;
                case SMOKE ->
                    Kind.SMOKE;
            };
            float var14 = 0.025F + this.random.nextFloat() * 0.035F;
            int var15 = 28 + this.random.nextInt(16);
            int color2 = color;
            switch(style) {
                case SPARKS:
                    var14 *= 0.6F + this.random.nextFloat() * 0.55F;
                    color2 = shade(color, 0.55F + this.random.nextFloat() * 0.45F);
                    break;
                case ICE:
                    vector5 = vector5.scale(2.2);
                    var14 *= 0.46F;
                    var15 = 9 + this.random.nextInt(13);
                    color2 = Colors.lerp(color, -3120, this.random.nextFloat() * 0.55F);
                    break;
                case ENERGY:
                    vector5 = vector5.scale(1.2);
                    var14 *= 1.15F;
                    color2 = Colors.lerp(color, -1377281, this.random.nextFloat() * 0.4F);
                    break;
                case BLOOD:
                    vector5 = vector5.scale(0.8);
                    var14 *= 0.65F;
                    var15 = 9 + this.random.nextInt(9);
                    break;
                case SMOKE:
                    vector5 = vector4.scale(0.45).add(vector3.scale(0.25)).add(0.0, 0.45, 0.0);
                    var14 = 0.1F + this.random.nextFloat() * 0.12F;
                    var15 = 28 + this.random.nextInt(24);
            }
            vector5 = vector5.scale(var6).add(0.0, style == Style.SMOKE ? 0.0 : 0.65 + this.random.nextDouble() * 1.5, 0.0);
            this.add(new Particle(
                kind, 
                vector.add(vector4.scale(0.035)), 
                vector5, 
                var14 * var5, 
                color2, 
                Math.max(5, Math.round(var15 * var7)), 
                this.random));
        }
        if (style == Style.BLOOD) {
            for (int index2 = 0; index2 < 2; index2++) {
                this.add(new Particle(
                    Kind.SMOKE, 
                    vector, 
                    vector3.scale(0.25), 
                    0.11F * var5, 
                    shade(color, 0.65F), 
                    Math.max(6, Math.round(9.0F * var7)), 
                    this.random));
            }
        }
        if (style == Style.ENERGY) {
            Particle particle = new Particle(
                Kind.RING, 
                vector, 
                Vec3.ZERO, 
                0.11F * var5, 
                color, 
                Math.max(6, Math.round(13.0F * var7)), 
                this.random);
            particle.normal = vector3.scale(-1.0);
            this.add(particle);
        }
    }

    public void tick(Collider collider, Vec3 vector, boolean var3) {
        int var4 = 0;
        for (Particle particle : this.particles) {
            if (particle.kind == Kind.STAIN) {
                var4++;
            }
        }
        for (int index = this.particles.size() - 1; index >= 0; index--) {
            Particle particle2 = this.particles.get(index);
            particle2.previous = particle2.position;
            if (++particle2.age < particle2.lifetime && (vector == null || !(particle2.position.distanceToSqr(vector) > 5184.0))) {
                if (particle2.kind == Kind.STAIN) {
                    if (collider != null && (particle2.age + (int) (particle2.seed * 4.0F)) % 4 == 0) {
                        Contact contact = collider.trace(particle2.position.add(particle2.normal.scale(0.03)), particle2.position.subtract(particle2.normal.scale(0.03)));
                        if (contact == null || contact.normal.dot(particle2.normal) < 0.8) {
                            this.particles.remove(index);
                            var4--;
                        }
                    }
                } else if (particle2.kind != Kind.RING && !particle2.resting) {
                    double var17 = switch(particle2.kind) {
                        case SPARK ->
                            -0.75;
                        case BLOOD ->
                            0.0;
                        default ->
                            9.81;
                    };
                    double var9 = Math.exp(-(particle2.kind == Kind.SMOKE ? 1.4 : (particle2.kind == Kind.ENERGY ? 3.0 : 0.7)) * 0.05);
                    particle2.velocity = particle2.velocity.add(0.0, -var17 * 0.05, 0.0).scale(var9);
                    if (particle2.kind == Kind.SMOKE) {
                        particle2.velocity = particle2.velocity.add(Math.sin(particle2.age * 0.17 + particle2.seed * 30.0F) * 0.006, 0.0, Math.cos(particle2.age * 0.13 + particle2.seed * 40.0F) * 0.006);
                    }
                    Vec3 position = particle2.position.add(particle2.velocity.scale(0.05));
                    Contact contact2 = collider == null ? null : collider.trace(particle2.position, position);
                    if (contact2 == null) {
                        particle2.position = position;
                    } else {
                        particle2.normal = contact2.normal;
                        particle2.position = contact2.position.add(contact2.normal.scale(0.004));
                        if (particle2.kind == Kind.BLOOD) {
                            if (var3 && var4 < 64) {
                                var4++;
                                particle2.kind = Kind.STAIN;
                                particle2.previous = particle2.position;
                                particle2.velocity = Vec3.ZERO;
                                particle2.size = Math.min(0.18F, particle2.size * (1.8F + this.random.nextFloat() * 1.8F));
                                particle2.age = 0;
                                particle2.lifetime = 65 + this.random.nextInt(40);
                            } else {
                                this.particles.remove(index);
                            }
                        } else {
                            double var13 = particle2.velocity.dot(contact2.normal);
                            if (var13 < 0.0) {
                                particle2.velocity = particle2.velocity.subtract(contact2.normal.scale(var13 * (particle2.kind == Kind.SPARK ? 1.42 : 1.23)))
                                    .scale(0.63);
                            }
                            if (particle2.kind == Kind.SMOKE) {
                                particle2.velocity = particle2.velocity.add(contact2.normal.scale(0.04));
                            } else if (particle2.velocity.lengthSqr() < 0.15 || particle2.age > particle2.lifetime * 0.8) {
                                particle2.rotation = particle2.rotation + particle2.spin * particle2.age * 0.05F;
                                particle2.resting = true;
                                particle2.velocity = Vec3.ZERO;
                                if (particle2.kind == Kind.SPARK) {
                                    particle2.lifetime = Math.min(particle2.lifetime, particle2.age + 5);
                                }
                            }
                        }
                    }
                }
            } else {
                this.particles.remove(index);
            }
        }
    }

    private static float smooth(float var0) {
        return var0 * var0 * (3.0F - 2.0F * var0);
    }

    private static int shade(int var0, float var1) {
        return Colors.pack(Math.round(Colors.red(var0) * var1), Math.round(Colors.green(var0) * var1), Math.round(Colors.blue(var0) * var1), Colors.alpha(var0));
    }

    @FunctionalInterface
    public interface Collider {

        Contact trace(Vec3 vector, Vec3 vector2);
    }

    public record Contact(Vec3 position, Vec3 normal) {
    }

    public static enum Kind {

        BLOOD,
        SPARK,
        ICE,
        SMOKE,
        ENERGY,
        STAIN,
        RING
    }

    public static final class Particle {

        public int age;

        public Vec3 normal = new Vec3(0.0, 1.0, 0.0);

        public float rotation;

        public boolean resting;

        public Kind kind;

        public int lifetime;

        public Vec3 velocity;

        public Vec3 previous;

        public float size;

        public final float seed;

        public final float spin;

        public final int color;

        public Vec3 position;

        public float life(float var1) {
            return Math.clamp((this.age + var1) / this.lifetime, 0.0F, 1.0F);
        }

        private Particle(Kind kind, Vec3 previous, Vec3 velocity, float size, int color, int lifetime, Random random) {
            this.kind = kind;
            this.position = this.previous = previous;
            this.velocity = velocity;
            this.size = size;
            this.color = color;
            this.lifetime = lifetime;
            this.seed = random.nextFloat();
            this.rotation = random.nextFloat() * (float) (Math.PI * 2);
            this.spin = (random.nextFloat() - 0.5F) * 20.0F;
        }

        public float opacity(float var1) {
            float var2 = this.life(var1);
            float var3 = 1.0F - HitEffectParticles.smooth(Math.clamp((var2 - 0.55F) / 0.45F, 0.0F, 1.0F));
            return this.kind == Kind.SMOKE ? var3 * HitEffectParticles.smooth(Math.min(1.0F, var2 / 0.12F)) * 0.34F : var3;
        }
    }

    public static enum Style {

        BLOOD, SPARKS, ICE, ENERGY, SMOKE
    }
}
