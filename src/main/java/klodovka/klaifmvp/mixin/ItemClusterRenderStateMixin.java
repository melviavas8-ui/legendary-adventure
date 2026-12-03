package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import klodovka.klaifmvp.optimization.OptimizationOptions;
import net.minecraft.client.renderer.entity.state.ItemClusterRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemClusterRenderState.class)
public class ItemClusterRenderStateMixin {

    @ModifyExpressionValue(method = "extractItemGroupRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/state/ItemClusterRenderState;getRenderedAmount(I)I"))
    private int daamky$optimization$singleCopy(int var1) {
        return OptimizationOptions.itemSingleCopy() ? 1 : var1;
    }
}
