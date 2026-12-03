package klodovka.klaifmvp.animation;

public final class AuctionScreenAnimation {

    private float window;

    private boolean closing;

    private float contentAge;

    private float content = 1.0F;

    private static float ease(float var0) {
        return var0 * var0 * (3.0F - 2.0F * var0);
    }

    public boolean closing() {
        return this.closing;
    }

    public boolean finished() {
        return this.closing && this.window == 0.0F;
    }

    public float window() {
        return ease(this.window);
    }

    public float row(int var1) {
        float var2 = Math.min(var1, 6) * 0.025F;
        return ease(Math.clamp((this.contentAge - var2) / 0.22F, 0.0F, 1.0F));
    }

    public boolean advance(float var1, boolean var2) {
        float var3 = Math.max(0.0F, var1);
        this.window = Math.clamp(this.window + var3 / (this.closing ? -0.18F : 0.28F), 0.0F, 1.0F);
        if (this.closing) {
            return false;
        } else {
            if (var2) {
                this.content = Math.max(0.0F, this.content - var3 / 0.1F);
                if (this.content == 0.0F) {
                    this.contentAge = 0.0F;
                    return true;
                }
            } else {
                this.content = Math.min(1.0F, this.content + var3 / 0.22F);
                this.contentAge += var3;
            }
            return false;
        }
    }

    public void close() {
        this.closing = true;
    }

    public float content() {
        return ease(this.content);
    }
}
