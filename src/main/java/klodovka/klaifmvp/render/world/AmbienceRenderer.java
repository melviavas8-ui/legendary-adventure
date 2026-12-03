package klodovka.klaifmvp.render.world;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.util.Optional;
import klodovka.klaifmvp.module.impl.visual.AmbienceModule;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.render.post.PostProcessing;
import klodovka.klaifmvp.render.post.WorldPipelines;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.lwjgl.system.MemoryStack;

public final class AmbienceRenderer {

    private GpuBuffer uniforms;

    private TextureTarget blur;

    private ClientLevel heightLevel;

    private final Matrix4f invVp;

    private ImportedSkyRenderer importedSky;

    private static final long HEIGHT_DIRTY_MIN_INTERVAL_NS = 100000000L;

    private GpuBuffer snowUniforms;

    private int heightOriginZ;

    private GpuBuffer vertical;

    private long heightUpdated;

    private int heightOriginX;

    private Boolean zZeroToOne;

    private static final int SIZE = new Std140SizeCalculator().putMat4f()
        .putMat4f()
        .putVec4()
        .putVec4()
        .putVec4()
        .putVec4()
        .putVec4()
        .putVec4()
        .putVec4()
        .putVec4()
        .putVec4()
        .putVec4()
        .putVec4()
        .putVec4()
        .get();

    private TextureTarget scene;

    public static final RenderPipeline PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/world/ambience"))
        .withVertexShader(Identifier.parse("daamky:post/blurs/kawase_common"))
        .withFragmentShader(Identifier.parse("daamky:post/ambience"))
        .withBindGroupLayout(BindGroupLayout.builder()
        .withUniform("SceneSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("DepthSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("HeightSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("ImportedSkySampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("AmbienceUniforms", UniformType.UNIFORM_BUFFER)
        .build())
        .withColorTargetState(new ColorTargetState(Optional.empty(), ColorTargetState.DEFAULT.format(), 7))
        .withDepthStencilState(Optional.empty())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    private TextureTarget atmosphere;

    private GpuSampler nearestSampler;

    private final MutableBlockPos heightPos = new MutableBlockPos();

    private long heightRevision = -1L;

    public static final RenderPipeline BLUR = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/world/ambience_blur"))
        .withVertexShader(Identifier.parse("daamky:post/blurs/kawase_common"))
        .withFragmentShader(Identifier.parse("daamky:post/ambience_blur"))
        .withBindGroupLayout(BindGroupLayout.builder()
        .withUniform("SceneSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("DepthSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("AmbienceUniforms", UniformType.UNIFORM_BUFFER)
        .withUniform("BlurDirection", UniformType.UNIFORM_BUFFER)
        .build())
        .withColorTargetState(new ColorTargetState(Optional.empty(), ColorTargetState.DEFAULT.format(), 7))
        .withDepthStencilState(Optional.empty())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    private static volatile long terrainRevision;

    private static final int HEIGHT_SIZE = 128;

    public static final RenderPipeline SNOW = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/world/ambience_snow"))
        .withVertexShader(Identifier.parse("daamky:post/blurs/kawase_common"))
        .withFragmentShader(Identifier.parse("daamky:post/ambience_snow"))
        .withBindGroupLayout(BindGroupLayout.builder()
        .withUniform("DepthSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("HeightSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("SnowUniforms", UniformType.UNIFORM_BUFFER)
        .withUniform("AmbienceUniforms", UniformType.UNIFORM_BUFFER)
        .build())
        .withColorTargetState(new ColorTargetState(Optional.of(BlendFunction.TRANSLUCENT), ColorTargetState.DEFAULT.format(), 7))
        .withDepthStencilState(Optional.empty())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    private DynamicTexture heightTexture;

    private static volatile int coveredMinX = Integer.MIN_VALUE;

    private GpuBuffer horizontal;

    private boolean heightWinter;

    private static volatile int coveredMinZ = Integer.MIN_VALUE;

    private static volatile int coveredMaxX = Integer.MAX_VALUE;

    private long snowStarted;

    private GpuSampler linearSampler;

    private NativeImage heightImage;

    private final Matrix4f vp = new Matrix4f();

    private static volatile int coveredMaxZ = Integer.MAX_VALUE;

    private static final long HEIGHT_FALLBACK_REFRESH_NS = 1000000000L;

    private void blurPass(RenderTarget renderTarget, RenderTarget renderTarget2, GpuTextureView gpuTextureView, GpuBuffer buffer) {
        try (RenderPass renderPass = RenderSystem.getDevice()
            .createCommandEncoder()
            .createRenderPass(() -> "Ambience fog blur", renderTarget2.getColorTextureView(), Optional.empty())) {
            renderPass.setPipeline(RenderSystem.getCompiledPipeline(BLUR));
            renderPass.setUniform("AmbienceUniforms", this.uniforms);
            renderPass.setUniform("BlurDirection", buffer);
            renderPass.setUniform("SceneSampler", renderTarget.getColorTextureView(), this.linearSampler());
            renderPass.setUniform("DepthSampler", gpuTextureView, this.nearestSampler());
            renderPass.setVertexBuffer(0, FullscreenQuad.buffer().slice());
            renderPass.draw(FullscreenQuad.vertexCount(), 1, 0, 0);
        }
    }

    public static void markHeightmapDirty() {
        terrainRevision++;
    }

    private static TextureTarget ensureTarget(TextureTarget textureTarget, String var1, RenderTarget renderTarget) {
        if (textureTarget != null && textureTarget.width == renderTarget.width && textureTarget.height == renderTarget.height) {
            return textureTarget;
        } else {
            if (textureTarget != null) {
                textureTarget.deklaifmvpBuffers();
            }
            return new TextureTarget(var1, renderTarget.width, renderTarget.height, WorldPipelines.EFFECT_FORMAT, null);
        }
    }

    public void render(AmbienceModule ambienceModule, CameraRenderState cameraRenderState) {
        Minecraft client = Minecraft.getInstance();
        RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
        Matrix4fc matrix = WorldProjection.levelProjection();
        if (renderTarget != null && 
            renderTarget.getDepthTextureView() != null && 
            matrix != null && 
            cameraRenderState != null && 
            cameraRenderState.initialized) {
            if (ambienceModule.usesAtmospherePass()) {
                GpuTextureView gpuTextureView = WorldEffectRegistry.worldDepth(renderTarget);
                if (client.gameRenderer.mainCamera().getFluidInCamera() == FogType.NONE) {
                    boolean heightWinter = ambienceModule.shaderMode.is("Зима");
                    boolean var8 = ambienceModule.sakuraSelected();
                    boolean var9 = heightWinter && ambienceModule.winterSnow.getValue();
                    boolean var10 = StormWeather.visible();
                    boolean var11 = StormWeather.needsPass();
                    float var12 = StormWeather.partialTick();
                    float var13 = StormWeather.presence(var12);
                    float var14 = StormWeather.rain(var12);
                    float var15 = StormWeather.wetness(var12);
                    float var16 = StormWeather.flash(var12);
                    if (var9) {
                        if (this.snowStarted == 0L) {
                            this.snowStarted = System.nanoTime();
                        }
                    } else {
                        this.snowStarted = 0L;
                    }
                    boolean var17 = heightWinter && ambienceModule.winterFrost.getValue();
                    this.updateHeightmap(
                        client.level, 
                        Mth.floor(cameraRenderState.pos.x()), 
                        Mth.floor(cameraRenderState.pos.z()), 
                        var9 || 
                        var17 || 
                        var11, 
                        heightWinter);
                    boolean var18 = ambienceModule.shaderFogBlur.getValue() && (ambienceModule.fog.getValue() || var10);
                    boolean var19 = ambienceModule.shaderMode.is("Отражения") && ambienceModule.reflections.getValue();
                    float var20 = var19 ? ambienceModule.reflectionStrength.getValue().floatValue() : var15 * 0.62F;
                    float var21 = var17 ? ambienceModule.winterFrostAmount.getValue().floatValue() : 0.0F;
                    int var22 = ambienceModule.skyModeIndex();
                    boolean var23 = var8 || var22 != 0 || var20 > 0.001F || var21 > 0.001F || var11;
                    float var24 = ambienceModule.effectiveFogBlur(var10);
                    float var25 = var24 * 4.0F * renderTarget.height / 1080.0F;
                    boolean var26 = var18 && var25 > 0.01F;
                    CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
                    RenderTarget renderTarget2 = renderTarget;
                    if (var23) {
                        if (var18) {
                            this.atmosphere = ensureTarget(this.atmosphere, "ambience-atmosphere", renderTarget);
                        } else {
                            this.scene = ensureTarget(this.scene, "ambience-scene", renderTarget);
                            commandEncoder.copyTextureToTexture(
                                renderTarget.getColorTexture(), 
                                this.scene.getColorTexture(), 
                                0, 
                                0, 
                                0, 
                                0, 
                                0, 
                                renderTarget.width, 
                                renderTarget.height);
                            renderTarget2 = this.scene;
                        }
                    } else if (var18 && !var26) {
                        this.scene = ensureTarget(this.scene, "ambience-scene", renderTarget);
                        commandEncoder.copyTextureToTexture(
                            renderTarget.getColorTexture(), 
                            this.scene.getColorTexture(), 
                            0, 
                            0, 
                            0, 
                            0, 
                            0, 
                            renderTarget.width, 
                            renderTarget.height);
                        renderTarget2 = this.scene;
                    }
                    if (this.uniforms == null) {
                        this.uniforms = RenderSystem.getDevice().createBuffer(() -> "Ambience uniforms", 136, SIZE);
                    }
                    if (var18 && this.vertical == null) {
                        this.vertical = this.directionBuffer(0.0F, 1.0F);
                    }
                    if (var26) {
                        this.blur = ensureTarget(this.blur, "ambience-blur", renderTarget);
                        if (this.horizontal == null) {
                            this.horizontal = this.directionBuffer(1.0F, 0.0F);
                        }
                    }
                    matrix.mul(cameraRenderState.viewRotationMatrix, this.vp);
                    this.vp.invert(this.invVp);
                    GpuTextureView textureView = this.heightTexture.getTextureView();
                    if (var22 >= 4 && !var8) {
                        if (this.importedSky == null) {
                            this.importedSky = new ImportedSkyRenderer();
                        }
                        textureView = this.importedSky.render(ambienceModule, this.invVp, renderTarget.width, renderTarget.height);
                    } else if (this.importedSky != null) {
                        this.importedSky.release();
                        this.importedSky = null;
                    }
                    int var30 = ambienceModule.skyColor.getValue();
                    int var31 = var10 ? -9936535 : ambienceModule.fogColor.getValue();
                    int var32 = ambienceModule.fogColorEnd.getValue();
                    if (var8 && !var10) {
                        var31 = -991513;
                        var32 = -4364;
                    }
                    float var33 = var9 ? ambienceModule.winterSnowDensity.getValue().floatValue() : 0.0F;
                    float var34 = heightWinter ? ambienceModule.winterSnowSpeed.getValue().floatValue() : 1.0F;
                    float var35 = heightWinter ? 1.0F : (var8 ? -1.0F : 0.0F);
                    float var36 = var9 ? 1.0F + (float) (System.nanoTime() - this.snowStarted) / 1.0E9F : 0.0F;
                    float var37 = ambienceModule.stormRainSlantX();
                    float var38 = ambienceModule.stormRainSlantZ();
                    float var39 = PostProcessing.shaderTime();
                    if (this.zZeroToOne == null) {
                        this.zZeroToOne = RenderSystem.getDevice().getDeviceInfo().isZZeroToOne();
                    }
                    MemoryStack memoryStack = MemoryStack.stackPush();
                    try {
                        ByteBuffer buffer = Std140Builder.onStack(memoryStack, SIZE)
                            .putMat4f(this.invVp)
                            .putMat4f(this.vp)
                            .putVec4(1.0F / renderTarget.width, 1.0F / renderTarget.height, var39, this.zZeroToOne ? 1.0F : 0.0F)
                            .putVec4(Colors.red(var30) / 255.0F, Colors.green(var30) / 255.0F, Colors.blue(var30) / 255.0F, var22)
                            .putVec4(Colors.red(var31) / 255.0F, Colors.green(var31) / 255.0F, Colors.blue(var31) / 255.0F, var18 ? (var10 ? 120.0F : ambienceModule.distance.getValue()
                            .floatValue()) : 0.0F)
                            .putVec4(var24, var20, ambienceModule.roughness.getValue()
                            .floatValue(), !var10 && 
                            !(var15 > 0.001F) ? (ambienceModule.surface.is("Мокрый пол") ? 0.04F : 0.65F) : 0.04F)
                            .putVec4(Colors.red(var32) / 255.0F, Colors.green(var32) / 255.0F, Colors.blue(var32) / 255.0F, !var10 && 
                            ambienceModule.fogGradient.getValue() ? (ambienceModule.fogGradientMode.is("По высоте") ? 1 : 2) : 0.0F)
                            .putVec4(var35, var21, var33, var34)
                            .putVec4((float) cameraRenderState.pos.x(), (float) cameraRenderState.pos.y(), (float) cameraRenderState.pos.z(), var36)
                            .putVec4(var13, var14, var15, var16)
                            .putVec4(StormWeather.boltX(), StormWeather.boltY(), StormWeather.boltZ(), StormWeather.boltSeed())
                            .putVec4(StormWeather.boltNormalX(), StormWeather.boltNormalZ(), StormWeather.boltAge(), ambienceModule.stormRainDensity())
                            .putVec4(this.heightOriginX, this.heightOriginZ, 128.0F, 2.0F / (matrix.m11() * renderTarget.height))
                            .putVec4(var37, var38, 0.0F, 0.0F)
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
                    if (var23) {
                        try (RenderPass renderPass = commandEncoder.createRenderPass(() -> "Ambience atmosphere", (var18 ? this.atmosphere : renderTarget).getColorTextureView(), Optional.empty())) {
                            renderPass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE));
                            renderPass.setUniform("AmbienceUniforms", this.uniforms);
                            renderPass.setUniform("SceneSampler", renderTarget2.getColorTextureView(), this.linearSampler());
                            renderPass.setUniform("DepthSampler", gpuTextureView, this.nearestSampler());
                            renderPass.setUniform("HeightSampler", this.heightTexture.getTextureView(), this.nearestSampler());
                            renderPass.setUniform("ImportedSkySampler", textureView, this.linearSampler());
                            renderPass.setVertexBuffer(0, FullscreenQuad.buffer().slice());
                            renderPass.draw(FullscreenQuad.vertexCount(), 1, 0, 0);
                        }
                        renderTarget2 = var18 ? this.atmosphere : renderTarget;
                    }
                    if (var18) {
                        if (var26) {
                            this.blurPass((RenderTarget) renderTarget2, this.blur, gpuTextureView, this.horizontal);
                            renderTarget2 = this.blur;
                        }
                        this.blurPass((RenderTarget) renderTarget2, renderTarget, gpuTextureView, this.vertical);
                    }
                    if (var9) {
                        if (this.snowUniforms == null) {
                            this.snowUniforms = RenderSystem.getDevice().createBuffer(() -> "Snowflake uniforms", 136, 64L);
                        }
                        int var53 = ambienceModule.snowColor.getValue();
                        MemoryStack memoryStack2 = MemoryStack.stackPush();
                        try {
                            ByteBuffer buffer2 = Std140Builder.onStack(memoryStack2, 64)
                                .putVec4(ambienceModule.snowSize.getValue()
                                .floatValue(), ambienceModule.snowSizeVariation.getValue()
                                .floatValue() * 0.01F, ambienceModule.snowOpacity.getValue()
                                .floatValue() * 0.01F, ambienceModule.snowStyle.indexOf(ambienceModule.snowStyle.getValue()))
                                .putVec4(ambienceModule.snowWind.getValue()
                                .floatValue(), (float) Math.toRadians(ambienceModule.snowWindDirection.getValue()), ambienceModule.snowGusts.getValue()
                                .floatValue() * 0.01F, ambienceModule.snowFlutter.getValue()
                                .floatValue() * 0.01F)
                                .putVec4(ambienceModule.snowRotation.getValue()
                                .floatValue(), ambienceModule.snowSoftness.getValue()
                                .floatValue() * 0.01F, ambienceModule.snowNearBlur.getValue()
                                .floatValue() * 0.01F, ambienceModule.snowDistance.getValue()
                                .floatValue())
                                .putVec4(Colors.red(var53) / 255.0F, Colors.green(var53) / 255.0F, Colors.blue(var53) / 255.0F, ambienceModule.snowQuality.indexOf(ambienceModule.snowQuality.getValue()) + 1)
                                .get();
                            commandEncoder.writeToBuffer(this.snowUniforms.slice(), buffer2);
                        } catch (Throwable failure3) {
                            if (memoryStack2 != null) {
                                try {
                                    memoryStack2.close();
                                } catch (Throwable failure4) {
                                    failure3.addSuppressed(failure4);
                                }
                            }
                            throw failure3;
                        }
                        if (memoryStack2 != null) {
                            memoryStack2.close();
                        }
                        try (RenderPass renderPass2 = commandEncoder.createRenderPass(() -> "Ambience snowfall", renderTarget.getColorTextureView(), Optional.empty())) {
                            renderPass2.setPipeline(RenderSystem.getCompiledPipeline(SNOW));
                            renderPass2.setUniform("AmbienceUniforms", this.uniforms);
                            renderPass2.setUniform("SnowUniforms", this.snowUniforms);
                            renderPass2.setUniform("DepthSampler", gpuTextureView, this.nearestSampler());
                            renderPass2.setUniform("HeightSampler", this.heightTexture.getTextureView(), this.nearestSampler());
                            renderPass2.setVertexBuffer(0, FullscreenQuad.buffer().slice());
                            renderPass2.draw(FullscreenQuad.vertexCount(), 1, 0, 0);
                        }
                    }
                }
            }
        }
    }

    public AmbienceRenderer() {
        this.invVp = new Matrix4f();
    }

    private GpuSampler nearestSampler() {
        if (this.nearestSampler == null) {
            this.nearestSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        }
        return this.nearestSampler;
    }

    private GpuSampler linearSampler() {
        if (this.linearSampler == null) {
            this.linearSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        }
        return this.linearSampler;
    }

    private GpuBuffer directionBuffer(float var1, float var2) {
        GpuBuffer buffer = RenderSystem.getDevice().createBuffer(() -> "Ambience blur direction", 136, 16L);
        MemoryStack memoryStack = MemoryStack.stackPush();
        try {
            RenderSystem.getDevice()
                .createCommandEncoder()
                .writeToBuffer(buffer.slice(), Std140Builder.onStack(memoryStack, 16)
                .putVec4(var1, var2, 0.0F, 0.0F)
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
        return buffer;
    }

    private void updateHeightmap(ClientLevel heightLevel, int var2, int var3, boolean var4, boolean heightWinter) {
        if (this.heightTexture == null) {
            this.heightImage = new NativeImage(Format.RGBA, 128, 128, false);
            this.heightTexture = new DynamicTexture(() -> "Ambience storm height map", this.heightImage);
            this.heightTexture.upload();
        }
        if (heightLevel != null && var4) {
            long heightUpdated = System.nanoTime();
            boolean var8 = Math.abs(var2 - (this.heightOriginX + 64)) > 8 || Math.abs(var3 - (this.heightOriginZ + 64)) > 8;
            long heightRevision = terrainRevision;
            boolean var11 = heightRevision != this.heightRevision;
            if (heightLevel != this.heightLevel || 
                this.heightWinter != heightWinter || 
                var8 || 
                var11 || 
                heightUpdated - this.heightUpdated >= 1000000000L) {
                if (heightLevel != this.heightLevel || 
                    this.heightWinter != heightWinter || 
                    var8 || 
                    !var11 || 
                    heightUpdated - this.heightUpdated >= 100000000L) {
                    this.heightLevel = heightLevel;
                    this.heightWinter = heightWinter;
                    this.heightOriginX = var2 - 64;
                    this.heightOriginZ = var3 - 64;
                    this.heightUpdated = heightUpdated;
                    this.heightRevision = heightRevision;
                    int var12 = this.heightOriginX + 128;
                    int var13 = this.heightOriginZ + 128;
                    coveredMinX = this.heightOriginX;
                    coveredMinZ = this.heightOriginZ;
                    coveredMaxX = var12 - 1;
                    coveredMaxZ = var13 - 1;
                    int minY = heightLevel.getMinY();
                    for (int index = this.heightOriginZ >> 4; index <= var13 - 1 >> 4; index++) {
                        for (int index2 = this.heightOriginX >> 4; index2 <= var12 - 1 >> 4; index2++) {
                            LevelChunk levelChunk = heightLevel.hasChunk(index2, index) ? heightLevel.getChunk(index2, index) : null;
                            for (int index3 = Math.max(this.heightOriginZ, index << 4); index3 < Math.min(var13, index + 1 << 4); index3++) {
                                for (int index4 = Math.max(this.heightOriginX, index2 << 4); index4 < Math.min(var12, index2 + 1 << 4); index4++) {
                                    int var20 = index4 - this.heightOriginX;
                                    int var21 = index3 - this.heightOriginZ;
                                    int var22 = index4 < -30000000 || 
                                        index3 < -30000000 || 
                                        index4 >= 30000000 || 
                                        index3 >= 30000000 ? heightLevel.getSeaLevel() + 1 : (levelChunk == null ? minY : levelChunk.getHeight(Types.MOTION_BLOCKING, index4 & 15, index3 & 15) + 1);
                                    int var23 = 0;
                                    if (heightWinter) {
                                        for (int index5 = 0; index5 < 4; index5++) {
                                            this.heightPos.set(this.heightOriginX + var20, var22 - 1, this.heightOriginZ + var21);
                                            VoxelShape collisionShape = heightLevel.getBlockState(this.heightPos)
                                                .getCollisionShape(heightLevel, this.heightPos);
                                            if (!collisionShape.isEmpty()) {
                                                var23 = Math.round((1.0F - (float) Mth.clamp(collisionShape.max(Axis.Y), 0.0, 1.0)) * 255.0F);
                                                break;
                                            }
                                            if (var22 <= heightLevel.getMinY() + 1) {
                                                break;
                                            }
                                            var22--;
                                        }
                                    }
                                    int var26 = Mth.clamp(var22 + 64, 0, 65535);
                                    this.heightImage.setPixel(var20, var21, 0xFF000000 | var26 >>> 8 << 16 | (var26 & 0xFF) << 8 | var23);
                                }
                            }
                        }
                    }
                    this.heightTexture.upload();
                }
            }
        }
    }

    public void release() {
        if (this.importedSky != null) {
            this.importedSky.release();
            this.importedSky = null;
        }
        this.snowStarted = 0L;
        if (this.scene != null) {
            this.scene.deklaifmvpBuffers();
            this.scene = null;
        }
        if (this.atmosphere != null) {
            this.atmosphere.deklaifmvpBuffers();
            this.atmosphere = null;
        }
        if (this.blur != null) {
            this.blur.deklaifmvpBuffers();
            this.blur = null;
        }
        if (this.horizontal != null) {
            this.horizontal.close();
            this.horizontal = null;
        }
        if (this.vertical != null) {
            this.vertical.close();
            this.vertical = null;
        }
        if (this.uniforms != null) {
            this.uniforms.close();
            this.uniforms = null;
        }
        if (this.snowUniforms != null) {
            this.snowUniforms.close();
            this.snowUniforms = null;
        }
        if (this.heightTexture != null) {
            this.heightTexture.close();
            this.heightTexture = null;
            this.heightImage = null;
            this.heightLevel = null;
        }
        this.linearSampler = null;
        this.nearestSampler = null;
        this.zZeroToOne = null;
        this.heightRevision = -1L;
    }

    public static void markHeightmapDirty(int var0, int var1, int var2, int var3) {
        if (var2 >= coveredMinX && var0 <= coveredMaxX && var3 >= coveredMinZ && var1 <= coveredMaxZ) {
            terrainRevision++;
        }
    }
}
