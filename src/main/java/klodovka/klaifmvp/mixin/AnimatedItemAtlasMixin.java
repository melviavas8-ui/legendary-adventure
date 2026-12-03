package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.optimization.GuiItemRefreshPolicy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.raphimc.immediatelyfast.feature.batch_animated_item_updates.AnimatedItemAtlas")
public class AnimatedItemAtlasMixin {

    @Inject(method = "endFrame", at = @At("HEAD"), cancellable = true, require = 0)
    private void daamky$optimization$keepBetweenRefreshes(CallbackInfo callback) {
        if (!GuiItemRefreshPolicy.refresh()) {
            ((GuiItemAtlasAllocatorMixin) (Object) (Object) this).daamky$optimization$allocator().endFrame();
            callback.cancel();
        }
    }
}
