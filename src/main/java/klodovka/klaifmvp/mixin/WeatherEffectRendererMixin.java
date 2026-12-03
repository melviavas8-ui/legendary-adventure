package klodovka.klaifmvp.mixin;

import com.mojang.renderpearl.api.commands.RenderPass;
import klodovka.klaifmvp.render.world.StormWeather;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.client.renderer.state.level.WeatherRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WeatherEffectRenderer.class)
public abstract class WeatherEffectRendererMixin {

    @Inject(method = "render(Lnet/minecraft/client/renderer/state/level/WeatherRenderState;Lcom/mojang/renderpearl/api/commands/RenderPass;)V", at = @At("HEAD"), cancellable = true)
    private void daamky$hideVanillaRain(WeatherRenderState weatherRenderState, RenderPass renderPass, CallbackInfo callback) {
        if (StormWeather.visible()) {
            callback.cancel();
        }
    }
}
