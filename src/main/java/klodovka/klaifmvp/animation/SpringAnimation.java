package klodovka.klaifmvp.animation;

public final class SpringAnimation {

    private float velocity;

    private float value;

    public SpringAnimation(float value) {
        this.value = value;
    }

    public float step(float var1, float var2) {
        float var3 = Math.clamp(var2, 0.0F, 0.1F);
        float var4 = 17.0F;
        float var5 = this.value - var1;
        float var6 = (float) Math.exp(-var4 * var3);
        float var7 = (this.velocity + var4 * var5) * var3;
        this.value = var1 + (var5 + var7) * var6;
        this.velocity = (this.velocity - var4 * var7) * var6;
        return this.value;
    }
}
