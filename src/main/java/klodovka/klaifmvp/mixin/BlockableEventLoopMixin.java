package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.render.RenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;
import net.minecraft.util.thread.BlockableEventLoop;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockableEventLoop.class)
public abstract class BlockableEventLoopMixin {

    @Inject(method = "runAllTasks", at = @At("HEAD"), cancellable = true)
    private void onRunAllTasks(CallbackInfo callback) {
        if (RenderContext.overlayStartTime > -1L) {
            long var2 = Util.getMillis() - RenderContext.overlayStartTime;
            Minecraft client = Minecraft.getInstance();
            boolean var5 = client.gui.screen() == null;
            long var6 = var5 ? 3000L : 1800L;
            if (var2 < var6) {
                callback.cancel();
            }
        }
    }
}
