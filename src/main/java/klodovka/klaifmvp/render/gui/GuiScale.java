package klodovka.klaifmvp.render.gui;

public final class GuiScale {

    public static float toGuiPixels(float var0, double var1) {
        validateGuiScale(var1);
        return (float) (var0 / var1);
    }

    public static int toGuiPixels(int var0, double var1) {
        validateGuiScale(var1);
        if (var0 == 0) {
            return 0;
        } else {
            int var3 = (int) Math.round(var0 / var1);
            return var0 > 0 ? Math.max(1, var3) : Math.min(-1, var3);
        }
    }

    private static void validateGuiScale(double var0) {
        if (!Double.isFinite(var0) || var0 <= 0.0) {
            throw new IllegalArgumentException("GUI scale must be finite and positive");
        }
    }

    private GuiScale() {
    }
}
