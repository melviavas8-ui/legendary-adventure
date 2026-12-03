package klodovka.klaifmvp.render.post;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import java.nio.ByteBuffer;
import java.util.Optional;
import klodovka.klaifmvp.module.impl.visual.AmbienceModule;
import klodovka.klaifmvp.render.world.FullscreenQuad;
import net.minecraft.client.Minecraft;
import org.lwjgl.system.MemoryStack;

public final class WorldSaturationRenderer {

    private final GpuBuffer saturationUniforms = uniformBuffer("Blade saturation", 16);

    private GpuSampler linearSampler;

    private static final int SATURATION_UNIFORM_SIZE = 16;

    private TextureTarget sceneCopy;

    private static boolean valid(RenderTarget renderTarget) {
        return renderTarget != null && 
            renderTarget.width > 0 && 
            renderTarget.height > 0 && 
            renderTarget.getColorTexture() != null && 
            renderTarget.getColorTextureView() != null && 
            renderTarget.getDepthTexture() != null && 
            renderTarget.getDepthTextureView() != null;
    }

    public void release() {
        if (this.sceneCopy != null) {
            this.sceneCopy.deklaifmvpBuffers();
            this.sceneCopy = null;
        }
        this.linearSampler = null;
        this.saturationUniforms.close();
    }

    private GpuSampler sampler() {
        if (this.linearSampler == null) {
            this.linearSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        }
        return this.linearSampler;
    }

    private static GpuBuffer uniformBuffer(String var0, int var1) {
        return RenderSystem.getDevice().createBuffer(() -> var0, 136, var1);
    }

    private static void drawFullscreen(RenderPass renderPass) {
        renderPass.setVertexBuffer(0, FullscreenQuad.buffer().slice());
        renderPass.draw(FullscreenQuad.vertexCount(), 1, 0, 0);
    }

    private void ensureSceneCopy(int var1, int var2) {
        if (this.sceneCopy == null || this.sceneCopy.width != var1 || this.sceneCopy.height != var2) {
            if (this.sceneCopy != null) {
                this.sceneCopy.deklaifmvpBuffers();
            }
            this.sceneCopy = new TextureTarget("blade-ambience-saturation", var1, var2, WorldPipelines.EFFECT_FORMAT, null);
        }
    }

    public void renderSaturation(AmbienceModule ambienceModule) {
        Minecraft client = Minecraft.getInstance();
        RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
        if (valid(renderTarget)) {
            this.ensureSceneCopy(renderTarget.width, renderTarget.height);
            CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
            commandEncoder.copyTextureToTexture(
                renderTarget.getColorTexture(), 
                this.sceneCopy.getColorTexture(), 
                0, 
                0, 
                0, 
                0, 
                0, 
                renderTarget.width, 
                renderTarget.height);
            MemoryStack memoryStack = MemoryStack.stackPush();
            try {
                ByteBuffer buffer = Std140Builder.onStack(memoryStack, 16)
                    .putVec4(Math.clamp(1.0F + ambienceModule.saturationAmount.getValue()
                    .floatValue(), 0.0F, 3.0F), 0.0F, 0.0F, 0.0F)
                    .get();
                commandEncoder.writeToBuffer(this.saturationUniforms.slice(), buffer);
            } catch (Throwable failure) {
                if (memoryStack != null) {
                    try {
                        memoryStack.close();
                    } catch (Throwable failure2) {
                        failure.addSuppressed(failure2);
                    }
                }
                throw failure;
            }
            if (memoryStack != null) {
                memoryStack.close();
            }
            try (RenderPass renderPass = commandEncoder.createRenderPass(() -> "Blade Ambience saturation", renderTarget.getColorTextureView(), Optional.empty())) {
                renderPass.setPipeline(RenderSystem.getCompiledPipeline(WorldPipelines.WORLD_SATURATION));
                RenderSystem.bindDefaultUniforms(renderPass);
                GpuSampler gpuSampler = this.sampler();
                renderPass.setUniform("SaturationUniforms", this.saturationUniforms);
                renderPass.setUniform("SceneSampler", this.sceneCopy.getColorTextureView(), gpuSampler);
                drawFullscreen(renderPass);
            }
        }
    }
}
