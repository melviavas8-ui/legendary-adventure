package klodovka.klaifmvp.module.impl.visual;

import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.render.Render2DEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.render.gui.GuiScale;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ColorSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.SyncedColor;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.joml.Matrix3x2fStack;

public final class CrosshairModule extends Module {

    public static final String CIRCLE = "Circle";

    public final ColorSetting color;

    public final NumberSetting cooldownMultiplier;

    public final NumberSetting length;

    public final BooleanSetting centerDot;

    public final NumberSetting thickness;

    public final NumberSetting gap;

    public final NumberSetting radius;

    public final BooleanSetting tMode;

    private static final int OUTLINE_COLOR = Colors.rgba(0, 0, 0, 215);

    public final BooleanSetting outline;

    public final ModeSetting type = this.register(new ModeSetting("Type", "Default", "Default", "Circle").configKey("render.crosshair.type"));

    private long lastFrameNanos;

    private float animatedCooldown;

    public final NumberSetting centerSize;

    public final BooleanSetting cooldown;

    public final ModeSetting colorMode = this.register(SyncedColor.setting().configKey("render.crosshair.colorMode"));

    public static final String DEFAULT = "Default";

    @Override
    public void onDisable() {
        this.resetAnimation();
    }

    @Override
    public void onEnable() {
        this.resetAnimation();
    }

    private void drawDefault(Render2DEvent event, float var2, float var3, float var4, int topLeftColor, float var6) {
        float var7 = this.gap.getValue().floatValue() * var6 + var4;
        float width = this.length.getValue().floatValue() * var6;
        float height = this.thickness.getValue().floatValue() * var6;
        float var10 = height * 0.5F;
        this.drawBar(var2 - var7 - width, var3 - var10, width, height, topLeftColor, var6);
        this.drawBar(var2 + var7, var3 - var10, width, height, topLeftColor, var6);
        if (!this.tMode.getValue()) {
            this.drawBar(var2 - var10, var3 - var7 - width, height, width, topLeftColor, var6);
        }
        this.drawBar(var2 - var10, var3 + var7, height, width, topLeftColor, var6);
        if (this.centerDot.getValue()) {
            float width2 = this.centerSize.getValue().floatValue() * var6;
            this.drawBar(var2 - width2 * 0.5F, var3 - width2 * 0.5F, width2, width2, topLeftColor, var6);
        }
    }

    private void drawBar(float x, float y, float width, float height, int topLeftColor, float var6) {
        if (this.outline.getValue()) {
            GuiRenderer.rect(x - var6, y - var6, width + var6 * 2.0F, height + var6 * 2.0F)
                .color(OUTLINE_COLOR)
                .radius(Math.min(width, height) * 0.35F + var6)
                .draw();
        }
        GuiRenderer.rect(x, y, width, height).color(topLeftColor).radius(Math.min(width, height) * 0.35F).draw();
    }

    private void drawRing(Render2DEvent event, float var2, float var3, float var4, float height, int topLeftColor, float var7) {
        int var8 = Math.max(40, (int) Math.ceil(var4 * 4.0F));
        for (int index = 0; index < var8; index++) {
            double var10 = (Math.PI * 2) * index / var8;
            double var12 = (Math.PI * 2) * (index + 1) / var8;
            float var14 = var2 + (float) Math.cos(var10) * var4;
            float var15 = var3 + (float) Math.sin(var10) * var4;
            float var16 = var2 + (float) Math.cos(var12) * var4;
            float var17 = var3 + (float) Math.sin(var12) * var4;
            this.drawSegment(event, var14, var15, var16, var17, height, topLeftColor, var7);
        }
    }

    @Subscribe
    public void onRender2D(Render2DEvent event) {
        Minecraft client = event.getClient();
        LocalPlayer player = client.player;
        if (player != null && client.options.getCameraType() == CameraType.FIRST_PERSON && !client.getDebugOverlay().showDebugScreen()) {
            float var4 = event.getGuiGraphicsExtractor().guiWidth() / 2.0F;
            float var5 = event.getGuiGraphicsExtractor().guiHeight() / 2.0F;
            float var6 = GuiScale.toGuiPixels(1.0F, (double) client.getWindow().getGuiScale());
            float var7 = this.frameDelta();
            float var8 = this.cooldown.getValue() ? 1.0F - player.getAttackStrengthScale(0.5F) : 0.0F;
            this.animatedCooldown = this.animatedCooldown + (var8 - this.animatedCooldown) * (1.0F - (float) Math.exp(-16.0F * var7));
            float var9 = this.animatedCooldown * this.cooldownMultiplier.getValue().floatValue() * var6;
            int topLeftColor = SyncedColor.resolve(this.colorMode, this.color);
            if (this.type.is("Circle")) {
                this.drawCircle(
                    event, 
                    var4, 
                    var5, 
                    this.radius.getValue()
                    .floatValue() * var6 + var9, 
                    this.thickness.getValue()
                    .floatValue() * var6, 
                    topLeftColor, 
                    var6);
            } else {
                this.drawDefault(event, var4, var5, var9, topLeftColor, var6);
            }
        }
    }

    public CrosshairModule() {
        super("Crosshair", "Procedural configurable crosshair", ModuleCategory.VISUAL, -1);
        this.color = this.register(new ColorSetting("Color", -1).configKey("render.crosshair.color")
            .visibleWhen(() -> SyncedColor.isCustom(this.colorMode)));
        this.radius = this.register(new NumberSetting(
            "Radius", 
            12.0, 
            12.0, 
            20.0, 
            1.0, 
            "px").configKey("render.crosshair.radius")
            .visibleWhen(() -> this.type.is("Circle")));
        this.gap = this.register(new NumberSetting(
            "Gap", 
            2.0, 
            2.0, 
            20.0, 
            1.0, 
            "px").configKey("render.crosshair.gap")
            .visibleWhen(() -> this.type.is("Default")));
        this.length = this.register(new NumberSetting(
            "Length", 
            5.0, 
            5.0, 
            20.0, 
            1.0, 
            "px").configKey("render.crosshair.length")
            .visibleWhen(() -> this.type.is("Default")));
        this.thickness = this.register(new NumberSetting("Thickness", 2.0, 2.0, 5.0, 0.5, "px").configKey("render.crosshair.thickness"));
        this.cooldown = this.register(new BooleanSetting("Cooldown Animation", true).configKey("render.crosshair.cooldown"));
        this.cooldownMultiplier = this.register(new NumberSetting(
            "Cooldown Gap Multiplier", 
            8.0, 
            8.0, 
            20.0, 
            1.0, 
            "px").configKey("render.crosshair.cooldownMultiplier")
            .visibleWhen(() -> this.cooldown.getValue()));
        this.outline = this.register(new BooleanSetting("Outline", true).configKey("render.crosshair.outline"));
        this.tMode = this.register(new BooleanSetting("T-Mode", false).configKey("render.crosshair.tmode")
            .visibleWhen(() -> this.type.is("Default")));
        this.centerDot = this.register(new BooleanSetting("Center Dot", true).configKey("render.crosshair.centerdot")
            .visibleWhen(() -> this.type.is("Default")));
        this.centerSize = this.register(new NumberSetting(
            "Center Size", 
            2.0, 
            2.0, 
            10.0, 
            1.0, 
            "px").configKey("render.crosshair.centersize")
            .visibleWhen(() -> this.type.is("Default") && 
            this.centerDot.getValue()));
    }

    private float frameDelta() {
        long lastFrameNanos = System.nanoTime();
        float var3 = this.lastFrameNanos == 0L ? 0.016666668F : (float) (lastFrameNanos - this.lastFrameNanos) / 1.0E9F;
        this.lastFrameNanos = lastFrameNanos;
        return Math.clamp(var3, 0.001F, 0.05F);
    }

    private void drawSegment(
        Render2DEvent event, 
        float var2, 
        float var3, 
        float var4, 
        float var5, 
        float height, 
        int topLeftColor, 
        float var8) {
        float var9 = var4 - var2;
        float var10 = var5 - var3;
        float var11 = (float) Math.sqrt(var9 * var9 + var10 * var10);
        float var12 = Math.max(0.35F * var8, height * 0.2F);
        Matrix3x2fStack pose = event.getGuiGraphicsExtractor().pose();
        pose.pushMatrix();
        pose.translate(var2, var3);
        pose.rotate((float) Math.atan2(var10, var9));
        GuiRenderer.rect(-var12, -height * 0.5F, var11 + var12 * 2.0F, height).color(topLeftColor).radius(height * 0.5F).draw();
        pose.popMatrix();
    }

    private void resetAnimation() {
        this.animatedCooldown = 0.0F;
        this.lastFrameNanos = 0L;
    }

    private void drawCircle(Render2DEvent event, float var2, float var3, float var4, float height, int topLeftColor, float var7) {
        if (this.outline.getValue()) {
            this.drawRing(event, var2, var3, var4, height + 2.0F * var7, OUTLINE_COLOR, var7);
        }
        this.drawRing(event, var2, var3, var4, height, topLeftColor, var7);
    }
}
