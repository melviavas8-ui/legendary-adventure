package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import klodovka.klaifmvp.animation.HudVisibilityAnimation;
import klodovka.klaifmvp.chat.NameProtection;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.misc.GlobalsModule;
import klodovka.klaifmvp.module.impl.visual.BetterMinecraftModule;
import klodovka.klaifmvp.module.impl.visual.BetterTabModule;
import klodovka.klaifmvp.render.gui.ManagedTexture;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabLayoutMixin {

    @Unique
    private static final Identifier DAAMKY_LOGO = Identifier.parse("daamky:textures/hud/logo.svg");

    @Unique
    private final Set<Component> daamky$markedNames = Collections.newSetFromMap(new IdentityHashMap<>());

    @Unique
    private final Set<String> daamky$markedStrings = new HashSet<>();

    @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;onlineMode()Z"))
    private boolean daamky$showHeads(boolean var1) {
        return var1 || BetterMinecraftModule.shows("Отображать головы");
    }

    @WrapMethod(method = "extractRenderState")
    private void daamky$animateTab(
        GuiGraphicsExtractor guiGraphicsExtractor, 
        int var2, 
        Scoreboard scoreboard, 
        Objective objective, 
        Operation<Void> operation) {
        HudVisibilityAnimation hudVisibilityAnimation = HudVisibilityAnimation.INSTANCE;
        float var7 = hudVisibilityAnimation.progress();
        if (!hudVisibilityAnimation.enabled()) {
            operation.call(new Object[] { guiGraphicsExtractor, var2, scoreboard, objective });
        } else if (!(var7 <= 0.001F)) {
            guiGraphicsExtractor.pose().pushMatrix();
            try {
                guiGraphicsExtractor.pose().translate(0.0F, -8.0F * (1.0F - var7));
                guiGraphicsExtractor.pose().scale(1.0F, var7);
                operation.call(new Object[] { guiGraphicsExtractor, var2, scoreboard, objective });
            } finally {
                guiGraphicsExtractor.pose().popMatrix();
            }
        }
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"))
    private void daamky$measureTab(
        GuiGraphicsExtractor guiGraphicsExtractor, 
        int left, 
        int var3, 
        int right, 
        int bottom, 
        int var6, 
        Operation<Void> operation) {
        HudVisibilityAnimation.INSTANCE.include(left, var3, right, bottom);
        operation.call(new Object[] { guiGraphicsExtractor, left, var3, right, bottom, var6 });
    }

    @ModifyConstant(method = "getPlayerInfos", constant = @Constant(longValue = 80L))
    private long daamky$betterTabPlayerLimit(long var1) {
        BetterTabModule feature = ModuleManager.INSTANCE.getFeature(BetterTabModule.class);
        return feature != null && 
            feature.isEnabled() ? feature.maxPlayersPerColumn.getValue()
            .intValue() * feature.maxColumns.getValue()
            .intValue() : var1;
    }

    @ModifyConstant(method = "extractRenderState", constant = @Constant(intValue = 20))
    private int daamky$betterTabColumnHeight(int var1) {
        BetterTabModule feature = ModuleManager.INSTANCE.getFeature(BetterTabModule.class);
        return feature != null && feature.isEnabled() ? feature.maxPlayersPerColumn.getValue().intValue() : var1;
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V", ordinal = 2))
    private void daamky$highlightRowBackground(
        GuiGraphicsExtractor guiGraphicsExtractor, 
        int var2, 
        int var3, 
        int var4, 
        int var5, 
        int var6, 
        Operation<Void> operation, 
        @Local(index = 5) List<PlayerInfo> playerInfos, 
        @Local(index = 22) int var9) {
        if (var9 >= 0 && var9 < playerInfos.size()) {
            var6 = BetterMinecraftModule.tabRowBackground((PlayerInfo) playerInfos.get(var9), var6);
        }
        operation.call(new Object[] { guiGraphicsExtractor, var2, var3, var4, var5, var6 });
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void daamky$beginTabFrame(
        GuiGraphicsExtractor guiGraphicsExtractor, 
        int var2, 
        Scoreboard scoreboard, 
        Objective objective, 
        CallbackInfo callback) {
        this.daamky$markedNames.clear();
        this.daamky$markedStrings.clear();
    }

    @Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
    private void daamky$reserveLogoSpace(PlayerInfo playerInfo, CallbackInfoReturnable<Component> callback) {
        Component returnValue = (Component) callback.getReturnValue();
        if (returnValue != null) {
            Component text = NameProtection.protect(returnValue);
            if (GlobalsModule.shouldMark(playerInfo.getProfile().id())) {
                MutableComponent text2 = Component.literal("   ").append(text.copy());
                this.daamky$markedNames.add(text2);
                this.daamky$markedStrings.add(text2.getString());
                text = text2;
            }
            callback.setReturnValue(text);
        }
    }

    @Redirect(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V"))
    private void daamky$drawClientLogo(GuiGraphicsExtractor guiGraphicsExtractor, Font font, Component text, int var4, int var5, int var6) {
        if (this.daamky$markedNames.contains(text) || text != null && this.daamky$markedStrings.contains(text.getString())) {
            TextureSetup textureSetup = ManagedTexture.load(DAAMKY_LOGO).textureSetup(18.0F, 15.0F);
            guiGraphicsExtractor.blit(
                textureSetup.texure0(), 
                textureSetup.sampler0(), 
                var4 + 1, 
                var5, 
                var4 + 10, 
                var5 + 8, 
                0.0F, 
                1.0F, 
                0.0F, 
                1.0F);
        }
        guiGraphicsExtractor.text(font, text, var4, var5, var6);
    }
}
