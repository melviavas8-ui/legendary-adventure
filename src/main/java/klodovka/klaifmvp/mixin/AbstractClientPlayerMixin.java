package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.cosmetic.CosmeticCape;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {

    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void daamky$daamkyCape(CallbackInfoReturnable<PlayerSkin> callback) {
        AbstractClientPlayer player = (AbstractClientPlayer) (Object) (Object) this;
        if (CosmeticCape.visible(player.getUUID())) {
            callback.setReturnValue(CosmeticCape.apply((PlayerSkin) callback.getReturnValue()));
        }
    }
}
