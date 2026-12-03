package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.render.world.AmbienceBlockModels;
import klodovka.klaifmvp.render.world.LoweredBlockModel;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockStateModelSet.class)
public abstract class BlockStateModelSetMixin {

    @Shadow
    public abstract BlockStateModel get(BlockState blockState);

    @Inject(method = "get", at = @At("RETURN"), cancellable = true)
    private void daamky$sakuraModel(BlockState blockState, CallbackInfoReturnable<BlockStateModel> callback) {
        BlockState blockState2 = AmbienceBlockModels.modelState(blockState);
        if (blockState2 != blockState) {
            callback.setReturnValue(LoweredBlockModel.forState(this.get(blockState2), blockState));
        }
    }
}
