package klodovka.klaifmvp.render;

import klodovka.klaifmvp.render.font.SdfTextRenderer;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import net.minecraft.resources.Identifier;

public final class GlowIconRenderer {

    private GlowIconRenderer() {
    }

    public static void draw(Identifier identifier, float x, float y, float width, float height, float var5, int color) {
        drawSoftGlow(x, y, width, height, var5, color);
        GuiRenderer.texture(x, y, width, height, identifier).color(color).draw();
    }

    private static void drawSoftGlow(float var0, float var1, float var2, float var3, float var4, int var5) {
        float width = Math.max(1.5F, var2 * 0.28F);
        float height = Math.max(1.5F, var3 * 0.28F);
        float var8 = var0 + var2 * 0.5F;
        float var9 = var1 + var3 * 0.5F;
        GuiRenderer.rect(var8 - width * 0.5F, var9 - height * 0.5F, width, height)
            .radius(Math.min(width, height) * 0.5F)
            .color(0)
            .shadow(withAlpha(var5, 0.27F), Math.max(2.0F, var4 * 1.25F))
            .draw();
    }

    private static int withAlpha(int var0, float var1) {
        int var2 = Math.max(0, Math.min(255, Math.round((var0 >>> 24 & 0xFF) * var1)));
        return var0 & 16777215 | var2 << 24;
    }

    public static void drawFont(
        Identifier identifier, 
        String var1, 
        float var2, 
        float var3, 
        float var4, 
        float var5, 
        float var6, 
        float var7, 
        int color) {
        drawSoftGlow(var2, var3, var4 * var6, var5 * var6, var7 * var6, color);
        SdfTextRenderer.draw(identifier, var1, var2, var3, var4, var5, var6, color);
    }
}
