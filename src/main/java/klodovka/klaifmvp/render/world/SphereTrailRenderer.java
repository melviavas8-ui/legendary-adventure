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
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.Optional;
import klodovka.klaifmvp.render.MeshBuffer;
import klodovka.klaifmvp.render.VisibilityVolumes;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class SphereTrailRenderer {

    private final Vector3f point;

    private final MeshBuffer scratch = new MeshBuffer();

    private static final RenderPipeline PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/world/spheres_trail"))
        .withVertexShader(Identifier.parse("daamky:core/world_particle"))
        .withFragmentShader(Identifier.parse("daamky:core/spheres_soft"))
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withDepthStencilState(Optional.empty())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    private final Matrix4f view = new Matrix4f();

    private GpuBuffer vertices;

    public void release() {
        if (this.vertices != null) {
            this.vertices.close();
            this.vertices = null;
        }
        this.scratch.close();
    }

    public SphereTrailRenderer() {
        this.point = new Vector3f();
    }

    private void vertex(BufferBuilder builder, float var2, float var3, float var4, float var5, int var6) {
        builder.addVertex(this.point.x + var2, this.point.y + var3, this.point.z).setUv(var4, var5).setColor(var6);
    }

    public void render(SphereTrailHistory sphereTrailHistory, double var2, float var4, float var5, int var6) {
        Minecraft client = Minecraft.getInstance();
        if (sphereTrailHistory.count() != 0 && client != null && client.gameRenderer != null && client.level != null) {
            RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
            if (renderTarget != null && renderTarget.getColorTextureView() != null && Colors.alpha(var6) != 0) {
                CompiledRenderPipeline compiledPipelineNullable = RenderSystem.getCompiledPipelineNullable(PIPELINE);
                if (compiledPipelineNullable != null) {
                    Camera camera = client.gameRenderer.mainCamera();
                    Vec3 vector = camera.position();
                    camera.getViewRotationMatrix(this.view);
                    int var12 = sphereTrailHistory.drawPoints();
                    BufferBuilder builder = new BufferBuilder(this.scratch.begin(var12 * 3 * 6 * DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize()), PrimitiveTopology.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR);
                    double var14 = var2 * 2.0 * var4;
                    float var16 = 0.65F;
                    float var17 = Math.min(1.0F, 40.0F / var12);
                    float var18 = var5 / 0.6F * 1.25F;
                    byte var19 = 0;
                    for (int index = 0; index < 3; var16 = -var16) {
                        int index3 = 0;
                        for (int index2 = 0; index2 < var12; index2++) {
                            float var23 = (float) index2 / (var12 - 1);
                            double var24 = var2 - var23 * 0.8;
                            while (index3 + 1 < sphereTrailHistory.count() && sphereTrailHistory.time(index3 + 1) >= var24) {
                                index3++;
                            }
                            int index4 = Math.min(index3 + 1, sphereTrailHistory.count() - 1);
                            double var27 = sphereTrailHistory.time(index3) - sphereTrailHistory.time(index4);
                            double var29 = var27 > 0.0 ? Math.clamp((sphereTrailHistory.time(index3) - var24) / var27, 0.0, 1.0) : 0.0;
                            double var31 = sphereTrailHistory.x(index3) + (sphereTrailHistory.x(index4) - sphereTrailHistory.x(index3)) * var29;
                            double var33 = sphereTrailHistory.y(index3) + (sphereTrailHistory.y(index4) - sphereTrailHistory.y(index3)) * var29;
                            double var35 = sphereTrailHistory.z(index3) + (sphereTrailHistory.z(index4) - sphereTrailHistory.z(index3)) * var29;
                            float var37 = 1.0F - (float) index2 / var12;
                            float var38 = 1.0F - var23 * var23;
                            int var39 = (int) (255.0F * var37 * var38 * var17 * Colors.alpha(var6) / 255.0F);
                            if (var39 > 0) {
                                double var40 = var14 - index2 * 0.015;
                                double var42 = (Math.sin(var40) + 1.0) * 0.5;
                                double var44 = Math.toRadians(index * 90 + var40 * 50.0 % 360.0);
                                float var46 = (0.08F + 0.16F * var37) * var38 * var18;
                                float var47 = (float) (var31 - vector.x + Math.cos(var44) * var16 - var46 / 12.0F);
                                float var48 = (float) (var33 - vector.y + (index % 2 == 0 ? 0.1 + 1.7 * var42 : 1.8 - 1.7 * var42) - var46 / 12.0F);
                                float var49 = (float) (var35 - vector.z + Math.sin(var44) * var16);
                                if (VisibilityVolumes.visible(var47 + vector.x, var48 + vector.y, var49 + vector.z, var46)) {
                                    this.view.transformPosition(var47, var48, var49, this.point);
                                    this.point.x += var46 / 12.0F;
                                    this.point.y += var46 / 2.0F;
                                    this.billboard(builder, var46, var6, var39);
                                    var19 += 6;
                                }
                            }
                        }
                        index++;
                    }
                    if (var19 == 0) {
                        builder.build();
                    } else {
                        try (MeshData meshData = builder.buildOrThrow()) {
                            ByteBuffer buffer = meshData.vertexBuffer();
                            int var56 = buffer.remaining();
                            if (this.vertices == null || this.vertices.size() < var56) {
                                if (this.vertices != null) {
                                    this.vertices.close();
                                }
                                this.vertices = RenderSystem.getDevice()
                                    .createBuffer(() -> "Daamky Spheres trails", 40, Math.max(16384, var56 + var56 / 2));
                            }
                            CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
                            commandEncoder.writeToBuffer(this.vertices.slice(0L, var56), buffer);
                            try (RenderPass renderPass = commandEncoder.createRenderPass(() -> "Daamky Spheres trails", renderTarget.getColorTextureView(), Optional.empty())) {
                                renderPass.setPipeline(compiledPipelineNullable);
                                renderPass.setUniform("Projection", RenderSystem.getProjectionMatrixBuffer());
                                renderPass.setVertexBuffer(0, this.vertices.slice(0L, var56));
                                renderPass.draw(var19, 1, 0, 0);
                            }
                        }
                    }
                }
            }
        }
    }

    public static List<RenderPipeline> pipelines() {
        return List.of(PIPELINE);
    }

    private void billboard(BufferBuilder builder, float var2, int var3, int var4) {
        float var5 = var2 * 0.5F;
        int var6 = Colors.pack(Colors.red(var3), Colors.green(var3), Colors.blue(var3), var4);
        this.vertex(builder, -var5, var5, 0.0F, 0.0F, var6);
        this.vertex(builder, var5, var5, 1.0F, 0.0F, var6);
        this.vertex(builder, var5, -var5, 1.0F, 1.0F, var6);
        this.vertex(builder, -var5, var5, 0.0F, 0.0F, var6);
        this.vertex(builder, var5, -var5, 1.0F, 1.0F, var6);
        this.vertex(builder, -var5, -var5, 0.0F, 1.0F, var6);
    }
}
