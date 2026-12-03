package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import klodovka.klaifmvp.optimization.GuiItemRefreshPolicy;
import net.minecraft.client.gui.render.GuiItemAtlas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GuiItemAtlas.class)
public class GuiItemAnimationThrottleMixin {

    @ModifyExpressionValue(method = "getOrUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/TrackingItemStackRenderState;isAnimated()Z"))
    private boolean daamky$optimization$throttleAnimated(boolean var1) {
        return var1 && GuiItemRefreshPolicy.refresh();
    }
}
