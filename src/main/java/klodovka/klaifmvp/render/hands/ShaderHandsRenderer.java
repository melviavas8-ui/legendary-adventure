package klodovka.klaifmvp.render.hands;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Builder;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.Optional;
import java.util.OptionalDouble;
import klodovka.klaifmvp.module.impl.visual.ShaderHandsModule;
import klodovka.klaifmvp.render.RenderPipelineRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import org.lwjgl.system.MemoryStack;

public final class ShaderHandsRenderer implements AutoCloseable {

    private TextureTarget distanceA;

    private GpuBuffer uniform;

    private static final RenderPipeline GLOW_SEED = glowPipeline("shader_hands_seed", 0, GpuFormat.RG32_FLOAT, true);

    private long frames;

    private TextureTarget glassBlurB;

    private float uploadedBlurStrength;

    private long glassFrames;

    private TextureTarget worldScene;

    private TextureTarget singleHandDepth;

    private static final RenderPipeline GLOW = glowPipeline("shader_hands_glow", 0, null, true);

    private TextureTarget tileBand;

    private TextureTarget tiles;

    private static final RenderPipeline GLASS = glowPipeline("shader_hands_glass", 0);

    private static final RenderPipeline TILES = glowPipeline("shader_hands_tiles", 0, GpuFormat.R8_UNORM, false);

    private TextureTarget glassBlurA;

    private TextureTarget scene;

    private GpuBuffer glassBlurData;

    private boolean worldReady;

    private static final RenderPipeline TILE_BAND = tileBandPipeline();

    private static final RenderPipeline GLASS_BLUR_X = blurPipeline(true);

    private final HandHistoryBuffer trail = new HandHistoryBuffer();

    private ShaderHandsModule feature;

    private TextureTarget distanceB;

    private static final RenderPipeline GLASS_BLUR_Y = blurPipeline(false);

    private static final RenderPipeline[] DISTANCE = new RenderPipeline[] { distancePipeline(16), distancePipeline(8), distancePipeline(4), distancePipeline(2), distancePipeline(1) };

    private long glassBlurFrames;

    private TextureTarget glassScene;

    private static final RenderPipeline HAND_DEPTH = RenderPipelineRegistry.register(RenderPipeline.builder()
        .withLocation(id("pipeline/electric_hand_depth"))
        .withVertexShader(id("post/fullscreen"))
        .withFragmentShader(id("post/electric_hand_depth"))
        .withBindGroupLayout(BindGroupLayout.builder()
        .withUniform("MaskData", UniformType.UNIFORM_BUFFER)
        .build())
        .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .withColorTargetState(new ColorTargetState(Optional.empty(), GpuFormat.R32_FLOAT, 15))
        .build());

    private long worldCaptures;

    private GpuBuffer maskData;

    private boolean eligible() {
        Minecraft client = Minecraft.getInstance();
        return this.feature != null && 
            this.feature.isEnabled() && 
            this.feature.hasElectric() && 
            client.player != null && 
            client.level != null && 
            !client.gameRenderer.gameRenderState().guiRenderState.isHudHidden && 
            client.options.getCameraType()
            .isFirstPerson() && 
            !client.player.isSpectator() && 
            !client.player.isSleeping();
    }

    public void begin(ShaderHandsModule feature) {
        this.feature = feature;
        this.worldReady = false;
        if (this.eligible() && feature.hasGlass()) {
            if (!feature.electricGlassBlur()) {
                this.releaseGlassBlur();
            }
            RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
            this.ensureScene(renderTarget);
            if (this.worldScene == null) {
                this.worldScene = new TextureTarget(
                    "LUMI world behind glass hands", 
                    renderTarget.width, 
                    renderTarget.height, 
                    renderTarget.getColorTexture()
                    .getFormat(), 
                    null);
                this.glassScene = new TextureTarget(
                    "LUMI glass hands composite", 
                    renderTarget.width, 
                    renderTarget.height, 
                    renderTarget.getColorTexture()
                    .getFormat(), 
                    null);
            }
            this.worldScene.copyColorFrom(renderTarget);
            this.worldReady = true;
            this.worldCaptures++;
        } else {
            this.releaseGlass();
        }
    }

    private void releaseGlass() {
        this.releaseGlassBlur();
        if (this.worldScene != null) {
            this.worldScene.deklaifmvpBuffers();
        }
        if (this.glassScene != null) {
            this.glassScene.deklaifmvpBuffers();
        }
        this.worldScene = this.glassScene = null;
        this.worldReady = false;
    }

    public ShaderHandsRenderer() {
        this.uploadedBlurStrength = Float.NaN;
    }

    private static RenderPipeline blurPipeline(boolean var0) {
        Builder builder = RenderPipeline.builder()
            .withLocation(id("pipeline/hands_glass_blur_" + (var0 ? "x" : "y")))
            .withVertexShader(id("post/fullscreen"))
            .withFragmentShader(id("post/shader_hands_glass_blur"))
            .withBindGroupLayout(BindGroupLayout.builder()
            .withUniform("GlassBlurData", UniformType.UNIFORM_BUFFER)
            .build())
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(false)
            .withColorTargetState(ColorTargetState.DEFAULT);
        if (var0) {
            builder.withShaderDefine("HORIZONTAL");
        }
        return RenderPipelineRegistry.register(builder.build());
    }

    public void render(ShaderHandsModule feature, GpuTextureView gpuTextureView) {
        this.feature = feature;
        Minecraft client = Minecraft.getInstance();
        ShaderHandsModule shaderHandsModule = feature;
        if (!this.eligible()) {
            this.worldReady = false;
            this.trail.close();
        } else {
            RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
            if (gpuTextureView != null) {
                this.ensureScene(renderTarget);
                if (!feature.electricTrail.getValue()) {
                    this.trail.close();
                }
                boolean var6 = feature.hasGlass() && this.worldReady && this.worldScene != null;
                this.worldReady = false;
                if (this.uniform == null) {
                    this.uniform = RenderSystem.getDevice().createBuffer(() -> "LUMI hands material", 136, 48L);
                }
                int var7 = feature.resolvedColor();
                MemoryStack memoryStack = MemoryStack.stackPush();
                try {
                    Std140Builder std140Builder = Std140Builder.onStack(memoryStack, 48)
                        .putVec4((float) (System.nanoTime() / 1.0E9 % 3600.0), shaderHandsModule.electricSpeed.getValue()
                        .floatValue(), shaderHandsModule.electricStrength.getValue()
                        .floatValue(), 4.0F)
                        .putVec4((var7 >> 16 & 0xFF) / 255.0F, (var7 >> 8 & 0xFF) / 255.0F, (var7 & 0xFF) / 255.0F, shaderHandsModule.glowStrength.getValue()
                        .floatValue())
                        .putVec4(renderTarget.width, renderTarget.height, shaderHandsModule.electricRadius(), var6 ? shaderHandsModule.fillOpacity.getValue()
                        .floatValue() : 0.0F);
                    RenderSystem.getDevice().createCommandEncoder().writeToBuffer(this.uniform.slice(), std140Builder.get());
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
                this.scene.copyColorFrom(renderTarget);
                if (!feature.bothHands.getValue()) {
                    gpuTextureView = this.selectedHandDepth(renderTarget, gpuTextureView);
                }
                GpuTextureView colorTextureView = this.scene.getColorTextureView();
                if (var6) {
                    GpuTextureView colorTextureView2 = this.worldScene.getColorTextureView();
                    if (feature.electricGlassBlur()) {
                        colorTextureView2 = this.blurGlass(renderTarget, feature.glassBlur.getValue().floatValue());
                    }
                    this.glowPass(GLASS, this.glassScene, colorTextureView, gpuTextureView, colorTextureView2);
                    colorTextureView = this.glassScene.getColorTextureView();
                    this.glassFrames++;
                }
                this.renderGlow(renderTarget, colorTextureView, gpuTextureView);
                if (feature.electricTrail.getValue()) {
                    this.trail.render(feature, renderTarget, gpuTextureView);
                }
                this.frames++;
            }
        }
    }

    private void glowPass(
        RenderPipeline renderPipeline, 
        RenderTarget renderTarget, 
        GpuTextureView gpuTextureView, 
        GpuTextureView gpuTextureView2, 
        GpuTextureView gpuTextureView3) {
        try (RenderPass renderPass = RenderSystem.getDevice()
            .createCommandEncoder()
            .createRenderPass(
            () -> "LUMI hands glow", 
            renderTarget.getColorTextureView(), 
            Optional.empty(), 
            null, 
            OptionalDouble.empty())) {
            renderPass.setPipeline(RenderSystem.getCompiledPipeline(renderPipeline));
            renderPass.setUniform("HandsData", this.uniform.slice());
            GpuSampler clampToEdge = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
            renderPass.setUniform("Sampler0", gpuTextureView, clampToEdge);
            renderPass.setUniform("Sampler1", gpuTextureView2, clampToEdge);
            renderPass.setUniform("Sampler2", gpuTextureView3, renderPipeline == GLASS ? RenderSystem.getSamplerCache()
                .getClampToEdge(FilterMode.LINEAR) : clampToEdge);
            renderPass.draw(3, 1, 0, 0);
        }
    }

    private static RenderPipeline tileBandPipeline() {
        return RenderPipelineRegistry.register(RenderPipeline.builder()
            .withLocation(id("pipeline/hands_tile_band"))
            .withVertexShader(id("post/fullscreen"))
            .withFragmentShader(id("post/shader_hands_tiles"))
            .withBindGroupLayout(BindGroupLayout.builder()
            .withUniform("HandsData", UniformType.UNIFORM_BUFFER)
            .build())
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER1_SAMPLER2)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(false)
            .withColorTargetState(new ColorTargetState(Optional.empty(), GpuFormat.R8_UNORM, 15))
            .withShaderDefine("EXPAND_TILES")
            .build());
    }

    public long trailFrames() {
        return this.trail.frames();
    }

    public long frames() {
        return this.frames;
    }

    public long glassBlurFrames() {
        return this.glassBlurFrames;
    }

    private static RenderPipeline glowPipeline(String var0, int var1) {
        return glowPipeline(var0, var1, var0.equals("chams_distance") ? GpuFormat.RGBA32_FLOAT : null, false);
    }

    private void releaseGlassBlur() {
        if (this.glassBlurA != null) {
            this.glassBlurA.deklaifmvpBuffers();
        }
        if (this.glassBlurB != null) {
            this.glassBlurB.deklaifmvpBuffers();
        }
        if (this.glassBlurData != null) {
            this.glassBlurData.close();
        }
        this.glassBlurA = this.glassBlurB = null;
        this.glassBlurData = null;
        this.uploadedBlurStrength = Float.NaN;
    }

    public long glassFrames() {
        return this.glassFrames;
    }

    @Override
    public void close() {
        if (this.singleHandDepth != null) {
            this.singleHandDepth.deklaifmvpBuffers();
        }
        if (this.maskData != null) {
            this.maskData.close();
        }
        this.singleHandDepth = null;
        this.maskData = null;
        this.trail.close();
        this.releaseGlass();
        if (this.scene != null) {
            this.scene.deklaifmvpBuffers();
        }
        if (this.uniform != null) {
            this.uniform.close();
        }
        if (this.distanceA != null) {
            this.distanceA.deklaifmvpBuffers();
        }
        if (this.distanceB != null) {
            this.distanceB.deklaifmvpBuffers();
        }
        if (this.tiles != null) {
            this.tiles.deklaifmvpBuffers();
        }
        if (this.tileBand != null) {
            this.tileBand.deklaifmvpBuffers();
        }
        this.tiles = this.tileBand = null;
        this.scene = this.distanceA = this.distanceB = null;
        this.uniform = null;
    }

    private static RenderPipeline distancePipeline(int var0) {
        return glowPipeline("shader_hands_distance", var0, GpuFormat.RG32_FLOAT, true);
    }

    private static RenderPipeline glowPipeline(String var0, int var1, GpuFormat gpuFormat, boolean var3) {
        Builder builder = RenderPipeline.builder()
            .withLocation(id("pipeline/hands_" + var0 + "_" + var1))
            .withVertexShader(id("post/fullscreen"))
            .withFragmentShader(id("post/" + var0))
            .withBindGroupLayout(BindGroupLayout.builder()
            .withUniform("HandsData", UniformType.UNIFORM_BUFFER)
            .build())
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER1_SAMPLER2)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(false)
            .withColorTargetState(gpuFormat == null ? ColorTargetState.DEFAULT : new ColorTargetState(Optional.empty(), gpuFormat, 15));
        if (var3) {
            builder.withShaderDefine("PACKED_DISTANCE").withLocation(id("pipeline/hands_" + var0 + "_packed_" + var1));
        }
        if (var1 > 0) {
            builder.withShaderDefine("JUMP", var1);
        }
        return RenderPipelineRegistry.register(builder.build());
    }

    private void blurPass(RenderPipeline renderPipeline, GpuTextureView gpuTextureView, TextureTarget textureTarget) {
        try (RenderPass renderPass = RenderSystem.getDevice()
            .createCommandEncoder()
            .createRenderPass(
            () -> "LUMI frosted glass", 
            textureTarget.getColorTextureView(), 
            Optional.empty(), 
            null, 
            OptionalDouble.empty())) {
            renderPass.setPipeline(RenderSystem.getCompiledPipeline(renderPipeline));
            renderPass.setUniform("GlassBlurData", this.glassBlurData.slice());
            renderPass.setUniform("Sampler0", gpuTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            renderPass.draw(3, 1, 0, 0);
        }
    }

    private GpuTextureView blurGlass(RenderTarget renderTarget, float uploadedBlurStrength) {
        if (this.glassBlurA == null) {
            int var3 = Math.max(1, (renderTarget.width + 1) / 2);
            int var4 = Math.max(1, (renderTarget.height + 1) / 2);
            this.glassBlurA = new TextureTarget("LUMI frosted glass X", var3, var4, renderTarget.getColorTexture().getFormat(), null);
            this.glassBlurB = new TextureTarget("LUMI frosted glass Y", var3, var4, renderTarget.getColorTexture().getFormat(), null);
            this.glassBlurData = RenderSystem.getDevice().createBuffer(() -> "LUMI glass blur strength", 136, 16L);
        }
        if (uploadedBlurStrength != this.uploadedBlurStrength) {
            MemoryStack memoryStack = MemoryStack.stackPush();
            try {
                Std140Builder std140Builder = Std140Builder.onStack(memoryStack, 16)
                    .putVec4(renderTarget.width, renderTarget.height, uploadedBlurStrength / 2.5F, 0.0F);
                RenderSystem.getDevice().createCommandEncoder().writeToBuffer(this.glassBlurData.slice(), std140Builder.get());
                this.uploadedBlurStrength = uploadedBlurStrength;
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
        this.blurPass(GLASS_BLUR_X, this.worldScene.getColorTextureView(), this.glassBlurA);
        this.blurPass(GLASS_BLUR_Y, this.glassBlurA.getColorTextureView(), this.glassBlurB);
        this.glassBlurFrames++;
        return this.glassBlurB.getColorTextureView();
    }

    private void ensureScene(RenderTarget renderTarget) {
        if (this.scene == null || 
            this.scene.width != renderTarget.width || 
            this.scene.height != renderTarget.height || 
            this.scene.getColorTexture()
            .getFormat() != renderTarget.getColorTexture()
            .getFormat()) {
            this.close();
            this.scene = new TextureTarget(
                "LUMI hands scene", 
                renderTarget.width, 
                renderTarget.height, 
                renderTarget.getColorTexture()
                .getFormat(), 
                null);
        }
    }

    private GpuTextureView selectedHandDepth(RenderTarget renderTarget, GpuTextureView gpuTextureView) {
        if (this.singleHandDepth == null) {
            this.singleHandDepth = new TextureTarget(
                "Electric selected hand", 
                renderTarget.width, 
                renderTarget.height, 
                GpuFormat.R32_FLOAT, 
                null);
            this.maskData = RenderSystem.getDevice().createBuffer(() -> "Electric hand selection", 136, 16L);
        }
        MemoryStack memoryStack = MemoryStack.stackPush();
        try {
            float var4 = Minecraft.getInstance().player.getMainArm() == HumanoidArm.RIGHT ? 1.0F : 0.0F;
            RenderSystem.getDevice()
                .createCommandEncoder()
                .writeToBuffer(this.maskData.slice(), Std140Builder.onStack(memoryStack, 16)
                .putVec4(renderTarget.width, var4, 0.0F, 0.0F)
                .get());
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
        try (RenderPass renderPass = RenderSystem.getDevice()
            .createCommandEncoder()
            .createRenderPass(() -> "Electric hand selection", this.singleHandDepth.getColorTextureView(), Optional.empty())) {
            renderPass.setPipeline(RenderSystem.getCompiledPipeline(HAND_DEPTH));
            renderPass.setUniform("MaskData", this.maskData.slice());
            renderPass.setUniform("Sampler0", gpuTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            renderPass.draw(3, 1, 0, 0);
        }
        return this.singleHandDepth.getColorTextureView();
    }

    public long worldCaptures() {
        return this.worldCaptures;
    }

    private void renderGlow(RenderTarget renderTarget, GpuTextureView gpuTextureView, GpuTextureView gpuTextureView2) {
        if (this.feature.glowStrength.getValue().floatValue() <= 0.0F) {
            this.glowPass(GLOW, renderTarget, gpuTextureView, gpuTextureView2, gpuTextureView2);
        } else {
            if (this.distanceA == null) {
                this.distanceA = new TextureTarget(
                    "LUMI hands distance A", 
                    renderTarget.width, 
                    renderTarget.height, 
                    GpuFormat.RG32_FLOAT, 
                    null);
                this.distanceB = new TextureTarget(
                    "LUMI hands distance B", 
                    renderTarget.width, 
                    renderTarget.height, 
                    GpuFormat.RG32_FLOAT, 
                    null);
                int var4 = (renderTarget.width + 15) / 16;
                int var5 = (renderTarget.height + 15) / 16;
                this.tiles = new TextureTarget("LUMI hands contour tiles", var4, var5, GpuFormat.R8_UNORM, null);
                this.tileBand = new TextureTarget("LUMI hands contour band", var4, var5, GpuFormat.R8_UNORM, null);
            }
            TextureTarget textureTarget = this.distanceA;
            TextureTarget textureTarget2 = this.distanceB;
            this.glowPass(GLOW_SEED, textureTarget, gpuTextureView2, gpuTextureView2, gpuTextureView2);
            this.glowPass(TILES, this.tiles, textureTarget.getColorTextureView(), gpuTextureView2, gpuTextureView2);
            this.glowPass(TILE_BAND, this.tileBand, this.tiles.getColorTextureView(), gpuTextureView2, gpuTextureView2);
            for (RenderPipeline renderPipeline : DISTANCE) {
                this.glowPass(
                    renderPipeline, 
                    textureTarget2, 
                    textureTarget.getColorTextureView(), 
                    this.tileBand.getColorTextureView(), 
                    gpuTextureView2);
                TextureTarget textureTarget3 = textureTarget;
                textureTarget = textureTarget2;
                textureTarget2 = textureTarget3;
            }
            this.glowPass(GLOW, renderTarget, gpuTextureView, gpuTextureView2, textureTarget.getColorTextureView());
        }
    }

    private static Identifier id(String var0) {
        return Identifier.fromNamespaceAndPath("daamky", var0);
    }
}
