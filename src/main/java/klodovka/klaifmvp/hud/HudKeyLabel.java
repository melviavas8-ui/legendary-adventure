package klodovka.klaifmvp.hud;

import klodovka.klaifmvp.i18n.Translations;
import klodovka.klaifmvp.render.font.FontWeight;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;

final class HudKeyLabel {

    private HudKeyLabel() {
    }

    static void draw(Minecraft client, float x, float var2, float var3, float var4, float var5) {
        if (client.gui.screen() instanceof ChatScreen && !(var3 <= 0.0F) && !(var4 <= 0.0F)) {
            String var6 = Translations.localized("Right-click to open settings", "ПКМ для открытия настроек");
            SdfFont sdfFont = Fonts.sfPro(500);
            float size = 13.0F * var5;
            GuiRenderer.text(x, sdfFont.centeredTextY(var2 + var4 + 12.0F * var5, size), size, var6)
                .font(sdfFont)
                .style(FontWeight.REGULAR)
                .color(Colors.rgba(255, 255, 255, 220))
                .draw();
        }
    }
}
