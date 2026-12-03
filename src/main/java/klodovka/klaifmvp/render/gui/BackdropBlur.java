package klodovka.klaifmvp.render.gui;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Optional;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.render.world.FullscreenQuad;
import klodovka.klaifmvp.util.math.InterpolationMath;
import net.minecraft.client.Minecraft;
import org.lwjgl.system.MemoryStack;

public final class BackdropBlur {

    private static final int UNIFORM_SIZE = new Std140SizeCalculator().putVec2().putVec2().putFloat().get();

    private static TextureTarget quarterTarget;

    private static final int[] uniformWidths = new int[5];

    private static final int[] uniformHeights = new int[5];

    private static float requestedRadius;

    private static final float[] uniformOffsets = new float[5];

    private static GpuBuffer[] passUniforms;

    private static TextureTarget halfTarget;

    private static float activeRadius = 16.0F;

    private static final int PASS_COUNT = 5;

    static GpuTextureView acquireView() {
        Minecraft client = MinecraftAccess.mc;
        if (client != null && RenderSystem.tryGetDevice() != null) {
            RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
            if (renderTarget != null && renderTarget.getColorTexture() != null && renderTarget.width > 1 && renderTarget.height > 1) {
                int var2 = Math.max(1, renderTarget.width / 2);
                int var3 = Math.max(1, renderTarget.height / 2);
                if (halfTarget == null || halfTarget.width != var2 || halfTarget.height != var3) {
                    if (halfTarget != null) {
                        halfTarget.deklaifmvpBuffers();
                    }
                    if (quarterTarget != null) {
                        quarterTarget.deklaifmvpBuffers();
                        quarterTarget = null;
                    }
                    halfTarget = new TextureTarget("daamky-gui-backdrop-half", var2, var3, GpuFormat.RGBA8_UNORM, null);
                    quarterTarget = new TextureTarget(
                        "daamky-gui-backdrop-quarter", 
                        Math.max(1, var2 / 2), 
                        Math.max(1, var3 / 2), 
                        GpuFormat.RGBA8_UNORM, 
                        null);
                }
                return halfTarget.getColorTextureView();
            } else {
                return null;
            }
        } else {
            return null;
        }
    }

    private BackdropBlur() {
    }

    private static void ensureStaticResources() {
        if (passUniforms == null) {
            passUniforms = new GpuBuffer[5];
            for (int index = 0; index < 5; index++) {
                int var1 = index;
                passUniforms[index] = RenderSystem.getDevice().createBuffer(() -> "Daamky GUI backdrop UBO " + var1, 136, UNIFORM_SIZE);
            }
        }
    }

    private static void runPass(
        int index, 
        RenderPipeline renderPipeline, 
        GpuTextureView gpuTextureView, 
        int var3, 
        int var4, 
        TextureTarget textureTarget, 
        float var6, 
        GpuSampler gpuSampler) {
        GpuBuffer buffer = passUniforms[index];
        CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
        if (uniformWidths[index] != var3 || uniformHeights[index] != var4 || uniformOffsets[index] != var6) {
            MemoryStack memoryStack = MemoryStack.stackPush();
            try {
                ByteBuffer buffer2 = Std140Builder.onStack(memoryStack, UNIFORM_SIZE)
                    .putFloat(0.5F / var3)
                    .putFloat(0.5F / var4)
                    .putFloat(0.0F)
                    .putFloat(0.0F)
                    .putFloat(var6)
                    .get();
                commandEncoder.writeToBuffer(buffer.slice(), buffer2);
                uniformWidths[index] = var3;
                uniformHeights[index] = var4;
                uniformOffsets[index] = var6;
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
        try (RenderPass renderPass = commandEncoder.createRenderPass(() -> "Daamky GUI backdrop blur", textureTarget.getColorTextureView(), Optional.empty())) {
            renderPass.setPipeline(RenderSystem.getCompiledPipeline(renderPipeline));
            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.setUniform("GuiKawaseUniforms", buffer);
            renderPass.setUniform("CurrentInput", gpuTextureView, gpuSampler);
            renderPass.setVertexBuffer(0, FullscreenQuad.buffer().slice());
            renderPass.draw(FullscreenQuad.vertexCount(), 1, 0, 0);
        }
    }

    public static void requestBlurRadius(float var0) {
        requestedRadius = Math.max(requestedRadius, var0);
    }

    public static void release() {
        if (passUniforms != null) {
            for (GpuBuffer buffer : passUniforms) {
                if (buffer != null) {
                    try {
                        buffer.close();
                    } catch (LinkageError | RuntimeException failure) {
                    }
                }
            }
            passUniforms = null;
        }
        if (halfTarget != null) {
            try {
                halfTarget.deklaifmvpBuffers();
            } catch (LinkageError | RuntimeException failure2) {
            }
            halfTarget = null;
        }
        if (quarterTarget != null) {
            try {
                quarterTarget.deklaifmvpBuffers();
            } catch (LinkageError | RuntimeException failure3) {
            }
            quarterTarget = null;
        }
        Arrays.fill(uniformWidths, 0);
        Arrays.fill(uniformHeights, 0);
        Arrays.fill(uniformOffsets, 0.0F);
        requestedRadius = 0.0F;
    }

    public static void captureNow() {
        if (halfTarget != null && quarterTarget != null) {
            Minecraft client = MinecraftAccess.mc;
            if (client != null && RenderSystem.tryGetDevice() != null) {
                RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
                if (renderTarget != null && 
                    renderTarget.getColorTexture() != null && 
                    halfTarget.width == Math.max(1, renderTarget.width / 2) && 
                    halfTarget.height == Math.max(1, renderTarget.height / 2)) {
                    if (requestedRadius > 0.0F) {
                        activeRadius = requestedRadius;
                        requestedRadius = 0.0F;
                    }
                    try {
                        ensureStaticResources();
                        float var2 = InterpolationMath.clamp(activeRadius / 8.0F, 0.5F, 4.0F);
                        GpuSampler clampToEdge = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
                        runPass(
                            0, 
                            GuiPipelines.GUI_BLUR_DOWN, 
                            renderTarget.getColorTextureView(), 
                            renderTarget.width, 
                            renderTarget.height, 
                            halfTarget, 
                            1.0F, 
                            clampToEdge);
                        if (activeRadius >= 6.0F) {
                            runPass(
                                1, 
                                GuiPipelines.GUI_BLUR_DOWN, 
                                halfTarget.getColorTextureView(), 
                                halfTarget.width, 
                                halfTarget.height, 
                                quarterTarget, 
                                var2, 
                                clampToEdge);
                            runPass(
                                2, 
                                GuiPipelines.GUI_BLUR_UP, 
                                quarterTarget.getColorTextureView(), 
                                quarterTarget.width, 
                                quarterTarget.height, 
                                halfTarget, 
                                var2, 
                                clampToEdge);
                            if (activeRadius > 80.0F) {
                                float var4 = InterpolationMath.clamp(4.0F + (activeRadius - 80.0F) / 8.0F, 4.0F, 10.0F);
                                runPass(
                                    3, 
                                    GuiPipelines.GUI_BLUR_DOWN, 
                                    halfTarget.getColorTextureView(), 
                                    halfTarget.width, 
                                    halfTarget.height, 
                                    quarterTarget, 
                                    var4, 
                                    clampToEdge);
                                runPass(
                                    4, 
                                    GuiPipelines.GUI_BLUR_UP, 
                                    quarterTarget.getColorTextureView(), 
                                    quarterTarget.width, 
                                    quarterTarget.height, 
                                    halfTarget, 
                                    var4, 
                                    clampToEdge);
                            }
                        }
                    } catch (LinkageError | RuntimeException failure) {
                        release();
                    }
                }
            }
        }
    }
}
