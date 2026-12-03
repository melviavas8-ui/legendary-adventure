package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.RenderContext;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LoadingOverlay.class)
public abstract class LoadingOverlayMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Final
    private ReloadInstance reload;

    @Shadow
    @Final
    private boolean fadeIn;

    @Shadow
    private float currentProgress;

    @Shadow
    private long fadeOutStart;

    @Shadow
    private long fadeInStart;

    @Unique
    private static final Identifier BACKGROUND = Identifier.parse("daamky:textures/menu/swamp-background.png");

    @Unique
    private static final Identifier LOGO = Identifier.parse("daamky:textures/hud/logo.svg");

    @Unique
    private long blade$lastTime;

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void blade$loading(GuiGraphicsExtractor guiGraphicsExtractor, int var2, int var3, float var4, CallbackInfo callback) {
        callback.cancel();
        long fadeInStart = Util.getMillis();
        if (this.fadeIn && this.fadeInStart == -1L) {
            this.fadeInStart = fadeInStart;
        }
        float var8 = this.blade$lastTime == 0L ? 0.016666668F : Math.min(0.1F, (float) (fadeInStart - this.blade$lastTime) / 1000.0F);
        this.blade$lastTime = fadeInStart;
        float var9 = this.reload.isDone() ? 1.0F : Mth.clamp(this.reload.getActualProgress(), 0.0F, 1.0F);
        this.currentProgress = Math.max(this.currentProgress, var9 - (var9 - this.currentProgress) * (float) Math.exp(-var8 * 12.0F));
        if (this.reload.isDone()) {
            this.currentProgress = 1.0F;
        }
        float var10 = this.fadeOutStart < 0L ? 0.0F : Mth.clamp((float) (fadeInStart - this.fadeOutStart) / 650.0F, 0.0F, 1.0F);
        if (var10 >= 1.0F) {
            this.minecraft.gui.setOverlay(null);
            RenderContext.overlayStartTime = -1L;
        } else {
            if (this.fadeOutStart >= 0L && this.minecraft.gui.screen() != null) {
                this.minecraft.gui.screen().extractRenderStateWithTooltipAndSubtitles(guiGraphicsExtractor, var2, var3, var4);
            }
            float var11 = (1.0F - var10) * (this.fadeIn ? Mth.clamp((float) (fadeInStart - this.fadeInStart) / 250.0F, 0.0F, 1.0F) : 1.0F);
            float guiScaledWidth = this.minecraft.getWindow().getGuiScaledWidth();
            float guiScaledHeight = this.minecraft.getWindow().getGuiScaledHeight();
            float var14 = Math.min(guiScaledWidth / 1152.0F, guiScaledHeight / 648.0F);
            float var15 = guiScaledWidth / 2.0F;
            float var16 = guiScaledHeight / 2.0F;
            RenderContext.enter2D(this.minecraft.gui, guiGraphicsExtractor, this.minecraft.getDeltaTracker());
            try {
                GuiRenderer.beginFrame();
                float var17 = Math.max(guiScaledWidth / 1672.0F, guiScaledHeight / 941.0F);
                GuiRenderer.texture(
                    (guiScaledWidth - 1672.0F * var17) / 2.0F, 
                    (guiScaledHeight - 941.0F * var17) / 2.0F, 
                    1672.0F * var17, 
                    941.0F * var17, 
                    BACKGROUND)
                    .color(blade$alpha(-1, var11))
                    .draw();
                GuiRenderer.rect(0.0F, 0.0F, guiScaledWidth, guiScaledHeight).color(blade$alpha(2014123274, var11)).draw();
                for (int index = -1; index <= 1; index++) {
                    float var19 = index == 0 ? 92.0F : 76.0F;
                    float var20 = index == 0 ? (float) Math.sin(fadeInStart / 700.0) * 2.0F : 0.0F;
                    GuiRenderer.texture(
                        var15 + index * 94 * var14 - var19 * var14 / 2.0F, 
                        var16 - (161.0F + var20) * var14, 
                        var19 * var14, 
                        var19 * 0.84F * var14, 
                        LOGO)
                        .color(blade$alpha(AccentColors.getAccent(), var11 * (index == 0 ? 1.0F : 0.42F)))
                        .draw();
                }
                float var27 = var16 + 75.0F * var14;
                float var28 = 73.0F * var14;
                float var29 = 4.0F * var14;
                GuiRenderer.progressRing(var15, var27, var28, var29, 1.0F, blade$alpha(855638015, var11));
                if (this.currentProgress > 0.0F) {
                    GuiRenderer.progressRing(
                        var15, 
                        var27, 
                        var28, 
                        var29, 
                        this.currentProgress, 
                        blade$alpha(AccentColors.getAccent(), var11));
                }
                String var21 = Math.round(this.currentProgress * 100.0F) + "%";
                SdfFont fontForText = Fonts.getFontForText(var21, 500);
                float size = 16.0F * var14;
                GuiRenderer.text(var15 - fontForText.measureWidth(var21, size) / 2.0F, fontForText.centeredTextY(var27, size), size, var21)
                    .font(fontForText)
                    .color(blade$alpha(-1, var11))
                    .draw();
                GuiRenderer.flush();
            } finally {
                RenderContext.exit2D();
            }
        }
    }

    @Unique
    private static int blade$alpha(int var0, float var1) {
        return Math.round((var0 >>> 24) * var1) << 24 | var0 & 16777215;
    }
}
