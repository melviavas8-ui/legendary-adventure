package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import klodovka.klaifmvp.module.impl.player.FullBrightModule;
import klodovka.klaifmvp.module.impl.visual.AmbienceModule;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LightmapRenderStateExtractor.class)
public abstract class LightmapRenderStateExtractorMixin {

    @ModifyExpressionValue(method = "extract", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;"), slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;gamma()Lnet/minecraft/client/OptionInstance;"), to = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;darknessEffectScale()Lnet/minecraft/client/OptionInstance;")))
    private Object dynamicFullBrightGamma(Object var1) {
        return var1 instanceof Double var2 ? FullBrightModule.modifyGamma(var2) : var1;
    }

    @Inject(method = "calculateDarknessScale", at = @At("HEAD"), cancellable = true)
    private void suppressDarkness(LivingEntity entity, float var2, float var3, CallbackInfoReturnable<Float> callback) {
        if (FullBrightModule.shouldSuppressDarkness()) {
            callback.setReturnValue(0.0F);
        }
    }

    @Inject(method = "extract", at = @At("TAIL"))
    private void worldLightTint(LightmapRenderState lightmapRenderState, float var2, CallbackInfo callback) {
        AmbienceModule enabled = AmbienceModule.getEnabled();
        if (enabled != null && enabled.usesWorldColor()) {
            int var5 = enabled.resolvedWorldColor();
            Vector3f vector = new Vector3f(Colors.red(var5) / 255.0F, Colors.green(var5) / 255.0F, Colors.blue(var5) / 255.0F);
            lightmapRenderState.blockLightTint = new Vector3f(lightmapRenderState.blockLightTint).mul(vector);
            lightmapRenderState.skyLightColor = new Vector3f(lightmapRenderState.skyLightColor).mul(vector);
            lightmapRenderState.ambientColor = new Vector3f(lightmapRenderState.ambientColor).mul(vector);
        }
    }
}
