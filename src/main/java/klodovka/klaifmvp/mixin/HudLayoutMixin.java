package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Comparator;
import klodovka.klaifmvp.animation.HudVisibilityAnimation;
import klodovka.klaifmvp.hud.ScoreboardHud;
import klodovka.klaifmvp.hud.ScoreboardLines;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.visual.BetterMinecraftModule;
import klodovka.klaifmvp.module.impl.visual.CrosshairModule;
import klodovka.klaifmvp.module.impl.visual.HUDModule;
import klodovka.klaifmvp.module.impl.visual.RemovalsModule;
import klodovka.klaifmvp.optimization.HudExtraction;
import klodovka.klaifmvp.optimization.HudRenderCache;
import klodovka.klaifmvp.render.HudBounds;
import klodovka.klaifmvp.screen.editor.HandsEditorScreen;
import klodovka.klaifmvp.util.UnhookState;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.contextualbar.ContextualBar;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public abstract class HudLayoutMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Unique
    private boolean daamky$tabPrepared;

    @Unique
    private Object daamky$tabWorld;

    @Unique
    private static final Comparator<PlayerScoreEntry> DAAMKY$SCORE_DISPLAY_ORDER = Comparator.comparing(PlayerScoreEntry::value)
        .reversed()
        .thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER);

    @Unique
    private boolean daamky$hotbarDecorationsShifted;

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void daamky$editorOnlyHands(GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker, CallbackInfo callback) {
        if (HandsEditorScreen.active()) {
            Minecraft.getInstance().gameRenderer.gameRenderState().guiRenderState.isHudHidden = false;
            HudVisibilityAnimation.INSTANCE.reset();
            callback.cancel();
        }
    }

    @Shadow
    private void extractTabList(GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker) {
        throw new AssertionError();
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void daamky$beginOverlayBounds(GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker, CallbackInfo callback) {
        HudBounds.beginHudFrame();
        this.daamky$tabPrepared = false;
        if (this.daamky$tabWorld != this.minecraft.level) {
            HudVisibilityAnimation.INSTANCE.reset();
            this.daamky$tabWorld = this.minecraft.level;
        }
        boolean var4 = BetterMinecraftModule.animates("Открытие таба") && 
            !this.minecraft.gui.hud.isHidden() && 
            this.minecraft.level != null && 
            this.minecraft.player != null;
        boolean target = var4 && 
            this.minecraft.options.keyPlayerList.isDown() && 
            (!this.minecraft.isLocalServer() || 
            this.minecraft.player.connection.getListedOnlinePlayers()
            .size() > 1 || 
            this.minecraft.level.getScoreboard()
            .getDisplayObjective(DisplaySlot.LIST) != null);
        HudVisibilityAnimation.INSTANCE.beginFrame(var4, target, System.nanoTime());
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractBossOverlay(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"))
    private void daamky$prepareTabLayout(Hud hud, GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker, Operation<Void> operation) {
        if (HudVisibilityAnimation.INSTANCE.enabled()) {
            this.extractTabList(guiGraphicsExtractor, deltaTracker);
            this.daamky$tabPrepared = true;
        }
        operation.call(new Object[] { hud, guiGraphicsExtractor, deltaTracker });
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractTabList(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"))
    private void daamky$drawTabOnce(Hud hud, GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker, Operation<Void> operation) {
        if (!this.daamky$tabPrepared) {
            operation.call(new Object[] { hud, guiGraphicsExtractor, deltaTracker });
        }
    }

    @ModifyExpressionValue(method = "extractTabList", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;isDown()Z"))
    private boolean daamky$finishTabClosing(boolean var1) {
        return var1 || HudVisibilityAnimation.INSTANCE.visible();
    }

    @Unique
    private static DaamkyTextExtent daamky$textExtent(Font font, Component text) {
        ScreenRectangle bounds = font.prepareText(text.getVisualOrderText(), 0.0F, 0.0F, -1, false, false, 0).bounds();
        return bounds == null ? new DaamkyTextExtent(0, font.width(text)) : new DaamkyTextExtent(bounds.left(), bounds.right());
    }

    @Unique
    private static int daamky$layoutWidth(Font font, Component text) {
        DaamkyTextExtent daamkyTextExtent = daamky$textExtent(font, text);
        return Math.max(font.width(text), daamkyTextExtent.right()) - Math.min(0, daamkyTextExtent.left());
    }

    @Unique
    private static boolean daamky$isServerFooter(String var0) {
        return ScoreboardLines.isServerFooter(var0);
    }

    @Unique
    private static Component daamky$trimComponent(Component text) {
        return ScoreboardLines.trimComponent(text);
    }

    @Unique
    private static Component daamky$stripNegativeSpacing(Component text, Font font) {
        return ScoreboardLines.stripNegativeSpacing(text, font);
    }

    @Unique
    private static Component daamky$displayText(Component text) {
        return ScoreboardLines.displayText(text);
    }

    @ModifyVariable(method = { "setTitle", "setSubtitle" }, at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private Component daamky$centerServerTitle(Component text) {
        return UnhookState.isActive() ? text : daamky$trimComponent(daamky$stripNegativeSpacing(daamky$displayText(text), this.minecraft.font));
    }

    @Redirect(method = "extractTitle", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;width(Lnet/minecraft/network/chat/FormattedText;)I"))
    private int daamky$centerTitleByVisibleGlyphs(Font font, FormattedText text) {
        if (UnhookState.isActive()) {
            return font.width(text);
        } else if (text instanceof Component text2) {
            DaamkyTextExtent daamkyTextExtent = daamky$textExtent(font, text2);
            return daamkyTextExtent.left() + daamkyTextExtent.right();
        } else {
            return font.width(text);
        }
    }

    @Inject(method = "displayScoreboardSidebar", at = @At("HEAD"), cancellable = true)
    private void onDisplayScoreboardSidebar(GuiGraphicsExtractor guiGraphicsExtractor, Objective objective, CallbackInfo callback) {
        if (!UnhookState.isActive()) {
            callback.cancel();
            if (!RemovalsModule.shouldRemoveScoreboard()) {
                ScoreboardHud.offer(objective);
                if (!HUDModule.customScoreboardActive()) {
                    Scoreboard scoreboard = objective.getScoreboard();
                    NumberFormat numberFormat = objective.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT);
                    Font font = this.minecraft.font;
                    DaamkyScoreEntry[] daamkyScoreEntrys = scoreboard.listPlayerScores(objective)
                        .stream()
                        .filter(playerScoreEntry -> !playerScoreEntry.isHidden())
                        .sorted(DAAMKY$SCORE_DISPLAY_ORDER)
                        .limit(15L)
                        .map(playerScoreEntry2 -> {
                        PlayerTeam playersTeam = scoreboard.getPlayersTeam(playerScoreEntry2.owner());
                        Component text = playerScoreEntry2.ownerName();
                        MutableComponent text2 = PlayerTeam.formatNameForTeam(playersTeam, text);
                        Component text3 = daamky$displayText(text2);
                        boolean isFooter = daamky$isServerFooter(text3.getString());
                        if (isFooter) {
                            text3 = daamky$trimComponent(daamky$stripNegativeSpacing(text3, font));
                        }
                        Component text4 = daamky$displayText(playerScoreEntry2.formatValue(numberFormat));
                        int scoreWidth = font.width(text4);
                        return new DaamkyScoreEntry(text3, text4, scoreWidth, isFooter);
                    }).toArray(DaamkyScoreEntry[]::new);
                    Component text5 = daamky$displayText(objective.getDisplayName());
                    DaamkyTextExtent daamkyTextExtent = daamky$textExtent(font, text5);
                    int var10 = daamky$layoutWidth(font, text5);
                    int var11 = var10;
                    int var12 = font.width(": ");
                    for (DaamkyScoreEntry daamkyScoreEntry : daamkyScoreEntrys) {
                        int var17 = daamky$layoutWidth(font, daamkyScoreEntry.name()) + (daamkyScoreEntry.scoreWidth() > 0 ? var12 + daamky$layoutWidth(font, daamkyScoreEntry.score()) : 0);
                        var11 = Math.max(var11, var17);
                    }
                    int var27 = var11;
                    int var28 = daamkyScoreEntrys.length;
                    int var29 = var28 * 9;
                    int maxY = guiGraphicsExtractor.guiHeight() / 2 + var29 / 3;
                    int var31 = guiGraphicsExtractor.guiWidth() - var11 - 3;
                    int maxX = guiGraphicsExtractor.guiWidth() - 3 + 2;
                    int backgroundColor = this.minecraft.options.getBackgroundColor(0.3F);
                    int backgroundColor2 = this.minecraft.options.getBackgroundColor(0.4F);
                    int var21 = maxY - var28 * 9;
                    HudBounds.setScoreboard(var31 - 2, var21 - 10, maxX, maxY);
                    guiGraphicsExtractor.fill(var31 - 2, var21 - 9 - 1, maxX, var21 - 1, backgroundColor2);
                    guiGraphicsExtractor.fill(var31 - 2, var21 - 1, maxX, maxY, backgroundColor);
                    guiGraphicsExtractor.text(
                        font, 
                        text5, 
                        var31 + (var11 - daamkyTextExtent.width()) / 2 - daamkyTextExtent.left(), 
                        var21 - 9, 
                        -1, 
                        false);
                    for (int index = 0; index < var28; index++) {
                        DaamkyScoreEntry daamkyScoreEntry2 = daamkyScoreEntrys[index];
                        int var24 = maxY - (var28 - index) * 9;
                        if (daamkyScoreEntry2.isFooter()) {
                            DaamkyTextExtent daamkyTextExtent2 = daamky$textExtent(font, daamkyScoreEntry2.name());
                            int var26 = var31 + (var27 - daamkyTextExtent2.width()) / 2 - daamkyTextExtent2.left();
                            guiGraphicsExtractor.text(font, daamkyScoreEntry2.name(), var26, var24, -1, false);
                        } else {
                            DaamkyTextExtent daamkyTextExtent3 = daamky$textExtent(font, daamkyScoreEntry2.name());
                            guiGraphicsExtractor.text(
                                font, 
                                daamkyScoreEntry2.name(), 
                                var31 - Math.min(0, daamkyTextExtent3.left()), 
                                var24, 
                                -1, 
                                false);
                        }
                        if (daamkyScoreEntry2.scoreWidth() > 0) {
                            DaamkyTextExtent daamkyTextExtent4 = daamky$textExtent(font, daamkyScoreEntry2.score());
                            guiGraphicsExtractor.text(
                                font, 
                                daamkyScoreEntry2.score(), 
                                maxX - 1 - daamkyTextExtent4.right(), 
                                var24, 
                                -1, 
                                false);
                        }
                    }
                }
            }
        }
    }

    @Inject(method = "extractHotbarAndDecorations", at = @At("HEAD"))
    private void daamky$shiftHotbarDecorations(GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker, CallbackInfo callback) {
        float var4 = HUDModule.hotbarDecorationOffset(this.minecraft);
        this.daamky$hotbarDecorationsShifted = var4 != 0.0F;
        if (this.daamky$hotbarDecorationsShifted) {
            guiGraphicsExtractor.pose().pushMatrix();
            guiGraphicsExtractor.pose().translate(0.0F, var4);
        }
    }

    @Inject(method = "extractHotbarAndDecorations", at = @At("RETURN"))
    private void daamky$unshiftHotbarDecorations(GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker, CallbackInfo callback) {
        if (this.daamky$hotbarDecorationsShifted) {
            guiGraphicsExtractor.pose().popMatrix();
            this.daamky$hotbarDecorationsShifted = false;
        }
    }

    @WrapOperation(method = "extractHotbarAndDecorations", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractPlayerHealth(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
    private void daamky$scalePlayerStatus(Hud hud, GuiGraphicsExtractor guiGraphicsExtractor, Operation<Void> operation) {
        this.daamky$withScaledStatus(guiGraphicsExtractor, () -> operation.call(new Object[] { hud, guiGraphicsExtractor }));
    }

    @WrapOperation(method = "extractHotbarAndDecorations", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractVehicleHealth(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
    private void daamky$scaleVehicleStatus(Hud hud, GuiGraphicsExtractor guiGraphicsExtractor, Operation<Void> operation) {
        this.daamky$withScaledStatus(guiGraphicsExtractor, () -> operation.call(new Object[] { hud, guiGraphicsExtractor }));
    }

    @Unique
    private void daamky$withScaledStatus(GuiGraphicsExtractor guiGraphicsExtractor, Runnable runnable) {
        float var3 = HUDModule.hotbarDecorationScale(this.minecraft);
        if (Math.abs(var3 - 1.0F) < 0.001F) {
            runnable.run();
        } else {
            float var4 = this.minecraft.getWindow().getGuiScaledWidth() / 2.0F;
            float guiScaledHeight = this.minecraft.getWindow().getGuiScaledHeight();
            guiGraphicsExtractor.pose().pushMatrix();
            guiGraphicsExtractor.pose().translate(var4, guiScaledHeight);
            guiGraphicsExtractor.pose().scale(var3);
            guiGraphicsExtractor.pose().translate(-var4, -guiScaledHeight);
            try {
                runnable.run();
            } finally {
                guiGraphicsExtractor.pose().popMatrix();
            }
        }
    }

    @Inject(method = "extractItemHotbar", at = @At("HEAD"), cancellable = true)
    private void daamky$hideVanillaHotbar(GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker, CallbackInfo callback) {
        if (HUDModule.customHotbarActive()) {
            callback.cancel();
        }
    }

    @Inject(method = "extractEffects", at = @At("HEAD"), cancellable = true)
    private void daamky$hideVanillaEffects(GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker, CallbackInfo callback) {
        if (HUDModule.customPotionsActive()) {
            callback.cancel();
        }
    }

    @ModifyConstant(method = "extractPlayerHealth", constant = @Constant(intValue = 91))
    private int daamky$alignPlayerHealthRows(int var1) {
        return HUDModule.hotbarStatsHalfWidth(this.minecraft, var1);
    }

    @ModifyConstant(method = "extractVehicleHealth", constant = @Constant(intValue = 91))
    private int daamky$alignVehicleHealthRow(int var1) {
        return HUDModule.hotbarStatsHalfWidth(this.minecraft, var1);
    }

    @Redirect(method = "extractHotbarAndDecorations", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/contextualbar/ContextualBar;extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"))
    private void daamky$skipContextualBarBackground(ContextualBar contextualBar, GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker) {
        if (!HUDModule.customHotbarActive()) {
            contextualBar.extractBackground(guiGraphicsExtractor, deltaTracker);
        }
    }

    @Redirect(method = "extractHotbarAndDecorations", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/contextualbar/ContextualBar;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"))
    private void daamky$skipContextualBarRenderState(ContextualBar contextualBar, GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker) {
        if (!HUDModule.customHotbarActive()) {
            contextualBar.extractRenderState(guiGraphicsExtractor, deltaTracker);
        }
    }

    @Redirect(method = "extractHotbarAndDecorations", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/contextualbar/ContextualBar;extractExperienceLevel(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;I)V"))
    private void daamky$skipXpLevel(GuiGraphicsExtractor guiGraphicsExtractor, Font font, int var3) {
        if (!HUDModule.customHotbarActive()) {
            ContextualBar.extractExperienceLevel(guiGraphicsExtractor, font, var3);
        }
    }

    @Inject(method = "extractSelectedItemName", at = @At("HEAD"), cancellable = true)
    private void daamky$hideVanillaSelectedItemName(GuiGraphicsExtractor guiGraphicsExtractor, CallbackInfo callback) {
        if (HUDModule.customHotbarActive()) {
            callback.cancel();
        }
    }

    @Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
    private void hideVanillaCrosshair(GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker, CallbackInfo callback) {
        if (ModuleManager.INSTANCE.getEnabled(CrosshairModule.class) != null) {
            callback.cancel();
        }
    }

    @Inject(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractDemoOverlay(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"))
    private void onExtractRenderState(GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker, CallbackInfo callback) {
        if (!HudRenderCache.active()) {
            HudExtraction.extract(this.minecraft, guiGraphicsExtractor, deltaTracker);
            ((GuiHudLayerAccessor) ((GuiExtractorStateAccessor) guiGraphicsExtractor).getGuiRenderState()).daamky$reserveHudLayer();
        }
    }

    private record DaamkyScoreEntry(Component name, Component score, int scoreWidth, boolean isFooter) {
    }

    private record DaamkySegment(int start, int end, String value, Style style) {
    }

    private record DaamkyTextExtent(int left, int right) {

        int width() {
            return this.right - this.left;
        }
    }
}
