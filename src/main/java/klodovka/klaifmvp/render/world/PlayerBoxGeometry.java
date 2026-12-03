package klodovka.klaifmvp.render.world;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class PlayerBoxGeometry {

    private static final int[][] EDGES = new int[][] { 
        { 0, 1 }, { 1, 2 }, { 2, 3 }, { 3, 0 }, { 4, 5 }, { 5, 6 }, { 6, 7 }, { 7, 4 }, 
        { 0, 4 }, { 1, 5 }, { 2, 6 }, { 3, 7 } };

    private final List<Face> faces;

    private final List<Segment> lines = new ArrayList<>();

    public void clear() {
        this.lines.clear();
        this.faces.clear();
    }

    public List<Face> faces() {
        return this.faces;
    }

    private void addEdge(Vec3 vector, Vec3 vector2, int color, String var4) {
        double var5 = vector.distanceTo(vector2);
        if (!(var5 <= 1.0E-8)) {
            if ("Углы".equals(var4)) {
                this.lines.add(new Segment(vector, vector.lerp(vector2, 0.24), color));
                this.lines.add(new Segment(vector.lerp(vector2, 0.76), vector2, color));
            } else if ("Пунктир".equals(var4)) {
                int var7 = Math.max(1, (int) Math.round((var5 + 0.08) / 0.2));
                double var8 = (var5 - 0.08 * (var7 - 1)) / var7;
                for (int index = 0; index < var7; index++) {
                    double var11 = index * (var8 + 0.08);
                    this.lines.add(new Segment(vector.lerp(vector2, var11 / var5), vector.lerp(vector2, (var11 + var8) / var5), color));
                }
            } else {
                this.lines.add(new Segment(vector, vector2, color));
            }
        }
    }

    public PlayerBoxGeometry() {
        this.faces = new ArrayList<>();
    }

    public List<Segment> lines() {
        return this.lines;
    }

    public void add(AABB bounds, int var2, String var3, boolean var4) {
        if (Double.isFinite(bounds.minX + bounds.minY + bounds.minZ + bounds.maxX + bounds.maxY + bounds.maxZ)) {
            Vec3[] vectors = new Vec3[] { new Vec3(bounds.minX, bounds.minY, bounds.minZ), new Vec3(bounds.maxX, bounds.minY, bounds.minZ), new Vec3(bounds.maxX, bounds.minY, bounds.maxZ), new Vec3(bounds.minX, bounds.minY, bounds.maxZ), new Vec3(bounds.minX, bounds.maxY, bounds.minZ), new Vec3(bounds.maxX, bounds.maxY, bounds.minZ), new Vec3(bounds.maxX, bounds.maxY, bounds.maxZ), new Vec3(bounds.minX, bounds.maxY, bounds.maxZ) };
            int aColor = 0xFF000000 | var2 & 16777215;
            if (var4) {
                int aColor2 = 318767104 | aColor & 16777215;
                this.faces.add(new Face(vectors[0], vectors[1], vectors[2], vectors[3], aColor, aColor, aColor, aColor));
                this.faces.add(new Face(vectors[4], vectors[7], vectors[6], vectors[5], aColor2, aColor2, aColor2, aColor2));
                for (int index = 0; index < 4; index++) {
                    int index2 = (index + 1) % 4;
                    this.faces.add(new Face(
                        vectors[index], 
                        vectors[index + 4], 
                        vectors[index2 + 4], 
                        vectors[index2], 
                        aColor, 
                        aColor2, 
                        aColor2, 
                        aColor));
                }
            }
            for (int[] values : EDGES) {
                this.addEdge(vectors[values[0]], vectors[values[1]], aColor, var3);
            }
        }
    }

    public record Face(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int aColor, int bColor, int cColor, int dColor) {
    }

    public record Segment(Vec3 start, Vec3 end, int color) {
    }
}
