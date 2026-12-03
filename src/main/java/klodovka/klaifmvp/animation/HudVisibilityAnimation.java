package klodovka.klaifmvp.animation;

public final class HudVisibilityAnimation {

    public static final HudVisibilityAnimation INSTANCE = new HudVisibilityAnimation();

    private long started;

    private boolean measured;

    private static final long DURATION = 220000000L;

    private boolean target;

    private float from;

    private float right;

    private float left;

    private float bottom;

    private float progress;

    private boolean enabled;

    private float bossOffset;

    public float offset(float var1, float var2, float var3, float var4, float var5) {
        if (this.enabled && 
            this.measured && 
            !(this.progress <= 0.0F) && 
            !(var3 <= 0.0F) && 
            !(var4 <= 0.0F) && 
            !(var1 >= this.right) && 
            !(var1 + var3 <= this.left) && 
            !(var2 >= this.bottom + 6.0F) && 
            !(var2 + var4 <= 0.0F)) {
            float var6 = (this.bottom + 6.0F) * this.progress;
            return Math.min(var6, Math.max(0.0F, var5 - var4 - 2.0F - var2));
        } else {
            return 0.0F;
        }
    }

    public void bossOffset(float bossOffset) {
        this.bossOffset = bossOffset;
    }

    public void reset() {
        this.enabled = this.target = this.measured = false;
        this.started = 0L;
        this.from = this.progress = this.bossOffset = 0.0F;
    }

    private void advance(long var1) {
        if (this.started != 0L) {
            float var3 = (float) Math.clamp((var1 - this.started) / 2.2E8, 0.0, 1.0);
            float var4 = 1.0F - (1.0F - var3) * (1.0F - var3) * (1.0F - var3);
            this.progress = this.from + ((this.target ? 1 : 0) - this.from) * var4;
            if (var3 >= 1.0F) {
                this.progress = this.target ? 1.0F : 0.0F;
            }
        }
    }

    public float bossOffset() {
        return this.bossOffset;
    }

    public float progress() {
        return this.progress;
    }

    public boolean enabled() {
        return this.enabled;
    }

    public void include(int left, int var2, int right, int bottom) {
        if (this.enabled && right > left && bottom > var2) {
            if (!this.measured) {
                this.left = left;
                this.right = right;
                this.bottom = bottom;
            } else {
                this.left = Math.min(this.left, (float) left);
                this.right = Math.max(this.right, (float) right);
                this.bottom = Math.max(this.bottom, (float) bottom);
            }
            this.measured = true;
        }
    }

    public void beginFrame(boolean var1, boolean target, long started) {
        if (!var1) {
            this.reset();
        } else {
            this.enabled = true;
            this.advance(started);
            if (this.target != target) {
                this.from = this.progress;
                this.target = target;
                this.started = started;
            }
            this.measured = false;
            this.bossOffset = 0.0F;
        }
    }

    public boolean visible() {
        return this.enabled && (this.target || this.progress > 0.001F);
    }
}
