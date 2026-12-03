package klodovka.klaifmvp.dance;

import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.client.model.geom.ModelPart.Cube;
import net.minecraft.client.model.geom.ModelPart.Polygon;
import net.minecraft.client.model.geom.ModelPart.Vertex;
import org.joml.Vector3fc;

public final class BendingModelCube extends Cube {

    private final List<Face> faces = new ArrayList<>();

    private final float hinge;

    private static final ThreadLocal<Boolean> MODEL_DRAW = ThreadLocal.withInitial(() -> false);

    private final float wristHinge;

    private float bend;

    private float wrist;

    private final Cube original;

    public void bend(float bend, float wrist) {
        this.bend = bend;
        this.wrist = wrist;
    }

    private void cap(float var1, float var2, float var3, float var4, float var5, float var6, float var7, int segment, int segment2) {
        Vertex vertex = new Vertex(var1, var5, var3, var6, var7);
        Vertex vertex2 = new Vertex(var2, var5, var3, var6, var7);
        Vertex vertex3 = new Vertex(var2, var5, var4, var6, var7);
        Vertex vertex4 = new Vertex(var1, var5, var4, var6, var7);
        this.faces.add(new Face(new Vertex[] { vertex, vertex4, vertex3, vertex2 }, 0.0F, 1.0F, 0.0F, segment));
        this.faces.add(new Face(new Vertex[] { vertex, vertex2, vertex3, vertex4 }, 0.0F, -1.0F, 0.0F, segment2));
    }

    public BendingModelCube(Cube original, float hinge) {
        super(0, 0, original.minX, original.minY, original.minZ, original.maxX - original.minX, original.maxY - original.minY, original.maxZ - original.minZ, 0.0F, 0.0F, 0.0F, false, 64.0F, 64.0F, Set.of());
        this.original = original;
        this.hinge = hinge;
        this.wristHinge = hinge == 4.0F ? 8.0F : Float.POSITIVE_INFINITY;
        for (Polygon polygon : original.polygons) {
            Vector3fc vector = polygon.normal();
            Vertex[] vertexs = clip(polygon.vertices(), hinge, false);
            if (vertexs.length >= 3) {
                this.faces.add(new Face(vertexs, vector.x(), vector.y(), vector.z(), 0));
            }
            Vertex[] vertexs2 = clip(polygon.vertices(), hinge, true);
            if (Float.isFinite(this.wristHinge)) {
                Vertex[] vertexs3 = clip(vertexs2, this.wristHinge, false);
                Vertex[] vertexs4 = clip(vertexs2, this.wristHinge, true);
                if (vertexs3.length >= 3) {
                    this.faces.add(new Face(vertexs3, vector.x(), vector.y(), vector.z(), 1));
                }
                if (vertexs4.length >= 3) {
                    this.faces.add(new Face(vertexs4, vector.x(), vector.y(), vector.z(), 2));
                }
            } else if (vertexs2.length >= 3) {
                this.faces.add(new Face(vertexs2, vector.x(), vector.y(), vector.z(), 1));
            }
        }
        Vertex vertex = original.polygons[0].vertices()[0];
        float var17 = Float.POSITIVE_INFINITY;
        float var18 = Float.NEGATIVE_INFINITY;
        float var19 = Float.POSITIVE_INFINITY;
        float var20 = Float.NEGATIVE_INFINITY;
        for (Polygon polygon2 : original.polygons) {
            for (Vertex vertex2 : polygon2.vertices()) {
                var17 = Math.min(var17, vertex2.x());
                var18 = Math.max(var18, vertex2.x());
                var19 = Math.min(var19, vertex2.z());
                var20 = Math.max(var20, vertex2.z());
            }
        }
        this.cap(var17, var18, var19, var20, hinge, vertex.u(), vertex.v(), 0, 1);
        if (Float.isFinite(this.wristHinge)) {
            this.cap(var17, var18, var19, var20, this.wristHinge, vertex.u(), vertex.v(), 1, 2);
        }
    }

    static Vertex[] clip(Vertex[] vertexs, float var1, boolean var2) {
        ArrayList<Vertex> vertexs2 = new ArrayList<>(4);
        for (int index = 0; index < vertexs.length; index++) {
            Vertex vertex = vertexs[index];
            Vertex vertex2 = vertexs[(index + 1) % vertexs.length];
            boolean var7 = var2 ? vertex.y() >= var1 : vertex.y() <= var1;
            boolean var8 = var2 ? vertex2.y() >= var1 : vertex2.y() <= var1;
            if (var7) {
                vertexs2.add(vertex);
            }
            if (var7 != var8) {
                float var9 = (var1 - vertex.y()) / (vertex2.y() - vertex.y());
                vertexs2.add(new Vertex(
                    vertex.x() + (vertex2.x() - vertex.x()) * var9, 
                    var1, 
                    vertex.z() + (vertex2.z() - vertex.z()) * var9, 
                    vertex.u() + (vertex2.u() - vertex.u()) * var9, 
                    vertex.v() + (vertex2.v() - vertex.v()) * var9));
            }
        }
        return vertexs2.toArray(Vertex[]::new);
    }

    public void bend(float bend) {
        this.bend(bend, 0.0F);
    }

    public static void duringModelDraw(Runnable runnable) {
        boolean var1 = MODEL_DRAW.get();
        MODEL_DRAW.set(true);
        try {
            runnable.run();
        } finally {
            MODEL_DRAW.set(var1);
        }
    }

    @Override
    public void compile(Pose pose, VertexConsumer vertexConsumer, int var3, int var4, int var5) {
        if (!MODEL_DRAW.get()) {
            this.original.compile(pose, vertexConsumer, var3, var4, var5);
        } else if (Math.abs(this.bend) < 1.0E-4F && Math.abs(this.wrist) < 1.0E-4F) {
            this.original.compile(pose, vertexConsumer, var3, var4, var5);
        } else {
            float var6 = (float) Math.cos(this.bend);
            float var7 = (float) Math.sin(this.bend);
            float var8 = (float) Math.cos(this.wrist);
            float var9 = (float) Math.sin(this.wrist);
            for (Face face : this.faces) {
                float var12 = (face.segment > 0 ? this.bend : 0.0F) + (face.segment == 2 ? this.wrist : 0.0F);
                float var13 = (float) Math.cos(var12);
                float var14 = (float) Math.sin(var12);
                float var15 = face.ny * var13 - face.nz * var14;
                float var16 = face.ny * var14 + face.nz * var13;
                for (int index = 0; index < 4; index++) {
                    Vertex vertex = face.vertices[Math.min(index, face.vertices.length - 1)];
                    float var19 = vertex.y();
                    float var20 = vertex.z();
                    if (face.segment == 2) {
                        float var21 = var19 - this.wristHinge;
                        var19 = this.wristHinge + var21 * var8 - var20 * var9;
                        var20 = var21 * var9 + var20 * var8;
                    }
                    if (face.segment > 0) {
                        float var22 = var19 - this.hinge;
                        var19 = this.hinge + var22 * var6 - var20 * var7;
                        var20 = var22 * var7 + var20 * var6;
                    }
                    vertexConsumer.addVertex(pose, vertex.x() / 16.0F, var19 / 16.0F, var20 / 16.0F)
                        .setColor(var5)
                        .setUv(vertex.u(), vertex.v())
                        .setOverlay(var4)
                        .setLight(var3)
                        .setNormal(pose, face.nx, var15, var16);
                }
            }
        }
    }

    record Face(Vertex[] vertices, float nx, float ny, float nz, int segment) {
    }
}
