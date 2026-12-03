package klodovka.klaifmvp.mixin;

import com.mojang.renderpearl.api.pipeline.ShaderSource;
import com.mojang.renderpearl.api.pipeline.ShaderSource.CachedIncludeSource;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import java.util.Objects;
import klodovka.klaifmvp.render.ShaderSourceLoader;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(targets = "com.mojang.renderpearl.frontend.FrontendGpuDevice")
public class FrontendGpuDeviceMixin {

    @ModifyVariable(method = "compilePipeline", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private ShaderSource wrapShaderSource(final ShaderSource shaderSource) {
        return new ShaderSource() {

            {
                Objects.requireNonNull(FrontendGpuDeviceMixin.this);
            }

            @Override
            public String getShader(Identifier identifier, ShaderType shaderType) {
                String var3 = null;
                try {
                    var3 = shaderSource.getShader(identifier, shaderType);
                } catch (Exception failure) {
                }
                return var3 == null ? ShaderSourceLoader.load(identifier, shaderType) : ShaderSourceLoader.prepare(identifier, shaderType, var3);
            }

            @Override
            public CachedIncludeSource getInclude(Identifier identifier) {
                return shaderSource.getInclude(identifier);
            }

            @Override
            public void close() {
                shaderSource.close();
            }
        };
    }
}
