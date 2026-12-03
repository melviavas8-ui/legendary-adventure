package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.ints.Int2IntFunction;
import klodovka.klaifmvp.optimization.OptimizationOptions;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.renderer.blockentity.state.ChestRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoubleBlockCombiner.NeighborCombineResult;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ChestRenderer.class)
public class ChestRendererMixin {

    @WrapOperation(method = "extractRenderState(Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/client/renderer/blockentity/state/ChestRenderState;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/ChestBlock;combine(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Z)Lnet/minecraft/world/level/block/DoubleBlockCombiner$NeighborCombineResult;"))
    private NeighborCombineResult<?> daamky$optimization$cachedCombine(
        ChestBlock chestBlock, 
        BlockState blockState, 
        Level level, 
        BlockPos pos, 
        boolean var5, 
        Operation<NeighborCombineResult<?>> operation, 
        BlockEntity blockEntity, 
        ChestRenderState chestRenderState, 
        float var9, 
        Vec3 vector, 
        CrumblingOverlay crumblingOverlay) {
        if (!OptimizationOptions.blockEntityCache()) {
            return (NeighborCombineResult<?>) operation.call(new Object[] { chestBlock, blockState, level, pos, var5 });
        } else {
            BaseSpawnerAndBlockEntityInvoker baseSpawnerAndBlockEntityInvoker = (BaseSpawnerAndBlockEntityInvoker) blockEntity;
            long gameTime = level.getGameTime();
            if (baseSpawnerAndBlockEntityInvoker.daamky$optimization$cachedTick() != gameTime || 
                baseSpawnerAndBlockEntityInvoker.daamky$optimization$cached() == null) {
                baseSpawnerAndBlockEntityInvoker.daamky$optimization$setCached(operation.call(new Object[] { chestBlock, blockState, level, pos, var5 }), gameTime);
            }
            return (NeighborCombineResult<?>) baseSpawnerAndBlockEntityInvoker.daamky$optimization$cached();
        }
    }

    @WrapOperation(method = "extractRenderState(Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/client/renderer/blockentity/state/ChestRenderState;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V", at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/ints/Int2IntFunction;applyAsInt(I)I"))
    private int daamky$optimization$cachedPairLight(
        Int2IntFunction int2IntFunction, 
        int var2, 
        Operation<Integer> operation, 
        BlockEntity blockEntity, 
        ChestRenderState chestRenderState, 
        float var6, 
        Vec3 vector, 
        CrumblingOverlay crumblingOverlay) {
        Level level = blockEntity.getLevel();
        if (OptimizationOptions.microOpts2() && level != null) {
            BlockEntityLightingAccessor blockEntityLightingAccessor = (BlockEntityLightingAccessor) blockEntity;
            long gameTime = level.getGameTime();
            if (blockEntityLightingAccessor.daamky$optimization$pairLightTick() != gameTime) {
                blockEntityLightingAccessor.daamky$optimization$setPairLight((Integer) operation.call(new Object[] { int2IntFunction, var2 }), gameTime);
            }
            return blockEntityLightingAccessor.daamky$optimization$pairLight();
        } else {
            return (Integer) operation.call(new Object[] { int2IntFunction, var2 });
        }
    }
}
