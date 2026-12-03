package klodovka.klaifmvp.hud;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import klodovka.klaifmvp.config.MenuConfig;
import klodovka.klaifmvp.i18n.Translations;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.visual.HUDModule;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.GlowIconRenderer;
import klodovka.klaifmvp.render.font.FontWeight;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.IconFonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.font.SdfTextRenderer;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.setting.BindSetting;
import klodovka.klaifmvp.util.Colors;
import klodovka.klaifmvp.util.math.InterpolationMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.resources.Identifier;

public final class KeybindHud {

    private float dragOffsetY;

    private boolean positionInitialized;

    private static final float RIGHT_PADDING = 10.0F;

    private static final float ROW_TEXT_SIZE = 14.0F;

    private static final float BLUR = 33.0F;

    private float animatedWidth;

    private static final float HEADER_ICON_WIDTH = 15.0F;

    private static final Identifier ICON_FONT = IconFonts.FILLED_FONT;

    private static final String KEYBOARD_GLYPH = "C";

    private static final int DIVIDER_COLOR = Colors.rgba(255, 255, 255, 5);

    private float animatedHeight;

    private float y;

    private static final float ROW_LEFT = 13.0F;

    private static final float CHIP_TEXT_SIZE = 11.0F;

    private long previousFrameNanos;

    private final List<Row> activeRowsCache;

    private final Map<String, AnimatedRow> animatedRows = new LinkedHashMap<>();

    private static final float DEFAULT_X = 20.0F;

    private static final float HEADER_ICON_LEFT = 13.0F;

    private static final CategoryIcon ICON_COMBAT = new CategoryIcon(KeybindHud.ICON_FONT, "4");

    private static final float ROW_START_Y = 53.0F;

    private static final float ROW_HEIGHT = 16.0F;

    private float dragOffsetX;

    private float x;

    private static final float NAME_TO_CHIP_GAP = 12.0F;

    private static final float CHIP_PADDING = 3.0F;

    private static final CategoryIcon ICON_MOVEMENT = new CategoryIcon(KeybindHud.ICON_FONT, "h");

    private static final float RADIUS = 15.0F;

    private static final int TEXT_COLOR = -1;

    private static final float CHIP_HEIGHT = 16.0F;

    private static final CategoryIcon ICON_VISUAL = new CategoryIcon(ICON_FONT, "A");

    private float panelVisibility;

    private static final float HEADER_ICON_HEIGHT = 19.0F;

    private boolean activeRowsInitialized;

    private static final float BOTTOM_PADDING = 10.0F;

    private static final float DIVIDER_HEIGHT = 1.0F;

    private static final float CHIP_GAP = 3.0F;

    private static final float CHIP_RADIUS = 4.0F;

    private static final float HEADER_HEIGHT = 44.0F;

    private static final CategoryIcon ICON_PLAYER = new CategoryIcon(ICON_FONT, "i");

    private int activeRowsSignature;

    private static final float MIN_WIDTH = 179.35F;

    private static final CategoryIcon ICON_MISC = new CategoryIcon(ICON_FONT, "e");

    private static final float CHIP_ICON_WIDTH = 10.0F;

    private static final float CHIP_ICON_HEIGHT = 13.0F;

    private float width;

    private float height;

    private static final float DEFAULT_Y = 130.0F;

    private static final float TITLE_LEFT = 35.0F;

    private static final float ROW_STEP = 24.0F;

    private static final CategoryIcon ICON_PVE = new CategoryIcon(ICON_FONT, "0");

    private boolean dragging;

    private static final float TITLE_SIZE = 15.0F;

    public boolean contains(float var1, float var2) {
        return this.width > 0.0F && 
            this.height > 0.0F && 
            var1 >= this.x && 
            var1 <= this.x + this.width && 
            var2 >= this.y && 
            var2 <= this.y + this.height;
    }

    public void dragTo(Minecraft client, float var2, float var3) {
        if (this.dragging) {
            this.x = var2 - this.dragOffsetX;
            this.y = var3 - this.dragOffsetY;
            this.clampPosition(client);
        }
    }

    private float frameDelta() {
        long previousFrameNanos = System.nanoTime();
        float var3 = this.previousFrameNanos == 0L ? 0.016666668F : Math.min(0.1F, Math.max(0.0F, (float) (previousFrameNanos - this.previousFrameNanos) / 1.0E9F));
        this.previousFrameNanos = previousFrameNanos;
        return var3;
    }

    private void syncRows(List<Row> rows, float var2) {
        for (AnimatedRow animatedRow : this.animatedRows.values()) {
            animatedRow.present = false;
        }
        for (Row row : rows) {
            AnimatedRow animatedRow2 = this.animatedRows.computeIfAbsent(row.name(), var1x -> new AnimatedRow(row));
            animatedRow2.row = row;
            animatedRow2.present = true;
        }
        var iterator = this.animatedRows.values().iterator();
        while (iterator.hasNext()) {
            AnimatedRow animatedRow3 = (AnimatedRow) iterator.next();
            animatedRow3.progress = approach(animatedRow3.progress, animatedRow3.present ? 1.0F : 0.0F, var2, 16.0F);
            if (!animatedRow3.present && animatedRow3.progress < 0.01F) {
                iterator.remove();
            }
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

    private List<Row> collectRows() {
        int activeRowsSignature = 1;
        for (Module module : ModuleManager.INSTANCE.getFeatures()) {
            activeRowsSignature = 31 * activeRowsSignature + System.identityHashCode(module);
            activeRowsSignature = 31 * activeRowsSignature + (module.isEnabled() ? 1 : 0);
            var binds = module.getBinds();
            activeRowsSignature = 31 * activeRowsSignature + binds.size();
            for (int index = 0; index < binds.size(); index++) {
                activeRowsSignature = 31 * activeRowsSignature + (Integer) binds.get(index);
                if (module.isBindVisibleAt(index)) {
                    activeRowsSignature = 31 * activeRowsSignature + 1;
                }
            }
        }
        if (this.activeRowsInitialized && activeRowsSignature == this.activeRowsSignature) {
            return this.activeRowsCache;
        } else {
            this.activeRowsSignature = activeRowsSignature;
            this.activeRowsInitialized = true;
            this.activeRowsCache.clear();
            for (Module module2 : ModuleManager.INSTANCE.getFeatures()) {
                if (module2.isEnabled()) {
                    var binds2 = module2.getBinds();
                    if (!binds2.isEmpty()) {
                        StringJoiner textBuilder = null;
                        for (int index2 = 0; index2 < binds2.size(); index2++) {
                            int var7 = (Integer) binds2.get(index2);
                            if (var7 != -1 && module2.isBindVisibleAt(index2)) {
                                if (textBuilder == null) {
                                    textBuilder = new StringJoiner(" + ");
                                }
                                textBuilder.add(BindSetting.describe(var7));
                            }
                        }
                        if (textBuilder != null && textBuilder.length() > 0) {
                            this.activeRowsCache.add(new Row(module2.getName(), textBuilder.toString(), categoryIcon(module2.getCategory())));
                        }
                    }
                }
            }
            return this.activeRowsCache;
        }
    }

    private void clampPosition(Minecraft client) {
        this.x = InterpolationMath.clamp(this.x, 0.0F, Math.max(0.0F, client.getWindow().getGuiScaledWidth() - this.width));
        this.y = InterpolationMath.clamp(this.y, 0.0F, Math.max(0.0F, client.getWindow().getGuiScaledHeight() - this.height));
    }

    public boolean isDragging() {
        return this.dragging;
    }

    public void render(Minecraft client, float var2) {
        var rows = this.collectRows();
        float var4 = this.frameDelta();
        this.syncRows(rows, var4);
        boolean var5 = client.gui.screen() instanceof ChatScreen;
        boolean var6 = !rows.isEmpty();
        this.panelVisibility = approach(this.panelVisibility, !var6 && !var5 ? 0.0F : 1.0F, var4, 14.0F);
        if (this.animatedRows.isEmpty() && this.panelVisibility < 0.01F) {
            this.width = 0.0F;
            this.height = 0.0F;
        } else {
            SdfFont sdfFont = Fonts.sfPro(500);
            float size = 14.0F * var2;
            float size2 = 11.0F * var2;
            float var10 = 179.35F;
            for (AnimatedRow animatedRow : this.animatedRows.values()) {
                Row row = animatedRow.row;
                float var14 = sdfFont.measureWidth(row.name(), size, 0.0F) / var2;
                float var15 = chipWidth(sdfFont, row.bind(), size2, var2);
                var10 = Math.max(var10, 13.0F + var14 + 12.0F + var15 + 10.0F);
            }
            float var32 = this.animatedRows.isEmpty() ? 44.0F : 53.0F + (this.animatedRows.size() - 1) * 24.0F + 16.0F + 10.0F;
            this.animatedWidth = approach(this.animatedWidth, var10, var4, 16.0F);
            this.animatedHeight = approach(this.animatedHeight, var32, var4, 16.0F);
            this.width = this.animatedWidth * var2;
            this.height = this.animatedHeight * var2;
            this.initializePosition(client, var2);
            this.clampPosition(client);
            HudBoundsRegistry.add("Keybinds", this.x, this.y, this.width, this.height);
            float x = this.x;
            float y = this.y;
            float var35 = InterpolationMath.clamp01(this.panelVisibility);
            GuiRenderer.rect(x, y, this.width, this.height)
                .color(Colors.multiplyAlpha(HUDModule.panelColor(), var35))
                .radius(15.0F * var2)
                .blur(33.0F * var2, var35)
                .blurTintScale(1.0F)
                .draw();
            float var36 = y + 21.5F * var2;
            float var16 = var36 - 9.5F * var2;
            GlowIconRenderer.drawFont(
                ICON_FONT, 
                "C", 
                x + 13.0F * var2, 
                var16, 
                15.0F, 
                19.0F, 
                var2, 
                15.0F, 
                Colors.multiplyAlpha(AccentColors.getAccent(), var35));
            float size3 = 15.0F * var2;
            GuiRenderer.text(x + 35.0F * var2, sdfFont.centeredTextY(var36, size3), size3, Translations.ui("Keybinds"))
                .font(sdfFont)
                .style(FontWeight.MEDIUM)
                .color(Colors.multiplyAlpha(-1, var35))
                .draw();
            GuiRenderer.rect(x, y + 43.0F * var2, this.width, 1.0F * var2).color(Colors.multiplyAlpha(DIVIDER_COLOR, var35)).draw();
            float var18 = y + 44.0F * var2;
            float var19 = Math.max(0.0F, this.height - 44.0F * var2);
            GuiRenderer.pushScissor(x, var18, this.width, var19);
            float var20 = 53.0F;
            for (AnimatedRow animatedRow2 : this.animatedRows.values()) {
                Row row2 = animatedRow2.row;
                float var24 = var35 * InterpolationMath.clamp01(animatedRow2.progress);
                float y2 = y + (var20 + (1.0F - animatedRow2.progress) * 4.0F) * var2;
                float var26 = y2 + 8.0F * var2;
                GuiRenderer.text(x + 13.0F * var2, sdfFont.centeredTextY(var26, size), size, row2.name())
                    .font(sdfFont)
                    .style(FontWeight.MEDIUM)
                    .color(Colors.multiplyAlpha(-1, var24))
                    .draw();
                float var27 = chipWidth(sdfFont, row2.bind(), size2, var2);
                float x2 = x + this.width - (10.0F + var27) * var2;
                GuiRenderer.rect(x2, y2, var27 * var2, 16.0F * var2)
                    .color(Colors.multiplyAlpha(AccentColors.getAccent(), var24))
                    .radius(4.0F * var2)
                    .draw();
                float x3 = x2 + 3.0F * var2;
                GuiRenderer.text(x3, sdfFont.centeredTextY(var26, size2), size2, row2.bind())
                    .font(sdfFont)
                    .style(FontWeight.MEDIUM)
                    .color(Colors.multiplyAlpha(-1, var24))
                    .draw();
                float var30 = sdfFont.measureWidth(row2.bind(), size2, 0.0F) / var2;
                float var31 = x3 + (var30 + 3.0F) * var2;
                SdfTextRenderer.draw(
                    row2.categoryIcon()
                    .font(), 
                    row2.categoryIcon()
                    .glyph(), 
                    var31, 
                    y2 + 1.5F * var2, 
                    10.0F, 
                    13.0F, 
                    var2, 
                    Colors.multiplyAlpha(-1, var24));
                var20 += 24.0F * animatedRow2.progress;
            }
            GuiRenderer.popScissor();
        }
    }

    private static float chipWidth(SdfFont sdfFont, String var1, float var2, float var3) {
        float var4 = sdfFont.measureWidth(var1, var2, 0.0F) / var3;
        return 3.0F + var4 + 3.0F + 10.0F + 3.0F;
    }

    private static CategoryIcon categoryIcon(ModuleCategory moduleCategory) {
        return switch(moduleCategory) {
            case COMBAT ->
                ICON_COMBAT;
            case MOVEMENT ->
                ICON_MOVEMENT;
            case VISUAL ->
                ICON_VISUAL;
            case PLAYER ->
                ICON_PLAYER;
            case MISC ->
                ICON_MISC;
            case PVE ->
                ICON_PVE;
        };
    }

    private static float approach(float var0, float var1, float var2, float var3) {
        float var4 = 1.0F - (float) Math.exp(-var3 * var2);
        float var5 = var0 + (var1 - var0) * var4;
        return Math.abs(var1 - var5) < 0.001F ? var1 : var5;
    }

    public void resetPosition() {
        this.dragging = false;
        this.positionInitialized = false;
    }

    private void initializePosition(Minecraft client, float var2) {
        if (!this.positionInitialized) {
            this.positionInitialized = true;
            float var3 = Math.max(0.0F, client.getWindow().getGuiScaledWidth() - this.width);
            float var4 = Math.max(0.0F, client.getWindow().getGuiScaledHeight() - this.height);
            float var5 = 20.0F * var2 / Math.max(1.0F, var3);
            float var6 = 130.0F * var2 / Math.max(1.0F, var4);
            this.x = MenuConfig.getFloat("hud.keybinds.x", var5) * var3;
            this.y = MenuConfig.getFloat("hud.keybinds.y", var6) * var4;
        }
    }

    public KeybindHud() {
        this.activeRowsCache = new ArrayList<>();
        this.animatedWidth = 179.35F;
        this.animatedHeight = 44.0F;
    }

    public void stopDrag(Minecraft client) {
        if (this.dragging) {
            this.dragging = false;
            float var2 = Math.max(1.0F, client.getWindow().getGuiScaledWidth() - this.width);
            float var3 = Math.max(1.0F, client.getWindow().getGuiScaledHeight() - this.height);
            float var4 = InterpolationMath.clamp01(this.x / var2);
            float var5 = InterpolationMath.clamp01(this.y / var3);
            MenuConfig.save(json -> {
                json.addProperty("hud.keybinds.x", var4);
                json.addProperty("hud.keybinds.y", var5);
            });
        }
    }

    static final class AnimatedRow {

        private Row row;

        private float progress;

        private boolean present;

        private AnimatedRow(Row row) {
            this.row = row;
        }
    }

    record CategoryIcon(Identifier font, String glyph) {
    }

    record Row(String name, String bind, CategoryIcon categoryIcon) {
    }
}
