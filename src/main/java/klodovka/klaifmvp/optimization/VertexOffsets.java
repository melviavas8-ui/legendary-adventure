package klodovka.klaifmvp.optimization;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import net.minecraft.client.renderer.rendertype.RenderType;

public final class VertexOffsets {

    public static int positionOffset(VertexFormat vertexFormat) {
        return vertexFormat.getElement("Position").offset();
    }

    private VertexOffsets() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static BufferBuilder create(ByteBufferBuilder byteBufferBuilder, RenderType renderType) {
        return new BufferBuilder(byteBufferBuilder, renderType.primitiveTopology(), renderType.format());
    }
}
