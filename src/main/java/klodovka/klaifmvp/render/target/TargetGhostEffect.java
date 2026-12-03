package klodovka.klaifmvp.render.target;

import java.util.ArrayList;
import java.util.Random;
import klodovka.klaifmvp.animation.Animation;
import klodovka.klaifmvp.animation.Animation.Easing;
import klodovka.klaifmvp.render.HurtFlashColors;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.render.world.WorldSpriteRenderer;
import klodovka.klaifmvp.render.world.WorldSpriteRenderer.Sprite;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class TargetGhostEffect {

    private static final float[] SPEED = new float[] { 7.2F, 7.2F, -7.2F, -7.2F };

    private static final float TRAIL_SECONDS = 0.34F;

    private static final float[] TILT = new float[] { 0.32F, 0.32F, -0.32F, -0.32F };

    private static final int POINTS = 49;

    private final Spark[] sparks;

    private Vec3 center;

    private boolean animationTarget;

    private final TargetDeathFragments dissolve;

    private final Animation inner;

    private final ArrayList<Sprite> glowSprites;

    private LivingEntity target;

    private final Animation appear;

    private final Random random;

    private int sparkCount;

    private static final float[] PRECESS = new float[] { 0.5F, 0.5F, -0.5F, -0.5F };

    private final ArrayList<Sprite> tailSprites;

    private static final float[] HEIGHT = new float[] { 0.88F, 0.88F, 0.14F, 0.14F };

    private float time;

    private long frame;

    private float alpha;

    private static final int MAX_SPARKS = 120;

    private static final float[] PHASE = new float[] { 0.0F, (float) Math.PI, (float) (Math.PI / 2), (float) (Math.PI * 3.0 / 2.0) };

    private final WorldSpriteRenderer tails = WorldSpriteRenderer.smoothGhosts();

    private static final float[] SCALE = new float[] { 1.0F, 1.0F, 1.0F, 1.0F };

    private float emit;

    private int dissolvedId;

    private final WorldSpriteRenderer glow = WorldSpriteRenderer.softGlow();

    private static final int GHOSTS = 4;

    public TargetGhostEffect() {
        this.dissolve = new TargetDeathFragments(true);
        this.tailSprites = new ArrayList<>(196);
        this.glowSprites = new ArrayList<>(1024);
        this.random = new Random();
        this.sparks = new Spark[120];
        this.dissolvedId = Integer.MIN_VALUE;
        this.appear = new Animation(650L, Easing.EASE_OUT_EXPO);
        this.inner = new Animation(850L, Easing.EASE_IN_OUT_QUAD);
        for (int index = 0; index < 120; index++) {
            this.sparks[index] = new Spark();
        }
    }

    private Vec3 ghost(int index, double var2, double var4, double var6, double var8) {
        double var10 = PHASE[index];
        double var12 = index < 2 ? 0.0 : 1.3;
        double var14 = var10 + var2 * SPEED[index] + 0.25 * Math.sin(var2 * 2.3 + var12);
        double var16 = TILT[index] + 0.12 * Math.sin(var2 * 0.8 + var12 * 1.7);
        double var18 = var12 + var2 * PRECESS[index];
        double var20 = var4 * (1.0 + 0.12 * Math.sin(var14 * 2.0 + var2));
        double var22 = Math.cos(var14) * var20;
        double var24 = Math.sin(var14) * var20;
        double var26 = Math.sin(var14) * Math.sin(var16) * Math.min(0.5, var8 * 0.25);
        double var28 = var24 * Math.cos(var16);
        double var30 = Math.cos(var18);
        double var32 = Math.sin(var18);
        double var34 = var22 * var30 - var28 * var32;
        double var36 = var22 * var32 + var28 * var30;
        double var38 = 0.06 * Math.sin(var2 * 2.6 + var12);
        return this.center.add(var34, var6 + var26 + var38, var36);
    }

    private void snapHidden() {
        this.animationTarget = false;
        this.appear.animate(0.0F, 0.0F, 0L, Easing.EASE_OUT_EXPO);
        this.inner.animate(0.0F, 0.0F, 0L, Easing.EASE_IN_OUT_QUAD);
    }

    private static boolean dead(LivingEntity entity) {
        return entity.isDeadOrDying() || entity.deathTime > 0 || entity.getHealth() <= 0.0F;
    }

    private void updateAnimations(boolean animationTarget) {
        if (animationTarget != this.animationTarget) {
            this.animationTarget = animationTarget;
            float toValue = animationTarget ? 1.0F : 0.0F;
            this.appear.animate(this.appear.getValue(), toValue, animationTarget ? 650L : 450L, animationTarget ? Easing.EASE_OUT_EXPO : Easing.EASE_OUT_QUAD);
            this.inner.animate(this.inner.getValue(), toValue, animationTarget ? 850L : 500L, animationTarget ? Easing.EASE_IN_OUT_QUAD : Easing.EASE_OUT_QUAD);
        }
    }

    public void render(LivingEntity target, float var2, int var3, boolean var4) {
        if (this.target != null && this.target.level() != Minecraft.getInstance().level) {
            this.reset();
        }
        long frame = System.nanoTime();
        long bornAt = System.currentTimeMillis();
        float var9 = this.frame == 0L ? 0.016666668F : Math.min(0.05F, (float) (frame - this.frame) / 1.0E9F);
        this.frame = frame;
        boolean animationTarget = target != null && target.isAlive() && !target.isRemoved();
        if (animationTarget) {
            if (target != this.target) {
                this.center = null;
            }
            this.target = target;
            if (target.getId() == this.dissolvedId) {
                this.dissolvedId = Integer.MIN_VALUE;
            }
        }
        if (this.target != null && dead(this.target) && this.target.getId() != this.dissolvedId) {
            this.dissolve.burst(this.tailSprites, this.target, var3, bornAt);
            this.dissolvedId = this.target.getId();
            animationTarget = false;
            this.snapHidden();
        }
        this.updateAnimations(animationTarget);
        float var11 = this.appear.getValue();
        float var12 = this.inner.getValue();
        this.alpha = Math.min(1.0F, var12 * 1.2F) * var11;
        this.time += var9;
        if (this.target != null && !(var11 <= 0.01F) && !(var12 <= 0.001F)) {
            Vec3 vector = WorldProjection.interpolatedPosition(this.target, var2);
            this.center = this.center != null && 
                !(this.center.distanceToSqr(vector) > 64.0) ? this.center.lerp(vector, 1.0 - Math.exp(-var9 * 16.0F)) : vector;
            float bbWidth = this.target.getBbWidth();
            float bbHeight = this.target.getBbHeight();
            int var16 = var4 ? HurtFlashColors.blend(var3, this.target, 1.0F) : var3;
            int var17 = Colors.lerp(var16, -1, 0.85F);
            int var18 = Colors.lerp(var16, -1, 0.45F);
            double var19 = Math.max(0.55, bbWidth * 0.6 + 0.3);
            float var21 = Math.clamp(bbWidth * 0.42F, 0.22F, 0.42F);
            this.tailSprites.clear();
            this.glowSprites.clear();
            for (int index = 0; index < 4; index++) {
                float var23 = FragmentAnimation.assembly(var12, index, 4);
                Vec3 vector2 = new Vec3(FragmentAnimation.scatter(index, 0, 1.4, var23), FragmentAnimation.scatter(index, 1, 1.15, var23) + (1.0F - var23) * 0.25F, FragmentAnimation.scatter(index, 2, 1.4, var23));
                float var25 = var21 * SCALE[index] * (0.94F + 0.06F * (float) Math.sin(this.time * 11.0F + index * 2.3)) * var12 * (0.6F + 0.4F * var23);
                double var26 = bbHeight * HEIGHT[index];
                for (int index2 = 0; index2 < 49; index2++) {
                    float var29 = index2 / 48.0F;
                    Vec3 vector3 = this.ghost(index, this.time - (1.0F - var29) * 0.34F, var19, var26, bbHeight).add(vector2);
                    float var31 = (float) Math.pow(var29, 0.55);
                    float var32 = 1.0F + 0.35F * (float) Math.sin(var29 * Math.PI);
                    float halfSize = var25 * (0.08F + 0.92F * var31) * var32;
                    int var34 = Colors.lerp(var16, var17, var29 * var29);
                    float var35 = Math.clamp(var29 / 0.18F, 0.0F, 1.0F);
                    float var36 = this.alpha * var35 * var35 * (3.0F - 2.0F * var35);
                    this.tailSprites.add(new Sprite(vector3, halfSize, Colors.multiplyAlpha(var34, var36)));
                }
                Vec3 vector4 = this.ghost(index, this.time, var19, var26, bbHeight).add(vector2);
                this.glowSprites.add(new Sprite(vector4, var25 * 0.75F, Colors.multiplyAlpha(-1, this.alpha * 0.9F)));
                this.glowSprites.add(new Sprite(vector4, var25 * 1.6F, Colors.multiplyAlpha(var18, this.alpha * 0.45F)));
                this.glowSprites.add(new Sprite(vector4, var25 * 3.2F, Colors.multiplyAlpha(var16, this.alpha * 0.16F)));
                Vec3 vector5 = this.ghost(index, this.time - 0.11900000125169753, var19, var26, bbHeight).add(vector2);
                this.glowSprites.add(new Sprite(vector5, var25 * 2.4F, Colors.multiplyAlpha(var16, this.alpha * 0.1F)));
                this.emit = this.emit + var9 * 30.0F * this.alpha / 4.0F;
                if (this.emit >= 1.0F) {
                    Vec3 vector6 = vector4.subtract(this.ghost(index, this.time - 0.02, var19, var26, bbHeight).add(vector2)).scale(50.0);
                    while (this.emit >= 1.0F) {
                        this.emit--;
                        this.spawn(vector4, vector6, var18, var25);
                    }
                }
            }
            this.emit = Math.min(this.emit, 1.0F);
            this.updateSparks(var9);
            this.glowSprites.add(new Sprite(this.center.add(0.0, bbHeight * 0.5, 0.0), Math.max(0.6F, bbWidth * 1.2F), Colors.multiplyAlpha(var16, this.alpha * 0.08F)));
            float var37 = 1.15F;
            this.tails.render(this.tailSprites, var37, true);
            this.glow.render(this.glowSprites, var37 * 1.3F, true);
            this.dissolve.render(var9, bornAt);
        } else {
            if (!animationTarget && var11 <= 0.01F) {
                this.target = null;
                this.center = null;
                this.sparkCount = 0;
                this.tailSprites.clear();
            }
            this.dissolve.render(var9, bornAt);
        }
    }

    private void spawn(Vec3 vector, Vec3 vector2, int var3, float var4) {
        if (this.sparkCount < 120) {
            Spark spark = this.sparks[this.sparkCount++];
            double var6 = var4 * 0.4;
            spark.x = vector.x + this.random.nextGaussian() * var6;
            spark.y = vector.y + this.random.nextGaussian() * var6;
            spark.z = vector.z + this.random.nextGaussian() * var6;
            spark.vx = -vector2.x * 0.08 + this.random.nextGaussian() * 0.6;
            spark.vy = -vector2.y * 0.08 + this.random.nextGaussian() * 0.6;
            spark.vz = -vector2.z * 0.08 + this.random.nextGaussian() * 0.6;
            spark.age = 0.0F;
            spark.life = 0.18F + this.random.nextFloat() * 0.25F;
            spark.size = 0.018F + this.random.nextFloat() * 0.025F;
            spark.seed = this.random.nextFloat() * (float) (Math.PI * 2);
            spark.color = Colors.withAlpha(var3, 255);
        }
    }

    public void reset() {
        this.target = null;
        this.center = null;
        this.alpha = 0.0F;
        this.emit = 0.0F;
        this.snapHidden();
        this.frame = 0L;
        this.time = 0.0F;
        this.sparkCount = 0;
        this.dissolvedId = Integer.MIN_VALUE;
        this.tailSprites.clear();
        this.glowSprites.clear();
        this.dissolve.clear();
    }

    private void updateSparks(float var1) {
        float var2 = (float) Math.exp(-6.0F * var1);
        int index = 0;
        while (index < this.sparkCount) {
            Spark spark = this.sparks[index];
            spark.age += var1;
            if (spark.age >= spark.life) {
                this.sparks[index] = this.sparks[--this.sparkCount];
                this.sparks[this.sparkCount] = spark;
            } else {
                spark.vx *= var2;
                spark.vy *= var2;
                spark.vz *= var2;
                spark.x = spark.x + spark.vx * var1;
                spark.y = spark.y + spark.vy * var1;
                spark.z = spark.z + spark.vz * var1;
                float var5 = spark.age / spark.life;
                float var6 = 0.6F + 0.4F * (float) Math.sin(spark.seed + spark.age * 60.0F);
                float var7 = (1.0F - var5) * var6 * this.alpha;
                if (var7 > 0.004F) {
                    this.glowSprites.add(new Sprite(new Vec3(spark.x, spark.y, spark.z), spark.size, Colors.multiplyAlpha(spark.color, var7)));
                }
                index++;
            }
        }
    }

    static final class Spark {

        double x;

        double z;

        float size;

        float age;

        int color;

        double vy;

        double vx;

        double y;

        double vz;

        float seed;

        float life;

        private Spark() {
        }
    }
}
