package klodovka.klaifmvp.render.gui;

import com.mojang.blaze3d.platform.Window;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.chat.NameProtection;
import klodovka.klaifmvp.mixin.GuiExtractorStateAccessor;
import klodovka.klaifmvp.render.RenderContext;
import klodovka.klaifmvp.render.font.FontFamily;
import klodovka.klaifmvp.render.font.FontWeight;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.font.SdfFont.Paragraph;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.resources.Identifier;

public final class GuiRenderer {

    private static final FrameState FRAME_STATE = new FrameState();

    private static final Deque<ScreenRectangle> SCISSORS = new ArrayDeque<>();

    private static float verticalClipOffset;

    private static float backdropBlurScale = 1.0F;

    private static boolean effectsEnabled = true;

    // $VF: Removed empty exception range
    public static void withEffects(boolean var0, Runnable runnable) {
        boolean effectsEnabled2 = effectsEnabled;
        effectsEnabled = effectsEnabled2 && var0;
        try {
            runnable.run();
        } finally {
            effectsEnabled = effectsEnabled2;
        }
    }

    public static void pickerMarker(float var0, float var1, float var2, int secondaryColor, float var4) {
        GuiGraphicsExtractor guiGraphicsExtractor = RenderContext.currentGuiGraphicsExtractor();
        if (guiGraphicsExtractor != null && !(var2 <= 0.0F) && !hasEmptyScissor()) {
            float var6 = var2 * 0.5F;
            FRAME_STATE.queued.add(new ColorPickerState(
                guiGraphicsExtractor.pose(), 
                var0 - var6, 
                var1 - var6, 
                var0 + var6, 
                var1 + var6, 
                0.0F, 
                3, 
                0.0F, 
                Math.round(Math.clamp(var4, 0.0F, 1.0F) * 255.0F) << 24 | 16777215, 
                secondaryColor, 
                currentScissor()));
            FRAME_STATE.pendingCount = FRAME_STATE.queued.size();
        }
    }

    public static void pickerAlpha(float x0, float y0, float var2, float var3, int secondaryColor, float radius, float var6) {
        GuiGraphicsExtractor guiGraphicsExtractor = RenderContext.currentGuiGraphicsExtractor();
        if (guiGraphicsExtractor != null && !(var2 <= 0.0F) && !(var3 <= 0.0F) && !hasEmptyScissor()) {
            FRAME_STATE.queued.add(new ColorPickerState(
                guiGraphicsExtractor.pose(), 
                x0, 
                y0, 
                x0 + var2, 
                y0 + var3, 
                0.0F, 
                2, 
                radius, 
                Math.round(Math.clamp(var6, 0.0F, 1.0F) * 255.0F) << 24 | 16777215, 
                secondaryColor, 
                currentScissor()));
            FRAME_STATE.pendingCount = FRAME_STATE.queued.size();
        }
    }

    public static void pickerSurface(float x0, float y0, float var2, float var3, float seconds, boolean var5, float radius, float var7) {
        GuiGraphicsExtractor guiGraphicsExtractor = RenderContext.currentGuiGraphicsExtractor();
        if (guiGraphicsExtractor != null && !(var2 <= 0.0F) && !(var3 <= 0.0F) && !hasEmptyScissor()) {
            FRAME_STATE.queued.add(new ColorPickerState(
                guiGraphicsExtractor.pose(), 
                x0, 
                y0, 
                x0 + var2, 
                y0 + var3, 
                seconds, 
                var5 ? 1 : 0, 
                radius, 
                Math.round(Math.clamp(var7, 0.0F, 1.0F) * 255.0F) << 24 | 16777215, 
                0, 
                currentScissor()));
            FRAME_STATE.pendingCount = FRAME_STATE.queued.size();
        }
    }

    private GuiRenderer() {
    }

    public static void profileDotMatrix(
        float x0, 
        float y0, 
        float var2, 
        float var3, 
        float radius, 
        float var5, 
        float var6, 
        float seconds, 
        int primaryColor) {
        int var9 = Math.clamp((long) Math.round(var5), 1, 65535);
        int var10 = Math.clamp((long) Math.round(var6), 1, 65535);
        int secondaryColor = (var10 & 0xFF) << 24 | var9 >>> 8 << 16 | (var9 & 0xFF) << 8 | var10 >>> 8;
        menuBackground(x0, y0, var2, var3, radius, seconds, 4, primaryColor, secondaryColor);
    }

    private static boolean hasEmptyScissor() {
        ScreenRectangle bounds = currentScissor();
        return bounds != null && (bounds.width() <= 0 || bounds.height() <= 0);
    }

    public static ColorGridBuilder colorGrid(float x, float y, float cellSize, int columns, int[] values) {
        return new ColorGridBuilder(x, y, cellSize, columns, values);
    }

    public static void nextLayer() {
        flush();
        GuiGraphicsExtractor guiGraphicsExtractor = RenderContext.currentGuiGraphicsExtractor();
        if (guiGraphicsExtractor != null) {
            ((GuiExtractorStateAccessor) guiGraphicsExtractor).getGuiRenderState().nextStratum();
        }
    }

    public static void beginFrame() {
        FrameState frameState = FRAME_STATE;
        frameState.queued.clear();
        frameState.pendingCount = 0;
        SCISSORS.clear();
    }

    public static void pushScissor(float var0, float var1, float var2, float var3) {
        var1 += verticalClipOffset;
        int var4 = Math.round(var0);
        int var5 = Math.round(var1);
        int var6 = Math.max(0, Math.round(var0 + var2) - var4);
        int var7 = Math.max(0, Math.round(var1 + var3) - var5);
        ScreenRectangle bounds = new ScreenRectangle(var4, var5, var6, var7);
        if (!SCISSORS.isEmpty()) {
            bounds = SCISSORS.peek().intersection(bounds);
            if (bounds == null) {
                bounds = ScreenRectangle.empty();
            }
        }
        if (bounds.width() > 0 && bounds.height() > 0) {
            int var9 = Math.max(0, bounds.left());
            int var10 = Math.max(0, bounds.top());
            int var11 = bounds.right() - var9;
            int var12 = bounds.bottom() - var10;
            bounds = var11 > 0 && var12 > 0 ? new ScreenRectangle(var9, var10, var11, var12) : ScreenRectangle.empty();
        }
        if (bounds.width() > 0 && bounds.height() > 0) {
            Window window = MinecraftAccess.mc.getWindow();
            ScreenRectangle bounds2 = new ScreenRectangle(0, 0, window.getGuiScaledWidth(), window.getGuiScaledHeight());
            if (bounds2.intersection(bounds) == null) {
                bounds = ScreenRectangle.empty();
            }
        }
        SCISSORS.push(bounds);
    }

    public static void setBackdropBlurScale(float var0) {
        backdropBlurScale = Math.max(0.0F, Math.min(1.0F, var0));
    }

    static void cross(float var0, float var1, float var2, float var3, int topLeftColor) {
        GuiGraphicsExtractor guiGraphicsExtractor = RenderContext.currentGuiGraphicsExtractor();
        if (guiGraphicsExtractor != null && !hasEmptyScissor() && topLeftColor >>> 24 != 0) {
            FRAME_STATE.queued.add(new QuadGuiState(guiGraphicsExtractor.pose(), currentScissor(), var0, var1, var2, var3, topLeftColor));
            FRAME_STATE.pendingCount = FRAME_STATE.queued.size();
        }
    }

    public static void withVerticalOffset(float var0, Runnable runnable) {
        GuiGraphicsExtractor guiGraphicsExtractor = RenderContext.currentGuiGraphicsExtractor();
        if (guiGraphicsExtractor != null && var0 != 0.0F) {
            float verticalClipOffset2 = verticalClipOffset;
            verticalClipOffset += var0;
            guiGraphicsExtractor.pose().pushMatrix();
            try {
                guiGraphicsExtractor.pose().translate(0.0F, var0);
                runnable.run();
            } finally {
                guiGraphicsExtractor.pose().popMatrix();
                verticalClipOffset = verticalClipOffset2;
            }
        } else {
            runnable.run();
        }
    }

    public static int pendingDrawCount() {
        return FRAME_STATE.pendingCount;
    }

    public static RectBuilder rect(float x, float y, float width, float height) {
        return new RectBuilder(x, y, width, height);
    }

    public static int flush() {
        FrameState frameState = FRAME_STATE;
        GuiGraphicsExtractor guiGraphicsExtractor = RenderContext.currentGuiGraphicsExtractor();
        if (guiGraphicsExtractor == null) {
            frameState.queued.clear();
            frameState.lastFlushedCount = 0;
            frameState.pendingCount = 0;
            return 0;
        } else {
            GuiExtractorStateAccessor guiExtractorStateAccessor = (GuiExtractorStateAccessor) guiGraphicsExtractor;
            int lastFlushedCount = 0;
            for (GuiElementRenderState guiElementRenderState : frameState.queued) {
                ScreenRectangle bounds = guiElementRenderState.scissorArea();
                ScreenRectangle bounds2 = guiElementRenderState.bounds();
                if (bounds == null || 
                    bounds2 == null || 
                    bounds2.right() > bounds.left() && 
                    bounds2.left() < bounds.right() && 
                    bounds2.bottom() > bounds.top() && 
                    bounds2.top() < bounds.bottom()) {
                    guiExtractorStateAccessor.getGuiRenderState().addGuiElement(guiElementRenderState);
                    lastFlushedCount++;
                }
            }
            frameState.queued.clear();
            frameState.pendingCount = 0;
            frameState.lastFlushedCount = lastFlushedCount;
            return lastFlushedCount;
        }
    }

    private static ScreenRectangle currentScissor() {
        return SCISSORS.peek();
    }

    public static void progressRing(float var0, float var1, float var2, float var3, float var4, int primaryColor) {
        GuiGraphicsExtractor guiGraphicsExtractor = RenderContext.currentGuiGraphicsExtractor();
        if (guiGraphicsExtractor != null && !(var2 <= 0.0F) && !(var3 <= 0.0F) && !(var4 <= 0.0F) && !hasEmptyScissor()) {
            float var7 = var2 / 0.46F;
            float var8 = var7 * 0.5F;
            FRAME_STATE.queued.add(new ColorPickerState(
                guiGraphicsExtractor.pose(), 
                var0 - var8, 
                var1 - var8, 
                var0 + var8, 
                var1 + var8, 
                Math.clamp(var4, 0.0F, 1.0F), 
                4, 
                var3 * 0.5F, 
                primaryColor, 
                0, 
                currentScissor()));
            FRAME_STATE.pendingCount = FRAME_STATE.queued.size();
        }
    }

    public static void menuBackground(
        float x0, 
        float y0, 
        float var2, 
        float var3, 
        float radius, 
        float seconds, 
        int mode, 
        int primaryColor, 
        int secondaryColor) {
        if (!(var2 <= 0.0F) && !(var3 <= 0.0F) && !hasEmptyScissor() && RenderContext.isIn2D()) {
            GuiGraphicsExtractor guiGraphicsExtractor = RenderContext.currentGuiGraphicsExtractor();
            if (guiGraphicsExtractor != null) {
                FrameState frameState = FRAME_STATE;
                frameState.queued.add(new MenuBackgroundState(
                    guiGraphicsExtractor.pose(), 
                    x0, 
                    y0, 
                    x0 + var2, 
                    y0 + var3, 
                    seconds, 
                    mode, 
                    radius, 
                    primaryColor, 
                    secondaryColor, 
                    currentScissor()));
                frameState.pendingCount = frameState.queued.size();
            }
        }
    }

    public static TextureBuilder texture(float x, float y, float width, float height, Identifier identifier) {
        return new TextureBuilder(x, y, width, height, identifier);
    }

    public static boolean isPointScissored(float var0, float var1) {
        if (SCISSORS.isEmpty()) {
            return false;
        } else {
            ScreenRectangle bounds = SCISSORS.peek();
            return var0 < bounds.left() || var0 >= bounds.right() || var1 < bounds.top() || var1 >= bounds.bottom();
        }
    }

    public static int lastFlushedDrawCount() {
        return FRAME_STATE.lastFlushedCount;
    }

    static void grouped(float var0, float var1, float var2, float var3, Runnable runnable) {
        int var5 = FRAME_STATE.queued.size();
        runnable.run();
        ArrayList list = new ArrayList<>(FRAME_STATE.queued.subList(var5, FRAME_STATE.queued.size()));
        FRAME_STATE.queued.subList(var5, FRAME_STATE.queued.size()).clear();
        if (!list.isEmpty()) {
            FRAME_STATE.queued.add(new CompositeGuiState(
                RenderContext.currentGuiGraphicsExtractor()
                .pose(), 
                currentScissor(), 
                var0, 
                var1, 
                var2, 
                var3, 
                list));
        }
        FRAME_STATE.pendingCount = FRAME_STATE.queued.size();
    }

    public static void roundedProgressBorder(
        float x, 
        float y, 
        float width, 
        float height, 
        float var4, 
        float thickness, 
        float var6, 
        int color) {
        if (!(width <= 0.0F) && 
            !(height <= 0.0F) && 
            !(thickness <= 0.0F) && 
            !(var6 <= 0.0F) && 
            !hasEmptyScissor() && 
            RenderContext.isIn2D()) {
            GuiGraphicsExtractor guiGraphicsExtractor = RenderContext.currentGuiGraphicsExtractor();
            if (guiGraphicsExtractor != null) {
                FrameState frameState = FRAME_STATE;
                frameState.queued.add(new ProgressRingState(
                    guiGraphicsExtractor.pose(), 
                    x, 
                    y, 
                    width, 
                    height, 
                    var4, 
                    thickness, 
                    Math.min(1.0F, var6), 
                    color, 
                    currentScissor()));
                frameState.pendingCount = frameState.queued.size();
            }
        }
    }

    public static TextBuilder text(float x, float y, float size, String var3) {
        return new TextBuilder(x, y, size, var3);
    }

    public static void popScissor() {
        if (SCISSORS.isEmpty()) {
            throw new IllegalStateException("No active render scissor");
        } else {
            SCISSORS.pop();
        }
    }

    public static final class ColorGridBuilder {

        private final float cellSize;

        private final float x;

        private final float y;

        private final int columns;

        private float selectedThickness;

        private int selectedIndex;

        private final int[] colors;

        private float hoveredThickness;

        private int hoveredIndex;

        private int color = -1;

        private float radius;

        private ColorGridBuilder(float x, float y, float cellSize, int columns, int[] values) {
            this.selectedIndex = -1;
            this.hoveredIndex = -1;
            this.x = x;
            this.y = y;
            this.cellSize = cellSize;
            this.columns = columns;
            this.colors = Objects.requireNonNull(values, "colors");
        }

        public ColorGridBuilder color(int color) {
            this.color = color;
            return this;
        }

        public ColorGridBuilder radius(float var1) {
            this.radius = Math.max(0.0F, var1);
            return this;
        }

        public ColorGridBuilder selected(int selectedIndex, float var2) {
            this.selectedIndex = selectedIndex;
            this.selectedThickness = Math.max(0.0F, var2);
            return this;
        }

        public void draw() {
            if (!(this.cellSize <= 0.0F) && this.columns > 0 && this.colors.length != 0 && !GuiRenderer.hasEmptyScissor()) {
                if (!RenderContext.isIn2D()) {
                    throw new IllegalStateException("Render2DUtil.colorGrid().draw() can only be used inside a 2D render context");
                } else {
                    GuiGraphicsExtractor guiGraphicsExtractor = RenderContext.currentGuiGraphicsExtractor();
                    if (guiGraphicsExtractor == null) {
                        throw new IllegalStateException("Render2DUtil.colorGrid().draw() requires an active GuiGraphicsExtractor");
                    } else {
                        FrameState frameState = GuiRenderer.FRAME_STATE;
                        frameState.queued.add(new ColorGridState(
                            guiGraphicsExtractor.pose(), 
                            this.x, 
                            this.y, 
                            this.cellSize, 
                            this.columns, 
                            this.radius, 
                            this.color, 
                            this.selectedIndex, 
                            this.selectedThickness, 
                            this.hoveredIndex, 
                            this.hoveredThickness, 
                            this.colors, 
                            GuiRenderer.currentScissor()));
                        frameState.pendingCount = frameState.queued.size();
                    }
                }
            }
        }

        public ColorGridBuilder hovered(int hoveredIndex, float var2) {
            this.hoveredIndex = hoveredIndex;
            this.hoveredThickness = Math.max(0.0F, var2);
            return this;
        }
    }

    static final class FrameState {

        private final List<GuiElementRenderState> queued = new ArrayList<>(128);

        private int pendingCount;

        private int lastFlushedCount;

        private FrameState() {
        }
    }

    public static final class RectBuilder {

        private final float height;

        private final float width;

        private int topLeftColor = -1;

        private int bottomRightColor;

        private float topLeftRadius;

        private float blurTintScale;

        private int shadowColor;

        private int bottomLeftColor;

        private final float y;

        private float shadowBlur;

        private float bottomLeftRadius;

        private float bottomRightRadius;

        private final float x;

        private int topRightColor = -1;

        private static final float BLUR_TINT_SCALE = 0.8F;

        private float backdropBlurOpacity;

        private float backdropBlurRadius;

        private float borderThickness;

        private float topRightRadius;

        private int borderColor;

        public RectBuilder blur(float var1) {
            return this.blur(var1, 1.0F);
        }

        private RectBuilder(float x, float y, float width, float height) {
            this.bottomRightColor = -1;
            this.bottomLeftColor = -1;
            this.borderColor = 0;
            this.shadowColor = 0;
            this.backdropBlurOpacity = 1.0F;
            this.blurTintScale = 0.8F;
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
        }

        public RectBuilder glass(float var1, float var2, float var3) {
            return this.color(klodovka.klaifmvp.util.Colors.multiplyAlpha(klodovka.klaifmvp.render.AccentColors.Colors.BACKGROUND_PRIMARY_50, var1))
                .border(Math.max(0.5F, var2), klodovka.klaifmvp.util.Colors.multiplyAlpha(klodovka.klaifmvp.render.AccentColors.Colors.OUTLINES_MEDIUM, var1))
                .blur(var3, var1);
        }

        public void draw() {
            if (!(this.width <= 0.0F) && !(this.height <= 0.0F) && !GuiRenderer.hasEmptyScissor()) {
                boolean var1 = (this.topLeftColor | this.topRightColor | this.bottomRightColor | this.bottomLeftColor) >>> 24 != 0;
                boolean var2 = this.borderThickness > 0.0F && this.borderColor >>> 24 != 0;
                boolean var3 = GuiRenderer.effectsEnabled && this.shadowBlur > 0.0F && this.shadowColor >>> 24 != 0;
                boolean var4 = GuiRenderer.effectsEnabled && 
                    this.backdropBlurRadius * GuiRenderer.backdropBlurScale > 0.05F && 
                    this.backdropBlurOpacity > 0.01F;
                if (var1 || var2 || var3 || var4) {
                    if (!RenderContext.isIn2D()) {
                        throw new IllegalStateException("Render2DUtil.draw() can only be used inside a 2D render context");
                    } else {
                        GuiGraphicsExtractor guiGraphicsExtractor = RenderContext.currentGuiGraphicsExtractor();
                        if (guiGraphicsExtractor == null) {
                            throw new IllegalStateException("Render2DUtil.draw() requires an active GuiGraphicsExtractor");
                        } else {
                            FrameState frameState = GuiRenderer.FRAME_STATE;
                            this.queueShadow(frameState, guiGraphicsExtractor);
                            if (!this.queueBackdropBlur(frameState, guiGraphicsExtractor)) {
                                if (!var1 && !var2) {
                                    frameState.pendingCount = frameState.queued.size();
                                } else {
                                    RoundedRectState roundedRectState = new RoundedRectState(
                                        guiGraphicsExtractor.pose(), 
                                        this.x, 
                                        this.y, 
                                        this.x + this.width, 
                                        this.y + this.height, 
                                        this.topLeftColor, 
                                        this.bottomLeftColor, 
                                        this.bottomRightColor, 
                                        this.topRightColor, 
                                        this.topLeftRadius, 
                                        this.topRightRadius, 
                                        this.bottomRightRadius, 
                                        this.bottomLeftRadius, 
                                        this.borderThickness, 
                                        this.borderColor, 
                                        GuiRenderer.currentScissor());
                                    frameState.queued.add(roundedRectState);
                                    frameState.pendingCount = frameState.queued.size();
                                }
                            }
                        }
                    }
                }
            }
        }

        public RectBuilder radius(float var1, float var2, float var3, float var4) {
            this.topLeftRadius = Math.max(0.0F, var1);
            this.topRightRadius = Math.max(0.0F, var2);
            this.bottomRightRadius = Math.max(0.0F, var3);
            this.bottomLeftRadius = Math.max(0.0F, var4);
            return this;
        }

        private boolean queueBackdropBlur(FrameState frameState, GuiGraphicsExtractor guiGraphicsExtractor) {
            if (!GuiRenderer.effectsEnabled) {
                return false;
            } else {
                float var3 = this.backdropBlurRadius * GuiRenderer.backdropBlurScale;
                if (!(var3 <= 0.05F) && !(this.backdropBlurOpacity <= 0.01F)) {
                    GpuTextureView gpuTextureView = BackdropBlur.acquireView();
                    if (gpuTextureView == null) {
                        return false;
                    } else {
                        int var5 = Math.max(1, MinecraftAccess.mc.getWindow().getGuiScale());
                        int var6 = Math.round((this.topLeftColor >>> 24 & 0xFF) * this.blurTintScale);
                        frameState.queued.add(new RoundedTextureState(
                            guiGraphicsExtractor.pose(), 
                            this.x, 
                            this.y, 
                            this.x + this.width, 
                            this.y + this.height, 
                            this.topLeftColor & 16777215 | var6 << 24, 
                            this.topLeftRadius, 
                            var3 * var5, 
                            this.backdropBlurOpacity, 
                            gpuTextureView, 
                            GuiRenderer.currentScissor()));
                        if (this.borderThickness > 0.0F && this.borderColor >>> 24 != 0) {
                            frameState.queued.add(new RoundedRectState(
                                guiGraphicsExtractor.pose(), 
                                this.x, 
                                this.y, 
                                this.x + this.width, 
                                this.y + this.height, 
                                0, 
                                this.topLeftRadius, 
                                this.borderThickness, 
                                this.borderColor, 
                                GuiRenderer.currentScissor()));
                        }
                        frameState.pendingCount = frameState.queued.size();
                        return true;
                    }
                } else {
                    return false;
                }
            }
        }

        public RectBuilder border(float var1, int borderColor) {
            this.borderThickness = Math.max(0.0F, var1);
            this.borderColor = borderColor;
            return this;
        }

        public RectBuilder shadow(int shadowColor, float var2) {
            this.shadowColor = shadowColor;
            this.shadowBlur = Math.max(0.0F, var2);
            return this;
        }

        private void queueShadow(FrameState frameState, GuiGraphicsExtractor guiGraphicsExtractor) {
            if (GuiRenderer.effectsEnabled) {
                int var3 = this.shadowColor >>> 24 & 0xFF;
                if (var3 != 0 && !(this.shadowBlur <= 0.0F)) {
                    boolean var4 = this.backdropBlurRadius * GuiRenderer.backdropBlurScale > 0.05F && this.backdropBlurOpacity > 0.01F;
                    RoundedRectState roundedRectState = var4 ? RoundedRectState.glassShadow(
                        guiGraphicsExtractor.pose(), 
                        this.x, 
                        this.y, 
                        this.x + this.width, 
                        this.y + this.height, 
                        this.topLeftRadius, 
                        this.topRightRadius, 
                        this.bottomRightRadius, 
                        this.bottomLeftRadius, 
                        this.shadowBlur, 
                        this.shadowColor, 
                        GuiRenderer.currentScissor()) : RoundedRectState.shadow(
                        guiGraphicsExtractor.pose(), 
                        this.x, 
                        this.y, 
                        this.x + this.width, 
                        this.y + this.height, 
                        this.topLeftRadius, 
                        this.topRightRadius, 
                        this.bottomRightRadius, 
                        this.bottomLeftRadius, 
                        this.shadowBlur, 
                        this.shadowColor, 
                        GuiRenderer.currentScissor());
                    frameState.queued.add(roundedRectState);
                }
            }
        }

        public RectBuilder color(int topLeftColor, int topRightColor, int bottomRightColor, int bottomLeftColor) {
            this.topLeftColor = topLeftColor;
            this.topRightColor = topRightColor;
            this.bottomRightColor = bottomRightColor;
            this.bottomLeftColor = bottomLeftColor;
            return this;
        }

        public RectBuilder radius(float var1) {
            return this.radius(var1, var1, var1, var1);
        }

        public RectBuilder blurTintScale(float var1) {
            this.blurTintScale = Math.max(0.0F, Math.min(1.0F, var1));
            return this;
        }

        public RectBuilder color(int topLeftColor) {
            return this.color(topLeftColor, topLeftColor, topLeftColor, topLeftColor);
        }

        public RectBuilder blur(float var1, float var2) {
            this.backdropBlurRadius = Math.max(0.0F, var1);
            this.backdropBlurOpacity = Math.max(0.0F, Math.min(1.0F, var2));
            return this;
        }
    }

    public static final class TextBuilder {

        private final String text;

        private FontWeight fontStyle;

        private final float size;

        private int color;

        private float scale;

        private SdfFont font;

        private final float x;

        private int weight = -1;

        private FontFamily family;

        private final float y;

        private TextAlignment align;

        private float offsetX;

        private float outlineThickness;

        private boolean atlasOnly;

        private boolean sdfOnly;

        private int outlineColor;

        private float offsetY;

        public TextBuilder font(Identifier identifier) {
            this.font = SdfFont.load(Objects.requireNonNull(identifier, "fontId"));
            return this;
        }

        public void draw() {
            if (!this.text.isEmpty() && !(this.size <= 0.0F) && !(this.scale <= 0.001F) && !GuiRenderer.hasEmptyScissor()) {
                if (this.color >>> 24 != 0 || !(this.outlineThickness <= 0.0F) && this.outlineColor >>> 24 != 0) {
                    if (!RenderContext.isIn2D()) {
                        throw new IllegalStateException("Render2DUtil.text().draw() can only be used inside a 2D render context");
                    } else {
                        GuiGraphicsExtractor guiGraphicsExtractor = RenderContext.currentGuiGraphicsExtractor();
                        if (guiGraphicsExtractor == null) {
                            throw new IllegalStateException("Render2DUtil.text().draw() requires an active GuiGraphicsExtractor");
                        } else {
                            SdfFont sdfFont = this.resolveFont();
                            float size = this.size * this.scale;
                            Paragraph paragraph = sdfFont.shape(this.text);
                            if (paragraph.missingGlyphs() && !this.atlasOnly) {
                                int var5 = this.weight > 0 ? this.weight : this.fontStyle.weight();
                                SdfFont sdfFont2 = Fonts.onest(var5);
                                if (sdfFont2 != sdfFont && sdfFont2.canRender(this.text)) {
                                    sdfFont = sdfFont2;
                                    paragraph = sdfFont2.shape(this.text);
                                }
                            }
                            float letterSpacing = size * this.fontStyle.letterSpacingEm();
                            float var11 = (size - this.size) * 0.5F;
                            float offsetY = this.offsetY - var11;
                            TextRenderState textRenderState = new TextRenderState(
                                guiGraphicsExtractor.pose(), 
                                sdfFont, 
                                this.x, 
                                this.y, 
                                size, 
                                paragraph, 
                                this.color, 
                                this.outlineColor, 
                                this.outlineThickness * this.scale, 
                                0.0F, 
                                this.sdfOnly, 
                                letterSpacing, 
                                this.align, 
                                this.offsetX, 
                                offsetY, 
                                GuiRenderer.currentScissor());
                            FrameState frameState = GuiRenderer.FRAME_STATE;
                            frameState.queued.add(textRenderState);
                            frameState.pendingCount = frameState.queued.size();
                        }
                    }
                }
            }
        }

        public TextBuilder sdfOnly() {
            this.sdfOnly = true;
            return this;
        }

        // $VF: Removed empty exception range
        private void drawVanillaFallback(GuiGraphicsExtractor guiGraphicsExtractor) {
            GuiRenderer.flush();
            ScreenRectangle bounds = GuiRenderer.currentScissor();
            if (bounds != null) {
                guiGraphicsExtractor.pose().pushMatrix();
                try {
                    guiGraphicsExtractor.pose().identity();
                    guiGraphicsExtractor.enableScissor(bounds.left(), bounds.top(), bounds.right(), bounds.bottom());
                } finally {
                    guiGraphicsExtractor.pose().popMatrix();
                }
            }
            Font font = MinecraftAccess.mc.font;
            float var4 = this.size / 9.0F;
            int var5 = font.width(this.text);
            int var6 = switch(this.align) {
                case LEFT ->
                    0;
                case CENTER ->
                    -var5 / 2;
                case RIGHT ->
                    -var5;
            };
            SdfFont sdfFont = this.resolveFont();
            float var8 = sdfFont.ascender(this.size) - 7.0F * var4;
            guiGraphicsExtractor.pose().pushMatrix();
            try {
                guiGraphicsExtractor.pose().translate(this.x + this.offsetX, this.y + this.offsetY + var8);
                guiGraphicsExtractor.pose().scale(var4, var4);
                guiGraphicsExtractor.text(font, this.text, var6, 0, this.color, false);
            } finally {
                guiGraphicsExtractor.pose().popMatrix();
                if (bounds != null) {
                    guiGraphicsExtractor.disableScissor();
                }
            }
        }

        public TextBuilder weight(int weight) {
            if (weight >= 1 && weight <= 1000) {
                this.weight = weight;
                return this;
            } else {
                throw new IllegalArgumentException("Font weight out of range: " + weight);
            }
        }

        public TextBuilder offset(float offsetX, float offsetY) {
            this.offsetX = offsetX;
            this.offsetY = offsetY;
            return this;
        }

        public TextBuilder align(TextAlignment textAlignment) {
            this.align = Objects.requireNonNull(textAlignment, "align");
            return this;
        }

        public TextBuilder family(FontFamily fontFamily) {
            this.family = Objects.requireNonNull(fontFamily, "family");
            return this;
        }

        public TextBuilder font(SdfFont sdfFont) {
            this.font = Objects.requireNonNull(sdfFont, "font");
            return this;
        }

        private TextBuilder(float x, float y, float size, String var4) {
            this.fontStyle = FontWeight.REGULAR;
            this.color = -1;
            this.outlineColor = 0;
            this.align = TextAlignment.LEFT;
            this.scale = 1.0F;
            this.x = x;
            this.y = y;
            this.size = size;
            this.text = NameProtection.protect(Objects.requireNonNull(var4, "text"));
        }

        public TextBuilder outline(int outlineColor, float outlineThickness) {
            this.outlineColor = outlineColor;
            this.outlineThickness = outlineThickness;
            return this;
        }

        public TextBuilder scale(float var1) {
            this.scale = Math.max(1.0E-4F, var1);
            return this;
        }

        public TextBuilder atlasOnly() {
            this.atlasOnly = true;
            return this;
        }

        public TextBuilder color(int color) {
            this.color = color;
            return this;
        }

        private SdfFont resolveFont() {
            if (this.font != null) {
                return this.font;
            } else {
                int var1 = this.weight > 0 ? this.weight : this.fontStyle.weight();
                return this.family != null ? this.family.resolve(var1) : Fonts.getFontForText(this.text, var1);
            }
        }

        public TextBuilder style(FontWeight fontWeight) {
            this.fontStyle = Objects.requireNonNull(fontWeight, "fontStyle");
            return this;
        }
    }

    public static final class TextureBuilder {

        private final float x;

        private final float y;

        private final Identifier textureId;

        private final float width;

        private int color = -1;

        private boolean managed;

        private float u1;

        private final float height;

        private FilterMode managedFilter = FilterMode.LINEAR;

        private float u0;

        private float v0;

        private float radius;

        private float v1;

        public TextureBuilder managed() {
            this.managed = true;
            return this;
        }

        public TextureBuilder radius(float radius) {
            this.radius = radius;
            return this;
        }

        private TextureBuilder(float x, float y, float width, float height, Identifier identifier) {
            this.u1 = 1.0F;
            this.v1 = 1.0F;
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.textureId = Objects.requireNonNull(identifier, "textureId");
        }

        public TextureBuilder uv(float u0, float v0, float u1, float v1) {
            this.u0 = u0;
            this.v0 = v0;
            this.u1 = u1;
            this.v1 = v1;
            return this;
        }

        public void draw() {
            if (!(this.width <= 0.0F) && !(this.height <= 0.0F) && !GuiRenderer.hasEmptyScissor()) {
                if (!RenderContext.isIn2D()) {
                    throw new IllegalStateException("Render2DUtil.texture().draw() can only be used inside a 2D render context");
                } else {
                    GuiGraphicsExtractor guiGraphicsExtractor = RenderContext.currentGuiGraphicsExtractor();
                    if (guiGraphicsExtractor == null) {
                        throw new IllegalStateException("Render2DUtil.texture().draw() requires an active GuiGraphicsExtractor");
                    } else {
                        TextureRenderState textureRenderState = new TextureRenderState(
                            guiGraphicsExtractor.pose(), 
                            this.textureId, 
                            this.managed, 
                            this.managedFilter, 
                            this.x, 
                            this.y, 
                            this.width, 
                            this.height, 
                            this.u0, 
                            this.v0, 
                            this.u1, 
                            this.v1, 
                            this.color, 
                            this.radius, 
                            GuiRenderer.currentScissor());
                        FrameState frameState = GuiRenderer.FRAME_STATE;
                        frameState.queued.add(textureRenderState);
                        frameState.pendingCount = frameState.queued.size();
                    }
                }
            }
        }

        public TextureBuilder managed(FilterMode filterMode) {
            this.managed = true;
            this.managedFilter = Objects.requireNonNull(filterMode, "filter");
            return this;
        }

        public TextureBuilder color(int color) {
            this.color = color;
            return this;
        }
    }
}
