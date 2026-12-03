package klodovka.klaifmvp.render.world;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import klodovka.klaifmvp.render.MeshBuffer;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.render.world.PlayerBoxGeometry.Face;
import klodovka.klaifmvp.render.world.PlayerBoxGeometry.Segment;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public final class PlayerBoxRenderer implements AutoCloseable {

    private GpuBuffer vertices;

    private static final RenderPipeline FILL = pipeline(false, false);

    private static final RenderPipeline FILL_DEPTH = pipeline(false, true);

    private final MeshBuffer scratch = new MeshBuffer();

    private static final RenderPipeline LINE = pipeline(true, false);

    private static final RenderPipeline LINE_DEPTH = pipeline(true, true);

    public static List<RenderPipeline> pipelines() {
        return List.of(FILL, FILL_DEPTH, LINE, LINE_DEPTH);
    }

    @Override
    public void close() {
        this.scratch.close();
        if (this.vertices != null) {
            this.vertices.close();
            this.vertices = null;
        }
    }

    public void render(PlayerBoxGeometry playerBoxGeometry, boolean var2) {
        Minecraft client = Minecraft.getInstance();
        if (client.level != null && client.gameRenderer != null && !playerBoxGeometry.lines().isEmpty()) {
            RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
            if (renderTarget != null && renderTarget.getColorTextureView() != null) {
                GpuTextureView gpuTextureView = var2 ? null : WorldEffectRegistry.worldDepth(renderTarget);
                if (var2 || gpuTextureView != null) {
                    CompiledRenderPipeline compiledPipelineNullable = RenderSystem.getCompiledPipelineNullable(gpuTextureView == null ? FILL : FILL_DEPTH);
                    CompiledRenderPipeline compiledPipelineNullable2 = RenderSystem.getCompiledPipelineNullable(gpuTextureView == null ? LINE : LINE_DEPTH);
                    if (compiledPipelineNullable2 != null && (playerBoxGeometry.faces().isEmpty() || compiledPipelineNullable != null)) {
                        Camera camera = client.gameRenderer.mainCamera();
                        Vec3 vector = camera.position();
                        Matrix4f matrix = WorldProjection.cameraViewPose(camera);
                        int var11 = playerBoxGeometry.faces().size() * 6;
                        int var12 = playerBoxGeometry.lines().size() * 2;
                        BufferBuilder builder = new BufferBuilder(this.scratch.begin((var11 + var12) * DefaultVertexFormat.POSITION_COLOR.getVertexSize()), PrimitiveTopology.DEBUG_LINES, DefaultVertexFormat.POSITION_COLOR);
                        for (Face face : playerBoxGeometry.faces()) {
                            vertex(builder, face.a(), face.aColor(), vector, matrix);
                            vertex(builder, face.b(), face.bColor(), vector, matrix);
                            vertex(builder, face.c(), face.cColor(), vector, matrix);
                            vertex(builder, face.a(), face.aColor(), vector, matrix);
                            vertex(builder, face.c(), face.cColor(), vector, matrix);
                            vertex(builder, face.d(), face.dColor(), vector, matrix);
                        }
                        for (Segment segment : playerBoxGeometry.lines()) {
                            vertex(builder, segment.start(), segment.color(), vector, matrix);
                            vertex(builder, segment.end(), segment.color(), vector, matrix);
                        }
                        try (MeshData meshData = builder.buildOrThrow()) {
                            int var27 = meshData.vertexBuffer().remaining();
                            if (this.vertices == null || this.vertices.size() < var27) {
                                if (this.vertices != null) {
                                    this.vertices.close();
                                }
                                this.vertices = RenderSystem.getDevice()
                                    .createBuffer(() -> "Player hitboxes", 40, Math.max(16384, var27 + var27 / 2));
                            }
                            CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
                            commandEncoder.writeToBuffer(this.vertices.slice(0L, var27), meshData.vertexBuffer());
                            try (RenderPass renderPass = gpuTextureView == null ? commandEncoder.createRenderPass(() -> "Player hitboxes", renderTarget.getColorTextureView(), Optional.empty()) : commandEncoder.createRenderPass(
                                () -> "Player hitboxes", 
                                renderTarget.getColorTextureView(), 
                                Optional.empty(), 
                                gpuTextureView, 
                                OptionalDouble.empty())) {
                                renderPass.setPipeline(var11 > 0 ? compiledPipelineNullable : compiledPipelineNullable2);
                                renderPass.setUniform("Projection", RenderSystem.getProjectionMatrixBuffer());
                                renderPass.setVertexBuffer(0, this.vertices.slice(0L, var27));
                                if (var11 > 0) {
                                    renderPass.draw(var11, 1, 0, 0);
                                }
                                renderPass.setPipeline(compiledPipelineNullable2);
                                renderPass.draw(var12, 1, var11, 0);
                            }
                        }
                    }
                }
            }
        }
    }

    private static RenderPipeline pipeline(boolean var0, boolean var1) {
        return RenderPipeline.builder()
            .withLocation(Identifier.parse("daamky:pipeline/player_box/" + (var0 ? "line" : "fill") + (var1 ? "_depth" : "")))
            .withVertexShader(Identifier.parse("daamky:core/daamky_line"))
            .withFragmentShader(Identifier.parse("daamky:core/daamky_line"))
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(var1 ? Optional.of(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)) : Optional.empty())
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
            .withPrimitiveTopology(var0 ? PrimitiveTopology.DEBUG_LINES : PrimitiveTopology.TRIANGLES)
            .withCull(false)
            .build();
    }

    private static void vertex(BufferBuilder builder, Vec3 vector, int var2, Vec3 vector2, Matrix4f matrix) {
        Vector4f vector3 = WorldProjection.toViewSpace(vector, vector2, matrix);
        builder.addVertex(vector3.x, vector3.y, vector3.z).setColor(var2);
    }
}
