package klodovka.klaifmvp.hud;

import java.util.Locale;
import klodovka.klaifmvp.module.impl.visual.HUDModule;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.GlowIconRenderer;
import klodovka.klaifmvp.render.font.FontWeight;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.IconFonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;

public final class CoordinatesHud {

    private static final float TEXT_SIZE = 14.0F;

    private static final float ICON_TO_TEXT_GAP = 7.0F;

    private static final float BLUR = 33.0F;

    private static final Identifier ICON_FONT = IconFonts.FILLED_FONT;

    private static final float FIRST_DIVIDER_LEFT = 42.0F;

    private static final float RADIUS = 13.0F;

    private static final float HEIGHT = 42.0F;

    private static final float ICON_WIDTH = 15.0F;

    private static final float ICON_TOP = 11.5F;

    private static final float COORDINATES_TO_DIVIDER_GAP = 14.0F;

    private static final float BOTTOM_OFFSET = 38.0F;

    private static final float RIGHT_PADDING = 12.0F;

    private static final float INFO_ICON_LEFT = 13.0F;

    private static final String BPS_GLYPH = "l";

    private static final float COORDINATES_TEXT_LEFT = 82.0F;

    private static final float DIVIDER_WIDTH = 1.0F;

    private static final int TEXT_COLOR = -1;

    private static final int DIVIDER_COLOR = Colors.rgba(255, 255, 255, 5);

    private static final float ICON_HEIGHT = 19.0F;

    private static final String INFO_GLYPH = "g";

    private static final float COORDINATES_ICON_LEFT = 59.0F;

    private static final float DEFAULT_X = 17.0F;

    private static final String COORDINATES_GLYPH = "f";

    private static final float DIVIDER_TO_ICON_GAP = 13.0F;

    private static void drawIcon(String var0, float var1, float var2, float var3, float var4) {
        GlowIconRenderer.drawFont(
            ICON_FONT, 
            var0, 
            var1 + var3 * var4, 
            var2 + 11.5F * var4, 
            15.0F, 
            19.0F, 
            var4, 
            15.0F, 
            AccentColors.getAccent());
    }

    private static void drawCoordinates(float x, float y, float size, SdfFont sdfFont, String var4, String var5, String var6) {
        float x2 = drawPart(x, y, size, sdfFont, "x", AccentColors.getAccent());
        x2 = drawPart(x2, y, size, sdfFont, var4 + ", ", -1);
        x2 = drawPart(x2, y, size, sdfFont, "y", AccentColors.getAccent());
        x2 = drawPart(x2, y, size, sdfFont, var5 + ", ", -1);
        x2 = drawPart(x2, y, size, sdfFont, "z", AccentColors.getAccent());
        drawPart(x2, y, size, sdfFont, var6, -1);
    }

    private static float drawPart(float x, float y, float size, SdfFont sdfFont, String var4, int color) {
        GuiRenderer.text(x, y, size, var4).font(sdfFont).style(FontWeight.MEDIUM).color(color).draw();
        return x + sdfFont.measureWidth(var4, size, 0.0F);
    }

    private static void drawMetric(float x, float y, float size, SdfFont sdfFont, String var4, String var5) {
        float x2 = drawPart(x, y, size, sdfFont, var4, -1);
        drawPart(x2, y, size, sdfFont, var5, AccentColors.getAccent());
    }

    private static double blocksPerSecond(LocalPlayer player) {
        double var1 = player.getX() - player.xOld;
        double var3 = player.getZ() - player.zOld;
        return Math.sqrt(var1 * var1 + var3 * var3) * 20.0;
    }

    private static float coordinatesWidth(SdfFont sdfFont, float var1, String var2, String var3, String var4) {
        return sdfFont.measureWidth("x", var1, 0.0F) + sdfFont.measureWidth(var2 + ", ", var1, 0.0F) + sdfFont.measureWidth("y", var1, 0.0F) + sdfFont.measureWidth(var3 + ", ", var1, 0.0F) + sdfFont.measureWidth("z", var1, 0.0F) + sdfFont.measureWidth(var4, var1, 0.0F);
    }

    public void render(Minecraft client, float var2) {
        LocalPlayer player = client.player;
        if (player != null) {
            SdfFont sdfFont = Fonts.sfPro(500);
            float size = 14.0F * var2;
            String var6 = Integer.toString(player.getBlockX());
            String var7 = Integer.toString(player.getBlockY());
            String var8 = Integer.toString(player.getBlockZ());
            String var9 = String.format(Locale.ROOT, "%.1f", blocksPerSecond(player));
            float var10 = coordinatesWidth(sdfFont, size, var6, var7, var8) / var2;
            float var11 = (sdfFont.measureWidth(var9, size, 0.0F) + sdfFont.measureWidth("BPS", size, 0.0F)) / var2;
            float var12 = 82.0F + var10 + 14.0F;
            float var13 = var12 + 1.0F + 13.0F;
            float var14 = var13 + 15.0F + 7.0F;
            float var15 = var14 + var11 + 12.0F;
            float height = 42.0F * var2;
            float x = 17.0F * var2;
            float y = client.getWindow().getGuiScaledHeight() - 80.0F * var2;
            HudBoundsRegistry.add("Information", x, y, var15 * var2, height);
            GuiRenderer.rect(x, y, var15 * var2, height)
                .color(HUDModule.panelColor())
                .radius(13.0F * var2)
                .blur(33.0F * var2)
                .blurTintScale(1.0F)
                .draw();
            drawIcon("g", x, y, 13.0F, var2);
            drawDivider(x, y, 42.0F, var2);
            drawIcon("f", x, y, 59.0F, var2);
            float y2 = sdfFont.centeredTextY(y + 21.0F * var2, size);
            drawCoordinates(x + 82.0F * var2, y2, size, sdfFont, var6, var7, var8);
            drawDivider(x, y, var12, var2);
            drawIcon("l", x, y, var13, var2);
            drawMetric(x + var14 * var2, y2, size, sdfFont, var9, "BPS");
        }
    }

    private static void drawDivider(float var0, float y, float var2, float var3) {
        GuiRenderer.rect(var0 + var2 * var3, y, 1.0F * var3, 42.0F * var3).color(DIVIDER_COLOR).draw();
    }
}
