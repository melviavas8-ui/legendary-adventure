package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.optimization.EntityAnimationCache;
import klodovka.klaifmvp.optimization.FrameActivation;
import klodovka.klaifmvp.optimization.OptimizationOptions;
import klodovka.klaifmvp.optimization.SharedFrameFence;
import klodovka.klaifmvp.optimization.SkinAtlas;
import klodovka.klaifmvp.render.hands.HoldMyItemsCompatibility;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MinecraftFrameTrackingMixin {

    @Inject(method = "renderFrame", at = @At("HEAD"))
    private void daamky$optimization$frame(boolean var1, CallbackInfo callback) {
        HoldMyItemsCompatibility.refreshModActive();
        FrameActivation.beginFrame();
        SharedFrameFence.endFrame();
        SkinAtlas.endFrame();
        if (OptimizationOptions.entityAnimFreeze()) {
            EntityAnimationCache.frame++;
        }
    }
}
