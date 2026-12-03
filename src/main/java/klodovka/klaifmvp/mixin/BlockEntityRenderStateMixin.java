package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import klodovka.klaifmvp.optimization.OptimizationOptions;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockEntityRenderState.class)
public class BlockEntityRenderStateMixin {

    @WrapOperation(method = "extractBase", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/LightCoordsUtil;getLightCoords(Lnet/minecraft/world/level/BlockAndLightGetter;Lnet/minecraft/core/BlockPos;)I"))
    private static int daamky$optimization$cachedLight(
        BlockAndLightGetter blockAndLightGetter, 
        BlockPos pos, 
        Operation<Integer> operation, 
        BlockEntity blockEntity, 
        BlockEntityRenderState blockEntityRenderState, 
        CrumblingOverlay crumblingOverlay) {
        if (OptimizationOptions.lookupCaches() && blockAndLightGetter instanceof Level level) {
            BlockEntityLightingAccessor blockEntityLightingAccessor = (BlockEntityLightingAccessor) blockEntity;
            long gameTime = level.getGameTime();
            if (blockEntityLightingAccessor.daamky$optimization$lightTick() != gameTime) {
                blockEntityLightingAccessor.daamky$optimization$setLight((Integer) operation.call(new Object[] { blockAndLightGetter, pos }), gameTime);
            }
            return blockEntityLightingAccessor.daamky$optimization$light();
        } else {
            return (Integer) operation.call(new Object[] { blockAndLightGetter, pos });
        }
    }
}
