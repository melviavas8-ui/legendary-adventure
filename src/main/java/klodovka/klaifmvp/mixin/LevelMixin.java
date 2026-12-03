package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.module.impl.misc.OptimizationModule;
import klodovka.klaifmvp.module.impl.visual.RemovalsModule;
import klodovka.klaifmvp.render.world.StormWeather;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class LevelMixin {

    @Inject(method = "getRainLevel", at = @At("RETURN"), cancellable = true)
    private void daamky$stormRain(float var1, CallbackInfoReturnable<Float> callback) {
        if (((Object) this) instanceof ClientLevel && !StormWeather.weatherBypass() && StormWeather.visible()) {
            callback.setReturnValue(StormWeather.rainLevel(callback.getReturnValueF(), var1));
        }
    }

    @Inject(method = "getThunderLevel", at = @At("RETURN"), cancellable = true)
    private void daamky$stormThunder(float var1, CallbackInfoReturnable<Float> callback) {
        if (((Object) this) instanceof ClientLevel && !StormWeather.weatherBypass() && StormWeather.visible()) {
            callback.setReturnValue(StormWeather.thunderLevel(callback.getReturnValueF(), var1));
        }
    }

    @Inject(method = { "isRaining", "isThundering" }, at = @At("HEAD"))
    private void daamky$realWeatherBegin(CallbackInfoReturnable<Boolean> callback) {
        if (((Object) this) instanceof ClientLevel) {
            StormWeather.weatherBypass(true);
        }
    }

    @Inject(method = { "isRaining", "isThundering" }, at = @At("RETURN"))
    private void daamky$realWeatherEnd(CallbackInfoReturnable<Boolean> callback) {
        if (((Object) this) instanceof ClientLevel) {
            StormWeather.weatherBypass(false);
        }
    }

    @Inject(method = "getRainLevel", at = @At("HEAD"), cancellable = true)
    private void onGetRainLevel(float var1, CallbackInfoReturnable<Float> callback) {
        if (!StormWeather.visible() && (RemovalsModule.shouldRemoveWeather() || OptimizationModule.shouldRemoveWeather())) {
            callback.setReturnValue(0.0F);
        }
    }

    @Inject(method = "getThunderLevel", at = @At("HEAD"), cancellable = true)
    private void onGetThunderLevel(float var1, CallbackInfoReturnable<Float> callback) {
        if (!StormWeather.visible() && (RemovalsModule.shouldRemoveWeather() || OptimizationModule.shouldRemoveWeather())) {
            callback.setReturnValue(0.0F);
        }
    }
}
