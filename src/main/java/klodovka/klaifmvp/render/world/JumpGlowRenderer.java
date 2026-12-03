package klodovka.klaifmvp.render.world;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.util.Optional;
import java.util.OptionalDouble;
import klodovka.klaifmvp.render.MeshBuffer;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;

public final class JumpGlowRenderer {

    private static final int UNIFORM_SIZE = new Std140SizeCalculator().putVec4().putVec4().get();

    private static final int VERTEX_COUNT = 288;

    private GpuBuffer uniformBuffer;

    private static final BindGroupLayout LAYOUT = BindGroupLayout.builder()
        .withUniform("SceneSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("JumpGlowUniforms", UniformType.UNIFORM_BUFFER)
        .build();

    private static final RenderPipeline PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/world/jump_glow"))
        .withVertexShader(Identifier.parse("daamky:core/jump_glow"))
        .withFragmentShader(Identifier.parse("daamky:core/jump_glow"))
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(LAYOUT)
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    private GpuBuffer vertexBuffer;

    private final SceneCapture scene;

    private static final int SEGMENTS = 48;

    private static final float GLOW_HEIGHT = 1.0F;

    private final MeshBuffer meshScratch = new MeshBuffer();

    public void render(Vec3 vector, float var2, float var3, int var4, float var5, float var6) {
        Minecraft client = Minecraft.getInstance();
        if (client.level != null && client.player != null && !(var5 <= 0.003F) && !(var2 <= 0.001F)) {
            RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
            GpuTextureView gpuTextureView = renderTarget != null ? renderTarget.getColorTextureView() : null;
            if (gpuTextureView != null) {
                TextureTarget textureTarget = this.scene.capture();
                if (textureTarget != null) {
                    float var11 = Math.max(0.001F, var2 * var3);
                    GpuDevice device = RenderSystem.getDevice();
                    MeshData meshData = this.buildMesh(client, vector, var11);
                    try {
                        ByteBuffer buffer = meshData.vertexBuffer();
                        int var15 = buffer.remaining();
                        if (this.vertexBuffer == null || this.vertexBuffer.size() < var15) {
                            if (this.vertexBuffer != null) {
                                this.vertexBuffer.close();
                            }
                            this.vertexBuffer = device.createBuffer(() -> "Daamky Jump Glow Vertices", 40, var15);
                        }
                        if (this.uniformBuffer == null) {
                            this.uniformBuffer = device.createBuffer(() -> "Daamky Jump Glow UBO", 136, UNIFORM_SIZE);
                        }
                        CommandEncoder commandEncoder = device.createCommandEncoder();
                        commandEncoder.writeToBuffer(this.vertexBuffer.slice(0L, var15), buffer);
                        MemoryStack memoryStack = MemoryStack.stackPush();
                        try {
                            ByteBuffer buffer2 = Std140Builder.onStack(memoryStack, UNIFORM_SIZE)
                                .putVec4(Colors.red(var4) / 255.0F, Colors.green(var4) / 255.0F, Colors.blue(var4) / 255.0F, Colors.alpha(var4) / 255.0F)
                                .putVec4(var5, var6, 0.0F, var3)
                                .get();
                            commandEncoder.writeToBuffer(this.uniformBuffer.slice(), buffer2);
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
                        GpuSampler clampToEdge = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
                        GpuTextureView depthTextureView = renderTarget.getDepthTextureView();
                        RenderPass renderPass = depthTextureView != null ? commandEncoder.createRenderPass(
                            () -> "Daamky Jump Glow Pass", 
                            gpuTextureView, 
                            Optional.empty(), 
                            depthTextureView, 
                            OptionalDouble.empty()) : commandEncoder.createRenderPass(() -> "Daamky Jump Glow Pass", gpuTextureView, Optional.empty());
                        try {
                            renderPass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE));
                            renderPass.setUniform("Projection", RenderSystem.getProjectionMatrixBuffer());
                            renderPass.setUniform("JumpGlowUniforms", this.uniformBuffer);
                            renderPass.setUniform("SceneSampler", textureTarget.getColorTextureView(), clampToEdge);
                            renderPass.setVertexBuffer(0, this.vertexBuffer.slice(0L, var15));
                            renderPass.draw(288, 1, 0, 0);
                        } finally {
                            renderPass.close();
                        }
                    } finally {
                        meshData.close();
                    }
                }
            }
        }
    }

    public JumpGlowRenderer() {
        this.scene = new SceneCapture("daamky-jump-glow-scene");
    }

    private MeshData buildMesh(Minecraft client, Vec3 vector, float var3) {
        Camera camera = client.gameRenderer.mainCamera();
        Vec3 vector2 = camera.position();
        Matrix4f matrix = WorldProjection.cameraViewPose(camera);
        Vec3 vector3 = vector.add(0.0, 0.02, 0.0);
        BufferBuilder builder = new BufferBuilder(this.meshScratch.begin(288 * DefaultVertexFormat.POSITION_TEX.getVertexSize()), PrimitiveTopology.TRIANGLES, DefaultVertexFormat.POSITION_TEX);
        for (int index = 0; index < 48; index++) {
            float var10 = (float) ((Math.PI * 2) * index / 48.0);
            float var11 = (float) ((Math.PI * 2) * (index + 1) / 48.0);
            float var12 = index / 48.0F;
            float var13 = (index + 1) / 48.0F;
            Vec3 vector4 = vector3.add(Math.cos(var10) * var3, 0.0, Math.sin(var10) * var3);
            Vec3 vector5 = vector3.add(Math.cos(var11) * var3, 0.0, Math.sin(var11) * var3);
            Vec3 vector6 = vector4.add(0.0, 1.0, 0.0);
            Vec3 vector7 = vector5.add(0.0, 1.0, 0.0);
            Vector4f vector8 = WorldProjection.toViewSpace(vector4, vector2, matrix);
            Vector4f vector9 = WorldProjection.toViewSpace(vector5, vector2, matrix);
            Vector4f vector10 = WorldProjection.toViewSpace(vector6, vector2, matrix);
            Vector4f vector11 = WorldProjection.toViewSpace(vector7, vector2, matrix);
            this.addVertex(builder, vector8, var12, 0.0F);
            this.addVertex(builder, vector9, var13, 0.0F);
            this.addVertex(builder, vector11, var13, 1.0F);
            this.addVertex(builder, vector8, var12, 0.0F);
            this.addVertex(builder, vector11, var13, 1.0F);
            this.addVertex(builder, vector10, var12, 1.0F);
        }
        return builder.buildOrThrow();
    }

    private void addVertex(BufferBuilder builder, Vector4f vector, float var3, float var4) {
        builder.addVertex(vector.x, vector.y, vector.z).setUv(var3, var4);
    }

    public void release() {
        this.meshScratch.close();
        this.scene.release();
        if (this.vertexBuffer != null) {
            this.vertexBuffer.close();
            this.vertexBuffer = null;
        }
        if (this.uniformBuffer != null) {
            this.uniformBuffer.close();
            this.uniformBuffer = null;
        }
    }
}
