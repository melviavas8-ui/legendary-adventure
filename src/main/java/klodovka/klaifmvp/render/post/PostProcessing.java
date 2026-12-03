package klodovka.klaifmvp.render.post;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.util.Optional;
import java.util.function.Consumer;
import klodovka.klaifmvp.render.world.FullscreenQuad;
import org.lwjgl.system.MemoryStack;

public final class PostProcessing {

    public static void writeUniforms(GpuBuffer buffer, int var1, Consumer<Std140Builder> consumer) {
        MemoryStack memoryStack = MemoryStack.stackPush();
        try {
            Std140Builder std140Builder = Std140Builder.onStack(memoryStack, var1);
            consumer.accept(std140Builder);
            ByteBuffer buffer2 = std140Builder.get();
            RenderSystem.getDevice().createCommandEncoder().writeToBuffer(buffer.slice(), buffer2);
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
    }

    public static GpuSampler nearestSampler() {
        return RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
    }

    public static void pass(String var0, RenderPipeline renderPipeline, GpuTextureView gpuTextureView, Consumer<RenderPass> consumer) {
        try (RenderPass renderPass = RenderSystem.getDevice()
            .createCommandEncoder()
            .createRenderPass(() -> var0, gpuTextureView, Optional.empty())) {
            renderPass.setPipeline(RenderSystem.getCompiledPipeline(renderPipeline));
            RenderSystem.bindDefaultUniforms(renderPass);
            consumer.accept(renderPass);
            renderPass.setVertexBuffer(0, FullscreenQuad.buffer().slice());
            renderPass.draw(FullscreenQuad.vertexCount(), 1, 0, 0);
        }
    }

    public static GpuBuffer createUniforms(String var0, int var1) {
        return RenderSystem.getDevice().createBuffer(() -> var0, 136, var1);
    }

    public static GpuSampler linearSampler() {
        return RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
    }

    private PostProcessing() {
    }

    public static float shaderTime() {
        return (float) (System.nanoTime() % 1000000000000L) / 1.0E9F;
    }

    public static void pass(String var0, RenderPipeline renderPipeline, RenderTarget renderTarget, Consumer<RenderPass> consumer) {
        pass(var0, renderPipeline, renderTarget.getColorTextureView(), consumer);
    }
}
