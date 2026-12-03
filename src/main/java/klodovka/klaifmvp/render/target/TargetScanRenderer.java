package klodovka.klaifmvp.render.target;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import klodovka.klaifmvp.module.impl.visual.TargetESPModule;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.render.chams.EntityMaskRenderer;
import klodovka.klaifmvp.render.post.PostProcessing;
import klodovka.klaifmvp.render.world.WorldEffectRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class TargetScanRenderer {

    private final ScanPhaseAnimation animation;

    public static final RenderPipeline PIPELINE = TargetBloomRenderer.pipeline(
        "scan", 
        BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA, 
        "Uniforms", 
        "TargetDepthSampler", 
        "SceneDepthSampler");

    private GpuBuffer uniforms;

    private final EntityMaskRenderer capture = new EntityMaskRenderer();

    public void render(
        LevelRenderState levelRenderState, 
        LivingEntity entity, 
        Vec3 vector, 
        float var4, 
        int var5, 
        int var6, 
        float var7, 
        float var8, 
        TargetESPModule targetESPModule) {
        Minecraft client = Minecraft.getInstance();
        this.animation.advance(System.nanoTime(), 0.6F, client.isPaused());
        if (levelRenderState != null && WorldProjection.levelProjection() != null) {
            Matrix4f matrix = new Matrix4f(WorldProjection.levelProjection()).mul(levelRenderState.cameraRenderState.viewRotationMatrix)
                .invert();
            if (matrix.isFinite()) {
                if (this.uniforms == null) {
                    this.uniforms = PostProcessing.createUniforms("Target surface scan", 160);
                }
                this.capture.renderTarget(levelRenderState, entity, var8, maskFrame -> {
                    GpuTextureView gpuTextureView = WorldEffectRegistry.worldDepth(maskFrame.output());
                    if (gpuTextureView != null && maskFrame.mask().getDepthTextureView() != null) {
                        boolean zZeroToOne = RenderSystem.getDevice().getDeviceInfo().isZZeroToOne();
                        PostProcessing.writeUniforms(this.uniforms, 160, std140Builder -> std140Builder.putMat4f(matrix)
                            .putVec4(maskFrame.output().width, maskFrame.output().height, 1.0F / maskFrame.output().width, 1.0F / maskFrame.output().height)
                            .putVec4((float) vector.x, (float) vector.y, (float) vector.z, this.animation.band((float) vector.y, var4))
                            .putVec4(this.animation.direction(), this.animation.velocity(), this.animation.phase(), Math.min(var7, 1.0F))
                            .putVec4((var5 >> 16 & 0xFF) / 255.0F, (var5 >> 8 & 0xFF) / 255.0F, (var5 & 0xFF) / 255.0F, 1.0F)
                            .putVec4((var6 >> 16 & 0xFF) / 255.0F, (var6 >> 8 & 0xFF) / 255.0F, (var6 & 0xFF) / 255.0F, 1.0F)
                            .putVec4(var4, targetESPModule.effectGlow.getValue() ? 1.0F : 0.0F, 1.0F, zZeroToOne ? 1.0F : 0.0F));
                        TargetBloomRenderer.pass(PIPELINE, maskFrame.output(), false, renderPass -> {
                            renderPass.setUniform("Uniforms", this.uniforms);
                            TargetBloomRenderer.sampler(renderPass, "TargetDepthSampler", maskFrame.mask().getDepthTextureView(), false);
                            TargetBloomRenderer.sampler(renderPass, "SceneDepthSampler", gpuTextureView, false);
                        });
                    }
                });
            }
        }
    }

    public TargetScanRenderer() {
        this.animation = new ScanPhaseAnimation();
    }

    public void release() {
        this.capture.release();
        this.animation.reset();
        if (this.uniforms != null) {
            this.uniforms.close();
            this.uniforms = null;
        }
    }
}
