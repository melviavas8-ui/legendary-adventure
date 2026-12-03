package klodovka.klaifmvp.hud;

final class HudVerticalAnchor {

    static float top(int var0, int var1, float var2) {
        if (var0 <= 0) {
            return 12.0F;
        } else {
            int var3 = Math.min(var0, Math.max(1, (int) Math.ceil((var1 / 3 - 12) / 19.0)));
            float var4 = 17 + (var3 - 1) * 19;
            return Math.max(12.0F, (var4 + 6.0F) / var2);
        }
    }

    private HudVerticalAnchor() {
    }
}
