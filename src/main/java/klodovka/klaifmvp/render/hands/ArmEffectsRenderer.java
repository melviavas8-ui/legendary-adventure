package klodovka.klaifmvp.render.hands;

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
import java.util.Optional;
import klodovka.klaifmvp.module.impl.visual.ShaderHandsModule;
import klodovka.klaifmvp.render.post.KawaseBlur;
import klodovka.klaifmvp.render.post.PostProcessing;
import klodovka.klaifmvp.render.post.WorldPipelines;
import klodovka.klaifmvp.render.world.FullscreenQuad;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;

public final class ArmEffectsRenderer {

    private final GpuBuffer trailUniforms;

    private TextureTarget maskRawTarget;

    private static final Vector4f CLEAR = new Vector4f(0.0F, 0.0F, 0.0F, 0.0F);

    private static final int MASK_UNIFORM_SIZE = new Std140SizeCalculator().putVec2().putVec2().get();

    private static final int FILL_UNIFORM_SIZE = new Std140SizeCalculator().putVec4().putVec4().get();

    private TextureTarget trailA;

    private final GpuBuffer maskUniforms;

    private final GpuBuffer glassUniforms;

    private GpuSampler linearSampler;

    private TextureTarget maskTarget;

    private final GpuBuffer haloUniforms;

    private static final int GLASS_UNIFORM_SIZE = new Std140SizeCalculator().putVec4().putFloat().get();

    private static final int OUTLINE_UNIFORM_SIZE = new Std140SizeCalculator().putVec4().putFloat().get();

    private static final int HALO_UNIFORM_SIZE = new Std140SizeCalculator().putVec4().putFloat().get();

    private final GpuBuffer outlineUniforms;

    private final GpuBuffer fillUniforms;

    private static final int TRAIL_UNIFORM_SIZE = new Std140SizeCalculator().putVec2().putFloat().putFloat().putFloat().putFloat().get();

    private static final int MAX_BLUR_LEVELS = 4;

    private final GpuBuffer flameUniforms;

    private TextureTarget beforeTarget;

    private boolean flameHistoryActive;

    private static final int FLAME_UNIFORM_SIZE = new Std140SizeCalculator().putVec4().putFloat().get();

    private ShaderHandsRenderer electric;

    private boolean trailUsesA;

    private TextureTarget trailB;

    private final KawaseBlur blur;

    private GpuTextureView renderTrail(GpuTextureView gpuTextureView, GpuSampler gpuSampler) {
        TextureTarget textureTarget = this.trailUsesA ? this.trailA : this.trailB;
        TextureTarget textureTarget2 = this.trailUsesA ? this.trailB : this.trailA;
        try (RenderPass renderPass2 = renderPass("Daamky Arm flame accumulation", textureTarget2)) {
            renderPass2.setPipeline(RenderSystem.getCompiledPipeline(WorldPipelines.HAND_TRAIL));
            RenderSystem.bindDefaultUniforms(renderPass2);
            renderPass2.setUniform("HandTrailUniforms", this.trailUniforms);
            renderPass2.setUniform("PrevSampler", textureTarget.getColorTextureView(), gpuSampler);
            renderPass2.setUniform("InjectSampler", gpuTextureView, gpuSampler);
            draw(renderPass2);
        }
        this.trailUsesA = !this.trailUsesA;
        return textureTarget2.getColorTextureView();
    }

    private void renderOutline(RenderTarget renderTarget, GpuSampler gpuSampler) {
        try (RenderPass renderPass2 = renderPass("Daamky Arm outline", renderTarget)) {
            renderPass2.setPipeline(RenderSystem.getCompiledPipeline(WorldPipelines.HAND_OUTLINE));
            RenderSystem.bindDefaultUniforms(renderPass2);
            renderPass2.setUniform("HandOutlineUniforms", this.outlineUniforms);
            renderPass2.setUniform("MaskSampler", this.maskTarget.getColorTextureView(), gpuSampler);
            draw(renderPass2);
        }
    }

    private void clearFlameHistoryIfNeeded() {
        if (this.flameHistoryActive) {
            this.clearHistory();
        }
    }

    private static void clear(TextureTarget textureTarget) {
        if (textureTarget != null && textureTarget.getColorTexture() != null) {
            RenderSystem.getDevice().createCommandEncoder().clearColorTexture(textureTarget.getColorTexture(), CLEAR);
        }
    }

    private static TextureTarget deklaifmvp(TextureTarget textureTarget) {
        if (textureTarget != null) {
            textureTarget.deklaifmvpBuffers();
        }
        return null;
    }

    static RenderPipeline fillPipeline(ShaderHandsModule shaderHandsModule) {
        if (shaderHandsModule.hasAurora()) {
            return WorldPipelines.HAND_AURORA;
        } else {
            return shaderHandsModule.hasPlasma() ? WorldPipelines.HAND_PLASMA : WorldPipelines.HAND_FILL;
        }
    }

    private static float channel(int var0) {
        return var0 / 255.0F;
    }

    private GpuSampler linearSampler() {
        if (this.linearSampler == null) {
            this.linearSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        }
        return this.linearSampler;
    }

    private void writeHaloUniforms(ShaderHandsModule shaderHandsModule) {
        int var2 = shaderHandsModule.resolvedColor();
        MemoryStack memoryStack = MemoryStack.stackPush();
        try {
            ByteBuffer buffer = Std140Builder.onStack(memoryStack, HALO_UNIFORM_SIZE)
                .putVec4(channel(Colors.red(var2)), channel(Colors.green(var2)), channel(Colors.blue(var2)), shaderHandsModule.glowStrength.getValue()
                .floatValue())
                .putFloat(shaderHandsModule.glowRadius.getValue()
                .floatValue() / 12.0F)
                .get();
            write(this.haloUniforms, buffer);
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

    private static boolean validMainTarget(RenderTarget renderTarget) {
        return renderTarget != null && 
            renderTarget.width > 0 && 
            renderTarget.height > 0 && 
            renderTarget.getColorTexture() != null && 
            renderTarget.getColorTextureView() != null && 
            renderTarget.getDepthTexture() != null && 
            renderTarget.getDepthTextureView() != null;
    }

    public void clearHistory() {
        this.trailUsesA = false;
        this.flameHistoryActive = false;
        clear(this.trailA);
        clear(this.trailB);
    }

    private void ensureTargets(int var1, int var2, GpuFormat gpuFormat) {
        boolean var4 = this.trailA == null || 
            this.trailB == null || 
            this.trailA.width != var1 || 
            this.trailA.height != var2 || 
            this.trailB.width != var1 || 
            this.trailB.height != var2;
        this.beforeTarget = this.ensureTarget(this.beforeTarget, "daamky-arm-before", var1, var2, gpuFormat, WorldPipelines.EFFECT_FORMAT);
        this.maskRawTarget = this.ensureTarget(this.maskRawTarget, "daamky-arm-mask-raw", var1, var2, null, WorldPipelines.MASK_RAW_FORMAT);
        this.maskTarget = this.ensureTarget(this.maskTarget, "daamky-arm-mask", var1, var2, null, WorldPipelines.EFFECT_FORMAT);
        this.trailA = this.ensureTarget(this.trailA, "daamky-arm-flame-a", var1, var2, null, WorldPipelines.EFFECT_FORMAT);
        this.trailB = this.ensureTarget(this.trailB, "daamky-arm-flame-b", var1, var2, null, WorldPipelines.EFFECT_FORMAT);
        if (var4) {
            this.clearHistory();
        }
    }

    private void renderHalo(RenderTarget renderTarget, GpuTextureView gpuTextureView, GpuSampler gpuSampler) {
        try (RenderPass renderPass2 = renderPass("Daamky Arm halo", renderTarget)) {
            renderPass2.setPipeline(RenderSystem.getCompiledPipeline(WorldPipelines.HAND_HALO));
            RenderSystem.bindDefaultUniforms(renderPass2);
            renderPass2.setUniform("HandHaloUniforms", this.haloUniforms);
            renderPass2.setUniform("BlurredSampler", gpuTextureView, gpuSampler);
            renderPass2.setUniform("MaskSampler", this.maskTarget.getColorTextureView(), gpuSampler);
            draw(renderPass2);
        }
    }

    private TextureTarget ensureTarget(
        TextureTarget textureTarget, 
        String var2, 
        int var3, 
        int var4, 
        GpuFormat gpuFormat, 
        GpuFormat gpuFormat2) {
        if (textureTarget == null || 
            textureTarget.width != var3 || 
            textureTarget.height != var4 || 
            (textureTarget.getDepthTexture() == null ? gpuFormat != null : textureTarget.getDepthTexture()
            .getFormat() != gpuFormat)) {
            if (textureTarget != null) {
                textureTarget.deklaifmvpBuffers();
            }
            return new TextureTarget(var2, var3, var4, gpuFormat2, gpuFormat);
        } else {
            return textureTarget;
        }
    }

    private void writeTrailUniforms(ShaderHandsModule shaderHandsModule, int var2, int var3, float var4) {
        MemoryStack memoryStack = MemoryStack.stackPush();
        try {
            ByteBuffer buffer = Std140Builder.onStack(memoryStack, TRAIL_UNIFORM_SIZE)
                .putVec2(1.0F / var2, 1.0F / var3)
                .putFloat(shaderHandsModule.flameTrail.getValue()
                .floatValue())
                .putFloat(shaderHandsModule.flameSpeed.getValue()
                .floatValue())
                .putFloat(var4)
                .putFloat(0.0F)
                .get();
            write(this.trailUniforms, buffer);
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

    private void renderMask(RenderTarget renderTarget, GpuTextureView gpuTextureView, GpuSampler gpuSampler) {
        try (RenderPass renderPass2 = renderPass("Daamky Arm Fill mask", this.maskRawTarget)) {
            renderPass2.setPipeline(RenderSystem.getCompiledPipeline(WorldPipelines.HAND_MASK));
            RenderSystem.bindDefaultUniforms(renderPass2);
            renderPass2.setUniform("HandMaskUniforms", this.maskUniforms);
            renderPass2.setUniform("BeforeTexture", this.beforeTarget.getColorTextureView(), gpuSampler);
            renderPass2.setUniform("AfterTexture", renderTarget.getColorTextureView(), gpuSampler);
            renderPass2.setUniform("BeforeDepth", this.beforeTarget.getDepthTextureView(), gpuSampler);
            renderPass2.setUniform("AfterDepth", gpuTextureView, gpuSampler);
            draw(renderPass2);
        }
        try (RenderPass renderPass3 = renderPass("Daamky Arm Fill mask smooth", this.maskTarget)) {
            renderPass3.setPipeline(RenderSystem.getCompiledPipeline(WorldPipelines.HAND_MASK_SMOOTH));
            RenderSystem.bindDefaultUniforms(renderPass3);
            renderPass3.setUniform("HandMaskUniforms", this.maskUniforms);
            renderPass3.setUniform("RawMask", this.maskRawTarget.getColorTextureView(), gpuSampler);
            draw(renderPass3);
        }
    }

    private GpuTextureView blurTexture(GpuTextureView gpuTextureView, int var2, int var3, float var4, boolean var5, GpuSampler gpuSampler) {
        int var7 = Math.clamp((long) ((int) Math.ceil(var4 / 16.0F)), 1, 4);
        float var8 = Math.max(0.5F, var4 / 18.0F);
        return this.blur.run(gpuTextureView, var2, var3, var7, var8, var8, var5 ? 1.12F : 1.0F, var5 ? 1.04F : 1.0F, gpuSampler);
    }

    private static RenderPass renderPass(String var0, RenderTarget renderTarget) {
        return RenderSystem.getDevice()
            .createCommandEncoder()
            .createRenderPass(() -> var0, renderTarget.getColorTextureView(), Optional.empty());
    }

    private void writeGlassUniforms(ShaderHandsModule shaderHandsModule) {
        int var2 = shaderHandsModule.resolvedColor();
        MemoryStack memoryStack = MemoryStack.stackPush();
        try {
            ByteBuffer buffer = Std140Builder.onStack(memoryStack, GLASS_UNIFORM_SIZE)
                .putVec4(channel(Colors.red(var2)), channel(Colors.green(var2)), channel(Colors.blue(var2)), shaderHandsModule.fillOpacity.getValue()
                .floatValue())
                .putFloat(shaderHandsModule.mirror.getValue() ? 1.0F : 0.0F)
                .get();
            write(this.glassUniforms, buffer);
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

    private static boolean ready(TextureTarget textureTarget) {
        return textureTarget != null && textureTarget.getColorTexture() != null && textureTarget.getColorTextureView() != null;
    }

    private static GpuBuffer uniformBuffer(String var0, int var1) {
        return RenderSystem.getDevice().createBuffer(() -> var0, 136, var1);
    }

    private void renderFlame(RenderTarget renderTarget, GpuTextureView gpuTextureView, GpuSampler gpuSampler) {
        try (RenderPass renderPass2 = renderPass("Daamky Arm flame composite", renderTarget)) {
            renderPass2.setPipeline(RenderSystem.getCompiledPipeline(WorldPipelines.SHADER_HANDS));
            RenderSystem.bindDefaultUniforms(renderPass2);
            renderPass2.setUniform("HandCompositeUniforms", this.flameUniforms);
            renderPass2.setUniform("BlurredSampler", gpuTextureView, gpuSampler);
            renderPass2.setUniform("MaskSampler", this.maskTarget.getColorTextureView(), gpuSampler);
            draw(renderPass2);
        }
    }

    private void writeFillUniforms(ShaderHandsModule shaderHandsModule) {
        int var2 = shaderHandsModule.resolvedColor();
        MemoryStack memoryStack = MemoryStack.stackPush();
        try {
            ByteBuffer buffer = Std140Builder.onStack(memoryStack, FILL_UNIFORM_SIZE)
                .putVec4(channel(Colors.red(var2)), channel(Colors.green(var2)), channel(Colors.blue(var2)), shaderHandsModule.fillOpacity.getValue()
                .floatValue())
                .putVec4(PostProcessing.shaderTime() * shaderHandsModule.plasmaSpeed.getValue()
                .floatValue(), 0.0F, 0.0F, 0.0F)
                .get();
            write(this.fillUniforms, buffer);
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

    public ArmEffectsRenderer() {
        this.maskUniforms = uniformBuffer("Daamky Arm Fill Mask UBO", MASK_UNIFORM_SIZE);
        this.fillUniforms = uniformBuffer("Daamky Arm Fill UBO", FILL_UNIFORM_SIZE);
        this.glassUniforms = uniformBuffer("Daamky Arm Glass UBO", GLASS_UNIFORM_SIZE);
        this.outlineUniforms = uniformBuffer("Daamky Arm Outline UBO", OUTLINE_UNIFORM_SIZE);
        this.haloUniforms = uniformBuffer("Daamky Arm Halo UBO", HALO_UNIFORM_SIZE);
        this.trailUniforms = uniformBuffer("Daamky Arm Flame Accum UBO", TRAIL_UNIFORM_SIZE);
        this.flameUniforms = uniformBuffer("Daamky Arm Flame UBO", FLAME_UNIFORM_SIZE);
        this.blur = new KawaseBlur(
            "daamky-arm-blur", 
            WorldPipelines.HAND_BLUR_DOWN, 
            WorldPipelines.HAND_BLUR_UP, 
            "HandBlurUniforms", 
            "HandBlurUniforms", 
            KawaseBlur.HANDS_UNIFORM_SIZE, 
            (std140Builder, var1, var2, var3, var4) -> std140Builder.putVec2(1.0F / var1, 1.0F / var2)
            .putFloat(var3)
            .putFloat(var4));
    }

    private static void draw(RenderPass renderPass) {
        renderPass.setVertexBuffer(0, FullscreenQuad.buffer().slice());
        renderPass.draw(FullscreenQuad.vertexCount(), 1, 0, 0);
    }

    private void writeFlameUniforms(ShaderHandsModule shaderHandsModule, float var2) {
        int var3 = shaderHandsModule.resolvedColor();
        MemoryStack memoryStack = MemoryStack.stackPush();
        try {
            ByteBuffer buffer = Std140Builder.onStack(memoryStack, FLAME_UNIFORM_SIZE)
                .putVec4(channel(Colors.red(var3)), channel(Colors.green(var3)), channel(Colors.blue(var3)), shaderHandsModule.glowStrength.getValue()
                .floatValue())
                .putFloat(var2)
                .get();
            write(this.flameUniforms, buffer);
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

    private void renderGlass(RenderTarget renderTarget, GpuTextureView gpuTextureView, GpuSampler gpuSampler) {
        try (RenderPass renderPass2 = renderPass("Daamky Arm glass fill", renderTarget)) {
            renderPass2.setPipeline(RenderSystem.getCompiledPipeline(WorldPipelines.HAND_GLASS));
            RenderSystem.bindDefaultUniforms(renderPass2);
            renderPass2.setUniform("HandGlassUniforms", this.glassUniforms);
            renderPass2.setUniform("SceneSampler", gpuTextureView, gpuSampler);
            renderPass2.setUniform("MaskSampler", this.maskTarget.getColorTextureView(), gpuSampler);
            draw(renderPass2);
        }
    }

    public void render(ShaderHandsModule shaderHandsModule, GpuTextureView gpuTextureView, Runnable runnable) {
        boolean hasElectric = shaderHandsModule.hasElectric();
        if (hasElectric) {
            this.clearFlameHistoryIfNeeded();
            if (this.electric == null) {
                this.electric = new ShaderHandsRenderer();
            }
            this.electric.begin(shaderHandsModule);
            if (!shaderHandsModule.hasOutline() && (!shaderHandsModule.hasFill() || shaderHandsModule.hasGlass())) {
                runnable.run();
                this.electric.render(shaderHandsModule, gpuTextureView);
                return;
            }
        } else if (this.electric != null) {
            this.electric.close();
            this.electric = null;
        }
        Minecraft client = Minecraft.getInstance();
        RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
        if (!validMainTarget(renderTarget)) {
            runnable.run();
        } else {
            GpuTextureView gpuTextureView2 = gpuTextureView != null ? gpuTextureView : renderTarget.getDepthTextureView();
            this.ensureTargets(renderTarget.width, renderTarget.height, gpuTextureView2.texture().getFormat());
            if (!this.resourcesReady()) {
                runnable.run();
            } else {
                CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
                commandEncoder.copyTextureToTexture(
                    renderTarget.getColorTexture(), 
                    this.beforeTarget.getColorTexture(), 
                    0, 
                    0, 
                    0, 
                    0, 
                    0, 
                    renderTarget.width, 
                    renderTarget.height);
                commandEncoder.copyTextureToTexture(
                    gpuTextureView2.texture(), 
                    this.beforeTarget.getDepthTexture(), 
                    0, 
                    0, 
                    0, 
                    0, 
                    0, 
                    renderTarget.width, 
                    renderTarget.height);
                runnable.run();
                GpuSampler gpuSampler = this.linearSampler();
                this.writeMaskUniforms(shaderHandsModule, renderTarget.width, renderTarget.height);
                this.renderMask(renderTarget, gpuTextureView2, gpuSampler);
                if (shaderHandsModule.hasFill() && (!hasElectric || !shaderHandsModule.hasGlass())) {
                    if (shaderHandsModule.hasGlass()) {
                        GpuTextureView colorTextureView = this.beforeTarget.getColorTextureView();
                        float var11 = shaderHandsModule.glassBlur.getValue().floatValue();
                        if (var11 > 0.001F) {
                            colorTextureView = this.blurTexture(
                                colorTextureView, 
                                renderTarget.width, 
                                renderTarget.height, 
                                var11, 
                                false, 
                                gpuSampler);
                        }
                        this.writeGlassUniforms(shaderHandsModule);
                        this.renderGlass(renderTarget, colorTextureView, gpuSampler);
                    } else {
                        this.writeFillUniforms(shaderHandsModule);
                        this.renderFill(shaderHandsModule, renderTarget, gpuSampler);
                    }
                }
                if (shaderHandsModule.hasOutline()) {
                    this.writeOutlineUniforms(shaderHandsModule);
                    this.renderOutline(renderTarget, gpuSampler);
                }
                if (shaderHandsModule.hasGlow() && !hasElectric) {
                    GpuTextureView gpuTextureView3 = this.blurTexture(
                        this.maskTarget.getColorTextureView(), 
                        renderTarget.width, 
                        renderTarget.height, 
                        shaderHandsModule.glowRadius.getValue()
                        .floatValue(), 
                        true, 
                        gpuSampler);
                    if (shaderHandsModule.hasFlame()) {
                        float var14 = PostProcessing.shaderTime() * shaderHandsModule.flameSpeed.getValue().floatValue();
                        this.writeTrailUniforms(shaderHandsModule, renderTarget.width, renderTarget.height, var14);
                        GpuTextureView gpuTextureView4 = this.renderTrail(gpuTextureView3, gpuSampler);
                        this.writeFlameUniforms(shaderHandsModule, var14);
                        this.renderFlame(renderTarget, gpuTextureView4, gpuSampler);
                        this.flameHistoryActive = true;
                    } else {
                        this.clearFlameHistoryIfNeeded();
                        this.writeHaloUniforms(shaderHandsModule);
                        this.renderHalo(renderTarget, gpuTextureView3, gpuSampler);
                    }
                } else {
                    this.clearFlameHistoryIfNeeded();
                }
                if (hasElectric) {
                    this.electric.render(shaderHandsModule, gpuTextureView);
                }
            }
        }
    }

    private boolean resourcesReady() {
        return ready(this.beforeTarget) && 
            ready(this.maskRawTarget) && 
            ready(this.maskTarget) && 
            ready(this.trailA) && 
            ready(this.trailB) && 
            this.beforeTarget.getDepthTexture() != null && 
            this.beforeTarget.getDepthTextureView() != null;
    }

    private void writeMaskUniforms(ShaderHandsModule shaderHandsModule, int var2, int var3) {
        Minecraft client = Minecraft.getInstance();
        boolean var5 = shaderHandsModule.bothHands.getValue();
        boolean var6 = shaderHandsModule.bothHands.getValue();
        if (!shaderHandsModule.bothHands.getValue()) {
            HumanoidArm humanoidArm = client.player == null ? HumanoidArm.RIGHT : client.player.getMainArm();
            var5 = humanoidArm == HumanoidArm.LEFT;
            var6 = humanoidArm == HumanoidArm.RIGHT;
        }
        MemoryStack memoryStack = MemoryStack.stackPush();
        try {
            ByteBuffer buffer = Std140Builder.onStack(memoryStack, MASK_UNIFORM_SIZE)
                .putVec2(1.0F / var2, 1.0F / var3)
                .putVec2(var5 ? 1.0F : 0.0F, var6 ? 1.0F : 0.0F)
                .get();
            write(this.maskUniforms, buffer);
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

    private void writeOutlineUniforms(ShaderHandsModule shaderHandsModule) {
        int var2 = shaderHandsModule.resolvedColor();
        MemoryStack memoryStack = MemoryStack.stackPush();
        try {
            ByteBuffer buffer = Std140Builder.onStack(memoryStack, OUTLINE_UNIFORM_SIZE)
                .putVec4(channel(Colors.red(var2)), channel(Colors.green(var2)), channel(Colors.blue(var2)), 1.0F)
                .putFloat(shaderHandsModule.outlineThickness.getValue()
                .floatValue())
                .get();
            write(this.outlineUniforms, buffer);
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

    private static void write(GpuBuffer buffer, ByteBuffer buffer2) {
        RenderSystem.getDevice().createCommandEncoder().writeToBuffer(buffer.slice(), buffer2);
    }

    private void renderFill(ShaderHandsModule shaderHandsModule, RenderTarget renderTarget, GpuSampler gpuSampler) {
        try (RenderPass renderPass2 = renderPass("Daamky Arm fill", renderTarget)) {
            renderPass2.setPipeline(RenderSystem.getCompiledPipeline(fillPipeline(shaderHandsModule)));
            RenderSystem.bindDefaultUniforms(renderPass2);
            renderPass2.setUniform("HandFillUniforms", this.fillUniforms);
            renderPass2.setUniform("MaskSampler", this.maskTarget.getColorTextureView(), gpuSampler);
            draw(renderPass2);
        }
    }

    public void release() {
        if (this.electric != null) {
            this.electric.close();
            this.electric = null;
        }
        this.beforeTarget = deklaifmvp(this.beforeTarget);
        this.maskRawTarget = deklaifmvp(this.maskRawTarget);
        this.maskTarget = deklaifmvp(this.maskTarget);
        this.trailA = deklaifmvp(this.trailA);
        this.trailB = deklaifmvp(this.trailB);
        this.blur.release();
        this.maskUniforms.close();
        this.fillUniforms.close();
        this.glassUniforms.close();
        this.outlineUniforms.close();
        this.haloUniforms.close();
        this.trailUniforms.close();
        this.flameUniforms.close();
        this.linearSampler = null;
    }
}
