package klodovka.klaifmvp.render.chams;

import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.function.Consumer;
import klodovka.klaifmvp.module.impl.visual.ChamsModule;
import klodovka.klaifmvp.render.HurtFlashColors;
import klodovka.klaifmvp.render.ResizableRenderTarget;
import klodovka.klaifmvp.render.chams.EntityMaskRenderer.MaskFrame;
import klodovka.klaifmvp.render.post.KawaseBlur;
import klodovka.klaifmvp.render.post.PostProcessing;
import klodovka.klaifmvp.render.post.WorldPipelines;
import klodovka.klaifmvp.util.Colors;

public final class ChamsComposite {

    private static final float HIT_GLOW_MIN_BOOST = 0.6F;

    private final GpuBuffer styleUniforms;

    private static final float HIT_FILL_ALPHA = 0.55F;

    private final GpuBuffer hitGlowUniforms;

    private final KawaseBlur maskBlur;

    private int[] clip;

    private static final int STYLE_SIZE = new Std140SizeCalculator().putVec4().putVec4().get();

    private final KawaseBlur sceneBlur;

    private final ResizableRenderTarget sceneCopy;

    private final GpuBuffer hitFillUniforms;

    private static final int MAX_MIPS = 3;

    private void stylePass(
        String var1, 
        RenderPipeline renderPipeline, 
        RenderTarget renderTarget, 
        GpuBuffer buffer, 
        Consumer<RenderPass> consumer) {
        int[] values = this.clip;
        PostProcessing.pass(var1, renderPipeline, renderTarget, renderPass -> {
            if (values != null) {
                renderPass.enableScissor(values[0], values[1], values[2], values[3]);
            }
            renderPass.setUniform("ChamsStyle", buffer);
            consumer.accept(renderPass);
        });
    }

    private void writeStyle(ChamsModule chamsModule, float var2) {
        boolean var3 = chamsModule.hitGlass.getValue();
        int var4 = var3 ? chamsModule.resolvedColor() : HurtFlashColors.blend(chamsModule.resolvedColor(), var2, 1.0F);
        this.writeUniforms(
            this.styleUniforms, 
            chamsModule, 
            var4, 
            chamsModule.opacity.getValue()
            .floatValue(), 
            chamsModule.glowStrength.getValue()
            .floatValue());
    }

    private void writeUniforms(GpuBuffer buffer, ChamsModule chamsModule, int var3, float var4, float var5) {
        PostProcessing.writeUniforms(buffer, STYLE_SIZE, std140Builder -> std140Builder.putVec4(Colors.red(var3) / 255.0F, Colors.green(var3) / 255.0F, Colors.blue(var3) / 255.0F, var4)
            .putVec4(PostProcessing.shaderTime() * chamsModule.shaderSpeed.getValue()
            .floatValue(), chamsModule.mirror.getValue() ? 1.0F : 0.0F, chamsModule.outlineThickness.getValue()
            .floatValue(), var5));
    }

    static RenderPipeline fillPipeline(ChamsModule chamsModule) {
        if (chamsModule.shader.is("Solo")) {
            return WorldPipelines.CHAMS_SOLID;
        } else if (chamsModule.shader.is("Nebula")) {
            return WorldPipelines.CHAMS_NEBULA;
        } else if (chamsModule.shader.is("Hologram")) {
            return WorldPipelines.CHAMS_HOLOGRAM;
        } else {
            return chamsModule.shader.is("Magma") ? WorldPipelines.CHAMS_MAGMA : WorldPipelines.CHAMS_PLASMA;
        }
    }

    public void release() {
        this.maskBlur.release();
        this.sceneBlur.release();
        this.sceneCopy.release();
        this.styleUniforms.close();
        this.hitFillUniforms.close();
        this.hitGlowUniforms.close();
    }

    private void writeHitStyles(ChamsModule chamsModule, float var2) {
        int var3 = chamsModule.resolvedColor();
        int var4 = Colors.lerp(var3, -1, 0.35F * var2);
        this.writeUniforms(this.hitFillUniforms, chamsModule, var4, 0.55F * var2, chamsModule.glowStrength.getValue().floatValue());
        float var5 = chamsModule.hasGlow() ? chamsModule.glowStrength.getValue().floatValue() : 0.0F;
        float var6 = Math.max(0.6F, chamsModule.glowStrength.getValue().floatValue() * 1.5F);
        this.writeUniforms(
            this.hitGlowUniforms, 
            chamsModule, 
            var4, 
            chamsModule.hasGlow() ? chamsModule.opacity.getValue()
            .floatValue() : 1.0F, 
            var5 + var6 * var2);
    }

    public void render(MaskFrame maskFrame, ChamsModule chamsModule) {
        RenderTarget renderTarget = maskFrame.mask();
        RenderTarget renderTarget2 = maskFrame.output();
        if (renderTarget != null && 
            renderTarget2 != null && 
            renderTarget.getColorTextureView() != null && 
            renderTarget2.getColorTextureView() != null) {
            int var5 = renderTarget2.width;
            int var6 = renderTarget2.height;
            float var7 = chamsModule.hitGlass.getValue() ? Math.clamp(maskFrame.hurtFactor(), 0.0F, 1.0F) : 0.0F;
            boolean var8 = var7 > 0.001F;
            this.writeStyle(chamsModule, maskFrame.hurtFactor());
            if (var8) {
                this.writeHitStyles(chamsModule, var7);
            }
            GpuSampler gpuSampler = PostProcessing.linearSampler();
            float var10 = Math.max(1.0F, chamsModule.glowRadius.getValue().floatValue() * 2.0F);
            this.clip = clipRect(maskFrame.bounds(), var5, var6, var10, chamsModule.outlineThickness.getValue().floatValue());
            if (this.clip == null || this.clip[2] > 0 && this.clip[3] > 0) {
                GpuTextureView gpuTextureView = null;
                if (chamsModule.usesInternal() || chamsModule.hasGlow() || var8) {
                    gpuTextureView = this.maskBlur.run(
                        renderTarget.getColorTextureView(), 
                        var5, 
                        var6, 
                        Math.clamp((long) ((int) Math.ceil(var10 / 2.0F)), 1, 3), 
                        Math.clamp(var10, 0.5F, 4.0F), 
                        gpuSampler);
                }
                if (chamsModule.hasGlass()) {
                    TextureTarget textureTarget = this.sceneCopy.ensure(var5, var6);
                    RenderSystem.getDevice()
                        .createCommandEncoder()
                        .copyTextureToTexture(
                        renderTarget2.getColorTexture(), 
                        textureTarget.getColorTexture(), 
                        0, 
                        0, 
                        0, 
                        0, 
                        0, 
                        var5, 
                        var6);
                    GpuTextureView colorTextureView = textureTarget.getColorTextureView();
                    if (chamsModule.glassBlur.getValue() > 0.001) {
                        float var14 = chamsModule.glassBlur.getValue().floatValue() / 8.0F;
                        colorTextureView = this.sceneBlur.run(
                            colorTextureView, 
                            var5, 
                            var6, 
                            Math.clamp((long) ((int) Math.ceil(var14 / 2.0F)), 1, 3), 
                            Math.clamp(var14, 0.5F, 4.0F), 
                            gpuSampler);
                    }
                    GpuTextureView gpuTextureView2 = colorTextureView;
                    this.stylePass("Daamky Chams Glass", WorldPipelines.CHAMS_GLASS, renderTarget2, this.styleUniforms, renderPass -> {
                        renderPass.setUniform("SceneSampler", gpuTextureView2, gpuSampler);
                        renderPass.setUniform("MaskSampler", renderTarget.getColorTextureView(), gpuSampler);
                    });
                }
                if (chamsModule.hasSolid()) {
                    this.stylePass(
                        "Daamky Chams Solid", 
                        WorldPipelines.CHAMS_SOLID, 
                        renderTarget2, 
                        this.styleUniforms, 
                        renderPass2 -> renderPass2.setUniform("MaskSampler", renderTarget.getColorTextureView(), gpuSampler));
                }
                if (chamsModule.hasShaderFill()) {
                    this.stylePass(
                        "Daamky Chams Shader Fill", 
                        fillPipeline(chamsModule), 
                        renderTarget2, 
                        this.styleUniforms, 
                        renderPass3 -> renderPass3.setUniform("MaskSampler", renderTarget.getColorTextureView(), gpuSampler));
                }
                if (chamsModule.usesInternal() && gpuTextureView != null) {
                    GpuTextureView gpuTextureView3 = gpuTextureView;
                    this.stylePass(
                        "Daamky Chams Internal", 
                        WorldPipelines.CHAMS_INTERNAL, 
                        renderTarget2, 
                        this.styleUniforms, 
                        renderPass4 -> {
                        renderPass4.setUniform("BlurredSampler", gpuTextureView3, gpuSampler);
                        renderPass4.setUniform("MaskSampler", renderTarget.getColorTextureView(), gpuSampler);
                    });
                }
                if (var8) {
                    this.stylePass(
                        "Daamky Chams Hit Fill", 
                        WorldPipelines.CHAMS_SOLID, 
                        renderTarget2, 
                        this.hitFillUniforms, 
                        renderPass5 -> renderPass5.setUniform("MaskSampler", renderTarget.getColorTextureView(), gpuSampler));
                }
                if (chamsModule.hasOutline()) {
                    this.stylePass(
                        "Daamky Chams Outline", 
                        WorldPipelines.CHAMS_OUTLINE, 
                        renderTarget2, 
                        this.styleUniforms, 
                        renderPass6 -> renderPass6.setUniform("MaskSampler", renderTarget.getColorTextureView(), gpuSampler));
                }
                if ((chamsModule.hasGlow() || var8) && gpuTextureView != null) {
                    GpuTextureView gpuTextureView4 = gpuTextureView;
                    this.stylePass(
                        "Daamky Chams Glow", 
                        chamsModule.additiveBlending.getValue() ? WorldPipelines.CHAMS_GLOW_ADDITIVE : WorldPipelines.CHAMS_GLOW, 
                        renderTarget2, 
                        var8 ? this.hitGlowUniforms : this.styleUniforms, 
                        renderPass7 -> {
                        renderPass7.setUniform("BlurredSampler", gpuTextureView4, gpuSampler);
                        renderPass7.setUniform("MaskSampler", renderTarget.getColorTextureView(), gpuSampler);
                    });
                }
            }
        }
    }

    public ChamsComposite() {
        this.styleUniforms = PostProcessing.createUniforms("Daamky Chams Style UBO", STYLE_SIZE);
        this.hitFillUniforms = PostProcessing.createUniforms("Daamky Chams Hit Fill UBO", STYLE_SIZE);
        this.hitGlowUniforms = PostProcessing.createUniforms("Daamky Chams Hit Glow UBO", STYLE_SIZE);
        this.maskBlur = new KawaseBlur("daamky-chams-mask");
        this.sceneBlur = new KawaseBlur("daamky-chams-scene");
        this.sceneCopy = new ResizableRenderTarget("daamky-chams-scene-copy", WorldPipelines.EFFECT_FORMAT, false);
    }

    private static int[] clipRect(int[] values, int var1, int var2, float var3, float var4) {
        if (values == null) {
            return null;
        } else {
            int var5 = Math.clamp((long) ((int) Math.ceil(var3 / 2.0F)), 1, 3);
            float var6 = Math.clamp(var3, 0.5F, 4.0F);
            int var7 = (int) Math.ceil((var6 + 1.5F) * (1 << var5 + 1) * 2.0F + var4 * 4.0F) + 16;
            int var8 = Math.max(0, values[0] - var7);
            int var9 = Math.max(0, values[1] - var7);
            int var10 = Math.min(var1, values[0] + values[2] + var7);
            int var11 = Math.min(var2, values[1] + values[3] + var7);
            return new int[] { var8, var9, Math.max(0, var10 - var8), Math.max(0, var11 - var9) };
        }
    }
}
