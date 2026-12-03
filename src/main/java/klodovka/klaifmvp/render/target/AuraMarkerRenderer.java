package klodovka.klaifmvp.render.target;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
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
import klodovka.klaifmvp.render.HurtFlashColors;
import klodovka.klaifmvp.render.MeshBuffer;
import klodovka.klaifmvp.render.TextureRegistry;
import klodovka.klaifmvp.render.VisibilityVolumes;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;

public final class AuraMarkerRenderer {

    private GpuBuffer paramsBuffer;

    private long lastFrameTime;

    private final MeshBuffer meshScratch = new MeshBuffer();

    private static final int UNIFORM_SIZE = new Std140SizeCalculator().putVec4().get();

    private LivingEntity lastTarget;

    private float alpha;

    private static final BindGroupLayout MARKER_LAYOUT = BindGroupLayout.builder()
        .withUniform("texSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("params", UniformType.UNIFORM_BUFFER)
        .build();

    private GpuBuffer vertexBuffer;

    private static final RenderPipeline PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/world/aura_marker"))
        .withVertexShader(Identifier.parse("daamky:core/aura_marker"))
        .withFragmentShader(Identifier.parse("daamky:core/aura_marker"))
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(AuraMarkerRenderer.MARKER_LAYOUT)
        .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
        .withDepthStencilState(Optional.empty())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLE_STRIP)
        .withCull(false)
        .build();

    public void render(LivingEntity entity, float var2, int var3, boolean var4) {
        Minecraft client = Minecraft.getInstance();
        if (client != null && client.player != null && client.level != null && client.gameRenderer != null) {
            this.updateAnimation(entity);
            LivingEntity entity2 = this.lastTarget;
            if (entity2 != null) {
                if (this.alpha <= 0.01F) {
                    this.reset();
                } else if (VisibilityVolumes.visible(entity2.getBoundingBox().inflate(1.0))) {
                    MarkerGeometry markerGeometry = this.markerGeometry(client, entity2, var2);
                    if (markerGeometry != null) {
                        this.renderMarker(client, markerGeometry, var4 ? HurtFlashColors.blend(var3, entity2, this.alpha) : Colors.multiplyAlpha(var3, this.alpha));
                    }
                }
            }
        } else {
            this.reset();
        }
    }

    private MeshData buildMesh(MarkerGeometry markerGeometry) {
        float var2 = markerGeometry.halfSize;
        BufferBuilder builder = new BufferBuilder(this.meshScratch.begin(4 * DefaultVertexFormat.POSITION_TEX.getVertexSize()), PrimitiveTopology.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_TEX);
        builder.addVertex(markerGeometry.pose, -var2, -var2, 0.0F).setUv(0.0F, 1.0F);
        builder.addVertex(markerGeometry.pose, -var2, var2, 0.0F).setUv(0.0F, 0.0F);
        builder.addVertex(markerGeometry.pose, var2, -var2, 0.0F).setUv(1.0F, 1.0F);
        builder.addVertex(markerGeometry.pose, var2, var2, 0.0F).setUv(1.0F, 0.0F);
        return builder.buildOrThrow();
    }

    private MarkerGeometry markerGeometry(Minecraft client, LivingEntity entity, float var3) {
        Camera camera = client.gameRenderer.mainCamera();
        if (camera != null && camera.isInitialized()) {
            Vec3 vector = WorldProjection.interpolatedPosition(entity, var3);
            float var6;
            if (entity.getBbWidth() < 1.0F) {
                var6 = 0.95F;
            } else if (entity.getBbWidth() > 2.0F) {
                var6 = 1.45F;
            } else {
                var6 = 1.0F;
            }
            float halfSize = 0.5F * var6 * this.alpha * HurtFlashColors.scale(entity, 0.12F);
            if (halfSize <= 0.001F) {
                return null;
            } else {
                Matrix4f matrix = WorldProjection.buildBillboardPose(camera, vector, entity.getBbHeight() / 2.0, (float) (Math.sin(System.currentTimeMillis() / 1000.0) * 360.0));
                return new MarkerGeometry(matrix, halfSize);
            }
        } else {
            return null;
        }
    }

    private void updateAnimation(LivingEntity lastTarget) {
        long lastFrameTime = System.currentTimeMillis();
        float var4 = this.lastFrameTime == 0L ? 0.016F : (float) Math.min(100L, lastFrameTime - this.lastFrameTime) / 1000.0F;
        this.lastFrameTime = lastFrameTime;
        if (valid(lastTarget)) {
            this.lastTarget = lastTarget;
        }
        float var5 = valid(lastTarget) ? 1.0F : 0.0F;
        float var6 = Mth.clamp(var4 * 2.5F, 0.0F, 1.0F);
        this.alpha = this.alpha + (var5 - this.alpha) * var6;
    }

    public void release() {
        this.meshScratch.close();
        if (this.paramsBuffer != null) {
            this.paramsBuffer.close();
            this.paramsBuffer = null;
        }
        if (this.vertexBuffer != null) {
            this.vertexBuffer.close();
            this.vertexBuffer = null;
        }
    }

    private void renderMarker(Minecraft client, MarkerGeometry markerGeometry, int var3) {
        RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
        GpuTextureView gpuTextureView = renderTarget != null ? renderTarget.getColorTextureView() : null;
        if (gpuTextureView != null) {
            AbstractTexture texture = client.getTextureManager().getTexture(TextureRegistry.TARGET);
            GpuTextureView gpuTextureView2 = texture != null ? texture.getTextureView() : null;
            if (gpuTextureView2 != null) {
                this.ensureParamsBuffer();
                this.writeParams(var3);
                MeshData meshData = this.buildMesh(markerGeometry);
                try {
                    ByteBuffer buffer = meshData.vertexBuffer();
                    int var10 = buffer.remaining();
                    if (this.vertexBuffer == null || this.vertexBuffer.size() < var10) {
                        if (this.vertexBuffer != null) {
                            this.vertexBuffer.close();
                        }
                        this.vertexBuffer = RenderSystem.getDevice().createBuffer(() -> "Daamky Aura Marker Vertices", 40, var10);
                    }
                    CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
                    commandEncoder.writeToBuffer(this.vertexBuffer.slice(0L, var10), buffer);
                    GpuSampler clampToEdge = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
                    try (RenderPass renderPass = commandEncoder.createRenderPass(() -> "Daamky Aura Marker Pass", gpuTextureView, Optional.empty())) {
                        renderPass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE));
                        renderPass.setUniform("Projection", RenderSystem.getProjectionMatrixBuffer());
                        renderPass.setUniform("params", this.paramsBuffer);
                        renderPass.setUniform("texSampler", gpuTextureView2, clampToEdge);
                        renderPass.setVertexBuffer(0, this.vertexBuffer.slice(0L, var10));
                        renderPass.draw(4, 1, 0, 0);
                    }
                } finally {
                    meshData.close();
                }
            }
        }
    }

    private static boolean valid(LivingEntity entity) {
        return entity != null && entity.isAlive() && !entity.isRemoved();
    }

    private void writeParams(int var1) {
        MemoryStack memoryStack = MemoryStack.stackPush();
        try {
            ByteBuffer buffer = Std140Builder.onStack(memoryStack, UNIFORM_SIZE)
                .putVec4(Colors.red(var1) / 255.0F, Colors.green(var1) / 255.0F, Colors.blue(var1) / 255.0F, Colors.alpha(var1) / 255.0F)
                .get();
            RenderSystem.getDevice().createCommandEncoder().writeToBuffer(this.paramsBuffer.slice(), buffer);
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

    private void ensureParamsBuffer() {
        if (this.paramsBuffer == null) {
            this.paramsBuffer = RenderSystem.getDevice().createBuffer(() -> "Daamky Aura Marker UBO", 136, UNIFORM_SIZE);
        }
    }

    public void reset() {
        this.lastTarget = null;
        this.alpha = 0.0F;
        this.lastFrameTime = 0L;
    }

    record MarkerGeometry(Matrix4f pose, float halfSize) {
    }
}
