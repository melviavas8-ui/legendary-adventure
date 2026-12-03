package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.backend.api.BackendRenderPipeline.CreateInfo;
import com.mojang.renderpearl.backend.opengl.GlRenderPipeline;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GlRenderPipeline.class)
public abstract class GlRenderPipelineMixin {

    @ModifyExpressionValue(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/api/BackendRenderPipeline$CreateInfo;cull()Z"))
    private static boolean daamky$disableItemCull(boolean var0, @Local(argsOnly = true) CreateInfo createInfo) {
        String var2 = createInfo.name();
        return var2 != null && var2.startsWith("pipeline/item_") ? false : var0;
    }
}
