package klodovka.klaifmvp.irc;

import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.GlowIconRenderer;
import klodovka.klaifmvp.render.RenderContext;
import klodovka.klaifmvp.render.font.FontWeight;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.IconFonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class IrcButton extends Button {

    private static final float ICON_TOP = 9.0F;

    private static final float ICON_H = 19.0F;

    private final long openedAt = System.nanoTime();

    private static final float RIGHT_PADDING = 15.0F;

    private static final float ICON_LEFT = 13.0F;

    private static final float RADIUS = 15.0F;

    private static final float BLUR = 75.0F;

    private static final Identifier ICON_FONT = IconFonts.FILLED_FONT;

    private static final int PANEL_COLOR = Colors.rgba(29, 27, 27, 217);

    private static final float TEXT_LEFT = 53.0F;

    private static final int DIVIDER_COLOR = Colors.rgba(255, 255, 255, 5);

    private static final float SCALE = 0.8F;

    private static final int TEXT_COLOR = -1;

    private static final float ICON_W = 15.0F;

    private float hover;

    private final int restingY;

    private static final float TEXT_SIZE = 15.0F;

    private long lastFrame;

    private static final float DIVIDER_LEFT = 43.0F;

    private static final float HEIGHT = 37.0F;

    @Override
    protected void extractContents(GuiGraphicsExtractor guiGraphicsExtractor, int var2, int var3, float var4) {
        long lastFrame = System.nanoTime();
        float var7 = this.lastFrame == 0L ? 0.016666668F : Math.min(0.05F, (float) (lastFrame - this.lastFrame) / 1.0E9F);
        this.lastFrame = lastFrame;
        this.hover = this.hover + ((this.isHoveredOrFocused() ? 1 : 0) - this.hover) * (1.0F - (float) Math.exp(-16.0F * var7));
        float var8 = Math.clamp((float) (lastFrame - this.openedAt) / 2.8E8F, 0.0F, 1.0F);
        float var9 = 1.0F - (float) Math.pow(1.0F - var8, 3.0);
        this.setY(this.restingY + Math.round((1.0F - var9) * 10.0F));
        Minecraft client = Minecraft.getInstance();
        RenderContext.enter2D(client.gui, guiGraphicsExtractor, client.getDeltaTracker());
        try {
            GuiRenderer.beginFrame();
            SdfFont sdfFont = Fonts.sfPro(500);
            float var12 = 0.8F;
            float var13 = sdfFont.measureWidth("IRC", 15.0F * var12, 0.0F);
            float width = 53.0F * var12 + var13 + 15.0F * var12;
            float height = 37.0F * var12;
            this.width = Math.round(width);
            this.height = Math.round(height);
            float x = this.getX();
            float y = this.getY();
            GuiRenderer.rect(x, y, width, height)
                .color(Colors.multiplyAlpha(PANEL_COLOR, var9))
                .radius(15.0F * var12)
                .blur(75.0F * var12, var9)
                .blurTintScale(1.0F)
                .draw();
            if (this.hover > 0.01F) {
                GuiRenderer.rect(x, y, width, height)
                    .color(0)
                    .radius(15.0F * var12)
                    .border(0.6F, Colors.multiplyAlpha(Colors.lerp(16777215, AccentColors.getAccent(), this.hover), var9))
                    .draw();
            }
            GlowIconRenderer.drawFont(
                ICON_FONT, 
                "3", 
                x + 13.0F * var12, 
                y + 9.0F * var12, 
                15.0F, 
                19.0F, 
                var12, 
                15.0F * var12, 
                Colors.multiplyAlpha(AccentColors.getAccent(), var9));
            GuiRenderer.rect(x + 43.0F * var12, y, 1.0F, height).color(Colors.multiplyAlpha(DIVIDER_COLOR, var9)).draw();
            float size = 15.0F * var12;
            GuiRenderer.text(x + 53.0F * var12, sdfFont.centeredTextY(y + height * 0.5F, size), size, "IRC")
                .font(sdfFont)
                .style(FontWeight.MEDIUM)
                .color(Colors.multiplyAlpha(-1, var9))
                .draw();
            GuiRenderer.flush();
        } finally {
            RenderContext.exit2D();
        }
    }

    public IrcButton(int var1, int restingY, Runnable runnable) {
        super(var1, restingY, Math.round(70.4F), Math.round(29.6F), Component.literal("IRC"), button -> runnable.run(), DEFAULT_NARRATION);
        this.restingY = restingY;
    }
}
