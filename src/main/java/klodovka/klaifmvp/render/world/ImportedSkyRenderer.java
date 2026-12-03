package klodovka.klaifmvp.render.world;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.util.Optional;
import klodovka.klaifmvp.module.impl.visual.AmbienceModule;
import klodovka.klaifmvp.render.post.WorldPipelines;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4fc;
import org.lwjgl.system.MemoryStack;

public final class ImportedSkyRenderer {

    private final long started = System.nanoTime();

    private TextureTarget target;

    public static final RenderPipeline[] PIPELINES = new RenderPipeline[] { 
        pipeline("aurora"), pipeline("blackhole"), pipeline("galaxy"), pipeline("haze"), pipeline("dimasik_aurora"), pipeline("dimasik_aurora2"), pipeline("storm_sky"), pipeline("pearl"), 
        pipeline("cloud_horizon"), pipeline("light_rift") };

    private GpuBuffer uniforms;

    private static final int SIZE = 112;

    public GpuTextureView render(AmbienceModule ambienceModule, Matrix4fc matrix, int var3, int var4) {
        int var18 = Math.max(2, var3 / 2);
        int var19 = Math.max(2, var4 / 2);
        if (this.target == null || this.target.width != var18 || this.target.height != var19) {
            if (this.target != null) {
                this.target.deklaifmvpBuffers();
            }
            this.target = new TextureTarget("Imported ShaderSky", var18, var19, WorldPipelines.EFFECT_FORMAT, null);
        }
        GpuDevice device = RenderSystem.getDevice();
        CommandEncoder commandEncoder = device.createCommandEncoder();
        if (this.uniforms == null) {
            this.uniforms = device.createBuffer(() -> "Imported ShaderSky uniforms", 136, 112L);
        }
        int var7 = ambienceModule.skyColor.getValue();
        int var8 = ambienceModule.skyColorSecondary.getValue();
        float var9 = (float) ((System.nanoTime() - this.started) / 1.0E9) * ambienceModule.skySpeed.getValue().floatValue();
        MemoryStack memoryStack = MemoryStack.stackPush();
        try {
            ByteBuffer buffer = Std140Builder.onStack(memoryStack, 112)
                .putMat4f(matrix)
                .putVec4(Colors.red(var7) / 255.0F, Colors.green(var7) / 255.0F, Colors.blue(var7) / 255.0F, 1.0F)
                .putVec4(Colors.red(var8) / 255.0F, Colors.green(var8) / 255.0F, Colors.blue(var8) / 255.0F, 1.0F)
                .putVec4(var9, ambienceModule.skyBrightness.getValue()
                .floatValue(), device.getDeviceInfo()
                .isZZeroToOne() ? 1.0E-5F : -0.99998F, 0.0F)
                .get();
            commandEncoder.writeToBuffer(this.uniforms.slice(), buffer);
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
        int index = ambienceModule.skyModeIndex() - 4;
        try (RenderPass renderPass = commandEncoder.createRenderPass(() -> "Imported ShaderSky", this.target.getColorTextureView(), Optional.empty())) {
            renderPass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINES[index]));
            renderPass.setUniform("SkyData", this.uniforms);
            renderPass.setVertexBuffer(0, FullscreenQuad.buffer().slice());
            renderPass.draw(FullscreenQuad.vertexCount(), 1, 0, 0);
        }
        return this.target.getColorTextureView();
    }

    public void release() {
        if (this.target != null) {
            this.target.deklaifmvpBuffers();
            this.target = null;
        }
        if (this.uniforms != null) {
            this.uniforms.close();
            this.uniforms = null;
        }
    }

    private static RenderPipeline pipeline(String var0) {
        return RenderPipeline.builder()
            .withLocation(Identifier.parse("daamky:pipeline/world/imported_sky_" + var0))
            .withVertexShader(Identifier.parse("daamky:post/sky/sky"))
            .withFragmentShader(Identifier.parse("daamky:post/sky/" + var0))
            .withBindGroupLayout(BindGroupLayout.builder()
            .withUniform("SkyData", UniformType.UNIFORM_BUFFER)
            .build())
            .withColorTargetState(new ColorTargetState(Optional.empty(), ColorTargetState.DEFAULT.format(), 7))
            .withDepthStencilState(Optional.empty())
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(false)
            .build();
    }
}
