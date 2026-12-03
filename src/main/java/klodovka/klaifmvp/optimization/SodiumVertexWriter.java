package klodovka.klaifmvp.optimization;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter;
import org.lwjgl.system.MemoryStack;

final class SodiumVertexWriter {

    private static VertexBufferWriter lastWriter;

    private static VertexConsumer lastConsumer;

    static boolean accepts(VertexConsumer lastConsumer2) {
        if (lastConsumer2 == lastConsumer && lastWriter != null) {
            return true;
        } else {
            VertexBufferWriter lastWriter2 = VertexBufferWriter.tryOf(lastConsumer2);
            if (lastWriter2 == null) {
                return false;
            } else {
                lastConsumer = lastConsumer2;
                lastWriter = lastWriter2;
                return true;
            }
        }
    }

    static void clear() {
        lastConsumer = null;
        lastWriter = null;
    }

    private SodiumVertexWriter() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    static void push(VertexConsumer vertexConsumer, MemoryStack memoryStack, long var2, int var4, VertexFormat vertexFormat) {
        (vertexConsumer == lastConsumer ? lastWriter : VertexBufferWriter.of(vertexConsumer)).push(memoryStack, var2, var4, vertexFormat);
    }
}
