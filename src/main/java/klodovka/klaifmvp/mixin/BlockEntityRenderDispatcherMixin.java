package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import klodovka.klaifmvp.optimization.OptimizationOptions;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockEntityRenderDispatcher.class)
public class BlockEntityRenderDispatcherMixin {

    @WrapOperation(method = "tryExtractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/BlockEntityType;isValid(Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean daamky$optimization$cachedValid(
        BlockEntityType<?> blockEntityType, 
        BlockState blockState, 
        Operation<Boolean> operation, 
        BlockEntity blockEntity, 
        float var5, 
        CrumblingOverlay crumblingOverlay) {
        if (!OptimizationOptions.signCache()) {
            return (Boolean) operation.call(new Object[] { blockEntityType, blockState });
        } else {
            BlockEntityVisibilityAccessor blockEntityVisibilityAccessor = (BlockEntityVisibilityAccessor) blockEntity;
            if (blockEntityVisibilityAccessor.daamky$optimization$validState() != blockState) {
                blockEntityVisibilityAccessor.daamky$optimization$setValid(blockState, (Boolean) operation.call(new Object[] { blockEntityType, blockState }));
            }
            return blockEntityVisibilityAccessor.daamky$optimization$valid();
        }
    }

    @WrapOperation(method = "tryExtractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderer;shouldRender(Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/phys/Vec3;)Z"))
    private boolean daamky$optimization$cachedDistance(BlockEntityRenderer<BlockEntity, ?> blockEntityRenderer, BlockEntity blockEntity, Vec3 vector, Operation<Boolean> operation) {
        if (OptimizationOptions.microOpts3() && blockEntity.getLevel() != null) {
            BlockEntityVisibilityAccessor blockEntityVisibilityAccessor = (BlockEntityVisibilityAccessor) blockEntity;
            long gameTime = blockEntity.getLevel().getGameTime();
            if (blockEntityVisibilityAccessor.daamky$optimization$distanceTick() != gameTime) {
                blockEntityVisibilityAccessor.daamky$optimization$setInDistance((Boolean) operation.call(new Object[] { blockEntityRenderer, blockEntity, vector }), gameTime);
            }
            return blockEntityVisibilityAccessor.daamky$optimization$inDistance();
        } else {
            return (Boolean) operation.call(new Object[] { blockEntityRenderer, blockEntity, vector });
        }
    }
}
