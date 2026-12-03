package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import klodovka.klaifmvp.optimization.OptimizationOptions;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityRenderer.class)
public class EntityRenderStateCaptureMixin {

    @ModifyReturnValue(method = "createRenderState(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;", at = @At("RETURN"))
    private EntityRenderState daamky$optimization$rememberEntity(EntityRenderState entityRenderState, @Local(argsOnly = true) Entity entity) {
        ((EntitySourceAccessor) entityRenderState).daamky$optimization$entity(OptimizationOptions.entityAnimFreeze() ? entity : null);
        return entityRenderState;
    }
}
