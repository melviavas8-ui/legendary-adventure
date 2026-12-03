package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.module.impl.player.NoPushModule;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FishingHook.class)
public abstract class FishingHookPullMixin {

    @Inject(method = "pullEntity(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void cancelFishingHookPull(Entity entity, CallbackInfo callback) {
        if (NoPushModule.shouldCancelFishingHookPull((FishingHook) (Object) (Object) this, entity)) {
            callback.cancel();
        }
    }
}
