package klodovka.klaifmvp.hud;

import java.util.Locale;
import klodovka.klaifmvp.chat.NameProtection;
import klodovka.klaifmvp.combat.ServerTickClock;
import klodovka.klaifmvp.module.impl.visual.HUDModule;
import klodovka.klaifmvp.profile.UserProfile;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.GlowIconRenderer;
import klodovka.klaifmvp.render.font.FontWeight;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.IconFonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.resources.Identifier;

public final class WatermarkHud {

    private static final float USER_ICON_WIDTH = 19.0F;

    private static final String SERVER_GLYPH = "3";

    private static final Identifier LOGO_TEXTURE = Identifier.parse("daamky:textures/hud/logo.svg");

    private static final float PING_ICON_TOP = 11.5F;

    private static final float LOWER_TEXT_TO_DIVIDER_GAP = 18.0F;

    private static final float DEFAULT_X = 20.0F;

    private static final float LOWER_RIGHT_PADDING = 14.0F;

    private static final int PRIMARY_TEXT_COLOR = -1;

    private static final float FPS_ICON_HEIGHT = 19.0F;

    private static final float LOGO_HEIGHT = 15.0F;

    private static final float LOWER_ICON_LEFT = 13.0F;

    private static final float RIGHT_PADDING = 14.0F;

    private static final String USER_GLYPH = "i";

    private static final float SECTION_DIVIDER_TO_ICON_GAP = 13.0F;

    private static final String PING_GLYPH = "E";

    private static final float METRIC_TO_DIVIDER_GAP = 12.0F;

    private static final float TEXT_SIZE = 14.0F;

    private static final float LOWER_ICON_WIDTH = 15.0F;

    private static final float PING_ICON_HEIGHT = 19.0F;

    private static final float LOGO_LEFT = 13.0F;

    private static final float PANEL_RADIUS = 13.0F;

    private static final float LOWER_DIVIDER_TO_ICON_GAP = 13.0F;

    private static final float LOWER_ICON_TOP = 12.0F;

    private static final Identifier ICON_FONT = IconFonts.FILLED_FONT;

    private static final float FPS_ICON_WIDTH = 15.0F;

    private static final String FPS_GLYPH = "A";

    private static final float USER_ICON_HEIGHT = 19.0F;

    private static final float PANEL_HEIGHT = 42.0F;

    private static final float FPS_ICON_TOP = 11.5F;

    private static final float USER_ICON_TOP = 11.5F;

    private static final float LOWER_ICON_TO_TEXT_GAP = 8.0F;

    private static final float DEFAULT_Y = 20.0F;

    private static final float DIVIDER_TO_ICON_GAP = 8.0F;

    private static final float LOGO_WIDTH = 18.0F;

    private static final float LOWER_TOP = 53.0F;

    private static final float PANEL_BLUR = 33.0F;

    private static final float LOWER_ICON_HEIGHT = 19.0F;

    private static final float LOGO_TOP = 13.5F;

    private static final float TEXT_CENTER_Y = 21.0F;

    private static final float LOGO_TO_DIVIDER_GAP = 12.0F;

    private static final float ICON_TO_TEXT_GAP = 8.0F;

    private static final float USERNAME_TO_DIVIDER_GAP = 8.0F;

    private static final float PING_ICON_WIDTH = 15.0F;

    private static final float DIVIDER_WIDTH = 1.0F;

    private static final String TPS_GLYPH = "0";

    private static final int DIVIDER_COLOR = Colors.rgba(255, 255, 255, 5);

    private static void drawDivider(float var0, float y, float var2, float var3) {
        GuiRenderer.rect(var0 + var2 * var3, y, 1.0F * var3, 42.0F * var3).color(DIVIDER_COLOR).draw();
    }

    private static void drawMetric(float x, float y, float size, String var3, String var4, SdfFont sdfFont) {
        drawText(x, y, size, var3, -1, sdfFont);
        float var6 = sdfFont.measureWidth(var3, size, 0.0F);
        drawText(x + var6, y, size, var4, AccentColors.getAccent(), sdfFont);
    }

    private static ServerText splitServerAddress(String primary) {
        int var1 = primary.lastIndexOf(46);
        return var1 > 0 && 
            var1 != primary.length() - 1 ? new ServerText(primary.substring(0, var1), primary.substring(var1)) : new ServerText(primary, "");
    }

    private static void drawText(float x, float y, float size, String var3, int color, SdfFont sdfFont) {
        GuiRenderer.text(x, y, size, var3).font(sdfFont).style(FontWeight.REGULAR).color(color).draw();
    }

    private static void drawIcon(
        Identifier identifier, 
        String var1, 
        float var2, 
        float var3, 
        float var4, 
        float var5, 
        float var6, 
        float var7, 
        float var8) {
        GlowIconRenderer.drawFont(
            identifier, 
            var1, 
            var2 + var4 * var8, 
            var3 + var5 * var8, 
            var6, 
            var7, 
            var8, 
            15.0F, 
            AccentColors.getAccent());
    }

    private static void drawUserIcon(float var0, float var1, float var2, float var3) {
        drawIcon(ICON_FONT, "i", var0, var1, var2, 11.5F, 19.0F, 19.0F, var3);
    }

    private static int latency(Minecraft client) {
        if (client.getConnection() != null && client.player != null) {
            PlayerInfo playerInfo = client.getConnection().getPlayerInfo(client.player.getUUID());
            return playerInfo == null ? 0 : playerInfo.getLatency();
        } else {
            return 0;
        }
    }

    private static void drawLogo(float var0, float var1, float var2) {
        GlowIconRenderer.draw(
            LOGO_TEXTURE, 
            var0 + 13.0F * var2, 
            var1 + 13.5F * var2, 
            18.0F * var2, 
            15.0F * var2, 
            15.0F * var2, 
            AccentColors.getAccent());
    }

    public void render(Minecraft client, float var2) {
        float x = 20.0F * var2;
        float y = 20.0F * var2;
        SdfFont sdfFont = Fonts.sfPro(500);
        float size = 14.0F * var2;
        String var7 = NameProtection.protect(UserProfile.getInstance().username());
        String var8 = Integer.toString(client.getFps());
        String var9 = Integer.toString(latency(client));
        float var10 = sdfFont.measureWidth(var7, size, 0.0F) / var2;
        float var11 = (sdfFont.measureWidth(var8, size, 0.0F) + sdfFont.measureWidth("FPS", size, 0.0F)) / var2;
        float var12 = (sdfFont.measureWidth(var9, size, 0.0F) + sdfFont.measureWidth("MS", size, 0.0F)) / var2;
        float var13 = 43.0F;
        float var14 = var13 + 1.0F + 8.0F;
        float var15 = var14 + 19.0F + 8.0F;
        float var16 = var15 + var10 + 8.0F;
        float var17 = var16 + 1.0F + 13.0F;
        float var18 = var17 + 15.0F + 8.0F;
        float var19 = var18 + var11 + 12.0F;
        float var20 = var19 + 1.0F + 13.0F;
        float var21 = var20 + 15.0F + 8.0F;
        float var22 = var21 + var12 + 14.0F;
        HudBoundsRegistry.add("Watermark", x, y, var22 * var2, 42.0F * var2);
        GuiRenderer.rect(x, y, var22 * var2, 42.0F * var2)
            .color(HUDModule.panelColor())
            .radius(13.0F * var2)
            .blur(33.0F * var2)
            .blurTintScale(1.0F)
            .draw();
        drawLogo(x, y, var2);
        drawDivider(x, y, var13, var2);
        drawUserIcon(x, y, var14, var2);
        float y2 = sdfFont.centeredTextY(y + 21.0F * var2, size);
        drawText(x + var15 * var2, y2, size, var7, -1, sdfFont);
        drawDivider(x, y, var16, var2);
        drawIcon(ICON_FONT, "A", x, y, var17, 11.5F, 15.0F, 19.0F, var2);
        drawMetric(x + var18 * var2, y2, size, var8, "FPS", sdfFont);
        drawDivider(x, y, var19, var2);
        drawIcon(ICON_FONT, "E", x, y, var20, 11.5F, 15.0F, 19.0F, var2);
        drawMetric(x + var21 * var2, y2, size, var9, "MS", sdfFont);
        renderLowerPanel(client, x, y + 53.0F * var2, var2, sdfFont, size);
    }

    private static void drawServerAddress(float x, float y, float size, ServerText serverText, SdfFont sdfFont) {
        drawText(x, y, size, serverText.primary(), -1, sdfFont);
        float var5 = sdfFont.measureWidth(serverText.primary(), size, 0.0F);
        drawText(x + var5, y, size, serverText.suffix(), AccentColors.getAccent(), sdfFont);
    }

    private static void renderLowerPanel(Minecraft client, float x, float y, float var3, SdfFont sdfFont, float size) {
        String var6 = String.format(Locale.ROOT, "%.1f", ServerTickClock.INSTANCE.effectiveTps());
        String primary = serverAddress(client);
        float var8 = (sdfFont.measureWidth(var6, size, 0.0F) + sdfFont.measureWidth("TPS", size, 0.0F)) / var3;
        ServerText serverText = splitServerAddress(primary);
        float var10 = (sdfFont.measureWidth(serverText.primary(), size, 0.0F) + sdfFont.measureWidth(serverText.suffix(), size, 0.0F)) / var3;
        float var11 = 36.0F;
        float var12 = var11 + var8 + 18.0F;
        float var13 = var12 + 1.0F + 13.0F;
        float var14 = var13 + 15.0F + 8.0F;
        float var15 = var14 + var10 + 14.0F;
        GuiRenderer.rect(x, y, var15 * var3, 42.0F * var3)
            .color(HUDModule.panelColor())
            .radius(13.0F * var3)
            .blur(33.0F * var3)
            .blurTintScale(1.0F)
            .draw();
        drawIcon(ICON_FONT, "0", x, y, 13.0F, 12.0F, 15.0F, 19.0F, var3);
        float y2 = sdfFont.centeredTextY(y + 21.0F * var3, size);
        drawMetric(x + var11 * var3, y2, size, var6, "TPS", sdfFont);
        drawDivider(x, y, var12, var3);
        drawIcon(ICON_FONT, "3", x, y, var13, 12.0F, 15.0F, 19.0F, var3);
        drawServerAddress(x + var14 * var3, y2, size, serverText, sdfFont);
    }

    private static String serverAddress(Minecraft client) {
        return client.getCurrentServer() != null && 
            client.getCurrentServer().ip != null && 
            !client.getCurrentServer().ip.isBlank() ? client.getCurrentServer().ip.toLowerCase(Locale.ROOT) : "singleplayer";
    }

    record ServerText(String primary, String suffix) {
    }
}
