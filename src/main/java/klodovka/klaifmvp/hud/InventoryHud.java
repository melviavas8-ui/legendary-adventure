package klodovka.klaifmvp.hud;

import java.util.List;
import klodovka.klaifmvp.config.MenuConfig;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.misc.ServerHelperModule;
import klodovka.klaifmvp.module.impl.misc.ServerHelperModule.QuickUseEntry;
import klodovka.klaifmvp.module.impl.visual.HUDModule;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.RenderContext;
import klodovka.klaifmvp.render.font.FontWeight;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.render.gui.TextAlignment;
import klodovka.klaifmvp.util.math.InterpolationMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;

public final class InventoryHud {

    private float dragOffsetX;

    private static final float CARD_GAP = 4.0F;

    private float x;

    private static final float DEFAULT_Y_FRACTION = 0.08F;

    private float dragOffsetY;

    private static final float BIND_TOP = 31.0F;

    private boolean dragging;

    private static final float BLUR = 33.0F;

    private float y;

    private static final float BIND_HEIGHT = 12.0F;

    private static final float BIND_HORIZONTAL_PADDING = 4.0F;

    private float width;

    private static final float BIND_RADIUS = 3.0F;

    private static final float ITEM_BACKGROUND_RADIUS = 10.0F;

    private static final float DEFAULT_X_FRACTION = 0.72F;

    private float height;

    private static final float BIND_TEXT_SIZE = 10.0F;

    private static final float ITEM_BACKGROUND_HEIGHT = 36.0F;

    private static final float BIND_MIN_WIDTH = 25.0F;

    private static final float ITEM_SIZE = 19.0F;

    private static final float ELEMENT_SCALE = 1.15F;

    private static final float ITEM_BACKGROUND_WIDTH = 36.0F;

    private boolean initialized;

    private void initialize(Minecraft client) {
        if (!this.initialized) {
            this.initialized = true;
            float var2 = Math.max(0.0F, client.getWindow().getGuiScaledWidth() - this.width);
            float var3 = Math.max(0.0F, client.getWindow().getGuiScaledHeight() - this.height);
            this.x = MenuConfig.getFloat("hud.serverHelper.x", 0.72F) * var2;
            this.y = MenuConfig.getFloat("hud.serverHelper.y", 0.08F) * var3;
        }
    }

    private static void drawItem(
        Minecraft client, 
        GuiGraphicsExtractor guiGraphicsExtractor, 
        LocalPlayer player, 
        ItemStack stack, 
        float var4, 
        float var5, 
        float var6, 
        int var7) {
        float var8 = Math.max(1.0F, (float) client.getWindow().getGuiScale());
        float var9 = Math.round(var4 * var8) / var8;
        float var10 = Math.round(var5 * var8) / var8;
        Matrix3x2fStack pose = guiGraphicsExtractor.pose();
        pose.pushMatrix();
        pose.translate(var9, var10);
        pose.scale(var6 / 16.0F);
        guiGraphicsExtractor.item(player, stack, 0, 0, var7);
        pose.popMatrix();
    }

    public void resetPosition() {
        this.dragging = false;
        this.initialized = false;
    }

    public void stopDrag(Minecraft client) {
        if (this.dragging) {
            this.dragging = false;
            float var2 = Math.max(1.0F, client.getWindow().getGuiScaledWidth() - this.width);
            float var3 = Math.max(1.0F, client.getWindow().getGuiScaledHeight() - this.height);
            MenuConfig.save(json -> {
                json.addProperty("hud.serverHelper.x", InterpolationMath.clamp01(this.x / var2));
                json.addProperty("hud.serverHelper.y", InterpolationMath.clamp01(this.y / var3));
            });
        }
    }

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
            this.clamp(client);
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

    private void clamp(Minecraft client) {
        this.x = InterpolationMath.clamp(this.x, 0.0F, Math.max(0.0F, client.getWindow().getGuiScaledWidth() - this.width));
        this.y = InterpolationMath.clamp(this.y, 0.0F, Math.max(0.0F, client.getWindow().getGuiScaledHeight() - this.height));
    }

    public boolean isDragging() {
        return this.dragging;
    }

    public void render(Minecraft client, float var2) {
        float var17 = var2 * 1.15F;
        LocalPlayer player = client.player;
        ServerHelperModule enabled = ModuleManager.INSTANCE.getEnabled(ServerHelperModule.class);
        List<QuickUseEntry> quickUseEntries = enabled != null && player != null ? enabled.quickUseEntries(player) : List.of();
        if (quickUseEntries.isEmpty()) {
            this.width = this.height = 0.0F;
            if (this.dragging) {
                this.stopDrag(client);
            }
        } else {
            SdfFont sdfFont = Fonts.sfPro(500);
            float size = 10.0F * var17;
            float[] values = new float[quickUseEntries.size()];
            float var9 = 0.0F;
            for (int index = 0; index < quickUseEntries.size(); index++) {
                float var11 = sdfFont.measureWidth(((QuickUseEntry) quickUseEntries.get(index)).bindLabel(), size, 0.0F) / var17;
                values[index] = Math.max(36.0F, Math.max(25.0F, var11 + 8.0F));
                var9 += values[index];
                if (index + 1 < quickUseEntries.size()) {
                    var9 += 4.0F;
                }
            }
            this.width = var9 * var17;
            this.height = 43.0F * var17;
            this.initialize(client);
            this.clamp(client);
            HudBoundsRegistry.add("ServerHelper", this.x, this.y, this.width, this.height);
            float x = this.x;
            for (int index2 = 0; index2 < quickUseEntries.size(); index2++) {
                QuickUseEntry quickUseEntry = (QuickUseEntry) quickUseEntries.get(index2);
                float width = values[index2] * var17;
                GuiRenderer.rect(x, this.y, width, 36.0F * var17)
                    .color(HUDModule.panelColor())
                    .radius(10.0F * var17)
                    .blur(33.0F * var17)
                    .blurTintScale(1.0F)
                    .draw();
                float width2 = Math.max(25.0F, sdfFont.measureWidth(quickUseEntry.bindLabel(), size, 0.0F) / var17 + 8.0F) * var17;
                float x2 = x + (width - width2) * 0.5F;
                float y = this.y + 31.0F * var17;
                GuiRenderer.rect(x2, y, width2, 12.0F * var17).color(AccentColors.getAccent()).radius(3.0F * var17).draw();
                GuiRenderer.text(x2 + width2 * 0.5F, sdfFont.centeredTextY(y + 6.0F * var17, size), size, quickUseEntry.bindLabel())
                    .font(sdfFont)
                    .style(FontWeight.MEDIUM)
                    .color(-1)
                    .align(TextAlignment.CENTER)
                    .draw();
                x += width + 4.0F * var17;
            }
            this.drawItems(client, player, quickUseEntries, values, var17);
        }
    }

    private void drawItems(Minecraft client, LocalPlayer player, List<QuickUseEntry> quickUseEntries, float[] values, float var5) {
        GuiGraphicsExtractor guiGraphicsExtractor = RenderContext.currentGuiGraphicsExtractor();
        if (guiGraphicsExtractor != null) {
            GuiRenderer.flush();
            float var7 = this.x;
            float var8 = 19.0F * var5;
            float var9 = this.y + (36.0F * var5 - var8) * 0.5F;
            for (int index = 0; index < quickUseEntries.size(); index++) {
                float var11 = values[index] * var5;
                ItemStack stack = ((QuickUseEntry) quickUseEntries.get(index)).icon();
                if (!stack.isEmpty()) {
                    drawItem(client, guiGraphicsExtractor, player, stack, var7 + (var11 - var8) * 0.5F, var9, var8, index);
                }
                var7 += var11 + 4.0F * var5;
            }
        }
    }
}
