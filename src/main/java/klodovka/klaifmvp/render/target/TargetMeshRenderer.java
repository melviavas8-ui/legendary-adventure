package klodovka.klaifmvp.render.target;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Builder;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import klodovka.klaifmvp.render.MeshBuffer;
import klodovka.klaifmvp.render.world.WorldEffectRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

public final class TargetMeshRenderer {

    private final List<MeshBuffer> scratch = new ArrayList<>();

    static final Identifier BLOOM = Identifier.parse("daamky:textures/target/crystal_bloom.png");

    static final Identifier GLOW = Identifier.parse("daamky:textures/particles/spheres_trail.png");

    private final TargetBloomRenderer post = new TargetBloomRenderer();

    private float lineBlurAlpha;

    private TextureTarget lightningMask;

    private float lineBlurRadius;

    static final Identifier CIRCLE = Identifier.parse("daamky:textures/target/crystal_circle.png");

    static final Identifier NIGHTIX = Identifier.parse("daamky:textures/target/crystal_nightix.png");

    private RenderTarget destination;

    private boolean colorAdditive;

    private ByteBuffer staging;

    private static final BindGroupLayout TEXTURE = BindGroupLayout.builder()
        .withUniform("BloomSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .build();

    private int overrideKind = -1;

    private GpuBuffer vertices;

    private int cursor;

    private static final RenderPipeline[] PIPELINES = new RenderPipeline[16];

    void drawRaw(BufferBuilder builder, Identifier identifier, boolean var3) {
        this.overrideKind = identifier == null ? 4 : 3;
        try {
            this.draw(builder, identifier, var3, identifier == null);
        } finally {
            this.overrideKind = -1;
        }
    }

    void drawLineCore(BufferBuilder builder, boolean var2) {
        this.overrideKind = 5;
        try {
            this.draw(builder, null, var2, true);
        } finally {
            this.overrideKind = -1;
        }
    }

    public BufferBuilder begin() {
        return this.begin(PrimitiveTopology.QUADS);
    }

    static {
        for (int var0 = 0; var0 < 6; var0++) {
            for (int var1 = 0; var1 < 2; var1++) {
                boolean var2 = var0 == 1 || var0 == 2 || var0 >= 4;
                Builder var3 = RenderPipeline.builder()
                    .withLocation(Identifier.parse("daamky:pipeline/target/crystal_" + var0 + "_" + var1))
                    .withVertexShader(Identifier.parse("daamky:core/world_particle"))
                    .withFragmentShader(Identifier.parse(var0 == 5 ? "daamky:core/target_line" : (var2 ? "daamky:core/target_crystal" : (var0 == 3 ? "daamky:core/spheres_trail" : "daamky:core/target_glow"))))
                    .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                    .withColorTargetState(new ColorTargetState(var0 == 1 ? BlendFunction.TRANSLUCENT : (var0 >= 3 ? BlendFunction.LIGHTNING : BlendFunction.ADDITIVE)))
                    .withDepthStencilState(var1 == 1 ? Optional.of(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)) : Optional.empty())
                    .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
                    .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                    .withCull(var0 == 1);
                if (!var2) {
                    var3.withBindGroupLayout(TEXTURE);
                }
                PIPELINES[var0 * 2 + var1] = var3.build();
            }
        }
        for (int var4 = 6; var4 < 8; var4++) {
            for (int var5 = 0; var5 < 2; var5++) {
                Builder var6 = RenderPipeline.builder()
                    .withLocation(Identifier.parse("daamky:pipeline/target/donor_" + var4 + "_" + var5))
                    .withVertexShader(Identifier.parse("daamky:core/world_particle"))
                    .withFragmentShader(Identifier.parse(var4 == 6 ? "daamky:core/target_donor_color" : "daamky:core/target_donor_alpha"))
                    .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                    .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ONE, BlendFactor.ONE, BlendFactor.ONE)))
                    .withDepthStencilState(var5 == 1 ? Optional.of(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)) : Optional.empty())
                    .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
                    .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                    .withCull(false);
                if (var4 == 7) {
                    var6.withBindGroupLayout(TEXTURE);
                }
                PIPELINES[var4 * 2 + var5] = var6.build();
            }
        }
    }

    // $VF: Removed empty exception range
    void drawLightningLines(
        BufferBuilder builder, 
        BufferBuilder builder2, 
        boolean var3, 
        int var4, 
        float lineBlurRadius, 
        float lineBlurAlpha) {
        this.overrideKind = 5;
        this.lineBlurRadius = lineBlurRadius;
        this.lineBlurAlpha = lineBlurAlpha;
        try {
            this.drawLightning(builder, builder2, var3, var4);
        } finally {
            this.overrideKind = -1;
        }
    }

    private BufferBuilder begin(PrimitiveTopology primitiveTopology) {
        if (this.cursor == this.scratch.size()) {
            this.scratch.add(new MeshBuffer());
        }
        return new BufferBuilder(this.scratch.get(this.cursor++).begin(65536), primitiveTopology, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    public void release() {
        this.post.release();
        if (this.lightningMask != null) {
            this.lightningMask.deklaifmvpBuffers();
            this.lightningMask = null;
        }
        for (MeshBuffer meshBuffer : this.scratch) {
            meshBuffer.close();
        }
        this.scratch.clear();
        this.cursor = 0;
        if (this.vertices != null) {
            this.vertices.close();
            this.vertices = null;
        }
        if (this.staging != null) {
            MemoryUtil.memFree(this.staging);
            this.staging = null;
        }
    }

    public BufferBuilder beginTriangles() {
        return this.begin(PrimitiveTopology.TRIANGLES);
    }

    public static List<RenderPipeline> pipelines() {
        ArrayList list = new ArrayList<>(List.of(PIPELINES));
        list.addAll(List.of(
            TargetBloomRenderer.MASK, 
            TargetBloomRenderer.BLUR, 
            TargetBloomRenderer.GLOW, 
            TargetBloomRenderer.CORE, 
            TargetBloomRenderer.SURFACE, 
            TargetBloomRenderer.LINE_BLUR, 
            TargetBloomRenderer.LINE_COMPOSITE));
        return List.copyOf(list);
    }

    void drawLightning(BufferBuilder builder, BufferBuilder builder2, boolean var3, int var4) {
        RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        if (this.lightningMask == null || 
            this.lightningMask.width != renderTarget.width || 
            this.lightningMask.height != renderTarget.height || 
            this.lightningMask.getDepthTexture() == null != (renderTarget.getDepthTexture() == null)) {
            if (this.lightningMask != null) {
                this.lightningMask.deklaifmvpBuffers();
            }
            this.lightningMask = new TextureTarget(
                "Target lightning glow mask", 
                renderTarget.width, 
                renderTarget.height, 
                renderTarget.getColorTexture()
                .getFormat(), 
                renderTarget.getDepthTexture() == null ? null : renderTarget.getDepthTexture()
                .getFormat());
        }
        CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
        commandEncoder.clearColorTexture(this.lightningMask.getColorTexture(), new Vector4f(0.0F));
        GpuTextureView gpuTextureView = WorldEffectRegistry.worldDepth(renderTarget);
        if (gpuTextureView != null) {
            commandEncoder.copyTextureToTexture(
                gpuTextureView.texture(), 
                this.lightningMask.getDepthTexture(), 
                0, 
                0, 
                0, 
                0, 
                0, 
                renderTarget.width, 
                renderTarget.height);
        }
        this.colorAdditive = true;
        try {
            this.destination = this.lightningMask;
            this.draw(builder2, null, var3, true);
            this.destination = null;
            if (this.overrideKind == 5) {
                this.post.bloomLines(this.lightningMask, renderTarget, this.lineBlurRadius, this.lineBlurAlpha);
            } else {
                this.post.bloom(this.lightningMask, renderTarget, var4);
            }
            this.draw(builder, null, var3, true);
            if (this.overrideKind != 5) {
                TargetBloomRenderer.pass(TargetBloomRenderer.CORE, renderTarget, false, renderPass -> TargetBloomRenderer.sampler(renderPass, "InSampler", this.lightningMask.getColorTextureView(), false));
            }
        } finally {
            this.destination = null;
            this.colorAdditive = false;
        }
    }

    void draw(BufferBuilder builder, Identifier identifier, boolean var3, boolean var4) {
        MeshData meshData = builder.build();
        if (meshData != null) {
            MeshData meshData2 = meshData;
            label212: {
                label213: {
                    label214: {
                        label215: {
                            try {
                                Minecraft client = Minecraft.getInstance();
                                RenderTarget renderTarget = this.destination != null ? this.destination : client.gameRenderer.mainRenderTarget();
                                if (renderTarget != null && renderTarget.getColorTextureView() != null) {
                                    GpuTextureView gpuTextureView = this.destination != null ? renderTarget.getDepthTextureView() : WorldEffectRegistry.worldDepth(renderTarget);
                                    boolean var10 = !var3 && gpuTextureView != null;
                                    int var11 = this.overrideKind >= 0 ? this.overrideKind : (var4 ? (this.colorAdditive ? 2 : 1) : (CIRCLE.equals(identifier) ? 3 : 0));
                                    CompiledRenderPipeline compiledPipelineNullable = RenderSystem.getCompiledPipelineNullable(PIPELINES[var11 * 2 + (var10 ? 1 : 0)]);
                                    if (compiledPipelineNullable == null) {
                                        break label212;
                                    }
                                    GpuTextureView gpuTextureView2 = identifier == null ? null : client.getTextureManager()
                                        .getTexture(identifier)
                                        .getTextureView();
                                    if (!var4 && gpuTextureView2 == null) {
                                        break label213;
                                    }
                                    ByteBuffer buffer = meshData.vertexBuffer();
                                    int vertexSize = DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize();
                                    boolean var16 = meshData.drawState().primitiveTopology() == PrimitiveTopology.TRIANGLES;
                                    int var17 = meshData.drawState().vertexCount() / 4;
                                    int var18 = var16 ? meshData.drawState().vertexCount() : var17 * 6;
                                    int var19 = var18 * vertexSize;
                                    if (var19 == 0) {
                                        break label214;
                                    }
                                    if (this.staging == null || this.staging.capacity() < var19) {
                                        if (this.staging != null) {
                                            MemoryUtil.memFree(this.staging);
                                        }
                                        this.staging = MemoryUtil.memAlloc(Math.max(16384, var19 + var19 / 2));
                                    }
                                    long var20 = MemoryUtil.memAddress(buffer);
                                    long var22 = MemoryUtil.memAddress(this.staging);
                                    int[] values = new int[] { 0, 1, 2, 0, 2, 3 };
                                    if (var16) {
                                        MemoryUtil.memCopy(var20, var22, var19);
                                    } else {
                                        for (int index = 0; index < var17; index++) {
                                            for (int index2 = 0; index2 < 6; index2++) {
                                                MemoryUtil.memCopy(var20 + (long) (index * 4 + values[index2]) * vertexSize, var22 + (long) (index * 6 + index2) * vertexSize, vertexSize);
                                            }
                                        }
                                    }
                                    this.staging.position(0).limit(var19);
                                    if (this.vertices == null || this.vertices.size() < var19) {
                                        if (this.vertices != null) {
                                            this.vertices.close();
                                        }
                                        this.vertices = RenderSystem.getDevice()
                                            .createBuffer(() -> "Daamky Crystal TargetESP", 40, Math.max(16384, var19 + var19 / 2));
                                    }
                                    CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
                                    commandEncoder.writeToBuffer(this.vertices.slice(0L, var19), this.staging);
                                    try (RenderPass renderPass = var10 ? commandEncoder.createRenderPass(
                                        () -> "Daamky Crystal TargetESP", 
                                        renderTarget.getColorTextureView(), 
                                        Optional.empty(), 
                                        gpuTextureView, 
                                        OptionalDouble.empty()) : commandEncoder.createRenderPass(() -> "Daamky Crystal TargetESP", renderTarget.getColorTextureView(), Optional.empty())) {
                                        renderPass.setPipeline(compiledPipelineNullable);
                                        renderPass.setUniform("Projection", RenderSystem.getProjectionMatrixBuffer());
                                        if (!var4) {
                                            renderPass.setUniform("BloomSampler", gpuTextureView2, RenderSystem.getSamplerCache()
                                                .getClampToEdge(FilterMode.LINEAR));
                                        }
                                        renderPass.setVertexBuffer(0, this.vertices.slice(0L, var19));
                                        renderPass.draw(var18, 1, 0, 0);
                                        break label215;
                                    }
                                }
                            } catch (Throwable failure) {
                                if (meshData != null) {
                                    try {
                                        meshData2.close();
                                    } catch (Throwable failure2) {
                                        failure.addSuppressed(failure2);
                                    }
                                }
                                throw failure;
                            }
                            if (meshData != null) {
                                meshData.close();
                            }
                            return;
                        }
                        if (meshData != null) {
                            meshData.close();
                        }
                        return;
                    }
                    if (meshData != null) {
                        meshData.close();
                    }
                    return;
                }
                if (meshData != null) {
                    meshData.close();
                }
                return;
            }
            if (meshData != null) {
                meshData.close();
            }
        }
    }

    // $VF: Removed empty exception range
    public void drawDonor(BufferBuilder builder, Identifier identifier, boolean var3) {
        this.overrideKind = identifier == null ? 6 : 7;
        try {
            this.draw(builder, identifier, var3, identifier == null);
        } finally {
            this.overrideKind = -1;
        }
    }

    public void beginFrame() {
        this.cursor = 0;
    }
}
