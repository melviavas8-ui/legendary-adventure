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

public final class TargetSoulEffect {

    private static final float[] SPEED = new float[] { 1.85F, 1.55F, 2.15F, -1.7F };

    private static final int WISPS = 4;

    private static final float EMBERS_PER_SECOND = 22.0F;

    private final Ember[] embers;

    private boolean animationTarget;

    private final Animation inner;

    private int dissolvedId;

    private float time;

    private final ArrayList<Sprite> ribbonSprites;

    private static final float TRAIL_SECONDS = 0.95F;

    private float alpha;

    private final Random random;

    private static final int POINTS = 49;

    private final ArrayList<Sprite> glowSprites;

    private final int[] shades;

    private final WorldSpriteRenderer glow;

    private Vec3 center;

    private int emberCount;

    private static final float[] TILT = new float[] { 0.55F, 0.95F, 0.35F, 0.75F };

    private static final float[] PRECESS = new float[] { 0.42F, -0.31F, 0.56F, -0.47F };

    private static final int MAX_EMBERS = 160;

    private int cachedTint;

    private LivingEntity target;

    private final Animation appear;

    private static final float[] SCALE = new float[] { 1.0F, 0.92F, 0.84F, 0.7F };

    private static final float[] HUE_SHIFT = new float[] { 0.0F, -0.045F, 0.035F, 0.0F };

    private float emit;

    private static final float[] WHITEN = new float[] { 0.0F, 0.12F, 0.06F, 0.35F };

    private final TargetDeathFragments dissolve;

    private long frame;

    private final WorldSpriteRenderer ribbons = WorldSpriteRenderer.smoothGhosts();

    private void updateAnimations(boolean animationTarget) {
        if (animationTarget != this.animationTarget) {
            this.animationTarget = animationTarget;
            float toValue = animationTarget ? 1.0F : 0.0F;
            this.appear.animate(this.appear.getValue(), toValue, animationTarget ? 650L : 450L, animationTarget ? Easing.EASE_OUT_EXPO : Easing.EASE_OUT_QUAD);
            this.inner.animate(this.inner.getValue(), toValue, animationTarget ? 850L : 500L, animationTarget ? Easing.EASE_IN_OUT_QUAD : Easing.EASE_OUT_QUAD);
        }
    }

    private double gauss(double var1) {
        return this.random.nextGaussian() * var1;
    }

    private void snapHidden() {
        this.animationTarget = false;
        this.appear.animate(0.0F, 0.0F, 0L, Easing.EASE_OUT_EXPO);
        this.inner.animate(0.0F, 0.0F, 0L, Easing.EASE_IN_OUT_QUAD);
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
            this.target = target;
            if (target.getId() == this.dissolvedId) {
                this.dissolvedId = Integer.MIN_VALUE;
            }
        }
        if (this.target != null && dead(this.target) && this.target.getId() != this.dissolvedId) {
            this.dissolve.burst(this.ribbonSprites, this.target, var3, bornAt);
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
                !(this.center.distanceToSqr(vector) > 64.0) ? this.center.lerp(vector, 1.0 - Math.exp(-var9 * 14.0F)) : vector;
            float bbWidth = this.target.getBbWidth();
            float bbHeight = this.target.getBbHeight();
            int cachedTint = var4 ? HurtFlashColors.blend(var3, this.target, 1.0F) : var3;
            this.updateShades(cachedTint);
            double var17 = Math.max(0.62, bbWidth * 0.62 + 0.34);
            double var19 = Math.min(1.3, bbHeight * 0.45);
            double var21 = bbHeight * 0.56;
            float var23 = Math.clamp(bbWidth * 0.5F, 0.28F, 0.5F);
            float var24 = 1.0F;
            this.ribbonSprites.clear();
            this.glowSprites.clear();
            for (int index = 0; index < 4; index++) {
                int var26 = this.shades[index];
                float var27 = 0.9F + 0.1F * (float) Math.sin(this.time * (4.6 + index * 0.7) + index * 2.1);
                float var28 = FragmentAnimation.assembly(var12, index, 4);
                Vec3 vector2 = new Vec3(FragmentAnimation.scatter(index, 0, 1.4, var28), FragmentAnimation.scatter(index, 1, 1.15, var28) + (1.0F - var28) * 0.25F, FragmentAnimation.scatter(index, 2, 1.4, var28));
                float var30 = var23 * SCALE[index] * var27 * var12 * (0.6F + 0.4F * var28);
                for (int index2 = 0; index2 < 49; index2++) {
                    float var32 = index2 / 48.0F;
                    Vec3 vector3 = this.wisp(index, this.time - (1.0F - var32) * 0.95F, var17, var19, var21).add(vector2);
                    float var34 = 0.05F + 0.95F * (float) Math.pow(var32, 0.9);
                    float var35 = Math.clamp(var32 / 0.12F, 0.0F, 1.0F);
                    float var36 = this.alpha * var35 * var35 * (3.0F - 2.0F * var35) * (0.65F + 0.35F * var32);
                    this.ribbonSprites.add(new Sprite(vector3, var30 * var34, Colors.multiplyAlpha(var26, var36)));
                }
                Vec3 vector4 = this.wisp(index, this.time, var17, var19, var21).add(vector2);
                this.glowSprites.add(new Sprite(vector4, var30 * 2.2F, Colors.multiplyAlpha(var26, this.alpha * 0.1F * var27)));
                this.emit = this.emit + var9 * 22.0F * this.alpha / 4.0F;
                if (this.emit >= 1.0F) {
                    Vec3 vector5 = vector4.subtract(this.wisp(index, this.time - 0.04, var17, var19, var21)).scale(25.0);
                    while (this.emit >= 1.0F) {
                        this.emit--;
                        this.spawn(vector4, vector5, var26);
                    }
                }
            }
            this.emit = Math.min(this.emit, 1.0F);
            float var37 = 1.0F + 0.06F * (float) Math.sin(this.time * 2.1);
            this.glowSprites.add(new Sprite(this.center.add(0.0, bbHeight * 0.55, 0.0), Math.max(0.55F, bbWidth) * var37, Colors.multiplyAlpha(cachedTint, this.alpha * 0.07F)));
            this.updateEmbers(var9);
            this.ribbons.render(this.ribbonSprites, var24, true);
            this.glow.render(this.glowSprites, var24 * 1.25F, true);
            this.dissolve.render(var9, bornAt);
        } else {
            if (!animationTarget && var11 <= 0.01F) {
                this.target = null;
                this.center = null;
                this.emberCount = 0;
                this.ribbonSprites.clear();
            }
            this.dissolve.render(var9, bornAt);
        }
    }

    private Vec3 wisp(int index, double var2, double var4, double var6, double var8) {
        double var10 = index * (Math.PI / 2) + index * 0.7;
        double var12 = var10 + var2 * SPEED[index] + 0.3 * Math.sin(var2 * 1.1 + var10);
        double var14 = TILT[index] + 0.2 * Math.sin(var2 * 0.37 + var10 * 1.9);
        double var16 = var10 * 1.3 + var2 * PRECESS[index];
        double var18 = var4 * (1.0 + 0.07 * Math.sin(var12 * 2.0 + var2 * 0.6));
        double var20 = Math.cos(var12) * var18;
        double var22 = Math.sin(var12) * var18;
        double var24 = Math.sin(var12) * Math.sin(var14) * var6;
        double var26 = var22 * Math.cos(var14);
        double var28 = Math.cos(var16);
        double var30 = Math.sin(var16);
        double var32 = var20 * var28 - var26 * var30;
        double var34 = var20 * var30 + var26 * var28;
        double var36 = var8 + 0.05 * var6 * Math.sin(var2 * 1.4 + var10);
        return this.center.add(var32, var36 + var24, var34);
    }

    private void updateEmbers(float var1) {
        float var2 = (float) Math.exp(-2.4 * var1);
        int index = 0;
        while (index < this.emberCount) {
            Ember ember = this.embers[index];
            ember.age += var1;
            if (ember.age >= ember.life) {
                this.embers[index] = this.embers[--this.emberCount];
                this.embers[this.emberCount] = ember;
            } else {
                ember.vx = ember.vx * var2 + Math.sin(ember.seed + ember.age * 9.0F) * 0.14 * var1;
                ember.vz = ember.vz * var2 + Math.cos(ember.seed * 1.3 + ember.age * 8.0F) * 0.14 * var1;
                ember.vy = ember.vy * var2 + 0.4 * var1;
                ember.x = ember.x + ember.vx * var1;
                ember.y = ember.y + ember.vy * var1;
                ember.z = ember.z + ember.vz * var1;
                float var5 = ember.age / ember.life;
                float var6 = 0.7F + 0.3F * (float) Math.sin(ember.seed + ember.age * 14.0F);
                float var7 = Math.min(1.0F, ember.age / 0.08F) * (1.0F - var5) * (1.0F - var5) * var6 * this.alpha;
                if (var7 > 0.004F) {
                    this.glowSprites.add(new Sprite(new Vec3(ember.x, ember.y, ember.z), ember.size * (1.0F - 0.35F * var5), Colors.multiplyAlpha(ember.color, var7)));
                }
                index++;
            }
        }
    }

    private static boolean dead(LivingEntity entity) {
        return entity.isDeadOrDying() || entity.deathTime > 0 || entity.getHealth() <= 0.0F;
    }

    public TargetSoulEffect() {
        this.glow = WorldSpriteRenderer.softGlow();
        this.dissolve = new TargetDeathFragments(true);
        this.ribbonSprites = new ArrayList<>(196);
        this.glowSprites = new ArrayList<>(169);
        this.embers = new Ember[160];
        this.shades = new int[4];
        this.random = new Random();
        this.dissolvedId = Integer.MIN_VALUE;
        this.appear = new Animation(650L, Easing.EASE_OUT_EXPO);
        this.inner = new Animation(850L, Easing.EASE_IN_OUT_QUAD);
        for (int index = 0; index < 160; index++) {
            this.embers[index] = new Ember();
        }
    }

    public void reset() {
        this.target = null;
        this.center = null;
        this.alpha = 0.0F;
        this.emit = 0.0F;
        this.frame = 0L;
        this.time = 0.0F;
        this.snapHidden();
        this.emberCount = 0;
        this.cachedTint = 0;
        this.dissolvedId = Integer.MIN_VALUE;
        this.ribbonSprites.clear();
        this.glowSprites.clear();
        this.dissolve.clear();
    }

    private void updateShades(int cachedTint) {
        if (cachedTint != this.cachedTint) {
            this.cachedTint = cachedTint;
            float[] values = Colors.hsv(cachedTint);
            for (int index = 0; index < 4; index++) {
                int var4 = HUE_SHIFT[index] == 0.0F ? cachedTint : Colors.fromHsv(values[0] + HUE_SHIFT[index], values[1], values[2], 255);
                this.shades[index] = WHITEN[index] > 0.0F ? Colors.lerp(var4, -1, WHITEN[index]) : var4;
            }
        }
    }

    private void spawn(Vec3 vector, Vec3 vector2, int var3) {
        if (this.emberCount < 160) {
            Ember ember = this.embers[this.emberCount++];
            ember.x = vector.x + this.gauss(0.035);
            ember.y = vector.y + this.gauss(0.035);
            ember.z = vector.z + this.gauss(0.035);
            ember.vx = vector2.x * 0.16 + this.gauss(0.22);
            ember.vz = vector2.z * 0.16 + this.gauss(0.22);
            ember.vy = 0.22 + this.random.nextFloat() * 0.38 + vector2.y * 0.16;
            ember.age = 0.0F;
            ember.life = 0.5F + this.random.nextFloat() * 0.6F;
            ember.size = 0.025F + this.random.nextFloat() * 0.04F;
            ember.seed = this.random.nextFloat() * (float) (Math.PI * 2);
            ember.color = Colors.withAlpha(var3, 255);
        }
    }

    static final class Ember {

        double vz;

        double vy;

        double vx;

        float seed;

        double y;

        double z;

        float size;

        float age;

        double x;

        float life;

        int color;

        private Ember() {
        }
    }
}
