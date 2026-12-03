package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.render.gui.GuiScaleOverride;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(OptionInstance.class)
public abstract class OptionInstanceMixin<T> {

    @Inject(method = "set", at = @At("HEAD"), cancellable = true)
    private void daamky$lockFps(T var1, CallbackInfo callback) {
        if (GuiScaleOverride.blocksChange(this, var1)) {
            callback.cancel();
        }
    }

    @Inject(method = "createButton(Lnet/minecraft/client/Options;IIILnet/minecraft/client/OptionInstance$ValueUpdateListener;)Lnet/minecraft/client/gui/components/AbstractWidget;", at = @At("RETURN"))
    private void daamky$trackFpsWidget(CallbackInfoReturnable<AbstractWidget> callback) {
        if (GuiScaleOverride.isFpsOption(this)) {
            GuiScaleOverride.trackWidget((AbstractWidget) callback.getReturnValue());
        }
    }
}
