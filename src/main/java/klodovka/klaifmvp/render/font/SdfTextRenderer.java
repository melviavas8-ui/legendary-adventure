package klodovka.klaifmvp.render.font;

import klodovka.klaifmvp.render.font.SdfFont.Bounds;
import klodovka.klaifmvp.render.font.SdfFont.Glyph;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.render.gui.GuiRenderer.TextBuilder;
import net.minecraft.resources.Identifier;

public final class SdfTextRenderer {

    public static void drawSdfOnly(
        Identifier identifier, 
        String var1, 
        float var2, 
        float var3, 
        float var4, 
        float var5, 
        float var6, 
        int color) {
        draw(identifier, var1, var2, var3, var4, var5, var6, color, true);
    }

    public static void draw(Identifier identifier, String var1, float var2, float var3, float var4, float var5, float var6, int color) {
        draw(identifier, var1, var2, var3, var4, var5, var6, color, false);
    }

    private SdfTextRenderer() {
    }

    private static void draw(
        Identifier identifier, 
        String var1, 
        float var2, 
        float var3, 
        float var4, 
        float var5, 
        float var6, 
        int color, 
        boolean var8) {
        if (var1 != null && !var1.isEmpty() && !(var6 <= 0.0F)) {
            SdfFont sdfFont = SdfFont.load(identifier);
            Glyph glyph = sdfFont.glyph(var1.codePointAt(0));
            if (glyph != null && glyph.planeBounds() != null) {
                Bounds bounds = glyph.planeBounds();
                float var12 = bounds.right() - bounds.left();
                float var13 = bounds.top() - bounds.bottom();
                if (!(var12 <= 0.0F) && !(var13 <= 0.0F)) {
                    float var14 = var4 * var6;
                    float var15 = var5 * var6;
                    float size = Math.min(var14 / var12, var15 / var13);
                    float var17 = var12 * size;
                    float var18 = var13 * size;
                    float x = var2 + (var14 - var17) * 0.5F - bounds.left() * size;
                    float var20 = var3 + (var15 - var18) * 0.5F;
                    float y = var20 - sdfFont.ascender(size) + bounds.top() * size;
                    TextBuilder textBuilder = GuiRenderer.text(x, y, size, var1).font(sdfFont).color(color);
                    if (var8) {
                        textBuilder.sdfOnly();
                    }
                    textBuilder.draw();
                }
            }
        }
    }
}
