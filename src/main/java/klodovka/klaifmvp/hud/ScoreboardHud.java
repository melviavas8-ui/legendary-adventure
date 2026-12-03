package klodovka.klaifmvp.hud;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import klodovka.klaifmvp.config.MenuConfig;
import klodovka.klaifmvp.hud.ScoreboardLines.Line;
import klodovka.klaifmvp.module.impl.visual.HUDModule;
import klodovka.klaifmvp.render.HudBounds;
import klodovka.klaifmvp.render.RenderContext;
import klodovka.klaifmvp.render.font.FontWeight;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.util.Colors;
import klodovka.klaifmvp.util.math.InterpolationMath;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.scores.Objective;
import org.joml.Matrix3x2fStack;

public final class ScoreboardHud {

    private static final float TITLE_HEIGHT = 24.0F;

    private float dragOffsetY;

    private static final long OBJECTIVE_TTL_NANOS = 250000000L;

    private static final float TITLE_SIZE = 14.0F;

    private static final float BLUR = 33.0F;

    private float height;

    private static final int DIVIDER_COLOR = Colors.rgba(255, 255, 255, 5);

    private float width;

    private static final float VANILLA_PER_SIZE = 0.13333334F;

    private boolean initialized;

    private static final float BASE_SCALE = 1.3F;

    private boolean dragging;

    private float x;

    private static final float TEXT_SIZE = 12.5F;

    private static final float DEFAULT_Y_FRACTION = 0.5F;

    private static final float PAD_X = 16.0F;

    private static volatile Objective objective;

    private static final float MIN_WIDTH = 165.0F;

    private static final float PAD_Y = 7.0F;

    private float y;

    private static final float ROW_HEIGHT = 16.0F;

    private static final float DEFAULT_X_FRACTION = 1.0F;

    private float dragOffsetX;

    private static final float RADIUS = 12.0F;

    private static volatile long objectiveNanos;

    private static float vanillaScale(float var0) {
        float var1 = guiScale();
        return Math.max(1.0F, (float) Math.round(var0 * 0.13333334F * var1)) / var1;
    }

    public void dragTo(Minecraft client, float var2, float var3) {
        if (this.dragging) {
            this.x = var2 - this.dragOffsetX;
            this.y = var3 - this.dragOffsetY;
            this.clamp(client);
        }
    }

    public static void offer(Objective objective2) {
        objective = objective2;
        objectiveNanos = System.nanoTime();
    }

    private void clamp(Minecraft client) {
        this.x = InterpolationMath.clamp(this.x, 0.0F, Math.max(0.0F, client.getWindow().getGuiScaledWidth() - this.width));
        this.y = InterpolationMath.clamp(this.y, 0.0F, Math.max(0.0F, client.getWindow().getGuiScaledHeight() - this.height));
    }

    public void resetPosition() {
        this.dragging = false;
        this.initialized = false;
    }

    private static float snap(float var0) {
        float var1 = guiScale();
        return Math.round(var0 * var1) / var1;
    }

    private static List<Run> runs(Component text, SdfFont sdfFont) {
        ArrayList<Run> runs = new ArrayList();
        text.visit((style, var3) -> {
            StringBuilder textBuilder = new StringBuilder();
            Boolean vanilla = null;
            Style style2 = style;
            Style style3 = style;
            int var8 = 0;
            while (var8 < var3.length()) {
                if (var3.charAt(var8) == 167 && var8 + 1 < var3.length()) {
                    ChatFormatting byCode = ChatFormatting.getByCode(var3.charAt(var8 + 1));
                    var8 += 2;
                    style3 = byCode == null ? style3 : (byCode == ChatFormatting.RESET ? style : style3.applyLegacyFormat(byCode));
                } else {
                    int var9 = var3.codePointAt(var8);
                    var8 += Character.charCount(var9);
                    boolean serverGlyph = isServerGlyph(var9, style3, sdfFont);
                    if (vanilla != null && (vanilla != serverGlyph || !style2.equals(style3))) {
                        runs.add(new Run(textBuilder.toString(), style2, vanilla));
                        textBuilder.setLength(0);
                    }
                    vanilla = serverGlyph;
                    style2 = style3;
                    textBuilder.appendCodePoint(var9);
                }
            }
            if (vanilla != null) {
                runs.add(new Run(textBuilder.toString(), style2, vanilla));
            }
            return Optional.empty();
        }, Style.EMPTY);
        return runs;
    }

    public void stopDrag(Minecraft client) {
        if (this.dragging) {
            this.dragging = false;
            float var2 = Math.max(1.0F, client.getWindow().getGuiScaledWidth() - this.width);
            float var3 = Math.max(1.0F, client.getWindow().getGuiScaledHeight() - this.height);
            MenuConfig.save(json -> {
                json.addProperty("hud.scoreboard.x", InterpolationMath.clamp01(this.x / var2));
                json.addProperty("hud.scoreboard.y", InterpolationMath.clamp01(this.y / var3));
            });
        }
    }

    private static int trailingSpaces(String var0) {
        int var1 = 0;
        while (var1 < var0.length() && var0.charAt(var0.length() - 1 - var1) == ' ') {
            var1++;
        }
        return var1;
    }

    private static float runWidth(Run run, SdfFont sdfFont, Font font, float var3) {
        if (run.vanilla()) {
            return font.width(Component.literal(run.text()).withStyle(run.style())) * vanillaScale(var3);
        } else {
            String var4 = run.text();
            int var5 = leadingSpaces(var4);
            if (var5 == var4.length()) {
                return var5 * spaceWidth(sdfFont, var3);
            } else {
                int var6 = trailingSpaces(var4);
                String var7 = var4.substring(var5, var4.length() - var6);
                return drawFont(var7, sdfFont)
                    .measureWidth(var7, var3, letterSpacing(run, var3)) + (var5 + var6) * spaceWidth(sdfFont, var3);
            }
        }
    }

    private static int leadingSpaces(String var0) {
        int var1 = 0;
        while (var1 < var0.length() && var0.charAt(var1) == ' ') {
            var1++;
        }
        return var1;
    }

    private static float spaceWidth(SdfFont sdfFont, float var1) {
        float var2 = sdfFont.measureWidth("a a", var1) - sdfFont.measureWidth("aa", var1);
        return var2 > 0.0F ? var2 : var1 * 0.28F;
    }

    public boolean isDragging() {
        return this.dragging;
    }

    private static float guiScale() {
        return Math.max(1.0F, (float) Minecraft.getInstance().getWindow().getGuiScale());
    }

    public void render(Minecraft client, float var2) {
        float height = var2 * 1.3F;
        GuiGraphicsExtractor guiGraphicsExtractor = RenderContext.currentGuiGraphicsExtractor();
        Objective objective2 = objective;
        if (client.player != null && 
            guiGraphicsExtractor != null && 
            objective2 != null && 
            System.nanoTime() - objectiveNanos <= 250000000L) {
            Font font = client.font;
            SdfFont sdfFont = Fonts.googleSans(500);
            List<Line> lines = ScoreboardLines.collect(objective2, font);
            Component text = ScoreboardLines.displayText(objective2.getDisplayName());
            float size = 12.5F * height;
            float size2 = 14.0F * height;
            var runs2 = runs(text, sdfFont);
            float var12 = measure(runs2, sdfFont, font, size2);
            float var13 = Math.max(165.0F * height, var12);
            ArrayList<List<Run>> runsList = new ArrayList(lines.size());
            for (Line line : lines) {
                var runs3 = runs(line.name(), sdfFont);
                runsList.add(runs3);
                var13 = Math.max(var13, measure(runs3, sdfFont, font, size));
            }
            this.width = var13 + 32.0F * height;
            this.height = (38.0F + lines.size() * 16.0F) * height;
            this.initialize(client);
            this.clamp(client);
            HudBoundsRegistry.add("Scoreboard", this.x, this.y, this.width, this.height);
            HudBounds.setScoreboard(this.x, this.y, this.x + this.width, this.y + this.height);
            GuiRenderer.rect(this.x, this.y, this.width, this.height)
                .color(HUDModule.panelColor())
                .radius(12.0F * height)
                .blur(33.0F * height, 1.0F)
                .blurTintScale(1.0F)
                .draw();
            GuiRenderer.rect(this.x, this.y + 23.0F * height, this.width, height).color(DIVIDER_COLOR).draw();
            GuiRenderer.flush();
            float var27 = this.x + 16.0F * height;
            drawRuns(guiGraphicsExtractor, runs2, sdfFont, font, var27 + (var13 - var12) * 0.5F, this.y + 11.5F * height, size2);
            float var28 = this.y + 31.0F * height;
            for (int index = 0; index < lines.size(); index++) {
                float var18 = var28 + (index + 0.5F) * 16.0F * height;
                List list = (List) runsList.get(index);
                if (((Line) lines.get(index)).footer()) {
                    float var20 = measure(list, sdfFont, font, size);
                    drawRuns(guiGraphicsExtractor, list, sdfFont, font, var27 + (var13 - var20) * 0.5F, var18, size);
                } else if (list.size() > 1 && ((Run) list.get(0)).vanilla() && !((Run) list.get(0)).text().isBlank()) {
                    Run run = (Run) list.get(0);
                    float var21 = runWidth(run, sdfFont, font, size);
                    float var22 = Math.max(0.0F, var21 - vanillaScale(size));
                    Run run2 = (Run) list.get(1);
                    float var24 = var27 + var21 + (run2.vanilla() ? 0.0F : leadingSpaces(run2.text()) * spaceWidth(sdfFont, size));
                    float var25 = (this.x + var24) * 0.5F - var22 * 0.5F;
                    drawRuns(guiGraphicsExtractor, List.of(run), sdfFont, font, var25, var18, size);
                    drawRuns(guiGraphicsExtractor, list.subList(1, list.size()), sdfFont, font, var27 + var21, var18, size);
                } else {
                    drawRuns(guiGraphicsExtractor, list, sdfFont, font, var27, var18, size);
                }
            }
        } else {
            this.width = this.height = 0.0F;
        }
    }

    private static FontWeight style(Run run) {
        return run.style().isBold() ? FontWeight.SEMIBOLD : FontWeight.MEDIUM;
    }

    private static float letterSpacing(Run run, float var1) {
        return var1 * style(run).letterSpacingEm();
    }

    private static SdfFont drawFont(String var0, SdfFont sdfFont) {
        if (sdfFont.shape(var0).missingGlyphs()) {
            SdfFont sdfFont2 = Fonts.onest(500);
            if (sdfFont2.canRender(var0)) {
                return sdfFont2;
            }
        }
        return sdfFont;
    }

    private void initialize(Minecraft client) {
        if (!this.initialized) {
            this.initialized = true;
            float var2 = Math.max(0.0F, client.getWindow().getGuiScaledWidth() - this.width);
            float var3 = Math.max(0.0F, client.getWindow().getGuiScaledHeight() - this.height);
            this.x = MenuConfig.getFloat("hud.scoreboard.x", 1.0F) * var2;
            this.y = MenuConfig.getFloat("hud.scoreboard.y", 0.5F) * var3;
        }
    }

    private static void drawRuns(
        GuiGraphicsExtractor guiGraphicsExtractor, 
        List<Run> runs, 
        SdfFont sdfFont, 
        Font font, 
        float var4, 
        float var5, 
        float size) {
        float var7 = var4;
        for (Run run : runs) {
            float var10 = runWidth(run, sdfFont, font, size);
            if (run.vanilla()) {
                float var11 = vanillaScale(size);
                Matrix3x2fStack pose = guiGraphicsExtractor.pose();
                pose.pushMatrix();
                try {
                    pose.translate(snap(var7), snap(var5 - 4.0F * var11));
                    pose.scale(var11);
                    guiGraphicsExtractor.text(font, Component.literal(run.text()).withStyle(run.style()), 0, 0, -1, false);
                } finally {
                    pose.popMatrix();
                }
            } else if (!run.text().isBlank()) {
                TextColor color = run.style().getColor();
                String var18 = run.text();
                int var13 = leadingSpaces(var18);
                String var14 = var18.substring(var13, var18.length() - trailingSpaces(var18));
                GuiRenderer.text(var7 + var13 * spaceWidth(sdfFont, size), sdfFont.centeredTextY(var5, size), size, var14)
                    .font(sdfFont)
                    .style(style(run))
                    .color(color == null ? -1 : 0xFF000000 | color.getValue())
                    .draw();
            }
            var7 += var10;
        }
    }

    public boolean startDrag(float var1, float var2) {
        if (!(this.width <= 0.0F) && 
            !(this.height <= 0.0F) && 
            !(var1 < this.x) && 
            !(var1 > this.x + this.width) && 
            !(var2 < this.y) && 
            !(var2 > this.y + this.height)) {
            this.dragging = true;
            this.dragOffsetX = var1 - this.x;
            this.dragOffsetY = var2 - this.y;
            return true;
        } else {
            return false;
        }
    }

    private static float measure(List<Run> runs, SdfFont sdfFont, Font font, float var3) {
        float var4 = 0.0F;
        for (Run run : runs) {
            var4 += runWidth(run, sdfFont, font, var3);
        }
        return Math.max(0.0F, var4);
    }

    private static boolean isServerGlyph(int var0, Style style, SdfFont sdfFont) {
        FontDescription font = style.getFont();
        if (font != null && !FontDescription.DEFAULT.equals(font)) {
            return true;
        } else {
            int type = Character.getType(var0);
            if (type == 18 || type == 19) {
                return true;
            } else {
                return !Character.isWhitespace(var0) && 
                    !Character.isSpaceChar(var0) ? !sdfFont.canRender(new String(Character.toChars(var0))) : false;
            }
        }
    }

    record Run(String text, Style style, boolean vanilla) {
    }
}
