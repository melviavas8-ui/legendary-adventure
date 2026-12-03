package klodovka.klaifmvp.optimization;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.vertex.VertexFormat;

public final class PackedModelVertexFormat {

    public static final VertexFormat FORMAT = DefaultVertexFormat.ENTITY;

    private PackedModelVertexFormat() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }
}
