package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import klodovka.klaifmvp.optimization.OptimizationOptions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.blockentity.PistonHeadRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PistonHeadRenderer.class)
public class PistonHeadRendererMixin {

    @WrapOperation(method = "extractRenderState(Lnet/minecraft/world/level/block/piston/PistonMovingBlockEntity;Lnet/minecraft/client/renderer/blockentity/state/PistonHeadRenderState;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getBiome(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/Holder;"))
    private Holder<Biome> daamky$optimization$cachedBiome(ClientLevel level, BlockPos pos, Operation<Holder<Biome>> operation, PistonMovingBlockEntity pistonMovingBlockEntity) {
        if (!OptimizationOptions.lookupCaches()) {
            return (Holder<Biome>) operation.call(new Object[] { level, pos });
        } else {
            BaseSpawnerAndBlockEntityInvoker baseSpawnerAndBlockEntityInvoker = (BaseSpawnerAndBlockEntityInvoker) pistonMovingBlockEntity;
            if (baseSpawnerAndBlockEntityInvoker.daamky$optimization$cached() == null) {
                baseSpawnerAndBlockEntityInvoker.daamky$optimization$setCached(operation.call(new Object[] { level, pos }), 0L);
            }
            return (Holder<Biome>) baseSpawnerAndBlockEntityInvoker.daamky$optimization$cached();
        }
    }
}
