package klodovka.klaifmvp.render.world;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Builder;
import com.mojang.renderpearl.api.pipeline.UniformType;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import klodovka.klaifmvp.render.MeshBuffer;
import klodovka.klaifmvp.render.VisibilityVolumes;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.render.world.TrajectoryGeometry.Frame;
import klodovka.klaifmvp.render.world.TrajectoryGeometry.TexturedPoint;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;

public final class TrajectoryRenderer {

    private static final BindGroupLayout STYLE = BindGroupLayout.builder()
        .withUniform("TrajectoryUniforms", UniformType.UNIFORM_BUFFER)
        .build();

    private final MeshBuffer meshScratch = new MeshBuffer();

    private static final RenderPipeline BEAM = pipeline("trajectory_beam", false);

    private static final RenderPipeline BEAM_THROUGH = pipeline("trajectory_beam", true);

    private static final RenderPipeline RING = pipeline("trajectory_ring", false);

    private GpuBuffer vertices;

    private GpuBuffer uniforms;

    private static final RenderPipeline RING_THROUGH = pipeline("trajectory_ring", true);

    private static int ribbon(BufferBuilder builder, List<Vec3> vectors, Path path, float var3, double var4, boolean var6) {
        ArrayList<Vec3> vectors2 = new ArrayList(vectors.size());
        for (int index = 0; index < vectors.size(); index++) {
            vectors2.add(TrajectoryGeometry.side(vectors, index, var3 * 3.8, var4));
        }
        float var20 = var6 ? 0.0F : 100.0F;
        byte var9 = 0;
        for (int index2 = 1; index2 < vectors.size(); index2++) {
            Vec3 vector = (Vec3) vectors.get(index2 - 1);
            Vec3 vector2 = (Vec3) vectors.get(index2);
            Vec3 vector3 = (Vec3) vectors2.get(index2 - 1);
            Vec3 vector4 = (Vec3) vectors2.get(index2);
            float var15 = var20 + (float) vector.distanceTo(vector2);
            double var16 = Math.max(vector3.length(), vector4.length());
            if (!VisibilityVolumes.viewSegment(
                (float) vector.x, 
                (float) vector.y, 
                (float) vector.z, 
                (float) vector2.x, 
                (float) vector2.y, 
                (float) vector2.z, 
                var16)) {
                var20 = var15;
            } else {
                var9 += 6;
                int var18 = Colors.multiplyAlpha(path.color, path.opacity);
                vertex(builder, vector.add(vector3), var20, 0.0F, var18);
                vertex(builder, vector.subtract(vector3), var20, 1.0F, var18);
                vertex(builder, vector2.subtract(vector4), var15, 1.0F, var18);
                vertex(builder, vector.add(vector3), var20, 0.0F, var18);
                vertex(builder, vector2.subtract(vector4), var15, 1.0F, var18);
                vertex(builder, vector2.add(vector4), var15, 0.0F, var18);
                var20 = var15;
            }
        }
        return var9;
    }

    private static Vec3 view(Vec3 vector, Vec3 vector2, Matrix4f matrix) {
        Vector4f vector3 = WorldProjection.toViewSpace(vector, vector2, matrix);
        return new Vec3(vector3.x, vector3.y, vector3.z);
    }

    private static RenderPipeline pipeline(String var0, boolean var1) {
        Builder builder = RenderPipeline.builder()
            .withLocation(Identifier.parse("daamky:pipeline/world/" + var0 + (var1 ? "_through" : "")))
            .withVertexShader(Identifier.parse("daamky:core/world_particle"))
            .withFragmentShader(Identifier.parse("daamky:core/" + var0))
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(STYLE)
            .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ONE)))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(false);
        if (var1) {
            builder.withDepthStencilState(Optional.empty());
        } else {
            builder.withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false));
        }
        return builder.build();
    }

    public static List<RenderPipeline> pipelines() {
        return List.of(BEAM, BEAM_THROUGH, RING, RING_THROUGH);
    }

    public void render(List<Path> paths, List<Ring> rings, float var3, float var4, float var5, boolean var6) {
        Minecraft client = Minecraft.getInstance();
        if (client != null && client.gameRenderer != null && client.level != null) {
            RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
            Matrix4fc matrix = WorldProjection.levelProjection();
            if (renderTarget != null && 
                renderTarget.getColorTextureView() != null && 
                matrix != null && 
                (!paths.isEmpty() || 
                !rings.isEmpty())) {
                Camera camera = client.gameRenderer.mainCamera();
                Vec3 vector = camera.position();
                Matrix4f matrix2 = WorldProjection.cameraViewPose(camera);
                double var13 = 2.0 / Math.max(1, renderTarget.height) / Math.max(0.01, (double) Math.abs(matrix.m11()));
                int var15 = paths.stream().mapToInt(path -> path.points.size() * 6).sum() + rings.size() * 6;
                ByteBufferBuilder byteBufferBuilder = this.meshScratch.begin(var15 * DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize());
                BufferBuilder builder = new BufferBuilder(byteBufferBuilder, PrimitiveTopology.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR);
                int var18 = 0;
                int var19 = 0;
                for (Path path2 : paths) {
                    var vectors = TrajectoryGeometry.revealFromEnd(path2.points, path2.reveal)
                        .stream()
                        .map(vector2 -> view(vector2, vector, matrix2))
                        .toList();
                    for (List list : TrajectoryGeometry.clipNear(vectors)) {
                        var18 += ribbon(
                            builder, 
                            list, 
                            path2, 
                            var4, 
                            var13, 
                            path2.reveal < 1.0F && 
                            ((Vec3) list.getFirst()).distanceToSqr((Vec3) vectors.getFirst()) < 1.0E-10);
                    }
                }
                for (Ring ring2 : rings) {
                    var19 += ring(builder, ring2, vector, matrix2);
                }
                if (var18 + var19 != 0) {
                    try (MeshData meshData = builder.buildOrThrow()) {
                        ByteBuffer buffer = meshData.vertexBuffer();
                        int var40 = buffer.remaining();
                        if (this.vertices == null || this.vertices.size() < var40) {
                            if (this.vertices != null) {
                                this.vertices.close();
                            }
                            this.vertices = RenderSystem.getDevice()
                                .createBuffer(() -> "Trajectory vertices", 40, Math.max(16384, var40 + var40 / 2));
                        }
                        if (this.uniforms == null) {
                            this.uniforms = RenderSystem.getDevice().createBuffer(() -> "Trajectory style", 136, 16L);
                        }
                        CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
                        commandEncoder.writeToBuffer(this.vertices.slice(0L, var40), buffer);
                        MemoryStack memoryStack = MemoryStack.stackPush();
                        try {
                            commandEncoder.writeToBuffer(this.uniforms.slice(), Std140Builder.onStack(memoryStack, 16)
                                .putVec4(var3, var5, 0.0F, 0.0F)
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
                        boolean var43 = !var6 && renderTarget.getDepthTextureView() != null;
                        CompiledRenderPipeline compiledRenderPipeline = var18 > 0 ? RenderSystem.getCompiledPipelineNullable(var43 ? BEAM : BEAM_THROUGH) : null;
                        CompiledRenderPipeline compiledRenderPipeline2 = var19 > 0 ? RenderSystem.getCompiledPipelineNullable(var43 ? RING : RING_THROUGH) : null;
                        if (compiledRenderPipeline == null && compiledRenderPipeline2 == null) {
                            return;
                        }
                        try (RenderPass renderPass = var43 ? commandEncoder.createRenderPass(
                            () -> "Trajectory glow", 
                            renderTarget.getColorTextureView(), 
                            Optional.empty(), 
                            renderTarget.getDepthTextureView(), 
                            OptionalDouble.empty()) : commandEncoder.createRenderPass(() -> "Trajectory glow", renderTarget.getColorTextureView(), Optional.empty())) {
                            renderPass.setPipeline(compiledRenderPipeline != null ? compiledRenderPipeline : compiledRenderPipeline2);
                            renderPass.setUniform("Projection", RenderSystem.getProjectionMatrixBuffer());
                            renderPass.setUniform("TrajectoryUniforms", this.uniforms);
                            renderPass.setVertexBuffer(0, this.vertices.slice(0L, var40));
                            if (compiledRenderPipeline != null) {
                                renderPass.setPipeline(compiledRenderPipeline);
                                renderPass.draw(var18, 1, 0, 0);
                            }
                            if (compiledRenderPipeline2 != null) {
                                renderPass.setPipeline(compiledRenderPipeline2);
                                renderPass.draw(var19, 1, var18, 0);
                            }
                        }
                    }
                }
            }
        }
    }

    private static void vertex(BufferBuilder builder, Vec3 vector, float var2, float var3, int var4) {
        builder.addVertex((float) vector.x, (float) vector.y, (float) vector.z).setUv(var2, var3).setColor(var4);
    }

    public void release() {
        this.meshScratch.close();
        if (this.vertices != null) {
            this.vertices.close();
            this.vertices = null;
        }
        if (this.uniforms != null) {
            this.uniforms.close();
            this.uniforms = null;
        }
    }

    private static int ring(BufferBuilder builder, Ring ring, Vec3 vector, Matrix4f matrix) {
        if (!VisibilityVolumes.visible(ring.center, ring.radius * 1.5)) {
            return 0;
        } else {
            Vec3 vector2 = view(ring.center, vector, matrix);
            if (ring.opacity <= 0.0F) {
                return 0;
            } else {
                Vec3 vector3 = view(ring.center.add(ring.u.scale(ring.radius)), vector, matrix).subtract(vector2);
                Vec3 vector4 = view(ring.center.add(ring.v.scale(ring.radius)), vector, matrix).subtract(vector2);
                Vec3 vector5 = vector2.subtract(vector3).subtract(vector4);
                Vec3 vector6 = vector2.add(vector3).subtract(vector4);
                Vec3 vector7 = vector2.add(vector3).add(vector4);
                Vec3 vector8 = vector2.subtract(vector3).add(vector4);
                var texturedPoints = TrajectoryGeometry.clipRingNear(List.of(new TexturedPoint(vector5, 0.0F, 0.0F), new TexturedPoint(vector6, 1.0F, 0.0F), new TexturedPoint(vector7, 1.0F, 1.0F), new TexturedPoint(vector8, 0.0F, 1.0F)));
                if (texturedPoints.size() < 3) {
                    return 0;
                } else {
                    int var12 = Colors.multiplyAlpha(ring.color, ring.opacity);
                    for (int index = 1; index + 1 < texturedPoints.size(); index++) {
                        for (TexturedPoint texturedPoint : List.of((TexturedPoint) texturedPoints.getFirst(), (TexturedPoint) texturedPoints.get(index), (TexturedPoint) texturedPoints.get(index + 1))) {
                            vertex(builder, texturedPoint.position(), texturedPoint.u(), texturedPoint.v(), var12);
                        }
                    }
                    return (texturedPoints.size() - 2) * 3;
                }
            }
        }
    }

    public record Path(List<Vec3> points, int color, float opacity, float reveal) {
    }

    public record Ring(Vec3 center, Vec3 u, Vec3 v, float radius, int color, float opacity) {

        public static Ring flight(Vec3 vector, Frame frame, int color, float opacity) {
            return new Ring(vector, frame.u(), frame.v(), 0.18F, color, opacity);
        }
    }
}
