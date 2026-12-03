package klodovka.klaifmvp.render.world;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;

public final class FullscreenQuad {

    private static int vertexCount;

    private static GpuBuffer buffer;

    private FullscreenQuad() {
    }

    public static int vertexCount() {
        ensure();
        return vertexCount;
    }

    private static void ensure() {
        if (buffer == null) {
            try (ByteBufferBuilder byteBufferBuilder = ByteBufferBuilder.exactlySized(6 * DefaultVertexFormat.POSITION_TEX.getVertexSize())) {
                BufferBuilder builder = new BufferBuilder(byteBufferBuilder, PrimitiveTopology.TRIANGLES, DefaultVertexFormat.POSITION_TEX);
                builder.addVertex(-1.0F, -1.0F, 0.0F).setUv(0.0F, 0.0F);
                builder.addVertex(1.0F, -1.0F, 0.0F).setUv(1.0F, 0.0F);
                builder.addVertex(1.0F, 1.0F, 0.0F).setUv(1.0F, 1.0F);
                builder.addVertex(1.0F, 1.0F, 0.0F).setUv(1.0F, 1.0F);
                builder.addVertex(-1.0F, 1.0F, 0.0F).setUv(0.0F, 1.0F);
                builder.addVertex(-1.0F, -1.0F, 0.0F).setUv(0.0F, 0.0F);
                try (MeshData meshData = builder.buildOrThrow()) {
                    vertexCount = meshData.drawState().vertexCount();
                    buffer = RenderSystem.getDevice().createBuffer(() -> "Daamky fullscreen quad", 32, meshData.vertexBuffer());
                }
            }
        }
    }

    public static GpuBuffer buffer() {
        ensure();
        return buffer;
    }
}
