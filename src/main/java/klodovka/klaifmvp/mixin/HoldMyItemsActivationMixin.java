package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.render.hands.HoldMyItemsCompatibility;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.holdmylua.source.compat.HoldMyItemsActivation", remap = false)
public abstract class HoldMyItemsActivationMixin {

    @Inject(method = "isEnabled", at = @At("HEAD"), cancellable = true, remap = false)
    private static void daamky$useFeatureState(CallbackInfoReturnable<Boolean> callback) {
        callback.setReturnValue(HoldMyItemsCompatibility.isModActive());
    }
}
