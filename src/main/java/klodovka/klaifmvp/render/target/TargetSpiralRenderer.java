package klodovka.klaifmvp.render.target;

import java.util.ArrayList;
import java.util.List;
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

public final class TargetSpiralRenderer {

    private static final int PARTICLES_PER_SPIRAL = 49;

    private final List<Sprite> sprites;

    private final Animation appear = new Animation(650L, Easing.EASE_OUT_EXPO);

    private LivingEntity lastTarget;

    private static final int SPIRAL_STEP = 3;

    private final WorldSpriteRenderer renderer;

    private boolean animationTarget;

    private int dissolvedTargetId;

    private final Animation inner = new Animation(850L, Easing.EASE_IN_OUT_QUAD);

    private float clock;

    private final TargetDeathFragments deathDissolve;

    private long lastFrameNanos;

    private static final int SPIRAL_LIMIT = 9;

    private static boolean valid(LivingEntity entity) {
        return entity != null && entity.isAlive() && !entity.isRemoved();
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
            Vec3 vector = WorldProjection.interpolatedPosition(this.lastTarget, var2);
            float var14 = this.clock / 120.0F;
            float var15 = Math.min(1.0F, var12 * 1.6F);
            int var16 = var4 ? HurtFlashColors.blend(var3, this.lastTarget, 1.0F) : var3;
            this.sprites.clear();
            for (byte var17 = 0; var17 < 9; var17 += 3) {
                int var18 = (int) Math.pow(var17, 2.0);
                for (int index = 0; index < 49; index++) {
                    float var20 = index / 48.0F;
                    float var21 = var14 + var20 * 1.9F;
                    int var22 = var17 / 3;
                    float var23 = FragmentAnimation.assembly(var12, var22, 3);
                    double var24 = vector.x + 0.8F * Math.sin(var21 + var18) + FragmentAnimation.scatter(var22, 0, 1.75, var23);
                    double var26 = vector.y + 0.5 + 0.3F * Math.sin(var14 + var20 * 3.8F) + 0.2F * var17 + FragmentAnimation.scatter(var22, 1, 1.35, var23) + (1.0F - var23) * 0.35F;
                    double var28 = vector.z + 0.8F * Math.cos(var21 - var18) + FragmentAnimation.scatter(var22, 2, 1.75, var23);
                    float var30 = var12 * (0.004F + var20 * 0.015F);
                    float var31 = Math.clamp(var20 / 0.12F, 0.0F, 1.0F);
                    float var32 = var31 * var31 * (3.0F - 2.0F * var31) * (0.65F + 0.35F * var20);
                    float var33 = Mth.clamp(var15 * var32 * var11, 0.0F, 1.0F);
                    float halfSize = 25.0F * var30 * (0.55F + var23 * 0.45F);
                    this.sprites.add(new Sprite(new Vec3(var24, var26, var28), halfSize, Colors.multiplyAlpha(var16, var33)));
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

    public void reset() {
        this.lastTarget = null;
        this.animationTarget = false;
        this.lastFrameNanos = 0L;
        this.clock = 0.0F;
        this.dissolvedTargetId = Integer.MIN_VALUE;
        this.sprites.clear();
        this.deathDissolve.clear();
        this.appear.animate(0.0F, 0.0F, 0L, Easing.EASE_OUT_EXPO);
        this.inner.animate(0.0F, 0.0F, 0L, Easing.EASE_IN_OUT_QUAD);
    }

    public TargetSpiralRenderer() {
        this.sprites = new ArrayList<>(60);
        this.renderer = WorldSpriteRenderer.smoothGhosts();
        this.deathDissolve = new TargetDeathFragments(true);
        this.dissolvedTargetId = Integer.MIN_VALUE;
    }

    private static boolean dead(LivingEntity entity) {
        return entity != null && (entity.isDeadOrDying() || entity.deathTime > 0 || entity.getHealth() <= 0.0F);
    }
}
