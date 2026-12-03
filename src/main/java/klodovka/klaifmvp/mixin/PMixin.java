package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.render.hands.HoldMyItemsCompatibility;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.holdmylua.source.scripting.script_wrappers.P", remap = false)
public abstract class PMixin {

    @Inject(method = "isOnGround", at = @At("HEAD"), cancellable = true, remap = false)
    private void alternateAuraAttackStyle(AbstractClientPlayer player, CallbackInfoReturnable<Boolean> callback) {
        if (HoldMyItemsCompatibility.shouldUseGroundAttackStyle(player)) {
            callback.setReturnValue(true);
        }
    }
}
