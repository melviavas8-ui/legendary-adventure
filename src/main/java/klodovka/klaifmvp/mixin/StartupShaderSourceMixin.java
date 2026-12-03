package klodovka.klaifmvp.mixin;

import com.mojang.renderpearl.api.pipeline.ShaderType;
import klodovka.klaifmvp.render.ShaderSourceLoader;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.client.renderer.GameRenderer$1")
public abstract class StartupShaderSourceMixin {

    @Inject(method = "getShader", at = @At("HEAD"), cancellable = true)
    private void daamky$loadStartupShader(Identifier identifier, ShaderType shaderType, CallbackInfoReturnable<String> callback) {
        if (identifier.getNamespace().equals("daamky")) {
            String var4 = ShaderSourceLoader.load(identifier, shaderType);
            if (var4 != null) {
                callback.setReturnValue(var4);
            }
        }
    }
}
