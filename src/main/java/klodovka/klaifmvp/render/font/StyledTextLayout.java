package klodovka.klaifmvp.render.font;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import klodovka.klaifmvp.autobuy.AuctionText;
import klodovka.klaifmvp.chat.NameProtection;
import klodovka.klaifmvp.render.font.SdfFont.Glyph;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import org.joml.Matrix3x2fStack;

public final class StyledTextLayout {

    private static final float SIZE = 10.0F;

    private final List<Run> runs;

    public final float height;

    private final float baselineOffset;

    public final float width;

    private static final float NATIVE_SCALE = 1.1111112F;

    private static Run msdfRun(String text, SdfFont sdfFont, Style style) {
        float top = Float.POSITIVE_INFINITY;
        float bottom = Float.NEGATIVE_INFINITY;
        int var5 = 0;
        while (var5 < text.length()) {
            int var6 = text.codePointAt(var5);
            var5 += Character.charCount(var6);
            Glyph glyph = sdfFont.glyph(var6);
            if (glyph != null && glyph.planeBounds() != null) {
                top = Math.min(top, -glyph.planeBounds().top() * 10.0F);
                bottom = Math.max(bottom, -glyph.planeBounds().bottom() * 10.0F);
            }
        }
        return new Run(text, sdfFont, null, color(style), sdfFont.measureWidth(text, 10.0F), top, bottom);
    }

    private static int color(Style style) {
        return style.getColor() == null ? -921103 : 0xFF000000 | style.getColor().getValue();
    }

    private static Run nativeRun(Minecraft client, String text2, Style style) {
        MutableComponent text = Component.literal(text2).withStyle(style);
        ScreenRectangle bounds = client.font.prepareText(text.getVisualOrderText(), 0.0F, 0.0F, color(style), false, false, 0).bounds();
        float var5 = bounds == null ? 0.0F : bounds.top();
        float var6 = bounds == null ? 8.0F : bounds.bottom();
        return new Run(
            text2, 
            null, 
            text, 
            color(style), 
            client.font.width(text) * 1.1111112F, 
            (var5 - 7.0F) * 1.1111112F, 
            (var6 - 7.0F) * 1.1111112F);
    }

    static Component styledName(Component text) {
        MutableComponent text2 = Component.empty();
        text.visit((style, var2) -> {
            String var3 = FontDescription.DEFAULT.equals(style.getFont()) ? AuctionText.foldFancyFont(var2) : var2;
            String var13 = var3.replace('\n', ' ').replace('\r', ' ');
            Style style2 = style;
            StringBuilder textBuilder = new StringBuilder();
            for (int index = 0; index < var13.length(); index++) {
                char var7 = var13.charAt(index);
                if (var7 == 167 && index + 1 < var13.length()) {
                    append(text2, textBuilder, style2);
                    char var8 = Character.toLowerCase(var13.charAt(++index));
                    int var9 = -1;
                    if (var8 == '#' && index + 6 < var13.length()) {
                        try {
                            var9 = Integer.parseInt(var13.substring(index + 1, index + 7), 16);
                            index += 6;
                        } catch (NumberFormatException failure) {
                        }
                    } else if (var8 == 'x') {
                        int var10 = index + 1;
                        StringBuilder textBuilder2;
                        for (textBuilder2 = new StringBuilder(6); textBuilder2.length() < 6 && 
                            var10 + 1 < var13.length() && 
                            var13.charAt(var10) == 167 && 
                            Character.digit(var13.charAt(var10 + 1), 16) >= 0; var10 += 2) {
                            textBuilder2.append(var13.charAt(var10 + 1));
                        }
                        if (textBuilder2.length() == 6) {
                            var9 = Integer.parseInt(textBuilder2.toString(), 16);
                            index = var10 - 1;
                        }
                    }
                    if (var9 >= 0) {
                        style2 = style.withColor(var9);
                    } else {
                        ChatFormatting byCode = ChatFormatting.getByCode(var8);
                        if (byCode == ChatFormatting.RESET) {
                            style2 = style;
                        } else if (byCode != null) {
                            TextColor textColor = TextColor.fromLegacyFormat(byCode);
                            style2 = textColor != null ? style.withColor(textColor) : style2.applyFormat(byCode);
                        }
                    }
                } else {
                    textBuilder.append(var7);
                }
            }
            append(text2, textBuilder, style2);
            return Optional.empty();
        }, Style.EMPTY);
        return text2;
    }

    private StyledTextLayout(List<Run> runs, float width, float height, float baselineOffset) {
        this.runs = List.copyOf(runs);
        this.width = width;
        this.height = height;
        this.baselineOffset = baselineOffset;
    }

    private static void append(MutableComponent text, StringBuilder textBuilder, Style style) {
        if (!textBuilder.isEmpty()) {
            text.append(Component.literal(textBuilder.toString()).withStyle(style));
            textBuilder.setLength(0);
        }
    }

    public void draw(Minecraft client, GuiGraphicsExtractor guiGraphicsExtractor, float var3, float y, int topLeftColor) {
        float x = var3 - (this.width + 6.0F) * 0.5F;
        GuiRenderer.rect(x, y, this.width + 6.0F, this.height).color(topLeftColor).draw();
        float x2 = x + 3.0F;
        float var8 = y + this.height * 0.5F + this.baselineOffset;
        for (Run run : this.runs) {
            if (run.font != null) {
                GuiRenderer.text(x2, var8 - run.font.ascender(10.0F), 10.0F, run.text).font(run.font).atlasOnly().color(run.color).draw();
            } else {
                GuiRenderer.flush();
                Matrix3x2fStack pose = guiGraphicsExtractor.pose();
                pose.pushMatrix();
                try {
                    pose.translate(x2, var8 - 7.777778F);
                    pose.scale(1.1111112F, 1.1111112F);
                    guiGraphicsExtractor.text(client.font, run.component, 0, 0, run.color, false);
                } finally {
                    pose.popMatrix();
                }
            }
            x2 += run.width;
        }
    }

    public static StyledTextLayout prepare(Minecraft client, Component text) {
        ArrayList<Run> runs = new ArrayList();
        styledName(NameProtection.protect(text)).visit((style, text2) -> {
            if (text2.isEmpty()) {
                return Optional.empty();
            } else {
                int var4x = style.isBold() ? 600 : 500;
                SdfFont fontForText = Fonts.getFontForText(text2, var4x);
                boolean var6 = !FontDescription.DEFAULT.equals(style.getFont());
                boolean var7x = style.isItalic() || style.isUnderlined() || style.isStrikethrough() || style.isObfuscated();
                if (var6 || var7x) {
                    runs.add(nativeRun(client, text2, style));
                } else if (fontForText.canRender(text2)) {
                    runs.add(msdfRun(text2, fontForText, style));
                } else {
                    StringBuilder textBuilder = new StringBuilder();
                    SdfFont sdfFont = null;
                    int var10 = 0;
                    while (var10 < text2.length()) {
                        int var11 = text2.codePointAt(var10);
                        var10 += Character.charCount(var11);
                        String var12 = new String(Character.toChars(var11));
                        SdfFont sdfFont2 = fontForText.canRender(var12) ? fontForText : Fonts.getFontForText(var12, var4x);
                        if (!sdfFont2.canRender(var12)) {
                            sdfFont2 = null;
                        }
                        if (!textBuilder.isEmpty() && sdfFont != sdfFont2) {
                            runs.add(sdfFont == null ? nativeRun(client, textBuilder.toString(), style) : msdfRun(textBuilder.toString(), sdfFont, style));
                            textBuilder.setLength(0);
                        }
                        sdfFont = sdfFont2;
                        textBuilder.append(var12);
                    }
                    if (!textBuilder.isEmpty()) {
                        runs.add(sdfFont == null ? nativeRun(client, textBuilder.toString(), style) : msdfRun(textBuilder.toString(), sdfFont, style));
                    }
                }
                return Optional.empty();
            }
        }, Style.EMPTY);
        float width = 0.0F;
        float var4 = Float.POSITIVE_INFINITY;
        float var5 = Float.NEGATIVE_INFINITY;
        for (Run run : runs) {
            width += run.width;
            var4 = Math.min(var4, run.top);
            var5 = Math.max(var5, run.bottom);
        }
        if (!Float.isFinite(var4) || !Float.isFinite(var5)) {
            var4 = -7.0F;
            var5 = 1.0F;
        }
        return new StyledTextLayout(runs, width, Math.max(10.0F, var5 - var4) + 4.0F, -(var4 + var5) * 0.5F);
    }

    record Run(String text, SdfFont font, Component component, int color, float width, float top, float bottom) {
    }
}
