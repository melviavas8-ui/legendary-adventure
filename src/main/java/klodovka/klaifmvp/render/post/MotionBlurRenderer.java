package klodovka.klaifmvp.render.post;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import java.nio.ByteBuffer;
import java.util.Optional;
import klodovka.klaifmvp.module.impl.visual.MotionBlurModule;
import klodovka.klaifmvp.render.world.FullscreenQuad;
import klodovka.klaifmvp.render.world.WorldEffectRegistry;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import org.lwjgl.system.MemoryStack;

public final class MotionBlurRenderer {

    private float filteredVelocityY;

    private static final float MAX_VELOCITY = 0.065F;

    private float previousYaw;

    private GpuSampler linearSampler;

    private boolean hasCameraRotation;

    private float previousPitch;

    private long previousFrameNanos;

    private float filteredVelocityX;

    private static final int UNIFORM_SIZE = new Std140SizeCalculator().putVec2().putFloat().get();

    private TextureTarget sceneCopy;

    private GpuSampler nearestSampler;

    private static final float UV_PER_DEGREE = 0.012F;

    private static final float CAMERA_CUT_DEGREES = 45.0F;

    private final GpuBuffer uniforms = RenderSystem.getDevice().createBuffer(() -> "Daamky Motion Blur UBO", 136, UNIFORM_SIZE);

    private GpuSampler linearSampler() {
        if (this.linearSampler == null) {
            this.linearSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        }
        return this.linearSampler;
    }

    private void copyInto(CommandEncoder encoder, RenderTarget renderTarget, TextureTarget textureTarget) {
        encoder.copyTextureToTexture(
            renderTarget.getColorTexture(), 
            textureTarget.getColorTexture(), 
            0, 
            0, 
            0, 
            0, 
            0, 
            renderTarget.width, 
            renderTarget.height);
    }

    private void writeUniforms(CommandEncoder encoder, float var2, float var3, float var4) {
        MemoryStack memoryStack = MemoryStack.stackPush();
        try {
            ByteBuffer buffer = Std140Builder.onStack(memoryStack, UNIFORM_SIZE).putVec2(var2, var3).putFloat(var4).get();
            encoder.writeToBuffer(this.uniforms.slice(), buffer);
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

    public void release() {
        if (this.sceneCopy != null) {
            this.sceneCopy.deklaifmvpBuffers();
        }
        this.sceneCopy = null;
        this.hasCameraRotation = false;
        this.filteredVelocityX = this.filteredVelocityY = 0.0F;
        this.previousFrameNanos = 0L;
        this.linearSampler = this.nearestSampler = null;
        this.uniforms.close();
    }

    private static boolean valid(RenderTarget renderTarget) {
        return renderTarget != null && 
            renderTarget.width > 0 && 
            renderTarget.height > 0 && 
            renderTarget.getColorTexture() != null && 
            renderTarget.getColorTextureView() != null && 
            renderTarget.getDepthTextureView() != null;
    }

    private void ensure(int var1, int var2) {
        if (this.sceneCopy == null || this.sceneCopy.width != var1 || this.sceneCopy.height != var2) {
            if (this.sceneCopy != null) {
                this.sceneCopy.deklaifmvpBuffers();
            }
            this.sceneCopy = new TextureTarget("daamky-motion-blur-scene", var1, var2, WorldPipelines.EFFECT_FORMAT, null);
            this.hasCameraRotation = false;
            this.filteredVelocityX = this.filteredVelocityY = 0.0F;
            this.previousFrameNanos = 0L;
        }
    }

    private GpuSampler nearestSampler() {
        if (this.nearestSampler == null) {
            this.nearestSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        }
        return this.nearestSampler;
    }

    public void render(MotionBlurModule motionBlurModule) {
        Minecraft client = Minecraft.getInstance();
        RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
        if (valid(renderTarget)) {
            float var4 = Math.clamp(motionBlurModule.strength.getValue().floatValue(), 0.0F, 0.8F);
            Camera camera = client.gameRenderer.mainCamera();
            float previousYaw = camera.yRot();
            float previousPitch = camera.xRot();
            float var8 = this.hasCameraRotation ? Mth.wrapDegrees(previousYaw - this.previousYaw) : 0.0F;
            float var9 = this.hasCameraRotation ? previousPitch - this.previousPitch : 0.0F;
            this.previousYaw = previousYaw;
            this.previousPitch = previousPitch;
            this.hasCameraRotation = true;
            boolean var10 = Math.abs(var8) > 45.0F || Math.abs(var9) > 45.0F;
            float var11 = var10 ? 0.0F : Math.clamp(var8 * 0.012F * var4, -0.065F, 0.065F);
            float var12 = var10 ? 0.0F : Math.clamp(-var9 * 0.012F * var4, -0.065F, 0.065F);
            long previousFrameNanos = System.nanoTime();
            float var15 = this.previousFrameNanos == 0L ? 0.016666668F : Math.clamp((float) (previousFrameNanos - this.previousFrameNanos) / 1.0E9F, 0.004166667F, 0.1F);
            this.previousFrameNanos = previousFrameNanos;
            if (var10) {
                this.filteredVelocityX = this.filteredVelocityY = 0.0F;
            }
            float var16 = 1.0F - (float) Math.exp(-var15 * (Math.abs(var11) + Math.abs(var12) > 1.0E-4F ? 30.0F : 13.0F));
            this.filteredVelocityX = this.filteredVelocityX + (var11 - this.filteredVelocityX) * var16;
            this.filteredVelocityY = this.filteredVelocityY + (var12 - this.filteredVelocityY) * var16;
            float var17 = this.filteredVelocityX;
            float var18 = this.filteredVelocityY;
            float var19 = (float) Math.sqrt(var17 * var17 * renderTarget.width * renderTarget.width + var18 * var18 * renderTarget.height * renderTarget.height);
            float var20 = !(var4 < 0.01F) && 
                !(var19 < 0.75F) ? Math.clamp(5.0F + 2.0F * (float) Math.ceil(var19 / 9.0F), 5.0F, 15.0F) : 1.0F;
            if (!(var20 <= 1.0F)) {
                this.ensure(renderTarget.width, renderTarget.height);
                CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
                this.copyInto(commandEncoder, renderTarget, this.sceneCopy);
                this.writeUniforms(commandEncoder, var17, var18, var20);
                try (RenderPass renderPass = commandEncoder.createRenderPass(() -> "Daamky Motion Blur", renderTarget.getColorTextureView(), Optional.empty())) {
                    renderPass.setPipeline(RenderSystem.getCompiledPipeline(WorldPipelines.MOTION_BLUR));
                    RenderSystem.bindDefaultUniforms(renderPass);
                    renderPass.setUniform("MotionBlurUniforms", this.uniforms);
                    renderPass.setUniform("CurrentSampler", this.sceneCopy.getColorTextureView(), this.linearSampler());
                    renderPass.setUniform("DepthSampler", WorldEffectRegistry.worldDepth(renderTarget), this.nearestSampler());
                    renderPass.setVertexBuffer(0, FullscreenQuad.buffer().slice());
                    renderPass.draw(FullscreenQuad.vertexCount(), 1, 0, 0);
                }
            }
        }
    }
}
