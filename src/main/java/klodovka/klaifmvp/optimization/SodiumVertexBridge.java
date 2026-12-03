package klodovka.klaifmvp.optimization;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import klodovka.klaifmvp.mixin.BufferBuilderFastPathAccessor;
import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.system.MemoryStack;

public final class SodiumVertexBridge {

    private static final boolean SODIUM = FabricLoader.getInstance().isModLoaded("sodium");

    public static void clear() {
        if (SODIUM) {
            SodiumVertexWriter.clear();
        }
    }

    private SodiumVertexBridge() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static void push(VertexConsumer vertexConsumer, MemoryStack memoryStack, long var2, int var4, VertexFormat vertexFormat) {
        if (SODIUM) {
            SodiumVertexWriter.push(vertexConsumer, memoryStack, var2, var4, vertexFormat);
        } else {
            ((BufferBuilderFastPathAccessor) vertexConsumer).daamky$optimization$push(var2, var4);
        }
    }

    public static boolean accepts(VertexConsumer vertexConsumer, VertexFormat vertexFormat) {
        return SODIUM ? SodiumVertexWriter.accepts(vertexConsumer) : vertexConsumer instanceof BufferBuilderFastPathAccessor bufferBuilderFastPathAccessor && 
            bufferBuilderFastPathAccessor.daamky$optimization$accepts(vertexFormat);
    }
}
