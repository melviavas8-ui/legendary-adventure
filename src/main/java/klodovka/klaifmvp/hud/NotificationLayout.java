package klodovka.klaifmvp.hud;

final class NotificationLayout {

    static final float ROW_HEIGHT = 34.0F;

    static final float PADDING = 4.0F;

    static float openingScale(float var0) {
        return 0.85F + 0.15F * Math.clamp(var0, 0.0F, 1.0F);
    }

    static int rowAt(Bounds bounds, float var1, float var2, float var3, int var4) {
        if (!(var1 <= 0.0F) && bounds.contains(var2, var3)) {
            float var5 = (var3 - bounds.y()) / var1 - 4.0F;
            return !(var5 < 0.0F) && !(var5 >= 34.0F * var4) ? (int) (var5 / 34.0F) : -1;
        } else {
            return -1;
        }
    }

    private NotificationLayout() {
    }

    static Bounds anchored(Bounds bounds, float width, float height, float var3, float var4, float var5) {
        float x = Math.clamp(bounds.x() + bounds.width(), var5, Math.max(var5, var3 - width - var5));
        float y = Math.clamp(bounds.y() + bounds.height(), var5, Math.max(var5, var4 - height - var5));
        return new Bounds(x, y, width, height);
    }

    record Bounds(float x, float y, float width, float height) {

        boolean contains(float var1, float var2) {
            return var1 >= this.x && var1 <= this.x + this.width && var2 >= this.y && var2 <= this.y + this.height;
        }
    }
}
