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
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.Optional;
import klodovka.klaifmvp.render.MeshBuffer;
import klodovka.klaifmvp.render.VisibilityVolumes;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import org.joml.Vector4f;

public final class CrystalAuraEspRenderer {

    private final Vector4f[] corners;

    private static final RenderPipeline PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/world/crystal_aura_esp"))
        .withVertexShader(Identifier.parse("daamky:core/daamky_line"))
        .withFragmentShader(Identifier.parse("daamky:core/daamky_line"))
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withColorTargetState(new ColorTargetState(Optional.of(BlendFunction.TRANSLUCENT), ColorTargetState.DEFAULT.format(), 7))
        .withDepthStencilState(Optional.empty())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    private final MeshBuffer scratch = new MeshBuffer();

    private static final int[] TRIANGLES = new int[] { 
        0, 2, 3, 0, 3, 1, 4, 5, 
        7, 4, 7, 6, 0, 1, 5, 0, 
        5, 4, 2, 6, 7, 2, 7, 3, 
        0, 4, 6, 0, 6, 2, 1, 3, 
        7, 1, 7, 5 };

    private GpuBuffer vertices;

    private MeshData buildMesh(CameraRenderState cameraRenderState, List<Box> boxs) {
        int var3 = boxs.size() * TRIANGLES.length * DefaultVertexFormat.POSITION_COLOR.getVertexSize();
        BufferBuilder builder = new BufferBuilder(this.scratch.begin(var3), PrimitiveTopology.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        for (Box box : boxs) {
            AABB bounds = box.bounds();
            if (VisibilityVolumes.visible(bounds)) {
                for (int index = 0; index < this.corners.length; index++) {
                    this.corners[index].set((float) (((index & 1) == 0 ? bounds.minX : bounds.maxX) - cameraRenderState.pos.x()), (float) (((index & 2) == 0 ? bounds.minY : bounds.maxY) - cameraRenderState.pos.y()), (float) (((index & 4) == 0 ? bounds.minZ : bounds.maxZ) - cameraRenderState.pos.z()), 1.0F);
                    cameraRenderState.viewRotationMatrix.transform(this.corners[index]);
                }
                for (int index2 : TRIANGLES) {
                    Vector4f vector = this.corners[index2];
                    builder.addVertex(vector.x, vector.y, vector.z).setColor(box.color());
                }
            }
        }
        return builder.build();
    }

    public CrystalAuraEspRenderer() {
        this.corners = new Vector4f[8];
        for (int index = 0; index < this.corners.length; index++) {
            this.corners[index] = new Vector4f();
        }
    }

    public void release() {
        if (this.vertices != null) {
            this.vertices.close();
            this.vertices = null;
        }
        this.scratch.close();
    }

    public void render(RenderTarget renderTarget, CameraRenderState cameraRenderState, List<Box> boxs) {
        if (!boxs.isEmpty() && 
            renderTarget != null && 
            renderTarget.getColorTextureView() != null && 
            cameraRenderState.initialized && 
            RenderSystem.getProjectionMatrixBuffer() != null) {
            try (MeshData meshData = this.buildMesh(cameraRenderState, boxs)) {
                if (meshData == null) {
                    return;
                }
                ByteBuffer buffer = meshData.vertexBuffer();
                int var6 = buffer.remaining();
                if (this.vertices == null || this.vertices.size() < var6) {
                    if (this.vertices != null) {
                        this.vertices.close();
                    }
                    this.vertices = null;
                    this.vertices = RenderSystem.getDevice()
                        .createBuffer(() -> "CrystalAura ESP vertices", 40, Math.max(4096, var6 + var6 / 2));
                }
                CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
                commandEncoder.writeToBuffer(this.vertices.slice(0L, var6), buffer);
                try (RenderPass renderPass = commandEncoder.createRenderPass(() -> "CrystalAura color overlay", renderTarget.getColorTextureView(), Optional.empty())) {
                    renderPass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE));
                    renderPass.setUniform("Projection", RenderSystem.getProjectionMatrixBuffer());
                    renderPass.setVertexBuffer(0, this.vertices.slice(0L, var6));
                    renderPass.draw(meshData.drawState().vertexCount(), 1, 0, 0);
                }
            }
        }
    }

    public record Box(AABB bounds, int color) {
    }
}
