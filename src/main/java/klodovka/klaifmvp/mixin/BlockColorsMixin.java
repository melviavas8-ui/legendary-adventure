package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.render.world.AmbienceBlockModels;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(BlockColors.class)
public abstract class BlockColorsMixin {

    @ModifyVariable(method = "getTintSources", at = @At("HEAD"), argsOnly = true)
    private BlockState daamky$sakuraTint(BlockState blockState) {
        return AmbienceBlockModels.modelState(blockState);
    }
}
