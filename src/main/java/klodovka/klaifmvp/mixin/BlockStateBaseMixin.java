package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.module.impl.movement.NoWebModule;
import klodovka.klaifmvp.module.impl.visual.RemovalsModule;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour.BlockStateBase;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockStateBase.class)
public abstract class BlockStateBaseMixin {

    private static boolean daamky$bootstrapped() {
        try {
            Bootstrap.checkBootstrapCalled(() -> "daamky");
            return true;
        } catch (RuntimeException failure) {
            return false;
        }
    }

    @Inject(method = "getShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;", at = @At("HEAD"), cancellable = true)
    private void daamky$ignoreCobwebOutline(BlockGetter blockGetter, BlockPos pos, CollisionContext collisionContext, CallbackInfoReturnable<VoxelShape> callback) {
        if (daamky$bootstrapped()) {
            boolean var5;
            try {
                var5 = NoWebModule.shouldBreakThroughWeb();
            } catch (Throwable failure) {
                return;
            }
            BlockState blockState = (BlockState) (Object) (Object) this;
            if (var5 && blockState.getBlock() == Blocks.COBWEB) {
                callback.setReturnValue(Shapes.empty());
            }
        }
    }

    @Inject(method = "getRenderShape", at = @At("HEAD"), cancellable = true)
    private void daamky$hideCobweb(CallbackInfoReturnable<RenderShape> callback) {
        if (daamky$bootstrapped()) {
            boolean var2;
            try {
                var2 = RemovalsModule.shouldRemoveCobweb();
            } catch (Throwable failure) {
                return;
            }
            BlockState blockState = (BlockState) (Object) (Object) this;
            if (var2 && blockState.getBlock() == Blocks.COBWEB) {
                callback.setReturnValue(RenderShape.INVISIBLE);
            }
        }
    }
}
