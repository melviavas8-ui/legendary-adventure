package klodovka.klaifmvp.screen.clickgui;

import com.mojang.blaze3d.platform.Window;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.function.IntConsumer;
import klodovka.klaifmvp.config.MenuConfig;
import klodovka.klaifmvp.i18n.OptionTranslations;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.RenderContext;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.font.SdfTextRenderer;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.render.gui.ProfileAvatarRenderer;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;

public final class ClickGuiCanvas {
    private Object pressed;
    private final List<Hit> hits;
    float originY;
    static final int MUTED = 1946157055;
    int accent;
    boolean dark;
    float my;
    float mx;
    static final int FAINT = 1644167167;
    private final List<ItemDraw> items;
    Object activeEditor;
    private final Deque<Clip> clips;
    final ClickGuiAnimation motion;
    private float deviceScale;
    static final int WHITE = -1;
    float originX;
    float alpha;
    float scale = 1.0F;
    private Clip clip;

    static float measure(String var0, float var1, int var2) {
        return Fonts.onest(var2).measureWidth(OptionTranslations.display(var0), var1);
    }

    public ClickGuiCanvas() {
        this.alpha = 1.0F;
        this.deviceScale = 1.0F;
        this.dark = true;
        this.motion = new ClickGuiAnimation();
        this.hits = new ArrayList<>();
        this.items = new ArrayList<>();
        this.clips = new ArrayDeque<>();
    }

    float px(float var1) {
        return this.originX + var1 * this.scale;
    }

    float hover(Object var1, float var2, float var3, float var4, float var5) {
        return this.motion.sample(var1, "hover", this.over(var2, var3, var4, var5) ? 1.0F : 0.0F, 0.0F, 14.0F);
    }

    float anim(Object var1, String var2, float var3) {
        return this.motion.sample(var1, var2, var3, var3, 18.0F);
    }

    void hit(float var1, float var2, float var3, float var4, IntConsumer intConsumer) {
        if (this.clip != null) {
            float var6 = Math.min(var1 + var3, this.clip.x + this.clip.w);
            float var7 = Math.min(var2 + var4, this.clip.y + this.clip.h);
            var1 = Math.max(var1, this.clip.x);
            var2 = Math.max(var2, this.clip.y);
            var3 = var6 - var1;
            var4 = var7 - var2;
        }

        if (var3 > 0.0F && var4 > 0.0F && this.alpha > 0.12F) {
            this.hits.add(new Hit(this.px(var1), this.py(var2), var3 * this.scale, var4 * this.scale, intConsumer));
        }
    }

    void pointer() {
        Minecraft client = Minecraft.getInstance();
        this.mx = ((float)client.mouseHandler.getScaledXPos(client.getWindow()) - this.originX) / this.scale;
        this.my = ((float)client.mouseHandler.getScaledYPos(client.getWindow()) - this.originY) / this.scale;
    }

    void button(String var1, float var2, float var3, float var4, float var5, boolean var6, Runnable runnable) {
        this.button(var1 + ":" + var2, var1, var2, var3, var4, var5, var6, runnable);
    }

    Scope reveal(float var1, float var2) {
        return new Scope(var1, var2);
    }

    void gradient(float var1, float var2, float var3, float var4, int var5, int var6, float var7) {
        GuiRenderer.rect(this.px(var1), this.py(var2), var3 * this.scale, var4 * this.scale)
            .radius(var7 * this.scale)
            .color(this.fade(var5), this.fade(var6), this.fade(var6), this.fade(var5))
            .draw();
    }

    void box(float var1, float var2, float var3, float var4, float var5, int var6, int var7) {
        if (!(var3 <= 0.0F) && !(var4 <= 0.0F)) {
            GuiRenderer.rect(this.px(var1), this.py(var2), var3 * this.scale, var4 * this.scale)
                .radius(var5 * this.scale)
                .color(this.fade(var6))
                .border(var7 == 0 ? 0.0F : this.scale, this.fade(var7))
                .draw();
        }
    }

    void logo(float var1, float var2, float var3, float var4) {
        GuiRenderer.texture(
                this.px(var1),
                this.py(var2),
                var3 * this.scale,
                var4 * this.scale,
                Identifier.parse("daamky:textures/hud/logo.svg")
            )
            .color(this.fade(this.accent))
            .draw();
    }

    void button(Object pressed, String var2, float var3, float var4, float var5, float var6, boolean var7, Runnable runnable) {
        float var9 = this.hover(pressed, var3, var4, var5, var6);
        float var10 = this.motion.sample(pressed, "press", pressed.equals(this.pressed) ? 1.0F : 0.0F, 0.0F, 28.0F);
        float var11 = var10 * 1.4F;
        float var12 = var4 - var9 + var10 * 2.0F;
        this.box(
            var3 + var11,
            var12,
            var5 - 2.0F * var11,
            var6,
            10.0F,
            var7 ? Colors.lerp(this.accent, -858625, var9 * 0.2F) : Colors.lerp(234881023, 637534207, var9),
            var7 ? 0 : Colors.lerp(352321535, this.accent(0.45F), var9)
        );
        this.center(var2, var3 + 8.0F, var12 + var6 / 2.0F, var5 - 16.0F, 13.0F, 500, var7 ? -14607322 : -1073741825);
        this.action(var3, var4, var5, var6, () -> {
            this.pressed = pressed;
            runnable.run();
        });
    }

    void unclip() {
        GuiRenderer.popScissor();
        this.clips.pop();
        this.clip = this.clips.peek();
    }

    float py(float var1) {
        return this.originY + var1 * this.scale;
    }

    boolean over(float var1, float var2, float var3, float var4) {
        return this.mx >= var1
            && this.mx < var1 + var3
            && this.my >= var2
            && this.my < var2 + var4
            && (
                this.clip == null
                    || this.mx >= this.clip.x
                        && this.mx < this.clip.x + this.clip.w
                        && this.my >= this.clip.y
                        && this.my < this.clip.y + this.clip.h
            );
    }

    void action(float var1, float var2, float var3, float var4, Runnable runnable) {
        this.hit(var1, var2, var3, var4, var1x -> {
            if (var1x == 1) {
                runnable.run();
            }
        });
    }

    void item(ItemStack stack, float var2, float var3, float var4) {
        float var5 = var4 * (float)Math.sqrt(Math.clamp(this.alpha, 0.0F, 1.0F));
        if (!(var5 < 0.1F)) {
            Clip clip = this.clip == null
                ? null
                : new Clip(
                    this.px(this.clip.x), this.py(this.clip.y), this.clip.w * this.scale, this.clip.h * this.scale
                );
            this.items
                .add(
                    new ItemDraw(
                        stack,
                        this.px(var2 + (var4 - var5) / 2.0F),
                        this.py(var3 + (var4 - var5) / 2.0F),
                        var5 * this.scale,
                        clip
                    )
                );
        }
    }

    void panel(float var1, float var2) {
        GuiRenderer.rect(this.px(0.0F), this.py(0.0F), var1 * this.scale, var2 * this.scale)
            .radius(25.0F * this.scale)
            .color(Colors.multiplyAlpha(this.dark ? -652403941 : -386995470, this.alpha))
            .border(this.scale, Colors.multiplyAlpha(-16777216, this.alpha))
            .blur(55.0F * this.scale, this.alpha)
            .blurTintScale(1.0F)
            .draw();
    }

    boolean clickAt(float var1, float var2, int var3) {
        for (int index = this.hits.size() - 1; index >= 0; index--) {
            if (this.hits.get(index).contains(var1, var2)) {
                IntConsumer intConsumer = this.hits.get(index).action;
                intConsumer.accept(var3);
                return true;
            }
        }

        return false;
    }

    void circle(float var1, float var2, float var3, int var4) {
        if (!(var3 <= 0.0F) && var4 >>> 24 != 0) {
            CircleBounds circleBounds2 = circleBounds(this.px(var1), this.py(var2), var3 * this.scale, this.deviceScale);
            GuiRenderer.rect(circleBounds2.x, circleBounds2.y, circleBounds2.diameter, circleBounds2.diameter)
                .radius(circleBounds2.diameter / 2.0F)
                .color(this.fade(var4))
                .draw();
        }
    }

    void begin(float var1, float var2, float alpha, float var4) {
        Minecraft client = Minecraft.getInstance();
        Window window = client.getWindow();
        this.deviceScale = Math.max(1, window.getGuiScale());
        this.scale = Math.min(
            Math.min(0.86F, 1.0F / Math.max(1, window.getGuiScale())),
            Math.min(window.getGuiScaledWidth() / (var1 + 32.0F), window.getGuiScaledHeight() / (var2 + 32.0F))
        );
        this.scale *= 0.97F + 0.03F * alpha;
        this.originX = (window.getGuiScaledWidth() - var1 * this.scale) / 2.0F;
        this.originY = (window.getGuiScaledHeight() - var2 * this.scale) / 2.0F + 10.0F * (1.0F - alpha) * this.scale;
        this.alpha = alpha;
        this.accent = AccentColors.getAccent();
        this.dark = MenuConfig.getBoolean("cs.dark", true);
        this.pointer();
        this.hits.clear();
        this.items.clear();
        this.clips.clear();
        this.clip = null;
        this.motion.begin(var4);
    }

    int fade(int var1) {
        if (!this.dark && (var1 & 16777215) == 16777215) {
            var1 &= -16777216;
        }

        return Colors.multiplyAlpha(var1, this.alpha);
    }

    void clearItems() {
        this.items.clear();
    }

    void imageTint(String var1, float var2, float var3, float var4, float var5, int var6) {
        GuiRenderer.texture(
                this.px(var2),
                this.py(var3),
                var4 * this.scale,
                var5 * this.scale,
                Identifier.parse("daamky:textures/menu/csgui/" + var1)
            )
            .color(this.fade(var6))
            .draw();
    }

    void surface(Object var1, float var2, float var3, float var4, float var5, float var6, int var7, int var8) {
        float var9 = this.hover(var1, var2, var3, var4, var5);
        this.box(var2, var3, var4, var5, var6, Colors.lerp(var7, 385875967, var9), Colors.lerp(var8, this.accent(0.32F), var9));
    }

    void finishItems() {
        if (!ClickGuiManager.isOpen()) {
            this.items.clear();
        } else {
            GuiGraphicsExtractor guiGraphicsExtractor = RenderContext.currentGuiGraphicsExtractor();
            if (guiGraphicsExtractor != null && !this.items.isEmpty()) {
                GuiRenderer.nextLayer();
                int var2 = 0;

                for (ItemDraw itemDraw : this.items) {
                    Clip clip = itemDraw.clip;
                    if (clip != null) {
                        guiGraphicsExtractor.enableScissor(
                            (int)clip.x, (int)clip.y, (int)Math.ceil(clip.x + clip.w), (int)Math.ceil(clip.y + clip.h)
                        );
                    }

                    Matrix3x2fStack pose = guiGraphicsExtractor.pose();
                    pose.pushMatrix();

                    try {
                        pose.translate(itemDraw.x, itemDraw.y);
                        pose.scale(itemDraw.size / 16.0F);
                        guiGraphicsExtractor.item(Minecraft.getInstance().player, itemDraw.stack, 0, 0, var2++);
                    } finally {
                        pose.popMatrix();
                        if (clip != null) {
                            guiGraphicsExtractor.disableScissor();
                        }
                    }
                }

                GuiRenderer.nextLayer();
                this.items.clear();
            }
        }
    }

    void image(String var1, float var2, float var3, float var4, float var5) {
        GuiRenderer.texture(
                this.px(var2),
                this.py(var3),
                var4 * this.scale,
                var5 * this.scale,
                Identifier.parse("daamky:textures/menu/csgui/" + var1)
            )
            .color(Colors.multiplyAlpha(-1, this.alpha))
            .draw();
    }

    void click(int var1) {
        this.pointer();
        this.clickAt(this.px(this.mx), this.py(this.my), var1);
    }

    void releasePointer() {
        this.pressed = null;
    }

    void icon(Identifier identifier, String var2, float var3, float var4, float var5, float var6, int var7) {
        SdfTextRenderer.draw(identifier, var2, this.px(var3), this.py(var4), var5, var6, this.scale, this.fade(var7));
    }

    void clearInteractions() {
        this.hits.clear();
        this.releasePointer();
    }

    void text(String var1, float var2, float var3, float var4, int var5, int var6) {
        SdfFont sdfFont = Fonts.onest(var5);
        GuiRenderer.text(
                this.px(var2),
                sdfFont.centeredTextY(this.py(var3), var4 * this.scale),
                var4 * this.scale,
                OptionTranslations.display(var1)
            )
            .font(sdfFont)
            .color(this.fade(var6))
            .draw();
    }

    void clip(float x, float y, float w, float var4) {
        if (this.clip != null) {
            float var5 = Math.min(x + w, this.clip.x + this.clip.w);
            float var6 = Math.min(y + var4, this.clip.y + this.clip.h);
            x = Math.max(x, this.clip.x);
            y = Math.max(y, this.clip.y);
            w = Math.max(0.0F, var5 - x);
            var4 = Math.max(0.0F, var6 - y);
        }

        this.clip = new Clip(x, y, w, var4);
        this.clips.push(this.clip);
        GuiRenderer.pushScissor(this.px(x), this.py(y), w * this.scale, var4 * this.scale);
    }

    void avatar(float var1, float var2, float var3, float var4) {
        ProfileAvatarRenderer.draw(this.px(var1), this.py(var2), var3 * this.scale, var4 * this.scale, Colors.multiplyAlpha(-1, this.alpha));
        this.box(var1, var2, var3, var3, var4, 0, this.accent(0.6F));
    }

    static CircleBounds circleBounds(float var0, float var1, float var2, float var3) {
        float var4 = Math.max(1.0F, var3);
        float diameter = Math.max(1, Math.round(var2 * var4)) / var4;
        return new CircleBounds(
            Math.round((var0 - diameter / 2.0F) * var4) / var4, Math.round((var1 - diameter / 2.0F) * var4) / var4, diameter
        );
    }

    int accent(float var1) {
        return Colors.multiplyAlpha(this.accent, var1);
    }

    void selectionOutline(float var1, float var2, float var3, float var4, float var5, float var6) {
        if (!(var6 <= 0.01F)) {
            GuiRenderer.rect(this.px(var1 + 0.5F), this.py(var2 + 0.5F), (var3 - 1.0F) * this.scale, (var4 - 1.0F) * this.scale)
                .radius((var5 - 0.5F) * this.scale)
                .color(0)
                .border(Math.max(1.0F, 1.35F * this.scale), this.fade(this.accent(0.42F * var6)))
                .shadow(this.fade(this.accent(0.12F * var6)), 5.0F * this.scale)
                .draw();
        }
    }

    void label(String var1, float var2, float var3, float var4, int var5, int var6, float var7) {
        this.text(
            Fonts.onest(var5).ellipsize(OptionTranslations.display(var1), var4, 0.0F, Math.max(0.0F, var7)), var2, var3, var4, var5, var6
        );
    }

    void center(String var1, float var2, float var3, float var4, float var5, int var6, int var7) {
        var1 = Fonts.onest(var6).ellipsize(OptionTranslations.display(var1), var5, 0.0F, Math.max(0.0F, var4));
        this.text(var1, var2 + (var4 - measure(var1, var5, var6)) / 2.0F, var3, var5, var6, var7);
    }

    void toggle(Object owner, boolean var2, float var3, float var4, float var5, float var6, Runnable runnable) {
        float var8 = this.anim(owner, "checked", var2 ? 1.0F : 0.0F);
        float var9 = this.hover(new Control(owner, "toggle"), var3 - 6.0F, var4 - 6.0F, var5 + 12.0F, var6 + 12.0F);
        this.box(var3 - 3.0F, var4 - 3.0F, var5 + 6.0F, var6 + 6.0F, var6 / 2.0F + 3.0F, this.accent(0.1F * var9), 0);
        this.box(var3, var4, var5, var6, var6 / 2.0F, Colors.lerp(872415231, this.accent, var8), 0);
        float var10 = var6 - 4.0F;
        this.circle(
            var3 + var6 / 2.0F + (var5 - var6) * var8, var4 + var6 / 2.0F, var10, Colors.lerp(-855638017, -14081489, var8)
        );
        this.action(var3 - 6.0F, var4 - 6.0F, var5 + 12.0F, var6 + 12.0F, runnable);
    }

    record CircleBounds(float x, float y, float diameter) {
    }

    record Clip(float x, float y, float w, float h) {
    }

    record Control(Object owner, String channel) {
    }

    record Hit(float x, float y, float w, float h, IntConsumer action) {
        boolean contains(float var1, float var2) {
            return var1 >= this.x && var2 >= this.y && var1 < this.x + this.w && var2 < this.y + this.h;
        }
    }

    record ItemDraw(ItemStack stack, float x, float y, float size, Clip clip) {
    }

    final class Scope implements AutoCloseable {
        private final float savedAlpha;
        private final float savedMy;
        private final float savedY;

        Scope(float nullx, final float nullxx) {
            Objects.requireNonNull(ClickGuiCanvas.this);
            super();
            this.savedY = ClickGuiCanvas.this.originY;
            this.savedMy = ClickGuiCanvas.this.my;
            this.savedAlpha = ClickGuiCanvas.this.alpha;
            float var4 = (1.0F - nullx) * nullxx;
            ClickGuiCanvas.this.originY = ClickGuiCanvas.this.originY + var4 * ClickGuiCanvas.this.scale;
            ClickGuiCanvas.this.my -= var4;
            ClickGuiCanvas.this.alpha *= nullx;
        }

        @Override
        public void close() {
            ClickGuiCanvas.this.originY = this.savedY;
            ClickGuiCanvas.this.my = this.savedMy;
            ClickGuiCanvas.this.alpha = this.savedAlpha;
        }
    }
}
