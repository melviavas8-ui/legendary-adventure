package klodovka.klaifmvp.render;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

public final class VisibilityVolumes {

    private static final Volume WORLD = new Volume();

    private static final Volume VIEW = new Volume();

    public static boolean viewSegment(float var0, float var1, float var2, float var3, float var4, float var5, double var6) {
        return VIEW.box(
            Math.min(var0, var3) - var6, 
            Math.min(var1, var4) - var6, 
            Math.min(var2, var5) - var6, 
            Math.max(var0, var3) + var6, 
            Math.max(var1, var4) + var6, 
            Math.max(var2, var5) + var6);
    }

    public static boolean visible(AABB bounds) {
        return WORLD.box(bounds.minX, bounds.minY, bounds.minZ, bounds.maxX, bounds.maxY, bounds.maxZ);
    }

    private VisibilityVolumes() {
    }

    public static boolean visible(double var0, double var2, double var4, double var6) {
        return WORLD.box(var0 - var6, var2 - var6, var4 - var6, var0 + var6, var2 + var6, var4 + var6);
    }

    public static boolean visible(Vec3 vector, double var1) {
        return visible(vector.x, vector.y, vector.z, var1);
    }

    public static boolean segment(Vec3 vector, Vec3 vector2, double var2) {
        return WORLD.box(
            Math.min(vector.x, vector2.x) - var2, 
            Math.min(vector.y, vector2.y) - var2, 
            Math.min(vector.z, vector2.z) - var2, 
            Math.max(vector.x, vector2.x) + var2, 
            Math.max(vector.y, vector2.y) + var2, 
            Math.max(vector.z, vector2.z) + var2);
    }

    public static void update(Matrix4fc matrix, Matrix4fc matrix2, Vec3 vector) {
        WORLD.update(matrix, matrix2, vector.x, vector.y, vector.z);
        VIEW.update(matrix, new Matrix4f(), 0.0, 0.0, 0.0);
    }

    public static final class Volume {

        private final Matrix4f matrix;

        private final FrustumIntersection frustum = new FrustumIntersection();

        private double y;

        private boolean ready;

        private double z;

        private double x;

        public Volume() {
            this.matrix = new Matrix4f();
        }

        public boolean box(double var1, double var3, double var5, double var7, double var9, double var11) {
            return !this.ready || 
                this.frustum.testAab(
                (float) (var1 - this.x - 0.05), 
                (float) (var3 - this.y - 0.05), 
                (float) (var5 - this.z - 0.05), 
                (float) (var7 - this.x + 0.05), 
                (float) (var9 - this.y + 0.05), 
                (float) (var11 - this.z + 0.05));
        }

        public void update(Matrix4fc matrix, Matrix4fc matrix2, double x, double y, double z) {
            matrix.mul(matrix2, this.matrix);
            this.frustum.set(this.matrix);
            this.x = x;
            this.y = y;
            this.z = z;
            this.ready = true;
        }
    }
}
