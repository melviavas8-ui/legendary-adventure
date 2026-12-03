package klodovka.klaifmvp.cosmetic;

import java.util.ArrayList;
import java.util.List;
import klodovka.klaifmvp.cosmetic.AnimatedCosmeticModel.Quad;
import org.joml.Vector3f;

final class CrownGeometry {

    private static final float[] UV = new float[] { 0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.5F };

    private static final int METAL = 4278613;

    private static final int EDGE = 10858428;

    private static final int INNER = 2435893;

    private final List<Quad> quads = new ArrayList<>();

    private void stroke(float var1, float var2, float var3, float var4, float var5, float var6, int var7) {
        float var8 = (float) Math.hypot(var3 - var1, var4 - var2);
        float var9 = -(var4 - var2) / var8 * var5;
        float var10 = (var3 - var1) / var8 * var5;
        this.detailFace(
            var7, 
            engraved(var1 - var9, var2 - var10, var6), 
            engraved(var1 + var9, var2 + var10, var6), 
            engraved(var3 + var9, var4 + var10, var6), 
            engraved(var3 - var9, var4 - var10, var6));
    }

    private static Vector3f local(float var0, float var1, float var2, float var3) {
        return new Vector3f((float) (Math.cos(var3) * var0 + Math.sin(var3) * var2), var1, (float) (Math.sin(var3) * var0 - Math.cos(var3) * var2));
    }

    private static float angle(int var0, int var1) {
        return (float) (var0 * Math.PI * 2.0 / var1);
    }

    private void tooth(float var1, float var2) {
        float[][] matrix = new float[][] { { -1.57F, 1.66F }, { -0.85F, 2.38F }, { -0.1F, var2 }, { 0.1F, var2 }, { 0.85F, 2.38F }, { 1.57F, 1.66F } };
        ArrayList list = new ArrayList();
        ArrayList list2 = new ArrayList();
        ArrayList list3 = new ArrayList();
        for (float[] values : matrix) {
            float var11 = 5.0F + 0.16F * (values[1] - 1.66F);
            list.add(local(values[0], values[1], var11, var1));
            list2.add(local(values[0] * 0.84F, 1.8F + (values[1] - 1.66F) * 0.89F, var11 + 0.065F, var1));
            list3.add(local(values[0], values[1], var11 - 0.32F, var1));
        }
        Vector3f vector = local(0.0F, 2.55F, 5.4F, var1);
        Vector3f vector2 = local(0.0F, 2.5F, 4.86F, var1);
        for (int index = 0; index < matrix.length; index++) {
            int var15 = (index + 1) % matrix.length;
            this.detailFace(
                index < 3 ? 9346477 : 6714505, 
                (Vector3f) list.get(index), 
                (Vector3f) list.get(var15), 
                (Vector3f) list2.get(var15), 
                (Vector3f) list2.get(index));
            this.detailFace(index < 3 ? 5859194 : 3423821, (Vector3f) list2.get(index), (Vector3f) list2.get(var15), vector, vector);
            this.detailFace(2435893, (Vector3f) list3.get(var15), (Vector3f) list3.get(index), vector2, vector2);
            this.detailFace(
                index < 3 ? 10858428 : 6254208, 
                (Vector3f) list3.get(index), 
                (Vector3f) list3.get(var15), 
                (Vector3f) list.get(var15), 
                (Vector3f) list.get(index));
        }
    }

    private void detailFace(int var1, Vector3f vector, Vector3f vector2, Vector3f vector3, Vector3f vector4) {
        this.face(var1, false, vector3, vector2, vector, vector4);
    }

    static List<Quad> create() {
        CrownGeometry crownGeometry = new CrownGeometry();
        float[][] matrix = new float[][] { 
            { 4.72F, 0.0F }, { 5.12F, 0.0F }, { 5.28F, 0.16F }, { 5.28F, 0.32F }, { 5.14F, 0.43F }, { 5.14F, 1.38F }, { 5.28F, 1.49F }, { 5.28F, 1.65F }, 
            { 5.08F, 1.82F }, { 4.68F, 1.82F }, { 4.6F, 1.65F }, { 4.6F, 0.18F } };
        int[] values = new int[] { 
            2435893, 10858428, 6582657, 10858428, 4278613, 8754085, 10858428, 7898776, 
            10858428, 5726834, 2435893, 5726834 };
        for (int index = 0; index < 32; index++) {
            float var4 = angle(index, 32);
            float var5 = angle(index + 1, 32);
            for (int index2 = 0; index2 < matrix.length; index2++) {
                float[] values2 = matrix[index2];
                float[] values3 = matrix[(index2 + 1) % matrix.length];
                crownGeometry.face(
                    values[index2], 
                    false, 
                    polar(values2[0], values2[1], var4), 
                    polar(values2[0], values2[1], var5), 
                    polar(values3[0], values3[1], var5), 
                    polar(values3[0], values3[1], var4));
            }
            crownGeometry.face(
                14198527, 
                true, 
                polar(5.145F, 0.5F, var4), 
                polar(5.145F, 0.5F, var5), 
                polar(5.145F, 0.61F, var5), 
                polar(5.145F, 0.61F, var4));
        }
        for (int index3 = 0; index3 < 8; index3++) {
            float var10 = angle(index3, 8);
            crownGeometry.tooth(var10, index3 % 2 == 0 ? 5.0F : 3.85F);
            crownGeometry.engraving(var10 + (float) (Math.PI / 8));
        }
        return List.copyOf(crownGeometry.quads);
    }

    private static Vector3f engraved(float var0, float var1, float var2) {
        return local(var0, var1, 5.148F - Math.abs(var0) * (float) Math.tan(0.09817477042468103), var2);
    }

    private static Vector3f polar(float var0, float var1, float var2) {
        return new Vector3f((float) Math.sin(var2) * var0, var1, -((float) Math.cos(var2)) * var0);
    }

    private void face(int var1, boolean luminous, Vector3f vector, Vector3f vector2, Vector3f vector3, Vector3f vector4) {
        this.quads.add(new Quad(List.of(vector, vector2, vector3, vector4), UV, var1 | 0xFF000000, luminous));
    }

    private void engraving(float var1) {
        this.stroke(-0.54F, 1.23F, 0.0F, 0.86F, 0.045F, var1, 2041392);
        this.stroke(0.0F, 0.86F, 0.54F, 1.23F, 0.045F, var1, 2041392);
        this.stroke(-0.46F, 1.3F, 0.0F, 0.98F, 0.025F, var1, 9148586);
        this.stroke(0.0F, 0.98F, 0.46F, 1.3F, 0.025F, var1, 9148586);
        this.stroke(0.0F, 1.16F, 0.0F, 1.4F, 0.045F, var1, 10267322);
    }
}
