package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.renderpearl.api.pipeline.ShaderSource;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.backend.api.SpvModule;
import klodovka.klaifmvp.lifecycle.CloseableGate;
import net.minecraft.client.renderer.ShaderDefines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(targets = "com.mojang.renderpearl.frontend.shaders.GlslCompiler")
public abstract class GlslCompilerMixin {

    @Unique
    private CloseableGate daamky$compilationLifetime;

    @Unique
    private synchronized CloseableGate daamky$lifetime() {
        if (this.daamky$compilationLifetime == null) {
            this.daamky$compilationLifetime = new CloseableGate();
        }
        return this.daamky$compilationLifetime;
    }

    @WrapMethod(method = "compileToSpv")
    private SpvModule daamky$keepCallbacksAlive(
        String var1, 
        String var2, 
        ShaderType shaderType, 
        ShaderDefines shaderDefines, 
        ShaderSource shaderSource, 
        Operation<SpvModule> operation) {
        CloseableGate closeableGate = this.daamky$lifetime();
        closeableGate.enter();
        SpvModule spvModule;
        try {
            spvModule = (SpvModule) operation.call(new Object[] { var1, var2, shaderType, shaderDefines, shaderSource });
        } finally {
            closeableGate.leave();
        }
        return spvModule;
    }

    @WrapMethod(method = "close")
    private void daamky$waitForNativeCompilations(Operation<Void> operation) {
        this.daamky$lifetime().close(() -> operation.call(new Object[0]));
    }
}
