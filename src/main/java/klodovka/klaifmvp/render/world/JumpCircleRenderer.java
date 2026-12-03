package klodovka.klaifmvp.render.world;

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
import klodovka.klaifmvp.render.TextureRegistry.Shader;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;

public final class JumpCircleRenderer {

    private GpuBuffer uniformBuffer;

    private static final int UNIFORM_SIZE = new Std140SizeCalculator().putVec4().putVec4().get();

    private static final BindGroupLayout LAYOUT = BindGroupLayout.builder()
        .withUniform("iChannel0", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("JumpCircleUniforms", UniformType.UNIFORM_BUFFER)
        .build();

    private static final RenderPipeline PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/world/jump_circle"))
        .withVertexShader(Identifier.parse("daamky:core/jump_circle"))
        .withFragmentShader(Identifier.parse("daamky:core/jump_circle"))
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(JumpCircleRenderer.LAYOUT)
        .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    private final MeshBuffer meshScratch = new MeshBuffer();

    private GpuBuffer vertexBuffer;

    private MeshData buildMesh(Minecraft client, Vec3 vector, float var3) {
        Camera camera = client.gameRenderer.mainCamera();
        Vec3 vector2 = camera.position();
        Matrix4f matrix = WorldProjection.cameraViewPose(camera);
        Vec3 vector3 = new Vec3(var3, 0.0, 0.0);
        Vec3 vector4 = new Vec3(0.0, 0.0, var3);
        Vec3 vector5 = vector.add(0.0, 0.04, 0.0);
        Vector4f vector6 = WorldProjection.toViewSpace(vector5.add(vector3).add(vector4), vector2, matrix);
        Vector4f vector7 = WorldProjection.toViewSpace(vector5.add(vector3).subtract(vector4), vector2, matrix);
        Vector4f vector8 = WorldProjection.toViewSpace(vector5.subtract(vector3).subtract(vector4), vector2, matrix);
        Vector4f vector9 = WorldProjection.toViewSpace(vector5.subtract(vector3).add(vector4), vector2, matrix);
        BufferBuilder builder = new BufferBuilder(this.meshScratch.begin(6 * DefaultVertexFormat.POSITION_TEX.getVertexSize()), PrimitiveTopology.TRIANGLES, DefaultVertexFormat.POSITION_TEX);
        this.addVertex(builder, vector6, 1.0F, 1.0F);
        this.addVertex(builder, vector7, 1.0F, 0.0F);
        this.addVertex(builder, vector8, 0.0F, 0.0F);
        this.addVertex(builder, vector6, 1.0F, 1.0F);
        this.addVertex(builder, vector8, 0.0F, 0.0F);
        this.addVertex(builder, vector9, 0.0F, 1.0F);
        return builder.buildOrThrow();
    }

    public void render(Vec3 vector, float var2, float var3, float var4, int var5, boolean var6) {
        Minecraft client = Minecraft.getInstance();
        if (client.level != null && client.player != null && !(var2 <= 0.001F) && !(var3 <= 0.003F)) {
            RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
            GpuTextureView gpuTextureView = renderTarget != null ? renderTarget.getColorTextureView() : null;
            if (gpuTextureView != null) {
                AbstractTexture texture = client.getTextureManager().getTexture(Shader.JUMP_FREQUENCY);
                GpuTextureView gpuTextureView2 = texture != null ? texture.getTextureView() : null;
                if (gpuTextureView2 != null) {
                    GpuDevice device = RenderSystem.getDevice();
                    MeshData meshData = this.buildMesh(client, vector, var2);
                    try {
                        ByteBuffer buffer = meshData.vertexBuffer();
                        int var15 = buffer.remaining();
                        if (this.vertexBuffer == null || this.vertexBuffer.size() < var15) {
                            if (this.vertexBuffer != null) {
                                this.vertexBuffer.close();
                            }
                            this.vertexBuffer = device.createBuffer(() -> "Daamky Jump Circle Vertices", 40, var15);
                        }
                        if (this.uniformBuffer == null) {
                            this.uniformBuffer = device.createBuffer(() -> "Daamky Jump Circle UBO", 136, UNIFORM_SIZE);
                        }
                        CommandEncoder commandEncoder = device.createCommandEncoder();
                        commandEncoder.writeToBuffer(this.vertexBuffer.slice(0L, var15), buffer);
                        MemoryStack memoryStack = MemoryStack.stackPush();
                        try {
                            ByteBuffer buffer2 = Std140Builder.onStack(memoryStack, UNIFORM_SIZE)
                                .putVec4(Colors.red(var5) / 255.0F, Colors.green(var5) / 255.0F, Colors.blue(var5) / 255.0F, Colors.alpha(var5) / 255.0F)
                                .putVec4(var4, var6 ? 1.0F : 0.0F, 0.0F, var3)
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
                            () -> "Daamky Jump Circle Pass", 
                            gpuTextureView, 
                            Optional.empty(), 
                            depthTextureView, 
                            OptionalDouble.empty()) : commandEncoder.createRenderPass(() -> "Daamky Jump Circle Pass", gpuTextureView, Optional.empty());
                        try {
                            renderPass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE));
                            renderPass.setUniform("Projection", RenderSystem.getProjectionMatrixBuffer());
                            renderPass.setUniform("JumpCircleUniforms", this.uniformBuffer);
                            renderPass.setUniform("iChannel0", gpuTextureView2, clampToEdge);
                            renderPass.setVertexBuffer(0, this.vertexBuffer.slice(0L, var15));
                            renderPass.draw(6, 1, 0, 0);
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

    private void addVertex(BufferBuilder builder, Vector4f vector, float var3, float var4) {
        builder.addVertex(vector.x, vector.y, vector.z).setUv(var3, var4);
    }

    public void release() {
        this.meshScratch.close();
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
