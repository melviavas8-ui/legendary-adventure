package klodovka.klaifmvp.hud;

import klodovka.klaifmvp.module.impl.visual.HUDModule;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.RenderContext;
import klodovka.klaifmvp.render.font.FontWeight;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.render.gui.TextAlignment;
import klodovka.klaifmvp.util.math.InterpolationMath;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;

public final class HotbarHud {

    private static final float SELECTION_TOP = 2.0F;

    private static final float ITEM_COUNT_INSET = 3.0F;

    private static final int DURABILITY_TRACK_COLOR = klodovka.klaifmvp.util.Colors.rgba(0, 0, 0, 160);

    private static final float EXPERIENCE_LEVEL_SIZE = 18.0F;

    private static final float SELECTION_WIDTH = 55.0F;

    private static final float ITEM_SIZE = 32.0F;

    private static final float SELECTION_HEIGHT = 56.0F;

    private static final float DURABILITY_BAR_Y = 50.0F;

    private static final float SELECTION_RADIUS = 15.0F;

    private static final float EXPERIENCE_HEIGHT = 4.0F;

    private float renderedTop = Float.NaN;

    private static final int DIVIDER_COLOR = klodovka.klaifmvp.util.Colors.rgba(255, 255, 255, 5);

    private static final int SLOT_COUNT = 9;

    private static final float BLUR = 33.0F;

    private static final float OFFHAND_GAP = 8.0F;

    private static final float TEXT_SIZE = 16.0F;

    private static final float DURABILITY_BAR_HEIGHT = 3.0F;

    private static final float EXPERIENCE_INSET = 6.0F;

    private static final float BOTTOM_MARGIN = 12.0F;

    private static final int EXPERIENCE_TRACK_COLOR = klodovka.klaifmvp.util.Colors.rgba(255, 255, 255, 38);

    private long previousFrameNanos;

    private static final float DURABILITY_BAR_WIDTH = 32.0F;

    private static final float HEIGHT = 60.0F;

    private static final float WIDTH = 534.0F;

    private static final float OFFHAND_SIZE = 60.0F;

    private float animatedSlot;

    private float renderedWidth;

    private static final float ITEM_COUNT_TEXT_SIZE = 16.0F;

    private boolean animationInitialized;

    private static final int EXPERIENCE_SEGMENTS = 18;

    private static final int EXPERIENCE_FILL_COLOR = klodovka.klaifmvp.util.Colors.rgb(128, 255, 32);

    private static final float SLOT_WIDTH = 59.333332F;

    private static final int TEXT_COLOR = -1;

    private static final float RADIUS = 15.0F;

    private static final float EXPERIENCE_GAP = 8.0F;

    private static void drawDurability(ItemStack stack, float var1, float var2, float var3) {
        if (stack != null && !stack.isEmpty()) {
            boolean var4 = stack.isDamageableItem() && stack.getMaxDamage() > 0;
            boolean barVisible = stack.isBarVisible();
            if (var4 || barVisible) {
                if (stack.isDamaged() || barVisible) {
                    float var6;
                    int topLeftColor;
                    if (var4) {
                        int maxDamage = stack.getMaxDamage();
                        int damageValue = stack.getDamageValue();
                        int var10 = Math.max(0, maxDamage - damageValue);
                        var6 = InterpolationMath.clamp01((float) var10 / maxDamage);
                        topLeftColor = getDurabilityColor(var6);
                    } else {
                        var6 = InterpolationMath.clamp01(stack.getBarWidth() / 13.0F);
                        topLeftColor = klodovka.klaifmvp.util.Colors.withAlpha(stack.getBarColor(), 255);
                    }
                    float width = 32.0F * var3;
                    float height = 3.0F * var3;
                    float x = var1 - width * 0.5F;
                    float y = var2 + 50.0F * var3;
                    float var12 = height * 0.5F;
                    GuiRenderer.rect(x, y, width, height).color(DURABILITY_TRACK_COLOR).radius(var12).draw();
                    if (var6 > 0.0F) {
                        float width2 = Math.max(height, width * var6);
                        GuiRenderer.rect(x, y, width2, height)
                            .color(topLeftColor)
                            .radius(var12)
                            .shadow(klodovka.klaifmvp.util.Colors.withAlpha(topLeftColor, 90), 3.0F * var3)
                            .draw();
                    }
                }
            }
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
        Matrix3x2fStack pose = guiGraphicsExtractor.pose();
        float guiScale = client.getWindow().getGuiScale();
        float var10 = Math.round(var4 * guiScale) / guiScale;
        float var11 = Math.round(var5 * guiScale) / guiScale;
        float var12 = var6 / 16.0F;
        pose.pushMatrix();
        pose.translate(var10, var11);
        pose.scale(var12);
        float var13 = popProgress(stack);
        if (var13 > 0.0F) {
            float var14 = 1.0F + var13 / 5.0F;
            pose.pushMatrix();
            pose.translate(8.0F, 12.0F);
            pose.scale(1.0F / var14, (var14 + 1.0F) * 0.5F);
            pose.translate(-8.0F, -12.0F);
        }
        guiGraphicsExtractor.item(player, stack, 0, 0, var7);
        if (var13 > 0.0F) {
            pose.popMatrix();
        }
        pose.popMatrix();
    }

    private static float popProgress(ItemStack stack) {
        if (stack.getPopTime() <= 0) {
            return 0.0F;
        } else {
            DeltaTracker deltaTracker = RenderContext.currentDeltaTracker();
            float var2 = deltaTracker != null ? deltaTracker.getGameTimeDeltaPartialTick(false) : 0.0F;
            return stack.getPopTime() - var2;
        }
    }

    private static int getDurabilityColor(float var0) {
        float var1 = InterpolationMath.clamp01(var0);
        if (var1 >= 0.5F) {
            float var3 = (var1 - 0.5F) / 0.5F;
            return klodovka.klaifmvp.util.Colors.lerp(klodovka.klaifmvp.render.AccentColors.Colors.TRAFFIC_MINIMIZE, klodovka.klaifmvp.render.AccentColors.Colors.TRAFFIC_MAXIMIZE, var3);
        } else {
            float var2 = var1 / 0.5F;
            return klodovka.klaifmvp.util.Colors.lerp(klodovka.klaifmvp.render.AccentColors.Colors.TRAFFIC_CLOSE, klodovka.klaifmvp.render.AccentColors.Colors.TRAFFIC_MINIMIZE, var2);
        }
    }

    private static void drawCount(ItemStack stack, float x, float var2, SdfFont sdfFont, float size) {
        if (stack.getCount() != 1) {
            GuiRenderer.text(x, var2 - sdfFont.textHeight(size), size, Integer.toString(stack.getCount()))
                .font(sdfFont)
                .style(FontWeight.MEDIUM)
                .color(-1)
                .align(TextAlignment.RIGHT)
                .draw();
        }
    }

    private static void drawExperience(LocalPlayer player, float var1, float var2, float var3) {
        float x = var1 + 6.0F * var3;
        float width = 522.0F * var3;
        float height = 4.0F * var3;
        float y = var2 - 8.0F * var3;
        float var8 = 2.0F * var3;
        GuiRenderer.rect(x, y, width, height).color(EXPERIENCE_TRACK_COLOR).radius(var8).draw();
        float var9 = Math.max(0.0F, Math.min(1.0F, player.experienceProgress));
        if (var9 > 0.0F) {
            GuiRenderer.rect(x, y, width * var9, height).color(EXPERIENCE_FILL_COLOR).radius(Math.min(var8, width * var9 * 0.5F)).draw();
        }
        float var10 = width / 18.0F;
        for (int index = 1; index < 18; index++) {
            GuiRenderer.rect(x + index * var10, y, Math.max(0.5F, var3), height).color(HUDModule.panelColor(166)).draw();
        }
        if (player.experienceLevel > 0) {
            SdfFont sdfFont = Fonts.sfPro(500);
            float size = 18.0F * var3;
            float y2 = sdfFont.centeredTextY(y - 22.0F * var3, size);
            GuiRenderer.text(x + width * 0.5F, y2, size, Integer.toString(player.experienceLevel))
                .font(sdfFont)
                .style(FontWeight.MEDIUM)
                .color(EXPERIENCE_FILL_COLOR)
                .align(TextAlignment.CENTER)
                .draw();
        }
    }

    public int statsHalfWidth(float var1, int var2) {
        return !(this.renderedWidth <= 1.0F) && !(var1 <= 0.0F) ? Math.round(this.renderedWidth * 0.5F / var1) : var2;
    }

    private static void drawItems(Minecraft client, LocalPlayer player, float var2, float var3, float var4, float var5) {
        GuiGraphicsExtractor guiGraphicsExtractor = RenderContext.currentGuiGraphicsExtractor();
        if (guiGraphicsExtractor != null) {
            GuiRenderer.flush();
            float var7 = 32.0F * var5;
            float var8 = var3 + (60.0F * var5 - var7) * 0.5F;
            SdfFont sdfFont = Fonts.sfPro(500);
            float size = 16.0F * var5;
            ItemStack offhandItem = player.getOffhandItem();
            if (!offhandItem.isEmpty()) {
                float var12 = var4 + 60.0F * var5 * 0.5F;
                drawItem(client, guiGraphicsExtractor, player, offhandItem, var12 - var7 * 0.5F, var8, var7, 10);
                drawCount(offhandItem, var4 + 57.0F * var5, var3 + 57.0F * var5, sdfFont, size);
                drawDurability(offhandItem, var12, var3, var5);
            }
            for (int index = 0; index < 9; index++) {
                ItemStack item = player.getInventory().getItem(index);
                if (!item.isEmpty()) {
                    float var14 = var2 + (index + 0.5F) * 59.333332F * var5;
                    drawItem(client, guiGraphicsExtractor, player, item, var14 - var7 * 0.5F, var8, var7, index + 1);
                    if (item.getCount() != 1) {
                        float x = var14 + 24.5F * var5;
                        float var16 = var3 + 55.0F * var5;
                        drawCount(item, x, var16, sdfFont, size);
                    }
                    drawDurability(item, var14, var3, var5);
                }
            }
        }
    }

    private float updateSelection(int animatedSlot) {
        long previousFrameNanos = System.nanoTime();
        if (!this.animationInitialized) {
            this.animationInitialized = true;
            this.animatedSlot = animatedSlot;
            this.previousFrameNanos = previousFrameNanos;
            return this.animatedSlot;
        } else {
            float var4 = Math.min(0.1F, Math.max(0.0F, (float) (previousFrameNanos - this.previousFrameNanos) / 1.0E9F));
            this.previousFrameNanos = previousFrameNanos;
            float var5 = 1.0F - (float) Math.exp(-18.0F * var4);
            this.animatedSlot = this.animatedSlot + (animatedSlot - this.animatedSlot) * var5;
            if (Math.abs(animatedSlot - this.animatedSlot) < 0.002F) {
                this.animatedSlot = animatedSlot;
            }
            return this.animatedSlot;
        }
    }

    public float decorationOffset(Minecraft client) {
        return Float.isNaN(this.renderedTop) ? 0.0F : -7.0F / Math.max(1, client.getWindow().getGuiScale());
    }

    public void render(Minecraft client, float var2) {
        LocalPlayer player = client.player;
        if (player != null && !player.isSpectator()) {
            float renderedWidth = 534.0F * var2;
            float height = 60.0F * var2;
            float x = (client.getWindow().getGuiScaledWidth() - renderedWidth) * 0.5F;
            float renderedTop = client.getWindow().getGuiScaledHeight() - height - 12.0F * var2;
            float x2 = x - 68.0F * var2;
            HudBoundsRegistry.add("Hotbar", x, renderedTop, renderedWidth, height);
            this.renderedTop = renderedTop;
            this.renderedWidth = renderedWidth;
            drawExperience(player, x, renderedTop, var2);
            if (!player.getOffhandItem().isEmpty()) {
                GuiRenderer.rect(x2, renderedTop, 60.0F * var2, height)
                    .color(HUDModule.panelColor())
                    .radius(15.0F * var2)
                    .blur(33.0F * var2)
                    .blurTintScale(1.0F)
                    .draw();
            }
            GuiRenderer.rect(x, renderedTop, renderedWidth, height)
                .color(HUDModule.panelColor())
                .radius(15.0F * var2)
                .blur(33.0F * var2)
                .blurTintScale(1.0F)
                .draw();
            float var9 = this.updateSelection(player.getInventory().getSelectedSlot());
            float var10 = 2.166666F;
            GuiRenderer.rect(x + (var9 * 59.333332F + var10) * var2, renderedTop + 2.0F * var2, 55.0F * var2, 56.0F * var2)
                .color(AccentColors.getAccent())
                .radius(15.0F * var2)
                .draw();
            for (int index = 1; index < 9; index++) {
                GuiRenderer.rect(x + index * 59.333332F * var2, renderedTop, 1.0F * var2, height).color(DIVIDER_COLOR).draw();
            }
            SdfFont sdfFont = Fonts.sfPro(500);
            float size = 16.0F * var2;
            float y = sdfFont.centeredTextY(renderedTop + height * 0.5F, size);
            for (int index2 = 0; index2 < 9; index2++) {
                if (player.getInventory().getItem(index2).isEmpty()) {
                    float x3 = x + (index2 + 0.5F) * 59.333332F * var2;
                    GuiRenderer.text(x3, y, size, Integer.toString(index2 + 1))
                        .font(sdfFont)
                        .style(FontWeight.MEDIUM)
                        .color(-1)
                        .align(TextAlignment.CENTER)
                        .draw();
                }
            }
            drawItems(client, player, x, renderedTop, x2, var2);
        } else {
            this.renderedTop = Float.NaN;
            this.renderedWidth = 0.0F;
            this.animationInitialized = false;
        }
    }
}
