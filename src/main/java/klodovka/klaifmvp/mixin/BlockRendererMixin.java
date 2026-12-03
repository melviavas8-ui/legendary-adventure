package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import klodovka.klaifmvp.render.world.AmbienceBlockModels;
import net.caffeinemc.mods.sodium.client.render.model.AbstractBlockRenderContext;
import net.caffeinemc.mods.sodium.client.render.model.MutableQuadViewImpl;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer", remap = false)
public abstract class BlockRendererMixin extends AbstractBlockRenderContext {

    @WrapMethod(method = "renderModel", remap = false)
    private void daamky$sakuraModel(
        BlockStateModel blockStateModel, 
        BlockState blockState, 
        BlockPos pos, 
        BlockPos pos2, 
        Operation<Void> operation) {
        BlockState blockState2 = AmbienceBlockModels.modelState(blockState);
        if (blockState2 != blockState) {
            blockStateModel = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(blockState);
        }
        operation.call(new Object[] { blockStateModel, blockState, pos, pos2 });
    }

    @Inject(method = "tintQuad", at = @At("HEAD"), cancellable = true, remap = false)
    private void daamky$sakuraLeafTint(MutableQuadViewImpl mutableQuadViewImpl, CallbackInfo callback) {
        if (AmbienceBlockModels.recolorsLeaves(this.state) || AmbienceBlockModels.recolorsGround(this.state)) {
            callback.cancel();
        }
    }
}
