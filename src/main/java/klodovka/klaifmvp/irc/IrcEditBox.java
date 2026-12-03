package klodovka.klaifmvp.irc;

import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

final class IrcEditBox extends EditBox {

    float opacity;

    private float scroll;

    float unit = 1.0F;

    String placeholder;

    // $VF: Removed empty exception range
    @Override
    public void extractWidgetRenderState(GuiGraphicsExtractor guiGraphicsExtractor, int var2, int var3, float var4) {
        String var5 = this.getValue();
        int cursorPosition = this.getCursorPosition();
        float var7 = this.measure(var5.substring(0, cursorPosition));
        float var8 = this.getWidth() - 2.0F * this.unit;
        this.scroll = Math.max(0.0F, Math.max(var7 - var8, Math.min(this.scroll, var7)));
        GuiRenderer.pushScissor(this.getX(), this.getY(), this.getWidth(), this.getHeight());
        try {
            float y = Fonts.sfPro(500).centeredTextY(this.getY() + this.getHeight() / 2.0F, 15.0F * this.unit);
            String highlighted = this.getHighlighted();
            if (!highlighted.isEmpty()) {
                int var11 = var5.startsWith(highlighted, cursorPosition) ? cursorPosition + highlighted.length() : cursorPosition - highlighted.length();
                float var12 = this.measure(var5.substring(0, Math.min(cursorPosition, var11)));
                float var13 = this.measure(var5.substring(0, Math.max(cursorPosition, var11)));
                GuiRenderer.rect(this.getX() + var12 - this.scroll, y, var13 - var12, 17.0F * this.unit)
                    .color(Colors.multiplyAlpha(1440327167, this.opacity))
                    .draw();
            }
            GuiRenderer.text(this.getX() - this.scroll, y, 15.0F * this.unit, IrcDisplayText.display(var5.isEmpty() ? this.placeholder : var5))
                .font(Fonts.sfPro(500))
                .color(Colors.multiplyAlpha(var5.isEmpty() ? -8948621 : -658699, this.opacity))
                .draw();
            if (this.isFocused() && System.currentTimeMillis() % 1000L < 500L) {
                GuiRenderer.rect(this.getX() + var7 - this.scroll, y, Math.max(0.5F, this.unit), 16.0F * this.unit)
                    .color(Colors.multiplyAlpha(-2513409, this.opacity))
                    .draw();
            }
        } finally {
            GuiRenderer.popScissor();
        }
    }

    @Override
    public void onClick(MouseButtonEvent mouseEvent, boolean var2) {
        this.moveCursorTo(this.cursorAt(mouseEvent.x()), false);
    }

    private float measure(String var1) {
        return Fonts.sfPro(500).measureWidth(IrcDisplayText.display(var1), 15.0F * this.unit, 0.0F);
    }

    IrcEditBox() {
        super(Minecraft.getInstance().font, 0, 0, 100, 24, Component.literal("IRC message"));
        this.opacity = 1.0F;
        this.placeholder = "Type the sms...";
        this.setBordered(false);
        this.setMaxLength(1000);
    }

    @Override
    protected void onDrag(MouseButtonEvent mouseEvent, double var2, double var4) {
        this.moveCursorTo(this.cursorAt(mouseEvent.x()), true);
    }

    private int cursorAt(double var1) {
        float var3 = (float) var1 - this.getX() + this.scroll;
        String var4 = this.getValue();
        int var5 = 0;
        while (var5 < var4.length()) {
            int var6 = var4.offsetByCodePoints(var5, 1);
            if (var3 < (this.measure(var4.substring(0, var5)) + this.measure(var4.substring(0, var6))) / 2.0F) {
                return var5;
            }
            var5 = var6;
        }
        return var4.length();
    }
}
