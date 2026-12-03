package klodovka.klaifmvp.render.hands;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.Optional;
import klodovka.klaifmvp.module.impl.visual.ShaderHandsModule;
import klodovka.klaifmvp.render.RenderPipelineRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity.SwingDescription;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;

final class HandHistoryBuffer implements AutoCloseable {

    private static final RenderPipeline HISTORY = pipeline("electric_trail_history", false);

    private long lastFrame;

    private boolean captured;

    private long frames;

    private GpuBuffer data;

    private TextureTarget previous;

    private boolean active;

    private static final RenderPipeline COMPOSITE = pipeline("electric_trail", true);

    private TextureTarget next;

    private long lastSwing;

    private static final boolean CAPTURE = Boolean.getBoolean("lumi.hotTrailSmoke");

    private static RenderPipeline pipeline(String var0, boolean var1) {
        return RenderPipelineRegistry.register(RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath("daamky", "pipeline/" + var0))
            .withVertexShader(Identifier.fromNamespaceAndPath("daamky", "post/fullscreen"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("daamky", "post/" + var0))
            .withBindGroupLayout(BindGroupLayout.builder()
            .withUniform("TrailData", UniformType.UNIFORM_BUFFER)
            .build())
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER1_SAMPLER2)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(false)
            .withColorTargetState(var1 ? new ColorTargetState(BlendFunction.ADDITIVE) : new ColorTargetState(Optional.empty(), GpuFormat.R8_UNORM, 15))
            .build());
    }

    void render(ShaderHandsModule shaderHandsModule, RenderTarget renderTarget, GpuTextureView gpuTextureView) {
        Minecraft client = Minecraft.getInstance();
        ShaderHandsModule shaderHandsModule2 = shaderHandsModule;
        SwingDescription currentSwing = client.player.getCurrentSwing();
        boolean var7 = client.player.isSwinging() && currentSwing != null && currentSwing.hand() == InteractionHand.MAIN_HAND;
        long lastSwing = System.nanoTime();
        if (var7) {
            this.lastSwing = lastSwing;
        }
        if (!(shaderHandsModule.glowStrength.getValue()
            .floatValue() <= 0.0F) && 
            (var7 || 
            this.active && 
            lastSwing - this.lastSwing <= 260000000L)) {
            int var10 = Math.max(1, (renderTarget.width + 1) / 2);
            int var11 = Math.max(1, (renderTarget.height + 1) / 2);
            if (this.previous == null || this.previous.width != var10 || this.previous.height != var11) {
                this.close();
                this.previous = new TextureTarget("LUMI electric swing history A", var10, var11, GpuFormat.R8_UNORM, null);
                this.next = new TextureTarget("LUMI electric swing history B", var10, var11, GpuFormat.R8_UNORM, null);
                this.data = RenderSystem.getDevice().createBuffer(() -> "LUMI electric swing data", 136, 48L);
                if (var7) {
                    this.lastSwing = lastSwing;
                }
            }
            if (!this.active) {
                RenderSystem.getDevice().createCommandEncoder().clearColorTexture(this.previous.getColorTexture(), new Vector4f());
                this.lastFrame = lastSwing;
            }
            this.active = true;
            float var12 = Math.clamp((float) (lastSwing - this.lastFrame) / 1.0E9F, 0.0F, 0.1F);
            this.lastFrame = lastSwing;
            int var13 = shaderHandsModule.resolvedColor();
            MemoryStack memoryStack = MemoryStack.stackPush();
            try {
                Std140Builder std140Builder = Std140Builder.onStack(memoryStack, 48)
                    .putVec4((float) (lastSwing / 1.0E9 % 3600.0), (float) Math.exp(-var12 * 12.0), var7 ? 1.0F : 0.0F, shaderHandsModule2.electricStrength.getValue()
                    .floatValue())
                    .putVec4((var13 >> 16 & 0xFF) / 255.0F, (var13 >> 8 & 0xFF) / 255.0F, (var13 & 0xFF) / 255.0F, shaderHandsModule2.glowStrength.getValue()
                    .floatValue())
                    .putVec4(renderTarget.width, renderTarget.height, shaderHandsModule2.electricRadius(), shaderHandsModule2.electricSpeed.getValue()
                    .floatValue());
                RenderSystem.getDevice().createCommandEncoder().writeToBuffer(this.data.slice(), std140Builder.get());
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
            this.draw(HISTORY, this.next, this.previous.getColorTextureView(), gpuTextureView);
            TextureTarget next = this.previous;
            this.previous = this.next;
            this.next = next;
            boolean var20 = CAPTURE && !this.captured && lastSwing - this.lastSwing < 40000000L && this.frames > 8L;
            if (var20) {
                Screenshot.grab(client.gameDirectory, "electric-trail-before.png", renderTarget, 1, text -> {
                });
            }
            this.draw(COMPOSITE, renderTarget, this.previous.getColorTextureView(), gpuTextureView);
            if (var20) {
                Screenshot.grab(client.gameDirectory, "electric-trail-after.png", renderTarget, 1, text2 -> {
                });
                this.captured = true;
            }
            this.frames++;
        } else {
            this.active = false;
        }
    }

    private void draw(RenderPipeline renderPipeline, RenderTarget renderTarget, GpuTextureView gpuTextureView, GpuTextureView gpuTextureView2) {
        try (RenderPass renderPass = RenderSystem.getDevice()
            .createCommandEncoder()
            .createRenderPass(() -> "LUMI electric swing", renderTarget.getColorTextureView(), Optional.empty())) {
            renderPass.setPipeline(RenderSystem.getCompiledPipeline(renderPipeline));
            renderPass.setUniform("TrailData", this.data.slice());
            renderPass.setUniform("Sampler0", gpuTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            renderPass.setUniform("Sampler1", gpuTextureView2, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            renderPass.setUniform("Sampler2", gpuTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            renderPass.draw(3, 1, 0, 0);
        }
    }

    @Override
    public void close() {
        if (this.previous != null) {
            this.previous.deklaifmvpBuffers();
        }
        if (this.next != null) {
            this.next.deklaifmvpBuffers();
        }
        if (this.data != null) {
            this.data.close();
        }
        this.previous = this.next = null;
        this.data = null;
        this.active = false;
        this.lastFrame = this.lastSwing = 0L;
    }

    long frames() {
        return this.frames;
    }
}
