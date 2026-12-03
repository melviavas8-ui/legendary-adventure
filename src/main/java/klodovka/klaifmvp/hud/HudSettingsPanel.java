package klodovka.klaifmvp.hud;

import java.util.Locale;
import klodovka.klaifmvp.animation.OpenAnimation;
import klodovka.klaifmvp.config.MenuConfig;
import klodovka.klaifmvp.module.impl.visual.HUDModule;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;

public final class HudSettingsPanel {

    private float width;

    private float y;

    private float u;

    private float x;

    private float inlineBase;

    public static final float INLINE_HEIGHT = 52.0F;

    private float inlineX;

    private float inlineOffset;

    private String key;

    private long opened;

    private float value;

    private boolean dragging;

    private float inlineY;

    private float inlineUnit;

    private klodovka.klaifmvp.hud.HudBoundsRegistry.Bounds anchor;

    private float height;

    private float inlineWidth;

    private float inlineOpacity;

    private void save() {
        if (this.dragging && this.key != null) {
            String var1 = this.key;
            float var2 = this.value;
            MenuConfig.save(json -> json.addProperty("hud.elementScale." + var1, var2));
        }
        this.dragging = false;
    }

    public boolean release() {
        boolean var1 = this.dragging;
        this.save();
        return var1;
    }

    public void close() {
        this.save();
        this.key = null;
        this.anchor = null;
    }

    public static float scale(String var0) {
        float var1 = MenuConfig.getFloat("hud.elementScale." + var0, 1.0F);
        return Float.isFinite(var1) ? Math.clamp(var1, 0.5F, 2.0F) : 1.0F;
    }

    private void update(float var1) {
        this.value = Math.round(Math.clamp((var1 - this.x - 15.0F * this.u) / (this.width - 30.0F * this.u), 0.0F, 1.0F) * 30.0F) / 20.0F + 0.5F;
    }

    public float scaleFor(String var1) {
        return this.dragging && var1.equals(this.key) ? this.value : scale(var1);
    }

    public boolean click(float var1, float var2, int var3) {
        if (this.key != null && 
            !(var1 < this.x) && 
            !(var1 > this.x + this.width) && 
            !(var2 < this.y + this.inlineOffset) && 
            !(var2 > this.y + this.height)) {
            float var4 = !this.key.equals("TargetHUD") && !this.key.equals("Notifications") ? 50.0F : 26.0F;
            if (var3 == 1 && var2 >= this.y + this.inlineOffset + var4 * this.u) {
                this.dragging = true;
                this.update(var1);
            }
            if (var3 == 3 && var2 >= this.y + this.inlineOffset + var4 * this.u) {
                this.value = 1.0F;
                this.dragging = true;
                this.save();
            }
            return true;
        } else {
            return false;
        }
    }

    public void renderInlineSlider(Minecraft client) {
        if (this.key != null && (this.key.equals("TargetHUD") || this.key.equals("Notifications"))) {
            if (this.dragging) {
                this.update((float) client.mouseHandler.getScaledXPos(client.getWindow()));
            }
            float var2 = this.inlineOpacity;
            float var3 = this.y + this.inlineOffset;
            SdfFont sdfFont = Fonts.googleSans(500);
            float var5 = var3 + 14.0F * this.u;
            GuiRenderer.text(this.x + 15.0F * this.u, sdfFont.centeredTextY(var5, 15.0F * this.u), 15.0F * this.u, "Размер элемента")
                .font(sdfFont)
                .color(Colors.multiplyAlpha(-1, var2))
                .draw();
            float var6 = this.dragging ? this.value : scale(this.key);
            String var7 = String.format(Locale.ROOT, "%.2fx", var6);
            GuiRenderer.text(this.x + this.width - 15.0F * this.u - sdfFont.measureWidth(var7, 13.0F * this.u, 0.0F), sdfFont.centeredTextY(var5, 13.0F * this.u), 13.0F * this.u, var7)
                .font(sdfFont)
                .color(Colors.multiplyAlpha(-1, var2))
                .draw();
            float x = this.x + 15.0F * this.u;
            float y = var3 + 32.0F * this.u;
            float width = this.width - 30.0F * this.u;
            float var11 = (var6 - 0.5F) / 1.5F;
            GuiRenderer.rect(x, y, width, 8.0F * this.u).radius(4.0F * this.u).color(Colors.multiplyAlpha(318767103, var2)).draw();
            GuiRenderer.rect(x, y, width * var11, 8.0F * this.u)
                .radius(4.0F * this.u)
                .color(Colors.multiplyAlpha(AccentColors.getAccent(), var2))
                .draw();
            GuiRenderer.rect(x + width * var11 - 5.5F * this.u, y - 1.5F * this.u, 11.0F * this.u, 11.0F * this.u)
                .radius(6.0F * this.u)
                .color(Colors.multiplyAlpha(-1, var2))
                .draw();
        }
    }

    public void open(klodovka.klaifmvp.hud.HudBoundsRegistry.Bounds anchor) {
        if (anchor.key().equals(this.key)) {
            this.close();
        } else {
            this.save();
            this.key = anchor.key();
            this.anchor = anchor;
            this.value = scale(this.key);
            this.opened = System.nanoTime();
        }
    }

    public void inlinePanel(
        String var1, 
        float inlineX, 
        float inlineY, 
        float inlineWidth, 
        float inlineUnit, 
        float inlineOpacity, 
        float inlineBase) {
        if (var1.equals(this.key)) {
            this.inlineX = inlineX;
            this.inlineY = inlineY;
            this.inlineWidth = inlineWidth;
            this.inlineUnit = inlineUnit;
            this.inlineOpacity = inlineOpacity;
            this.inlineBase = inlineBase;
            this.x = inlineX;
            this.y = inlineY;
            this.width = inlineWidth;
            this.u = inlineUnit;
            this.inlineOffset = inlineBase * inlineUnit;
            this.height = this.inlineOffset + 52.0F * inlineUnit;
        }
    }

    public void render(Minecraft client, float var2) {
        if (!(client.gui.screen() instanceof ChatScreen)) {
            this.close();
        } else if (this.key != null && this.anchor != null) {
            if (this.dragging) {
                this.update((float) client.mouseHandler.getScaledXPos(client.getWindow()));
            }
            float var3 = OpenAnimation.progress(this.opened, System.nanoTime());
            boolean var4 = this.key.equals("TargetHUD") || this.key.equals("Notifications");
            if (!var4) {
                float var5 = this.key.equals("TargetHUD") ? 73.0F : (this.key.equals("Notifications") ? 212.0F : 0.0F);
                float var6 = (var4 ? var5 : 0.0F) + 82.0F;
                klodovka.klaifmvp.hud.NotificationLayout.Bounds bounds = NotificationLayout.anchored(
                    new klodovka.klaifmvp.hud.NotificationLayout.Bounds(this.anchor.x(), this.anchor.y(), this.anchor.width(), this.anchor.height()), 
                    220.0F * var2, 
                    var6 * var2, 
                    client.getWindow()
                    .getGuiScaledWidth(), 
                    client.getWindow()
                    .getGuiScaledHeight(), 
                    4.0F * var2);
                this.u = var2 * NotificationLayout.openingScale(var3);
                this.x = bounds.x();
                this.y = bounds.y();
                this.inlineOffset = var5 * this.u;
                this.width = 220.0F * this.u;
                this.height = var6 * this.u;
                float y = var4 ? this.y + this.inlineOffset : this.y;
                float height = var4 ? 82.0F * this.u : this.height;
                if (!var4) {
                    GuiRenderer.rect(this.x, y, this.width, height)
                        .radius(11.0F * this.u)
                        .color(Colors.multiplyAlpha(HUDModule.panelColor(242), var3))
                        .blur(33.0F * this.u, var3)
                        .draw();
                }
                SdfFont sdfFont = Fonts.googleSans(500);
                if (!var4) {
                    GuiRenderer.text(this.x + 15.0F * this.u, sdfFont.centeredTextY(this.y + 19.0F * this.u, 15.0F * this.u), 15.0F * this.u, this.key)
                        .font(sdfFont)
                        .color(Colors.multiplyAlpha(-1, var3))
                        .draw();
                }
                float var11 = y + (var4 ? 19 : 42) * this.u;
                GuiRenderer.text(this.x + 15.0F * this.u, sdfFont.centeredTextY(var11, 15.0F * this.u), 15.0F * this.u, "Размер элемента")
                    .font(sdfFont)
                    .color(Colors.multiplyAlpha(-1, var3))
                    .draw();
                float var12 = this.dragging ? this.value : scale(this.key);
                String var13 = String.format(Locale.ROOT, "%.2fx", var12);
                GuiRenderer.text(this.x + this.width - 15.0F * this.u - sdfFont.measureWidth(var13, 13.0F * this.u, 0.0F), sdfFont.centeredTextY(var11, 13.0F * this.u), 13.0F * this.u, var13)
                    .font(sdfFont)
                    .color(Colors.multiplyAlpha(-1, var3))
                    .draw();
                float x = this.x + 15.0F * this.u;
                float y2 = y + 60.0F * this.u;
                float width = this.width - 30.0F * this.u;
                float var17 = (var12 - 0.5F) / 1.5F;
                GuiRenderer.rect(x, y2, width, 8.0F * this.u).radius(4.0F * this.u).color(Colors.multiplyAlpha(318767103, var3)).draw();
                GuiRenderer.rect(x, y2, width * var17, 8.0F * this.u)
                    .radius(4.0F * this.u)
                    .color(Colors.multiplyAlpha(AccentColors.getAccent(), var3))
                    .draw();
                GuiRenderer.rect(x + width * var17 - 5.5F * this.u, y2 - 1.5F * this.u, 11.0F * this.u, 11.0F * this.u)
                    .radius(6.0F * this.u)
                    .color(Colors.multiplyAlpha(-1, var3))
                    .draw();
            }
        }
    }
}
