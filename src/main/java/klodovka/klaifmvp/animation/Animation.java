package klodovka.klaifmvp.animation;

import java.util.Objects;
import java.util.concurrent.TimeUnit;
import net.minecraft.util.Mth;

public final class Animation {

    private boolean reverse;

    private float fromValue;

    private Easing easing;

    private long durationMillis;

    private long startNanos;

    private float toValue;

    public void reset() {
        this.startNanos = System.nanoTime();
    }

    private float progress() {
        return this.durationMillis == 0L ? 1.0F : Mth.clamp((float) this.elapsedMillis() / (float) this.durationMillis, 0.0F, 1.0F);
    }

    public void setReverse(boolean reverse) {
        if (this.reverse != reverse) {
            long var2 = Math.min(this.elapsedMillis(), this.durationMillis);
            this.reverse = reverse;
            this.startNanos = System.nanoTime() - TimeUnit.MILLISECONDS.toNanos(this.durationMillis - var2);
        }
    }

    public void setDuration(long durationMillis) {
        if (durationMillis < 0L) {
            throw new IllegalArgumentException("Animation duration cannot be negative");
        } else {
            this.durationMillis = durationMillis;
        }
    }

    public void setEasing(Easing easing) {
        this.easing = Objects.requireNonNull(easing, "easing");
    }

    public Animation(long durationMillis, Easing easing) {
        this.setDuration(durationMillis);
        this.setEasing(easing);
        this.reset();
    }

    public float getValue() {
        float var1 = this.progress();
        if (this.reverse) {
            var1 = 1.0F - var1;
        }
        return Mth.lerp(this.easing.ease(var1), this.fromValue, this.toValue);
    }

    private long elapsedMillis() {
        return TimeUnit.NANOSECONDS.toMillis(Math.max(0L, System.nanoTime() - this.startNanos));
    }

    public void animate(float fromValue, float toValue, long durationMillis, Easing easing) {
        this.fromValue = fromValue;
        this.toValue = toValue;
        this.setDuration(durationMillis);
        this.setEasing(easing);
        this.reverse = false;
        this.reset();
    }

    public boolean isFinished() {
        return this.elapsedMillis() >= this.durationMillis;
    }

    public static enum Easing {

        LINEAR {

            @Override
            public float ease(float var1) {
                return var1;
            }
        }
        ,
        EASE_IN_QUAD {

            @Override
            public float ease(float var1) {
                return var1 * var1;
            }
        }
        ,
        EASE_OUT_QUAD {

            @Override
            public float ease(float var1) {
                return 1.0F - (1.0F - var1) * (1.0F - var1);
            }
        }
        ,
        EASE_OUT_CUBIC {

            @Override
            public float ease(float var1) {
                float var2 = 1.0F - var1;
                return 1.0F - var2 * var2 * var2;
            }
        }
        ,
        EASE_OUT_EXPO {

            @Override
            public float ease(float var1) {
                return var1 >= 1.0F ? 1.0F : 1.0F - (float) Math.pow(2.0, -10.0F * var1);
            }
        }
        ,
        EASE_IN_OUT_QUAD {

            @Override
            public float ease(float var1) {
                return var1 < 0.5F ? 2.0F * var1 * var1 : 1.0F - (float) Math.pow(-2.0F * var1 + 2.0F, 2.0) / 2.0F;
            }
        }
        ,
        EASE_OUT_BACK {

            @Override
            public float ease(float var1) {
                float var2 = 1.70158F;
                float var3 = var1 - 1.0F;
                return 1.0F + (var2 + 1.0F) * var3 * var3 * var3 + var2 * var3 * var3;
            }
        }
        ,
        EASE_OUT_BOUNCE {

            @Override
            public float ease(float var1) {
                float var2 = 7.5625F;
                float var3 = 2.75F;
                if (var1 < 1.0F / var3) {
                    return var2 * var1 * var1;
                } else if (var1 < 2.0F / var3) {
                    float var6;
                    return var2 * (var6 = var1 - 1.5F / var3) * var6 + 0.75F;
                } else {
                    float var4;
                    float var5;
                    return var1 < 2.5F / var3 ? var2 * (var4 = var1 - 2.25F / var3) * var4 + 0.9375F : var2 * (var5 = var1 - 2.625F / var3) * var5 + 0.984375F;
                }
            }
        }
        ;

        // $VF: synthetic field
        public abstract float ease(float var1);
    }
}
