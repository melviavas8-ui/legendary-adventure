package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.optimization.GuiItemRefreshPolicy;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
public class GuiItemRefreshMixin {

    @Inject(method = "prepareItemElements", at = @At("HEAD"))
    private void daamky$optimization$decideRefresh(CallbackInfo callback) {
        GuiItemRefreshPolicy.decide();
    }
}
