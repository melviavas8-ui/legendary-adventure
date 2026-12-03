package klodovka.klaifmvp.render.target;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import klodovka.klaifmvp.animation.Animation;
import klodovka.klaifmvp.animation.Animation.Easing;
import klodovka.klaifmvp.render.HurtFlashColors;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.render.world.WorldSpriteRenderer;
import klodovka.klaifmvp.render.world.WorldSpriteRenderer.Sprite;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class TargetCircleRenderer {

    private static final int PARTICLES_PER_ARM = 15;

    private final List<Sprite> sprites;

    private float clock;

    private static final double[][] STATIC_RANDOM_OFFSETS = new double[15][3];

    private final Animation appear = new Animation(650L, Easing.EASE_OUT_EXPO);

    private int dissolvedTargetId;

    private boolean animationTarget;

    private static final int ARMS = 4;

    private static final float PERIOD_MILLIS = 1500.0F;

    private long lastFrameNanos;

    private LivingEntity lastTarget;

    private final WorldSpriteRenderer renderer;

    private final Animation inner = new Animation(850L, Easing.EASE_IN_OUT_QUAD);

    private float hurtPhase;

    private final TargetDeathFragments deathDissolve;

    private static boolean valid(LivingEntity entity) {
        return entity != null && entity.isAlive() && !entity.isRemoved();
    }

    static {
        for (int var0 = 0; var0 < 15; var0++) {
            Random var1 = new Random(var0 * 12345L);
            STATIC_RANDOM_OFFSETS[var0][0] = var1.nextDouble() - 0.5;
            STATIC_RANDOM_OFFSETS[var0][1] = var1.nextDouble() - 0.5;
            STATIC_RANDOM_OFFSETS[var0][2] = var1.nextDouble() - 0.5;
        }
    }

    public void release() {
        this.lastTarget = null;
        this.sprites.clear();
        this.renderer.release();
    }

    public TargetCircleRenderer() {
        this.sprites = new ArrayList<>(60);
        this.renderer = new WorldSpriteRenderer();
        this.deathDissolve = new TargetDeathFragments();
        this.dissolvedTargetId = Integer.MIN_VALUE;
    }

    private static boolean dead(LivingEntity entity) {
        return entity != null && (entity.isDeadOrDying() || entity.deathTime > 0 || entity.getHealth() <= 0.0F);
    }

    private void updateAnimations(boolean animationTarget) {
        if (animationTarget != this.animationTarget) {
            this.animationTarget = animationTarget;
            float toValue = animationTarget ? 1.0F : 0.0F;
            this.appear.animate(this.appear.getValue(), toValue, animationTarget ? 650L : 450L, animationTarget ? Easing.EASE_OUT_EXPO : Easing.EASE_OUT_QUAD);
            this.inner.animate(this.inner.getValue(), toValue, animationTarget ? 850L : 500L, animationTarget ? Easing.EASE_IN_OUT_QUAD : Easing.EASE_OUT_QUAD);
        }
    }

    public void render(LivingEntity lastTarget, float var2, int var3, boolean var4) {
        long lastFrameNanos = System.nanoTime();
        long bornAt = System.currentTimeMillis();
        float var9 = this.lastFrameNanos == 0L ? 0.016F : Math.min(0.1F, (float) (lastFrameNanos - this.lastFrameNanos) / 1.0E9F);
        this.lastFrameNanos = lastFrameNanos;
        boolean animationTarget = valid(lastTarget);
        if (animationTarget) {
            this.lastTarget = lastTarget;
            if (lastTarget.getId() == this.dissolvedTargetId) {
                this.dissolvedTargetId = Integer.MIN_VALUE;
            }
        }
        if (dead(this.lastTarget) && this.lastTarget.getId() != this.dissolvedTargetId) {
            this.deathDissolve.burst(this.sprites, this.lastTarget, var3, bornAt);
            this.dissolvedTargetId = this.lastTarget.getId();
            animationTarget = false;
        }
        this.updateAnimations(animationTarget);
        float var11 = this.appear.getValue();
        float var12 = this.inner.getValue();
        if (this.lastTarget != null && !(var11 <= 0.01F) && !(var12 <= 0.001F)) {
            this.clock += var9 * 1000.0F;
            float var13 = this.lastTarget.hurtTime > 0 ? Math.max(0.0F, (this.lastTarget.hurtTime - var2) / 10.0F) : 0.0F;
            this.hurtPhase += var13 * var9 * 500.0F;
            Vec3 vector = WorldProjection.interpolatedPosition(this.lastTarget, var2);
            float bbHeight = this.lastTarget.getBbHeight();
            float var16 = this.clock % 1500.0F / 1500.0F;
            float var17 = 0.5F + 0.5F * (float) Math.cos(var16 * Math.PI * 2.0);
            double var18 = vector.y + bbHeight * var17;
            float var20 = this.clock / 2.5F;
            float var21 = Math.min(0.8F, var12 * 1.2F);
            int var22 = var4 ? HurtFlashColors.blend(var3, this.lastTarget, 1.0F) : var3;
            this.sprites.clear();
            for (int index = 0; index < 4; index++) {
                for (int index2 = 0; index2 < 15; index2++) {
                    float var25 = index2 / 14.0F;
                    int var26 = index * 15 + index2;
                    float var27 = FragmentAnimation.assembly(var12, var26, 60);
                    float var28 = 0.5F * var12 * (0.6F + var27 * 0.4F);
                    float var29 = 0.2F * (var20 + this.hurtPhase - index2 * 3.5F) / 15.0F;
                    float var30 = var25 < 0.5F ? var25 * 2.0F : (1.0F - var25) * 2.0F;
                    double var31 = Math.sin(var30 * Math.PI) * 2.0;
                    double var33 = STATIC_RANDOM_OFFSETS[index2][0] * var31;
                    double var35 = STATIC_RANDOM_OFFSETS[index2][1] * var31;
                    double var37 = STATIC_RANDOM_OFFSETS[index2][2] * var31;
                    double var39 = var33 * var27 - var33;
                    double var41 = var35 * var27 - var35;
                    double var43 = var37 * var27 - var37;
                    double var45 = 0.7;
                    double var47;
                    double var49;
                    switch(index) {
                        case 0:
                            var47 = Math.cos(var29) * var45 + var39;
                            var49 = Math.sin(var29) * var45 + var43;
                            break;
                        case 1:
                            var47 = -Math.sin(var29) * var45 + var39;
                            var49 = Math.cos(var29) * var45 + var43;
                            break;
                        case 2:
                            var47 = -Math.cos(var29) * var45 + var39;
                            var49 = -Math.sin(var29) * var45 + var43;
                            break;
                        default:
                            var47 = Math.sin(var29) * var45 + var39;
                            var49 = -Math.cos(var29) * var45 + var43;
                    }
                    float var51 = (float) Math.pow(1.0F - var25, 1.3);
                    float var52 = Mth.clamp(var21 * var51 * var11, 0.0F, 1.0F);
                    if (!(var52 <= 0.004F)) {
                        this.sprites.add(new Sprite(new Vec3(vector.x + var47 + FragmentAnimation.scatter(var26, 0, 1.4, var27), var18 + var41 + FragmentAnimation.scatter(var26, 1, 1.15, var27) + (1.0F - var27) * 0.25F, vector.z + var49 + FragmentAnimation.scatter(var26, 2, 1.4, var27)), var28 * 0.5F, Colors.multiplyAlpha(var22, var52)));
                    }
                }
            }
            this.renderer.render(this.sprites, 1.0F, true);
            this.deathDissolve.render(var9, bornAt);
        } else {
            if (!animationTarget && var11 <= 0.01F) {
                this.lastTarget = null;
                this.sprites.clear();
            }
            this.deathDissolve.render(var9, bornAt);
        }
    }
}
