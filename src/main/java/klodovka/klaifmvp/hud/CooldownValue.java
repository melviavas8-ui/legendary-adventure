package klodovka.klaifmvp.hud;

record CooldownValue(float remainingTicks, float fraction) {

    int seconds() {
        return (int) Math.ceil(this.remainingTicks / 20.0);
    }

    static CooldownValue at(int var0, int var1, int var2, float var3) {
        float var4 = Math.max(0, var1 - var0);
        float remainingTicks = Math.clamp(var1 - var2 - Math.clamp(var3, 0.0F, 1.0F), 0.0F, var4);
        return new CooldownValue(remainingTicks, var4 > 0.0F ? remainingTicks / var4 : 0.0F);
    }
}
