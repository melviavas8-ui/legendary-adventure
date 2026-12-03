package klodovka.klaifmvp.hud;

import java.util.Locale;
import java.util.UUID;
import klodovka.klaifmvp.animation.OpenAnimation;
import klodovka.klaifmvp.chat.NameProtection;
import klodovka.klaifmvp.combat.CurrentCombatTarget;
import klodovka.klaifmvp.config.MenuConfig;
import klodovka.klaifmvp.hud.HealthBubbleGeometry.Bubble;
import klodovka.klaifmvp.hud.HealthBubbleGeometry.Light;
import klodovka.klaifmvp.hud.NotificationLayout.Bounds;
import klodovka.klaifmvp.i18n.Translations;
import klodovka.klaifmvp.module.impl.misc.ScoreboardHealthModule;
import klodovka.klaifmvp.module.impl.visual.HUDModule;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.RenderContext;
import klodovka.klaifmvp.render.font.FontWeight;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.gui.BorderRenderer;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.render.gui.PlayerHeadRenderer;
import klodovka.klaifmvp.render.gui.TextAlignment;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.util.Colors;
import klodovka.klaifmvp.util.math.InterpolationMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;

public final class TargetHud {

    private float width;

    private static final float EQUIPMENT_SIZE = 12.0F;

    private float visibility;

    private long settingsOpenedAt;

    private static final float DEFAULT_X_FRACTION = 0.48F;

    private static final float HEAD_Y = 10.0F;

    private float realX;

    private static final float EQUIPMENT_GAP = 3.0F;

    private static final float HEAD_SIZE = 41.0F;

    private boolean initialized;

    private static final int EMPTY_COLOR = Colors.rgba(255, 255, 255, 38);

    private long lastAppearNanos;

    private Bounds settingsAnchor;

    private final ModeSetting design = new ModeSetting("Design", "Обычный", "Обычный", "Новый");

    private static final float HEAD_X = 8.0F;

    private float height;

    private float y;

    private static final float HEAD_INDICATOR_THICKNESS = 2.0F;

    private static final float SHOW_SECONDS = 0.34F;

    private static final float EQUIPMENT_Y = 32.0F;

    private boolean animatedFrame;

    private float realHeight;

    private static final float BLUR = 33.0F;

    private Bounds settingsBounds;

    private float realY;

    private static final float HIDE_SECONDS = 0.24F;

    private static final float NAME_CENTER_Y = 18.0F;

    private static final float MIN_WIDTH = 183.0F;

    private long lastIndicatorFrameNanos;

    private UUID newTargetId;

    private boolean dragging;

    private static final float HEAD_INDICATOR_RADIUS = 10.5F;

    private AbstractClientPlayer shownTarget;

    private float x;

    private static final float DEFAULT_Y_FRACTION = 0.66F;

    private static final int HEALTH_TRACK = Colors.rgba(255, 255, 255, 22);

    private float animatedHealthFraction;

    private float realWidth;

    private float dragOffsetY;

    private static final float CONTENT_X = 61.0F;

    private float dragOffsetX;

    private static final int ABSORPTION_COLOR = Colors.rgb(255, 198, 74);

    private static final float HEAD_INDICATOR_GAP = 1.5F;

    private UUID indicatorTargetId;

    private float animatedWidth;

    private static final float HEIGHT = 60.0F;

    private static final EquipmentSlot[] SLOTS = new EquipmentSlot[] { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND };

    private float settingsUnit;

    private final TargetHealthAnimation newHealth = new TargetHealthAnimation();

    private float animatedCombinedFraction;

    private static float drawAlpha = 1.0F;

    private static final float RADIUS = 15.0F;

    private boolean settingsOpen;

    private static void drawHealthBubbles(float var0, float var1, float var2, float var3, float var4, float var5, long var6, int var8) {
        for (Bubble bubble : HealthBubbleGeometry.sample(var5, var6 / 1.0E9)) {
            if (!(bubble.opacity() < 0.01F)) {
                double var11 = (-Math.PI / 2) + bubble.turn() * Math.PI * 2.0;
                float var13 = var2 + bubble.radialOffset() * var3;
                float var14 = var0 + (float) Math.cos(var11) * var13;
                float var15 = var1 + (float) Math.sin(var11) * var13;
                float var16 = bubble.radius() * var3;
                int var17 = bubble.turn() >= 1.0F - var4 ? var8 : ABSORPTION_COLOR;
                GuiRenderer.rect(var14 - var16, var15 - var16, var16 * 2.0F, var16 * 2.0F)
                    .radius(var16)
                    .color(applyDrawAlpha(Colors.multiplyAlpha(var17, bubble.opacity() * 0.28F)))
                    .border(0.65F * var3, applyDrawAlpha(Colors.multiplyAlpha(var17, bubble.opacity() * 0.95F)))
                    .shadow(applyDrawAlpha(Colors.multiplyAlpha(var17, bubble.opacity() * 0.55F)), 3.5F * var3)
                    .draw();
            }
        }
    }

    public TargetHud() {
        String string = MenuConfig.getString("hud.target.design", "Обычный");
        if (this.design.containsMode(string)) {
            this.design.setValue(string);
        }
    }

    private static int applyDrawAlpha(int var0) {
        return drawAlpha >= 1.0F ? var0 : Colors.multiplyAlpha(var0, drawAlpha);
    }

    private void updateHealthIndicator(AbstractClientPlayer player) {
        float health = ScoreboardHealthModule.getHealth(player);
        float effectiveHealth = ScoreboardHealthModule.getEffectiveHealth(player);
        float var4 = Math.max(1.0F, Math.max(player.getMaxHealth(), effectiveHealth));
        float animatedHealthFraction = InterpolationMath.clamp01(health / var4);
        float animatedCombinedFraction = InterpolationMath.clamp01(effectiveHealth / var4);
        long lastIndicatorFrameNanos = System.nanoTime();
        if (player.getUUID().equals(this.indicatorTargetId) && this.lastIndicatorFrameNanos != 0L) {
            float var9 = Math.min(0.1F, (float) (lastIndicatorFrameNanos - this.lastIndicatorFrameNanos) / 1.0E9F);
            float var10 = 1.0F - (float) Math.exp(-10.0F * var9);
            this.animatedHealthFraction = this.animatedHealthFraction + (animatedHealthFraction - this.animatedHealthFraction) * var10;
            this.animatedCombinedFraction = this.animatedCombinedFraction + (animatedCombinedFraction - this.animatedCombinedFraction) * var10;
            if (Math.abs(animatedHealthFraction - this.animatedHealthFraction) < 5.0E-4F) {
                this.animatedHealthFraction = animatedHealthFraction;
            }
            if (Math.abs(animatedCombinedFraction - this.animatedCombinedFraction) < 5.0E-4F) {
                this.animatedCombinedFraction = animatedCombinedFraction;
            }
        } else {
            this.indicatorTargetId = player.getUUID();
            this.animatedHealthFraction = animatedHealthFraction;
            this.animatedCombinedFraction = animatedCombinedFraction;
        }
        this.lastIndicatorFrameNanos = lastIndicatorFrameNanos;
    }

    public void resetPosition() {
        this.dragging = false;
        this.initialized = false;
    }

    private void endAnimatedDraw() {
        if (this.animatedFrame) {
            this.x = this.realX;
            this.y = this.realY;
            this.width = this.realWidth;
            this.height = this.realHeight;
            this.animatedFrame = false;
        }
        drawAlpha = 1.0F;
    }

    private void renderNew(Minecraft client, AbstractClientPlayer player, float var3, float var4) {
        String var5 = NameProtection.protect(player.getGameProfile().name());
        SdfFont fontForText = Fonts.getFontForText(var5, 500);
        float var7 = fontForText.measureWidth(var5, 14.0F * var3, 0.0F) / var3;
        TargetEquipmentLayout targetEquipmentLayout = TargetEquipmentLayout.measure(var7, SLOTS.length);
        this.width = targetEquipmentLayout.width() * var3;
        this.height = 60.0F * var3;
        this.initialize(client);
        this.clamp(client);
        HudBoundsRegistry.add("TargetHUD", this.x, this.y, this.width, this.height);
        float var21 = this.beginAnimatedDraw(var3);
        long previousFrame = System.nanoTime();
        float previousHealth = Math.max(0.0F, ScoreboardHealthModule.getHealth(player));
        float target = Math.max(0.0F, ScoreboardHealthModule.getEffectiveHealth(player) - previousHealth);
        float var13 = Math.max(1.0F, Math.max(player.getMaxHealth(), previousHealth + target));
        if (!player.getUUID().equals(this.newTargetId)) {
            this.newTargetId = player.getUUID();
            this.newHealth.reset(previousHealth, target, previousFrame);
        }
        this.newHealth.update(previousHealth, target, previousFrame);
        float var14 = InterpolationMath.clamp01(this.newHealth.health() / var13);
        float var15 = InterpolationMath.clamp01((this.newHealth.health() + this.newHealth.absorption()) / var13);
        GuiRenderer.rect(this.x, this.y, this.width, this.height)
            .radius(15.0F * var21)
            .color(applyDrawAlpha(HUDModule.panelColor()))
            .blur(33.0F * var21, drawAlpha)
            .blurTintScale(1.0F)
            .draw();
        PlayerHeadRenderer.draw(
            this.x + 8.0F * var21, 
            this.y + 10.0F * var21, 
            41.0F * var21, 
            player.getSkin()
            .body()
            .texturePath(), 
            8.0F * var21, 
            applyDrawAlpha(-1));
        GuiRenderer.text(this.x + 61.0F * var21, fontForText.centeredTextY(this.y + 18.0F * var21, 14.0F * var21), 14.0F * var21, var5)
            .font(fontForText)
            .atlasOnly()
            .style(FontWeight.MEDIUM)
            .color(applyDrawAlpha(-1))
            .draw();
        float var16 = this.x + targetEquipmentLayout.ringCenterX() * var21;
        float var17 = this.y + 30.0F * var21;
        float width = 43.0F * var21;
        float thickness = 2.8F * var21;
        int accent = AccentColors.getAccent();
        ring(var16, var17, width, thickness, 1.0F, Colors.multiplyAlpha(accent, 0.18F));
        if (var15 > var14) {
            ring(var16, var17, width, thickness, var15, ABSORPTION_COLOR);
        }
        ring(var16, var17, width, thickness, var14, accent);
        drawHealthLighting(var16, var17, width / 2.0F, thickness, var21, var14, var15, previousFrame, accent);
        drawHealthBubbles(var16, var17, width / 2.0F, var21, var14, var15, previousFrame, accent);
        this.drawRollingHealth(var16, var17, var21, accent);
        this.drawNewEquipment(player, var21);
    }

    private static AbstractClientPlayer target(Minecraft client) {
        if (CurrentCombatTarget.current() instanceof AbstractClientPlayer player && player.isAlive()) {
            return player;
        } else {
            return client.gui.screen() instanceof ChatScreen && client.player != null ? client.player : null;
        }
    }

    private static void drawItem(
        GuiGraphicsExtractor guiGraphicsExtractor, 
        AbstractClientPlayer player, 
        ItemStack stack, 
        float var3, 
        float var4, 
        float var5, 
        int var6) {
        Matrix3x2fStack pose = guiGraphicsExtractor.pose();
        pose.pushMatrix();
        pose.translate(var3, var4);
        pose.scale(var5 / 16.0F);
        guiGraphicsExtractor.item(player, stack, 0, 0, var6);
        pose.popMatrix();
    }

    private void drawNewEquipment(AbstractClientPlayer player, float var2) {
        GuiGraphicsExtractor guiGraphicsExtractor = RenderContext.currentGuiGraphicsExtractor();
        GuiRenderer.nextLayer();
        for (int index = 0; index < SLOTS.length; index++) {
            float var5 = this.x + TargetEquipmentLayout.itemX(index) * var2;
            float var6 = this.y + 33.0F * var2;
            ItemStack itemBySlot = player.getItemBySlot(SLOTS[index]);
            if (itemBySlot.isEmpty()) {
                BorderRenderer.cross(var5 + 6.25F * var2, var6 + 6.25F * var2, 9.5F * var2, 0.95F * var2, applyDrawAlpha(EMPTY_COLOR));
            } else if (guiGraphicsExtractor != null && itemsVisible()) {
                drawItem(guiGraphicsExtractor, player, itemBySlot, var5, var6, 12.5F * var2, index);
            }
        }
        GuiRenderer.nextLayer();
        for (int index2 = 0; index2 < SLOTS.length; index2++) {
            ItemStack itemBySlot2 = player.getItemBySlot(SLOTS[index2]);
            if (!itemBySlot2.isEmpty() && itemBySlot2.getCount() > 1 && itemsVisible()) {
                float var11 = this.x + TargetEquipmentLayout.itemX(index2) * var2;
                float var12 = this.y + 33.0F * var2;
                SdfFont sdfFont = Fonts.sfPro(500);
                GuiRenderer.text(var11 + 12.5F * var2, var12 + 6.0F * var2, 7.0F * var2, Integer.toString(itemBySlot2.getCount()))
                    .font(sdfFont)
                    .atlasOnly()
                    .color(applyDrawAlpha(-1))
                    .outline(applyDrawAlpha(-436207616), 0.6F * var2)
                    .align(TextAlignment.RIGHT)
                    .draw();
            }
        }
        GuiRenderer.nextLayer();
    }

    private float smoothWidth(float animatedWidth, float var2) {
        if (!(this.animatedWidth <= 0.0F) && !(var2 <= 0.0F)) {
            this.animatedWidth = this.animatedWidth + (animatedWidth - this.animatedWidth) * (1.0F - (float) Math.exp(-14.0F * var2));
        } else {
            this.animatedWidth = animatedWidth;
        }
        if (Math.abs(animatedWidth - this.animatedWidth) < 0.05F) {
            this.animatedWidth = animatedWidth;
        }
        return this.animatedWidth;
    }

    public void dragTo(Minecraft client, float var2, float var3) {
        if (this.dragging) {
            this.x = var2 - this.dragOffsetX;
            this.y = var3 - this.dragOffsetY;
            this.clamp(client);
        }
    }

    public void stopDrag(Minecraft client) {
        if (this.dragging) {
            this.dragging = false;
            float var2 = Math.max(1.0F, client.getWindow().getGuiScaledWidth() - this.width);
            float var3 = Math.max(1.0F, client.getWindow().getGuiScaledHeight() - this.height);
            MenuConfig.save(json -> {
                json.addProperty("hud.target.x", InterpolationMath.clamp01(this.x / var2));
                json.addProperty("hud.target.y", InterpolationMath.clamp01(this.y / var3));
            });
        }
    }

    // $VF: Removed empty exception range
    private void drawRollingHealth(float var1, float var2, float var3, int var4) {
        SdfFont sdfFont = Fonts.sfPro(500);
        float size = 13.0F * var3;
        byte var7 = -1;
        float var8 = this.newHealth.numberProgress();
        GuiRenderer.pushScissor(var1 - 17.0F * var3, var2 - 10.0F * var3, 34.0F * var3, 20.0F * var3);
        try {
            if (var8 < 1.0F) {
                float var9 = this.newHealth.numberDirection() * 17 * var3;
                centeredNumber(sdfFont, this.newHealth.oldNumber(), var1, var2 + var9 * var8, size, var7);
                centeredNumber(sdfFont, this.newHealth.number(), var1, var2 - var9 * (1.0F - var8), size, var7);
            } else {
                centeredNumber(sdfFont, this.newHealth.number(), var1, var2, size, var7);
            }
        } finally {
            GuiRenderer.popScissor();
        }
    }

    private static boolean itemsVisible() {
        return drawAlpha >= 0.6F;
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

    public boolean clickSettings(Minecraft client, float var2, float var3, int var4) {
        if (!(client.gui.screen() instanceof ChatScreen)) {
            return false;
        } else if (this.settingsOpen && this.settingsBounds != null && this.settingsBounds.contains(var2, var3)) {
            if (var4 == 1) {
                float var5 = (var2 - this.settingsBounds.x()) / this.settingsUnit;
                float var6 = (var3 - this.settingsBounds.y()) / this.settingsUnit;
                if (var6 >= 35.0F && var6 <= 60.0F && var5 >= 15.0F && var5 <= 205.0F) {
                    this.design.setValue(var5 < 110.0F ? "Обычный" : "Новый");
                    MenuConfig.save(json -> json.addProperty("hud.target.design", this.design.getValue()));
                }
            }
            return true;
        } else if (var4 == 3 && 
            this.width > 0.0F && 
            this.height > 0.0F && 
            new Bounds(this.x, this.y, this.width, this.height).contains(var2, var3)) {
            this.settingsOpen = !this.settingsOpen;
            this.settingsAnchor = new Bounds(this.x, this.y, this.width, this.height);
            this.settingsOpenedAt = System.nanoTime();
            return true;
        } else {
            this.closeSettings();
            return false;
        }
    }

    public void renderSettings(Minecraft client, float var2, HudSettingsPanel hudSettingsPanel) {
        if (!(client.gui.screen() instanceof ChatScreen)) {
            this.closeSettings();
        } else {
            HudKeyLabel.draw(client, this.x, this.y, this.width, this.height, var2);
            if (this.settingsOpen && this.settingsAnchor != null) {
                float inlineOpacity = OpenAnimation.progress(this.settingsOpenedAt, System.nanoTime());
                float var5 = hudSettingsPanel != null ? 117.0F : 73.0F;
                Bounds bounds = NotificationLayout.anchored(
                    this.settingsAnchor, 
                    220.0F * var2, 
                    var5 * var2, 
                    client.getWindow()
                    .getGuiScaledWidth(), 
                    client.getWindow()
                    .getGuiScaledHeight(), 
                    4.0F * var2);
                float settingsUnit = var2 * NotificationLayout.openingScale(inlineOpacity);
                this.settingsUnit = settingsUnit;
                this.settingsBounds = new Bounds(bounds.x(), bounds.y(), 220.0F * settingsUnit, var5 * settingsUnit);
                float inlineX = bounds.x();
                float inlineY = bounds.y();
                if (hudSettingsPanel != null) {
                    hudSettingsPanel.inlinePanel("TargetHUD", inlineX, inlineY, 220.0F * settingsUnit, settingsUnit, inlineOpacity, 65.0F);
                }
                GuiRenderer.rect(inlineX, inlineY, 220.0F * settingsUnit, var5 * settingsUnit)
                    .radius(11.0F * settingsUnit)
                    .color(Colors.multiplyAlpha(HUDModule.panelColor(242), inlineOpacity))
                    .blur(33.0F * settingsUnit, inlineOpacity)
                    .draw();
                SdfFont sdfFont = Fonts.googleSans(500);
                GuiRenderer.text(inlineX + 15.0F * settingsUnit, sdfFont.centeredTextY(inlineY + 19.0F * settingsUnit, 15.0F * settingsUnit), 15.0F * settingsUnit, Translations.localized("Design", "Дизайн"))
                    .font(sdfFont)
                    .color(Colors.multiplyAlpha(-1, inlineOpacity))
                    .draw();
                GuiRenderer.rect(inlineX + 15.0F * settingsUnit, inlineY + 35.0F * settingsUnit, 190.0F * settingsUnit, 25.0F * settingsUnit)
                    .radius(5.0F * settingsUnit)
                    .color(Colors.multiplyAlpha(150994943, inlineOpacity))
                    .border(settingsUnit, Colors.multiplyAlpha(369098751, inlineOpacity))
                    .draw();
                for (int index = 0; index < this.design.getModes().size(); index++) {
                    String mode = this.design.getModes().get(index);
                    float var12 = inlineX + (15 + index * 95) * settingsUnit;
                    if (this.design.is(mode)) {
                        GuiRenderer.rect(var12 + 3.0F * settingsUnit, inlineY + 38.0F * settingsUnit, 89.0F * settingsUnit, 19.0F * settingsUnit)
                            .radius(4.0F * settingsUnit)
                            .color(Colors.multiplyAlpha(AccentColors.getAccent(), inlineOpacity))
                            .draw();
                    }
                    String var13 = index == 0 ? Translations.localized("Normal", "Обычный") : Translations.localized("New", "Новый");
                    float var14 = sdfFont.measureWidth(var13, 14.0F * settingsUnit, 0.0F);
                    GuiRenderer.text(var12 + (95.0F * settingsUnit - var14) / 2.0F, sdfFont.centeredTextY(inlineY + 47.5F * settingsUnit, 14.0F * settingsUnit), 14.0F * settingsUnit, var13)
                        .font(sdfFont)
                        .color(Colors.multiplyAlpha(-1, inlineOpacity))
                        .draw();
                }
                if (hudSettingsPanel != null) {
                    hudSettingsPanel.renderInlineSlider(client);
                }
            }
        }
    }

    public void closeSettings() {
        this.settingsOpen = false;
    }

    private float beginAnimatedDraw(float var1) {
        float var2 = this.visibility;
        float drawAlpha2 = 1.0F - (1.0F - var2) * (1.0F - var2) * (1.0F - var2);
        float var4 = 1.70158F;
        float var5 = var4 + 1.0F;
        float var6 = var2 - 1.0F;
        float var7 = 1.0F + var5 * var6 * var6 * var6 + var4 * var6 * var6;
        float var8 = 0.86F + 0.14F * var7;
        this.realX = this.x;
        this.realY = this.y;
        this.realWidth = this.width;
        this.realHeight = this.height;
        this.animatedFrame = true;
        this.x = this.realX + this.realWidth * (1.0F - var8) * 0.5F;
        this.y = this.realY + this.realHeight * (1.0F - var8) * 0.5F + (1.0F - drawAlpha2) * 6.0F * var1;
        this.width = this.realWidth * var8;
        this.height = this.realHeight * var8;
        drawAlpha = drawAlpha2;
        return var1 * var8;
    }

    public void render(Minecraft client, float var2) {
        AbstractClientPlayer shownTarget = target(client);
        long lastAppearNanos = System.nanoTime();
        float var6 = this.lastAppearNanos == 0L ? 0.0F : Math.min(0.1F, (float) (lastAppearNanos - this.lastAppearNanos) / 1.0E9F);
        this.lastAppearNanos = lastAppearNanos;
        if (shownTarget != null) {
            this.shownTarget = shownTarget;
        }
        if (shownTarget != null) {
            this.visibility = Math.min(1.0F, this.visibility + var6 / 0.34F);
        } else {
            this.visibility = Math.max(0.0F, this.visibility - var6 / 0.24F);
        }
        if (this.shownTarget != null && (shownTarget != null || !(this.visibility <= 0.0F))) {
            if (shownTarget == null) {
                this.closeSettings();
            }
            try {
                this.draw(client, this.shownTarget, var2, var6);
            } finally {
                this.endAnimatedDraw();
            }
        } else {
            this.width = this.height = 0.0F;
            this.closeSettings();
            this.newTargetId = null;
            this.indicatorTargetId = null;
            this.lastIndicatorFrameNanos = 0L;
            this.shownTarget = null;
            this.visibility = 0.0F;
            this.animatedWidth = 0.0F;
            this.lastAppearNanos = 0L;
        }
    }

    private void initialize(Minecraft client) {
        if (!this.initialized) {
            this.initialized = true;
            float var2 = Math.max(0.0F, client.getWindow().getGuiScaledWidth() - this.width);
            float var3 = Math.max(0.0F, client.getWindow().getGuiScaledHeight() - this.height);
            this.x = MenuConfig.getFloat("hud.target.x", 0.48F) * var2;
            this.y = MenuConfig.getFloat("hud.target.y", 0.66F) * var3;
        }
    }

    private static void centeredNumber(SdfFont sdfFont, String var1, float var2, float var3, float size, int var5) {
        GuiRenderer.text(var2 - sdfFont.measureWidth(var1, size, 0.0F) / 2.0F, sdfFont.centeredTextY(var3, size), size, var1)
            .font(sdfFont)
            .atlasOnly()
            .color(applyDrawAlpha(var5))
            .draw();
    }

    private static void ring(float var0, float var1, float width, float thickness, float var4, int var5) {
        BorderRenderer.roundedProgressBorder(
            var0 - width / 2.0F, 
            var1 - width / 2.0F, 
            width, 
            width, 
            width / 2.0F, 
            thickness, 
            var4, 
            applyDrawAlpha(var5));
    }

    private void draw(Minecraft client, AbstractClientPlayer player, float var3, float var4) {
        if (this.design.is("Новый")) {
            this.renderNew(client, player, var3, var4);
        } else {
            this.newTargetId = null;
            String var5 = NameProtection.protect(player.getGameProfile().name());
            SdfFont fontForText = Fonts.getFontForText(var5, 500);
            float size = 14.0F * var3;
            float size2 = 13.0F * var3;
            float health = ScoreboardHealthModule.getHealth(player);
            String var10 = String.format(Locale.ROOT, "%.1f", Math.max(0.0F, health));
            float var11 = fontForText.measureWidth(var5, size, 0.0F) / var3;
            float var12 = fontForText.measureWidth(var10 + "hp", size2, 0.0F) / var3;
            float animatedWidth = Math.max(183.0F, 61.0F + var11 + 14.0F + var12 + 8.0F);
            this.width = this.smoothWidth(animatedWidth, var4) * var3;
            this.height = 60.0F * var3;
            this.initialize(client);
            this.clamp(client);
            HudBoundsRegistry.add("TargetHUD", this.x, this.y, this.width, this.height);
            float var28 = this.beginAnimatedDraw(var3);
            GuiRenderer.rect(this.x, this.y, this.width, this.height)
                .color(applyDrawAlpha(HUDModule.panelColor()))
                .radius(15.0F * var28)
                .blur(33.0F * var28, drawAlpha)
                .blurTintScale(1.0F)
                .draw();
            float x = this.x + 8.0F * var28;
            float y = this.y + 10.0F * var28;
            float width = 41.0F * var28;
            this.updateHealthIndicator(player);
            this.drawHeadHealthIndicator(x, y, width, var28);
            PlayerHeadRenderer.draw(x, y, width, player.getSkin().body().texturePath(), 8.0F * var28, applyDrawAlpha(-1));
            float var17 = this.y + 18.0F * var28;
            GuiRenderer.text(this.x + 61.0F * var28, fontForText.centeredTextY(var17, size), size, var5)
                .font(fontForText)
                .atlasOnly()
                .style(FontWeight.MEDIUM)
                .color(applyDrawAlpha(-1))
                .draw();
            float x2 = this.x + this.width - 8.0F * var28;
            float y2 = fontForText.centeredTextY(var17, size2);
            GuiRenderer.text(x2, y2, size2, "hp")
                .font(fontForText)
                .atlasOnly()
                .style(FontWeight.MEDIUM)
                .color(applyDrawAlpha(AccentColors.getAccent()))
                .align(TextAlignment.RIGHT)
                .draw();
            float var20 = fontForText.measureWidth("hp", size2, 0.0F);
            GuiRenderer.text(x2 - var20, y2, size2, var10)
                .font(fontForText)
                .atlasOnly()
                .style(FontWeight.MEDIUM)
                .color(applyDrawAlpha(-1))
                .align(TextAlignment.RIGHT)
                .draw();
            GuiGraphicsExtractor guiGraphicsExtractor = RenderContext.currentGuiGraphicsExtractor();
            GuiRenderer.nextLayer();
            for (int index = 0; index < SLOTS.length; index++) {
                float var23 = this.x + (61.0F + index * 15.0F) * var28;
                float var24 = this.y + 32.0F * var28;
                ItemStack itemBySlot = player.getItemBySlot(SLOTS[index]);
                if (itemBySlot.isEmpty()) {
                    BorderRenderer.cross(
                        var23 + 6.0F * var28, 
                        var24 + 6.0F * var28, 
                        7.5F * var28, 
                        0.85F * var28, 
                        applyDrawAlpha(EMPTY_COLOR));
                } else if (guiGraphicsExtractor != null && itemsVisible()) {
                    drawItem(guiGraphicsExtractor, player, itemBySlot, var23, var24, 12.0F * var28, index);
                }
            }
            GuiRenderer.nextLayer();
            if (guiGraphicsExtractor != null && itemsVisible()) {
                for (int index2 = 0; index2 < SLOTS.length; index2++) {
                    ItemStack itemBySlot2 = player.getItemBySlot(SLOTS[index2]);
                    if (!itemBySlot2.isEmpty() && itemBySlot2.getCount() > 1) {
                        float var31 = this.x + (61.0F + index2 * 15.0F) * var28;
                        float var32 = this.y + 32.0F * var28;
                        SdfFont sdfFont = Fonts.sfPro(500);
                        float size3 = 7.0F * var28;
                        GuiRenderer.text(var31 + 12.0F * var28, var32 + 13.0F * var28 - sdfFont.textHeight(size3), size3, Integer.toString(itemBySlot2.getCount()))
                            .font(sdfFont)
                            .atlasOnly()
                            .style(FontWeight.MEDIUM)
                            .color(applyDrawAlpha(-1))
                            .outline(applyDrawAlpha(Colors.rgba(0, 0, 0, 230)), 0.65F * var28)
                            .align(TextAlignment.RIGHT)
                            .draw();
                    }
                }
                GuiRenderer.nextLayer();
            }
        }
    }

    public boolean isDragging() {
        return this.dragging;
    }

    private void clamp(Minecraft client) {
        this.x = InterpolationMath.clamp(this.x, 0.0F, Math.max(0.0F, client.getWindow().getGuiScaledWidth() - this.width));
        this.y = InterpolationMath.clamp(this.y, 0.0F, Math.max(0.0F, client.getWindow().getGuiScaledHeight() - this.height));
    }

    private static void drawHealthLighting(
        float var0, 
        float var1, 
        float var2, 
        float height, 
        float var4, 
        float var5, 
        float var6, 
        long var7, 
        int var9) {
        for (Light light : HealthBubbleGeometry.lighting(var6, var7 / 1.0E9)) {
            float var12 = (float) ((-Math.PI / 2) + light.start() * Math.PI * 2.0);
            float var13 = (float) ((light.end() - light.start()) * Math.PI * 2.0);
            int var14 = (light.start() + light.end()) * 0.5F >= 1.0F - var5 ? var9 : ABSORPTION_COLOR;
            if (light.strength() > 0.04F) {
                for (int index = 3; index >= 1; index--) {
                    BorderRenderer.arc(
                        var0, 
                        var1, 
                        var2, 
                        var12, 
                        var13, 
                        height + index * 1.8F * var4, 
                        applyDrawAlpha(Colors.multiplyAlpha(var14, light.strength() * 0.08F)));
                }
            }
            int var16 = Colors.lerp(var14, -1, 0.08F + 0.42F * light.strength());
            BorderRenderer.arc(var0, var1, var2, var12, var13, height, applyDrawAlpha(var16));
        }
    }

    private void drawHeadHealthIndicator(float var1, float var2, float var3, float var4) {
        float thickness = 2.0F * var4;
        float var6 = 2.5F * var4;
        float x = var1 - var6;
        float y = var2 - var6;
        float width = var3 + var6 * 2.0F;
        float var10 = 10.5F * var4;
        BorderRenderer.roundedProgressBorder(x, y, width, width, var10, thickness, 1.0F, applyDrawAlpha(HEALTH_TRACK));
        if (this.animatedCombinedFraction > this.animatedHealthFraction) {
            BorderRenderer.roundedProgressBorder(
                x, 
                y, 
                width, 
                width, 
                var10, 
                thickness, 
                this.animatedCombinedFraction, 
                applyDrawAlpha(ABSORPTION_COLOR));
        }
        BorderRenderer.roundedProgressBorder(
            x, 
            y, 
            width, 
            width, 
            var10, 
            thickness, 
            this.animatedHealthFraction, 
            applyDrawAlpha(AccentColors.getAccent()));
    }

    public void renderSettings(Minecraft client, float var2) {
        this.renderSettings(client, var2, null);
    }
}
