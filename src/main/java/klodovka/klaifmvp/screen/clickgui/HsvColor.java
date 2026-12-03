package klodovka.klaifmvp.screen.clickgui;

import java.awt.Color;
import java.util.Locale;
import klodovka.klaifmvp.util.Colors;

public final class HsvColor {

    public float opacity = 1.0F;

    public float hue;

    public float saturation;

    public float brightness;

    public String hex() {
        return this.opacity >= 1.0F ? String.format(Locale.ROOT, "#%06X", this.rgb() & 16777215) : Colors.toHex(this.argb());
    }

    public static float clamp(float var0) {
        return Math.max(0.0F, Math.min(1.0F, var0));
    }

    public int argb() {
        return this.rgb() & 16777215 | Math.round(clamp(this.opacity) * 255.0F) << 24;
    }

    public HsvColor(int var1) {
        this.set(var1);
    }

    public void set(int var1) {
        this.opacity = (var1 >>> 24) / 255.0F;
        float[] values = Color.RGBtoHSB(var1 >> 16 & 0xFF, var1 >> 8 & 0xFF, var1 & 0xFF, null);
        if (values[1] > 0.0F && values[2] > 0.0F) {
            this.hue = values[0];
        }
        this.saturation = values[1];
        this.brightness = values[2];
    }

    public static Integer parse(String var0) {
        if (var0 == null) {
            return null;
        } else {
            String var1 = var0.trim().replaceFirst("^#", "");
            return var1.matches("(?:[0-9a-fA-F]{3}|[0-9a-fA-F]{4}|[0-9a-fA-F]{6}|[0-9a-fA-F]{8})") ? Colors.parse(var1) : null;
        }
    }

    public int rgb() {
        return Color.HSBtoRGB(clamp(this.hue), clamp(this.saturation), clamp(this.brightness));
    }
}
