package klodovka.klaifmvp.render.world;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import klodovka.klaifmvp.render.MeshBuffer;
import klodovka.klaifmvp.render.VisibilityVolumes;
import klodovka.klaifmvp.render.WorldProjection;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public final class WorldMeshRenderer {

    private static GpuBuffer vertexBuffer;

    private static final float LINE_HALF_WIDTH = 0.012F;

    private static final MeshBuffer meshScratch = new MeshBuffer();

    private static final RenderPipeline THROUGH_WALLS = buildPipeline("line", null);

    private static final RenderPipeline DEPTH_TESTED = buildPipeline("line_depth", CompareOp.GREATER_THAN_OR_EQUAL);

    private static void addPlaneRect(BufferBuilder builder, PlaneRect planeRect, Vec3 vector, Matrix4f matrix) {
        Vec3 vector2 = planeRect.center()
            .add(planeRect.axis()
            .scale(planeRect.halfLength()))
            .add(planeRect.normal()
            .scale(planeRect.halfWidth()));
        Vec3 vector3 = planeRect.center()
            .add(planeRect.axis()
            .scale(planeRect.halfLength()))
            .add(planeRect.normal()
            .scale(-planeRect.halfWidth()));
        Vec3 vector4 = planeRect.center()
            .add(planeRect.axis()
            .scale(-planeRect.halfLength()))
            .add(planeRect.normal()
            .scale(-planeRect.halfWidth()));
        Vec3 vector5 = planeRect.center()
            .add(planeRect.axis()
            .scale(-planeRect.halfLength()))
            .add(planeRect.normal()
            .scale(planeRect.halfWidth()));
        Vector4f vector6 = WorldProjection.toViewSpace(vector2, vector, matrix);
        Vector4f vector7 = WorldProjection.toViewSpace(vector3, vector, matrix);
        Vector4f vector8 = WorldProjection.toViewSpace(vector4, vector, matrix);
        Vector4f vector9 = WorldProjection.toViewSpace(vector5, vector, matrix);
        builder.addVertex(vector6.x, vector6.y, vector6.z).setColor(planeRect.color());
        builder.addVertex(vector7.x, vector7.y, vector7.z).setColor(planeRect.color());
        builder.addVertex(vector8.x, vector8.y, vector8.z).setColor(planeRect.color());
        builder.addVertex(vector6.x, vector6.y, vector6.z).setColor(planeRect.color());
        builder.addVertex(vector8.x, vector8.y, vector8.z).setColor(planeRect.color());
        builder.addVertex(vector9.x, vector9.y, vector9.z).setColor(planeRect.color());
    }

    public static void release() {
        meshScratch.close();
        if (vertexBuffer != null) {
            vertexBuffer.close();
            vertexBuffer = null;
        }
    }

    public static void render(WorldMesh worldMesh) {
        render(worldMesh, true);
    }

    private static void ensureVertexCapacity(int var0) {
        if (vertexBuffer == null || vertexBuffer.size() < var0) {
            if (vertexBuffer != null) {
                vertexBuffer.close();
            }
            int var1 = Math.max(var0 + var0 / 2, 16384);
            vertexBuffer = RenderSystem.getDevice().createBuffer(() -> "Daamky World Mesh Vertices", 40, var1);
        }
    }

    public static List<RenderPipeline> pipelines() {
        return List.of(THROUGH_WALLS, DEPTH_TESTED);
    }

    private static void addRing(BufferBuilder builder, Ring ring, Vec3 vector, Matrix4f matrix) {
        double var4 = Math.max(0.0, ring.radius() - ring.halfWidth());
        double var6 = ring.radius() + ring.halfWidth();
        for (int index = 0; index < ring.segments(); index++) {
            double var9 = index * (Math.PI * 2) / ring.segments();
            double var11 = (index + 1) * (Math.PI * 2) / ring.segments();
            Vec3 vector2 = ring.center().add(ring.u().scale(Math.cos(var9) * var6)).add(ring.v().scale(Math.sin(var9) * var6));
            Vec3 vector3 = ring.center().add(ring.u().scale(Math.cos(var9) * var4)).add(ring.v().scale(Math.sin(var9) * var4));
            Vec3 vector4 = ring.center().add(ring.u().scale(Math.cos(var11) * var6)).add(ring.v().scale(Math.sin(var11) * var6));
            Vec3 vector5 = ring.center().add(ring.u().scale(Math.cos(var11) * var4)).add(ring.v().scale(Math.sin(var11) * var4));
            Vector4f vector6 = WorldProjection.toViewSpace(vector2, vector, matrix);
            Vector4f vector7 = WorldProjection.toViewSpace(vector3, vector, matrix);
            Vector4f vector8 = WorldProjection.toViewSpace(vector4, vector, matrix);
            Vector4f vector9 = WorldProjection.toViewSpace(vector5, vector, matrix);
            builder.addVertex(vector6.x, vector6.y, vector6.z).setColor(ring.color());
            builder.addVertex(vector7.x, vector7.y, vector7.z).setColor(ring.color());
            builder.addVertex(vector9.x, vector9.y, vector9.z).setColor(ring.color());
            builder.addVertex(vector6.x, vector6.y, vector6.z).setColor(ring.color());
            builder.addVertex(vector9.x, vector9.y, vector9.z).setColor(ring.color());
            builder.addVertex(vector8.x, vector8.y, vector8.z).setColor(ring.color());
        }
    }

    private static void addThickLine(BufferBuilder builder, Vector4f vector, Vector4f vector2, int var3, int var4) {
        float var5 = vector2.x - vector.x;
        float var6 = vector2.y - vector.y;
        float var7 = (float) Math.sqrt(var5 * var5 + var6 * var6);
        float var8;
        float var9;
        if (var7 > 0.05F) {
            var8 = -var6 / var7 * 0.012F;
            var9 = var5 / var7 * 0.012F;
        } else {
            var8 = 0.012F;
            var9 = 0.0F;
        }
        float var10 = vector.x + var8;
        float var11 = vector.y + var9;
        float var12 = vector.x - var8;
        float var13 = vector.y - var9;
        float var14 = vector2.x + var8;
        float var15 = vector2.y + var9;
        float var16 = vector2.x - var8;
        float var17 = vector2.y - var9;
        builder.addVertex(var10, var11, vector.z).setColor(var3);
        builder.addVertex(var12, var13, vector.z).setColor(var3);
        builder.addVertex(var16, var17, vector2.z).setColor(var4);
        builder.addVertex(var10, var11, vector.z).setColor(var3);
        builder.addVertex(var16, var17, vector2.z).setColor(var4);
        builder.addVertex(var14, var15, vector2.z).setColor(var4);
    }

    private static BuiltMesh buildMesh(Minecraft client, WorldMesh worldMesh) {
        Camera camera = client.gameRenderer.mainCamera();
        Vec3 vector = camera.position();
        Matrix4f matrix = WorldProjection.cameraViewPose(camera);
        int var5 = worldMesh.lines()
            .size() * 6 + worldMesh.rings()
            .stream()
            .mapToInt(Ring::segments)
            .sum() * 6 + worldMesh.planeRects()
            .size() * 6;
        if (var5 <= 0) {
            return null;
        } else {
            int var6 = var5 * DefaultVertexFormat.POSITION_COLOR.getVertexSize();
            BufferBuilder builder = new BufferBuilder(meshScratch.begin(var6), PrimitiveTopology.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
            int vertexCount = 0;
            for (Line line : worldMesh.lines()) {
                if (VisibilityVolumes.segment(line.start(), line.end(), 0.024F)) {
                    addThickLine(
                        builder, 
                        WorldProjection.toViewSpace(line.start(), vector, matrix), 
                        WorldProjection.toViewSpace(line.end(), vector, matrix), 
                        line.startColor(), 
                        line.endColor());
                    vertexCount += 6;
                }
            }
            for (Ring ring : worldMesh.rings()) {
                if (VisibilityVolumes.visible(ring.center(), ring.radius() + ring.halfWidth())) {
                    addRing(builder, ring, vector, matrix);
                    vertexCount += ring.segments() * 6;
                }
            }
            for (PlaneRect planeRect : worldMesh.planeRects()) {
                if (VisibilityVolumes.visible(planeRect.center(), planeRect.halfLength() + planeRect.halfWidth())) {
                    addPlaneRect(builder, planeRect, vector, matrix);
                    vertexCount += 6;
                }
            }
            if (vertexCount == 0) {
                builder.build();
                return null;
            } else {
                MeshData meshData = builder.buildOrThrow();
                return new BuiltMesh(meshData, vertexCount);
            }
        }
    }

    private static RenderPipeline buildPipeline(String var0, CompareOp compareOp) {
        return RenderPipeline.builder()
            .withLocation(Identifier.parse("daamky:pipeline/world/" + var0))
            .withVertexShader(Identifier.parse("daamky:core/daamky_line"))
            .withFragmentShader(Identifier.parse("daamky:core/daamky_line"))
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withDepthStencilState(compareOp == null ? Optional.empty() : Optional.of(new DepthStencilState(compareOp, false)))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(false)
            .build();
    }

    // $VF: Removed empty exception range
    public static void render(WorldMesh worldMesh, boolean var1) {
        if (worldMesh != null && !worldMesh.isEmpty()) {
            Minecraft client = Minecraft.getInstance();
            if (client.level != null && client.gameRenderer != null) {
                RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
                GpuTextureView gpuTextureView = renderTarget != null ? renderTarget.getColorTextureView() : null;
                if (gpuTextureView != null) {
                    GpuTextureView gpuTextureView2 = var1 ? null : renderTarget.getDepthTextureView();
                    CompiledRenderPipeline compiledPipelineNullable = RenderSystem.getCompiledPipelineNullable(gpuTextureView2 != null ? DEPTH_TESTED : THROUGH_WALLS);
                    if (compiledPipelineNullable != null) {
                        BuiltMesh builtMesh = buildMesh(client, worldMesh);
                        if (builtMesh != null) {
                            GpuDevice device = RenderSystem.getDevice();
                            try {
                                ByteBuffer buffer = builtMesh.meshData().vertexBuffer();
                                int var10 = buffer.remaining();
                                ensureVertexCapacity(var10);
                                device.createCommandEncoder().writeToBuffer(vertexBuffer.slice(0L, var10), buffer);
                                RenderPass renderPass = gpuTextureView2 != null ? device.createCommandEncoder()
                                    .createRenderPass(
                                    () -> "Daamky World Mesh Pass", 
                                    gpuTextureView, 
                                    Optional.empty(), 
                                    gpuTextureView2, 
                                    OptionalDouble.empty()) : device.createCommandEncoder()
                                    .createRenderPass(() -> "Daamky World Mesh Pass", gpuTextureView, Optional.empty());
                                try {
                                    renderPass.setPipeline(compiledPipelineNullable);
                                    renderPass.setUniform("Projection", RenderSystem.getProjectionMatrixBuffer());
                                    renderPass.setVertexBuffer(0, vertexBuffer.slice(0L, var10));
                                    renderPass.draw(builtMesh.vertexCount(), 1, 0, 0);
                                } finally {
                                    renderPass.close();
                                }
                            } finally {
                                builtMesh.meshData().close();
                            }
                        }
                    }
                }
            }
        }
    }

    private WorldMeshRenderer() {
    }

    record BuiltMesh(MeshData meshData, int vertexCount) {
    }

    public record Line(Vec3 start, Vec3 end, int startColor, int endColor) {

        public Line(Vec3 vector, Vec3 vector2, int startColor) {
            this(vector, vector2, startColor, startColor);
        }
    }

    public record PlaneRect(Vec3 center, Vec3 axis, Vec3 normal, double halfLength, double halfWidth, int color) {
    }

    public record Ring(Vec3 center, Vec3 u, Vec3 v, double radius, double halfWidth, int color, int segments) {
    }

    public record WorldMesh(List<Line> lines, List<Ring> rings, List<PlaneRect> planeRects) {

        public boolean isEmpty() {
            return this.lines.isEmpty() && this.rings.isEmpty() && this.planeRects.isEmpty();
        }
    }
}
