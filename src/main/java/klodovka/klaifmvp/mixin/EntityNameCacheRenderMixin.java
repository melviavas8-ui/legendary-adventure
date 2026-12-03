package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import klodovka.klaifmvp.optimization.OptimizationOptions;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityRenderer.class)
public class EntityNameCacheRenderMixin {

    @WrapOperation(method = "getNameTag", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getDisplayName()Lnet/minecraft/network/chat/Component;"))
    private Component daamky$optimization$cachedName(Entity entity, Operation<Component> operation) {
        if (!OptimizationOptions.microOpts3()) {
            return (Component) operation.call(new Object[] { entity });
        } else {
            EntityNameCacheAccessor entityNameCacheAccessor = (EntityNameCacheAccessor) entity;
            long gameTime = entity.level().getGameTime();
            if (entityNameCacheAccessor.daamky$optimization$nameTick() != gameTime) {
                entityNameCacheAccessor.daamky$optimization$name((Component) operation.call(new Object[] { entity }));
                entityNameCacheAccessor.daamky$optimization$nameTick(gameTime);
            }
            return entityNameCacheAccessor.daamky$optimization$name();
        }
    }
}
