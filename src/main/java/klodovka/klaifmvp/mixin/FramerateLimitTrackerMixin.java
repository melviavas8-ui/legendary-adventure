package klodovka.klaifmvp.mixin;

import com.mojang.blaze3d.platform.FramerateLimitTracker;
import com.mojang.blaze3d.platform.FramerateLimitTracker.FramerateThrottleReason;
import klodovka.klaifmvp.optimization.OptimizationOptions;
import klodovka.klaifmvp.render.gui.GuiScaleOverride;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FramerateLimitTracker.class)
public abstract class FramerateLimitTrackerMixin {

    @Shadow
    public abstract FramerateThrottleReason getThrottleReason();

    @Inject(method = "getFramerateLimit", at = @At("RETURN"), cancellable = true)
    private void daamky$applyAdminLimit(CallbackInfoReturnable<Integer> callback) {
        int returnValueI = callback.getReturnValueI();
        int var3 = OptimizationOptions.backgroundFpsLimit();
        boolean var4 = var3 > 0 && !Minecraft.getInstance().isWindowActive();
        if (var4) {
            returnValueI = Math.min(returnValueI, var3);
        }
        callback.setReturnValue(GuiScaleOverride.renderLimit(returnValueI, var4 || 
            this.getThrottleReason() != FramerateThrottleReason.NONE));
    }
}
