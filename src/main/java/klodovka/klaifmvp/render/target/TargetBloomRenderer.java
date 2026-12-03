package klodovka.klaifmvp.render.target;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.Optional;
import java.util.function.Consumer;
import klodovka.klaifmvp.render.post.PostProcessing;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;
import org.joml.Vector4f;

public final class TargetBloomRenderer {

    private TextureTarget halfB;

    private GpuBuffer lineHorizontal;

    private GpuBuffer lineComposite;

    private GpuBuffer vertical;

    private GpuBuffer glow;

    static final RenderPipeline MASK = pipeline("mask", null, null, "InSampler");

    static final RenderPipeline BLUR = pipeline("blur", null, "EspBlur", "InSampler");

    static final RenderPipeline GLOW = pipeline("outer_glow", BlendFunction.LIGHTNING, "EspOuterGlow", "BloomSampler", "MaskSampler");

    static final RenderPipeline CORE = pipeline("lightning_core", BlendFunction.TRANSLUCENT, null, "InSampler");

    private TextureTarget halfA;

    private GpuBuffer horizontal;

    private GpuBuffer lineVertical;

    public static final RenderPipeline SURFACE = pipeline(
        "surface_light", 
        new BlendFunction(BlendFactor.ONE, BlendFactor.ONE, BlendFactor.ZERO, BlendFactor.ONE), 
        "TargetLighting", 
        "DepthSampler", 
        "SceneSampler");

    static final RenderPipeline LINE_BLUR = pipeline("line_blur", null, "LightningBlur", "Sampler0");

    static final RenderPipeline LINE_COMPOSITE = pipeline("line_composite", BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA, "LightningComposite", "Sampler0");

    void release() {
        if (this.halfA != null) {
            this.halfA.deklaifmvpBuffers();
            this.halfA = null;
        }
        if (this.halfB != null) {
            this.halfB.deklaifmvpBuffers();
            this.halfB = null;
        }
        for (GpuBuffer buffer : new GpuBuffer[] { this.horizontal, this.vertical, this.glow, this.lineHorizontal, this.lineVertical, this.lineComposite }) {
            if (buffer != null) {
                buffer.close();
            }
        }
        this.horizontal = this.vertical = this.glow = this.lineHorizontal = this.lineVertical = this.lineComposite = null;
    }

    static RenderPipeline pipeline(String var0, BlendFunction blendFunction, String var2, String... values) {
        com.mojang.renderpearl.api.pipeline.RenderPipeline.Builder builder = RenderPipeline.builder()
            .withLocation(Identifier.parse("daamky:pipeline/target/" + var0))
            .withVertexShader(Identifier.parse("daamky:core/target_fullscreen"))
            .withFragmentShader(Identifier.parse("daamky:core/target_" + var0))
            .withBindGroupLayout(BindGroupLayouts.GLOBALS)
            .withColorTargetState(new ColorTargetState(Optional.ofNullable(blendFunction), GpuFormat.RGBA8_UNORM, 15))
            .withDepthStencilState(Optional.empty())
            .withCull(false)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES);
        com.mojang.renderpearl.api.pipeline.BindGroupLayout.Builder builder2 = BindGroupLayout.builder();
        if (var2 != null) {
            builder2.withUniform(var2, UniformType.UNIFORM_BUFFER);
        }
        for (String var9 : values) {
            builder2.withUniform(var9, UniformType.COMBINED_IMAGE_SAMPLER);
        }
        return builder.withBindGroupLayout(builder2.build()).build();
    }

    public static void sampler(RenderPass renderPass, String var1, GpuTextureView gpuTextureView, boolean var3) {
        renderPass.setUniform(var1, gpuTextureView, RenderSystem.getSamplerCache()
            .getClampToEdge(var3 ? FilterMode.LINEAR : FilterMode.NEAREST));
    }

    public static void pass(RenderPipeline renderPipeline, RenderTarget renderTarget, boolean var2, Consumer<RenderPass> consumer) {
        CompiledRenderPipeline compiledPipelineNullable = RenderSystem.getCompiledPipelineNullable(renderPipeline);
        if (compiledPipelineNullable != null) {
            try (RenderPass renderPass = RenderSystem.getDevice()
                .createCommandEncoder()
                .createRenderPass(() -> "Daamky donor TargetESP post", renderTarget.getColorTextureView(), var2 ? Optional.of(new Vector4f(0.0F)) : Optional.empty())) {
                renderPass.setPipeline(compiledPipelineNullable);
                RenderSystem.bindDefaultUniforms(renderPass);
                consumer.accept(renderPass);
                renderPass.draw(3, 1, 0, 0);
            }
        }
    }

    void bloom(RenderTarget renderTarget, RenderTarget renderTarget2, int var3) {
        int var4 = Math.max(1, renderTarget2.width / 2);
        int var5 = Math.max(1, renderTarget2.height / 2);
        if (this.halfA == null || this.halfA.width != var4 || this.halfA.height != var5) {
            this.release();
            this.halfA = new TextureTarget("target bloom A", var4, var5, GpuFormat.RGBA8_UNORM, null);
            this.halfB = new TextureTarget("target bloom B", var4, var5, GpuFormat.RGBA8_UNORM, null);
            this.horizontal = PostProcessing.createUniforms("Target horizontal blur", 48);
            this.vertical = PostProcessing.createUniforms("Target vertical blur", 48);
            this.glow = PostProcessing.createUniforms("Target outer glow", 80);
        }
        float[] values = new float[6];
        float var7 = 0.0F;
        for (int index = 0; index < 6; index++) {
            values[index] = (float) Math.exp(-(index * 0.8) * (index * 0.8) / 8.0);
            var7 += values[index] * (index == 0 ? 1 : 2);
        }
        for (int index2 = 0; index2 < 6; index2++) {
            values[index2] /= var7;
        }
        for (int index3 = 0; index3 < 2; index3++) {
            int var9 = index3;
            PostProcessing.writeUniforms(index3 == 0 ? this.horizontal : this.vertical, 48, std140Builder -> std140Builder.putVec2(1.0F / var4, 1.0F / var5)
                .putVec2(var9 == 0 ? 1.0F : 0.0F, var9 == 1 ? 1.0F : 0.0F)
                .putVec4(0.8F, values[0], values[1], values[2])
                .putVec4(values[3], values[4], values[5], 0.0F));
        }
        float var13 = Colors.red(var3) / 255.0F;
        float var14 = Colors.green(var3) / 255.0F;
        float var10 = Colors.blue(var3) / 255.0F;
        PostProcessing.writeUniforms(this.glow, 80, std140Builder2 -> std140Builder2.putVec4(1.25F, 0.0F, 1.0F, 0.0F)
            .putVec4(var13, var14, var10, 1.0F)
            .putVec4(var13 * 0.5F, var14 * 0.5F, var10 * 0.5F, 0.0F)
            .putVec4(0.0F, 0.0F, 0.0F, 0.0F)
            .putVec4(renderTarget2.width, renderTarget2.height, 0.0F, 0.0F));
        pass(MASK, this.halfA, true, renderPass -> sampler(renderPass, "InSampler", renderTarget.getColorTextureView(), true));
        pass(BLUR, this.halfB, true, renderPass2 -> {
            sampler(renderPass2, "InSampler", this.halfA.getColorTextureView(), true);
            renderPass2.setUniform("EspBlur", this.horizontal);
        });
        pass(BLUR, this.halfA, true, renderPass3 -> {
            sampler(renderPass3, "InSampler", this.halfB.getColorTextureView(), true);
            renderPass3.setUniform("EspBlur", this.vertical);
        });
        pass(GLOW, renderTarget2, false, renderPass4 -> {
            sampler(renderPass4, "BloomSampler", this.halfA.getColorTextureView(), true);
            sampler(renderPass4, "MaskSampler", renderTarget.getColorTextureView(), false);
            renderPass4.setUniform("EspOuterGlow", this.glow);
        });
    }

    void bloomLines(RenderTarget renderTarget, RenderTarget renderTarget2, float var3, float var4) {
        int var5 = Math.max(1, renderTarget2.width / 2);
        int var6 = Math.max(1, renderTarget2.height / 2);
        if (this.halfA == null || this.halfA.width != var5 || this.halfA.height != var6) {
            this.release();
            this.halfA = new TextureTarget("target line blur A", var5, var6, GpuFormat.RGBA8_UNORM, null);
            this.halfB = new TextureTarget("target line blur B", var5, var6, GpuFormat.RGBA8_UNORM, null);
        }
        if (this.lineHorizontal == null) {
            this.lineHorizontal = PostProcessing.createUniforms("Target line H", 16);
            this.lineVertical = PostProcessing.createUniforms("Target line V", 16);
            this.lineComposite = PostProcessing.createUniforms("Target line composite", 16);
        }
        PostProcessing.writeUniforms(this.lineHorizontal, 16, std140Builder -> std140Builder.putVec4(var3, 0.0F, 0.0F, 0.0F));
        PostProcessing.writeUniforms(this.lineVertical, 16, std140Builder2 -> std140Builder2.putVec4(-var3, 0.0F, 0.0F, 0.0F));
        PostProcessing.writeUniforms(this.lineComposite, 16, std140Builder3 -> std140Builder3.putVec4(var4, 0.0F, 0.0F, 0.0F));
        pass(LINE_BLUR, this.halfB, true, renderPass -> {
            sampler(renderPass, "Sampler0", renderTarget.getColorTextureView(), true);
            renderPass.setUniform("LightningBlur", this.lineHorizontal);
        });
        pass(LINE_BLUR, this.halfA, true, renderPass2 -> {
            sampler(renderPass2, "Sampler0", this.halfB.getColorTextureView(), true);
            renderPass2.setUniform("LightningBlur", this.lineVertical);
        });
        pass(LINE_COMPOSITE, renderTarget2, false, renderPass3 -> {
            sampler(renderPass3, "Sampler0", this.halfA.getColorTextureView(), true);
            renderPass3.setUniform("LightningComposite", this.lineComposite);
        });
    }
}
