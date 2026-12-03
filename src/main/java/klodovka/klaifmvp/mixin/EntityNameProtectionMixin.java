package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.chat.NameProtection;
import klodovka.klaifmvp.module.impl.visual.NameTagsModule;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public abstract class EntityNameProtectionMixin {

    @Inject(method = "getNameTag", at = @At("RETURN"), cancellable = true)
    private void protectNameTag(Entity entity, CallbackInfoReturnable<Component> callback) {
        if ((entity instanceof Player || entity instanceof Avatar) && NameTagsModule.shouldHideVanillaTag()) {
            callback.setReturnValue(null);
        } else {
            callback.setReturnValue(NameProtection.protect((Component) callback.getReturnValue()));
        }
    }
}
