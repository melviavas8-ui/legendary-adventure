package klodovka.klaifmvp.render.hands;

import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.slf4j.LoggerFactory;

final class BayonetMesh {

    private static final Mesh MESH = load();

    static int faces() {
        return MESH.indices.length / 3;
    }

    private BayonetMesh() {
    }

    static void draw(Pose pose, VertexConsumer vertexConsumer, int var2, int var3, float var4) {
        int[] values = MESH.indices;
        for (byte index = 0; index < values.length; index += 3) {
            vertex(pose, vertexConsumer, values[index], var2, var3);
            vertex(pose, vertexConsumer, values[index + 1], var2, var3);
            vertex(pose, vertexConsumer, values[index + 2], var2, var3);
        }
    }

    private static Mesh load() {
        try {
            Mesh mesh;
            try (InputStream resourceAsStream = BayonetMesh.class.getResourceAsStream("/assets/daamky/models/cosmetics/m9.mesh")) {
                if (resourceAsStream == null) {
                    throw new IOException("Missing original M9 model");
                }
                ByteBuffer buffer = ByteBuffer.wrap(resourceAsStream.readAllBytes()).order(ByteOrder.LITTLE_ENDIAN);
                if (buffer.remaining() < 12) {
                    throw new IOException("Truncated M9 mesh header");
                }
                if (buffer.getInt() != 1295600945) {
                    throw new IOException("Unsupported M9 mesh");
                }
                int var2 = buffer.getInt();
                int var3 = buffer.getInt();
                if (var2 <= 0 || 
                    var2 > 100000 || 
                    var3 <= 0 || 
                    var3 % 3 != 0 || 
                    var3 > 300000 || 
                    buffer.remaining() != var2 * 32 + var3 * 4) {
                    throw new IOException("Invalid M9 mesh bounds");
                }
                float[] values = new float[var2 * 8];
                int[] values2 = new int[var3];
                for (int index = 0; index < values.length; index++) {
                    values[index] = buffer.getFloat();
                    if (!Float.isFinite(values[index])) {
                        throw new IOException("Invalid M9 vertex");
                    }
                }
                for (int index2 = 0; index2 < values2.length; index2++) {
                    values2[index2] = buffer.getInt();
                    if (values2[index2] < 0 || values2[index2] >= var2) {
                        throw new IOException("Invalid M9 index");
                    }
                }
                mesh = new Mesh(values, values2);
            }
            return mesh;
        } catch (IOException failure) {
            LoggerFactory.getLogger(BayonetMesh.class).error("M9 model unavailable; keeping vanilla sword rendering", failure);
            return new Mesh(new float[0], new int[0]);
        }
    }

    private static void vertex(Pose pose, VertexConsumer vertexConsumer, int var2, int var3, int var4) {
        int index = var2 * 8;
        float[] values = MESH.vertices;
        int var7 = Math.clamp((long) ((int) ((values[index + 1] + 0.5F) / 1.4F * 255.0F)), 0, 255);
        int var8 = 0xFF000000 | var7 << 16 | Math.clamp((long) var4, 0, 2) << 8 | 0xFF;
        vertexConsumer.addVertex(pose, values[index], values[index + 1], values[index + 2])
            .setColor(var8)
            .setUv(values[index + 6], values[index + 7])
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(var3)
            .setNormal(pose, values[index + 3], values[index + 4], values[index + 5]);
    }

    record Mesh(float[] vertices, int[] indices) {
    }
}
