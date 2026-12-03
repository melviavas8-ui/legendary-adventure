package klodovka.klaifmvp.cosmetic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import klodovka.klaifmvp.cosmetic.AnimatedCosmeticModel.Quad;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class WingStructure {

    private final Design design;

    static final float HINGE_X = 6.36603F;

    static final float Z = 3.2519F;

    static final float HINGE_Y = 24.79358F;

    static final float ROOT_X = 2.86603F;

    private final List<Quad> quads = new ArrayList<>();

    private static final float[] UV = new float[] { 0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.5F };

    static final float ROOT_Y = 20.29358F;

    private final WingStyle style;

    private Vector3f surface(float var1, float var2, boolean var3, float var4) {
        float var5 = (var3 ? 6.36603F : 2.86603F) + var1 * ((var3 ? this.design.endX : 6.36603F) - (var3 ? 6.36603F : 2.86603F));
        return this.point(var5, this.top(var5, var3) * (1.0F - var2) + this.bottom(var5, var3) * var2, var3, var4);
    }

    private float bottom(float var1, boolean var2) {
        if (!var2) {
            float var6 = (var1 - 2.86603F) / 3.5000002F;
            return 20.29358F + (this.design.bottom - 20.29358F) * var6 + 1.1F * (float) Math.sin(Math.PI * var6);
        } else {
            float[] values = new float[] { 6.36603F, this.design.bottom, this.design.fingers[0], this.design.fingers[1], this.design.fingers[2], this.design.fingers[3], this.design.endX, this.design.endY };
            for (byte index = 0; index < 6; index += 2) {
                if (var1 <= values[index + 2] + 1.0E-4F) {
                    float var5 = Math.clamp((var1 - values[index]) / (values[index + 2] - values[index]), 0.0F, 1.0F);
                    return values[index + 1] + (values[index + 3] - values[index + 1]) * var5 + this.design.cut * (float) Math.sin(Math.PI * var5);
                }
            }
            return this.design.endY;
        }
    }

    private static List<Vector3f> offset(List<Vector3f> vectors, float var1) {
        return vectors.stream().map(vector -> new Vector3f(vector).add(0.0F, 0.0F, var1)).toList();
    }

    public static Map<String, List<Quad>> create(WingStyle wingStyle) {
        WingStructure wingStructure = new WingStructure(wingStyle);
        wingStructure.surface(false);
        wingStructure.structure(false);
        WingStructure wingStructure2 = new WingStructure(wingStyle);
        wingStructure2.surface(true);
        wingStructure2.structure(true);
        return Map.of(
            "left_wing", 
            List.copyOf(wingStructure.quads), 
            "left_tip", 
            List.copyOf(wingStructure2.quads), 
            "right_wing", 
            mirror(wingStructure.quads), 
            "right_tip", 
            mirror(wingStructure2.quads));
    }

    private WingStructure(WingStyle style) {
        this.style = style;
        this.design = switch(style) {
            case OBSIDIAN ->
                new Design(
                    15.5F, 
                    20.2F, 
                    15.2F, 
                    2.6F, 
                    0.46F, 
                    new float[] { 9.1F, 12.8F, 12.5F, 13.4F }, 
                    2170162, 
                    6770816, 
                    11704779, 
                    4604239, 
                    13873141);
            case INFERNO ->
                new Design(
                    16.8F, 
                    22.1F, 
                    14.8F, 
                    3.3F, 
                    0.36F, 
                    new float[] { 9.4F, 11.1F, 13.7F, 12.3F }, 
                    3349284, 
                    11420474, 
                    14126933, 
                    5319988, 
                    16758378);
            case GLACIER ->
                new Design(
                    14.9F, 
                    23.3F, 
                    15.4F, 
                    1.7F, 
                    0.25F, 
                    new float[] { 9.2F, 12.7F, 12.1F, 15.2F }, 
                    2707818, 
                    8699855, 
                    13953776, 
                    6523805, 
                    13565951);
            case ASTRAL ->
                new Design(
                    16.1F, 
                    19.3F, 
                    14.7F, 
                    3.1F, 
                    0.65F, 
                    new float[] { 9.7F, 10.9F, 13.2F, 12.9F }, 
                    2303550, 
                    6708117, 
                    13019255, 
                    6968951, 
                    14471935);
            default ->
                throw new IllegalArgumentException("Dragon uses the supplied original mesh");
        };
    }

    private void surface(boolean var1) {
        int var2 = var1 ? 30 : 12;
        byte var3 = 14;
        for (int index = 0; index < var2; index++) {
            for (int index2 = 0; index2 < var3; index2++) {
                float var6 = (float) index / var2;
                float var7 = (float) index2 / var3;
                float var8 = (index + 1.0F) / var2;
                float var9 = (index2 + 1.0F) / var3;
                float var10 = (float) Math.pow((var7 + var9) / 2.0F, 0.65);
                float var11 = (float) Math.pow(Math.abs((var6 + var8) / 2.0F - 0.5) * 2.0, 3.0);
                int var12 = mix(this.design.dark, this.design.skin, 0.28F + 0.6F * var10 + 0.1F * (1.0F - var11));
                var12 = shade(var12, 1.0F + 0.035F * (float) Math.sin(var6 * 61.0F + var7 * 37.0F));
                this.add(
                    this.surface(var6, var7, var1, 0.035F), 
                    this.surface(var8, var7, var1, 0.035F), 
                    this.surface(var8, var9, var1, 0.035F), 
                    this.surface(var6, var9, var1, 0.035F), 
                    var12, 
                    false);
                this.add(
                    this.surface(var6, var9, var1, -0.035F), 
                    this.surface(var8, var9, var1, -0.035F), 
                    this.surface(var8, var7, var1, -0.035F), 
                    this.surface(var6, var7, var1, -0.035F), 
                    shade(var12, 0.86F), 
                    false);
            }
        }
    }

    private void horn(Vector3f vector, Vector3f vector2, Vector3f vector3, float var4) {
        ArrayList list = new ArrayList();
        for (int index = 0; index <= 9; index++) {
            float var7 = index / 9.0F;
            list.add(new Vector3f(vector).mul((1.0F - var7) * (1.0F - var7))
                .fma(2.0F * var7 * (1.0F - var7), vector2)
                .fma(var7 * var7, vector3));
        }
        this.tube(list, var4, 0.009F, this.design.rim, false);
    }

    private void add(Vector3f vector, Vector3f vector2, Vector3f vector3, Vector3f vector4, int var5, boolean luminous) {
        ArrayList list = new ArrayList<>(List.of(vector, vector2, vector3, vector4));
        for (int index = 0; index < 4; index++) {
            if (new Vector3f((Vector3fc) list.get(1)).sub((Vector3fc) list.get(0))
                .cross(new Vector3f((Vector3fc) list.get(2)).sub((Vector3fc) list.get(0)))
                .lengthSquared() > 1.0E-12F) {
                this.quads.add(new Quad(List.copyOf(list), UV, var5 | 0xFF000000, luminous));
                return;
            }
            Collections.rotate(list, -1);
        }
    }

    private static List<Quad> mirror(List<Quad> quads) {
        ArrayList list = new ArrayList();
        for (Quad quad : quads) {
            ArrayList list2 = new ArrayList();
            for (int index = 3; index >= 0; index--) {
                Vector3f vector = quad.points().get(index);
                list2.add(new Vector3f(-vector.x, vector.y, vector.z));
            }
            for (int index2 = 0; index2 < 4 && 
                !(new Vector3f((Vector3fc) list2.get(1)).sub((Vector3fc) list2.get(0))
                .cross(new Vector3f((Vector3fc) list2.get(2)).sub((Vector3fc) list2.get(0)))
                .lengthSquared() > 1.0E-12F); index2++) {
                Collections.rotate(list2, -1);
            }
            list.add(new Quad(List.copyOf(list2), UV, quad.color(), quad.luminous()));
        }
        return List.copyOf(list);
    }

    private void tube(List<Vector3f> vectors, float var2, float var3, int var4, boolean luminous) {
        int var6 = var2 < 0.08F ? 4 : 6;
        ArrayList list = new ArrayList();
        for (int index = 0; index < vectors.size(); index++) {
            Vector3f vector = new Vector3f((Vector3fc) vectors.get(Math.min(index + 1, vectors.size() - 1))).sub((Vector3fc) vectors.get(Math.max(0, index - 1)))
                .normalize();
            Vector3f vector2 = new Vector3f(0.0F, 0.0F, 1.0F).cross(vector).normalize();
            Vector3f vector3 = new Vector3f(vector).cross(vector2).normalize();
            float var12 = var2 + (var3 - var2) * index / (vectors.size() - 1.0F);
            Vector3f[] vectors2 = new Vector3f[var6];
            for (int index2 = 0; index2 < var6; index2++) {
                double var15 = index2 * Math.PI * 2.0 / var6;
                vectors2[index2] = new Vector3f((Vector3fc) vectors.get(index)).fma((float) Math.cos(var15) * var12, vector2)
                    .fma((float) Math.sin(var15) * var12, vector3);
            }
            list.add(vectors2);
        }
        for (int index3 = 0; index3 < list.size() - 1; index3++) {
            for (int index4 = 0; index4 < var6; index4++) {
                Vector3f[] vectors3 = (Vector3f[]) list.get(index3);
                Vector3f[] vectors4 = (Vector3f[]) list.get(index3 + 1);
                int index5 = (index4 + 1) % var6;
                this.add(
                    vectors3[index4], 
                    vectors4[index4], 
                    vectors4[index5], 
                    vectors3[index5], 
                    shade(var4, 0.82F + 0.18F * (float) Math.sin(index4 * Math.PI * 2.0 / var6)), 
                    luminous);
            }
        }
        Vector3f[] first = (Vector3f[]) list.getFirst();
        Vector3f[] last = (Vector3f[]) list.getLast();
        for (int index6 = 1; index6 < var6 - 1; index6++) {
            this.add(first[0], first[index6 + 1], first[index6], first[index6], var4, luminous);
            this.add(last[0], last[index6], last[index6 + 1], last[index6 + 1], var4, luminous);
        }
    }

    private float top(float var1, boolean var2) {
        if (!var2) {
            float var5 = (var1 - 2.86603F) / 3.5000002F;
            return 20.29358F + 4.5F * (float) Math.sin(var5 * Math.PI / 2.0);
        } else {
            float var3 = (var1 - 6.36603F) / (this.design.endX - 6.36603F);
            float var4 = this.style == WingStyle.INFERNO ? 1.4F : (this.style == WingStyle.GLACIER ? 0.2F : 0.65F);
            return 24.79358F + (this.design.endY - 24.79358F) * var3 + var4 * (float) Math.sin(Math.PI * var3);
        }
    }

    private static int shade(int var0, float var1) {
        int var2 = -16777216;
        for (int var6 : new int[] { 0, 8, 16 }) {
            var2 |= Math.clamp((long) Math.round((var0 >> var6 & 0xFF) * var1), 0, 255) << var6;
        }
        return var2;
    }

    private void structure(boolean var1) {
        float var2 = var1 ? 6.36603F : 2.86603F;
        float var3 = var1 ? this.design.endX : 6.36603F;
        ArrayList list = new ArrayList();
        ArrayList list2 = new ArrayList();
        for (int index = 0; index <= 32; index++) {
            float var7 = var2 + (var3 - var2) * index / 32.0F;
            list.add(this.point(var7, this.top(var7, var1), var1, 0.0F));
            list2.add(this.point(var7, this.bottom(var7, var1), var1, 0.0F));
        }
        this.tube(list, var1 ? 0.28F : 0.34F, var1 ? 0.045F : 0.24F, this.design.metal, false);
        this.tube(offset(list, 0.17F), 0.075F, 0.025F, this.design.rim, false);
        this.tube(list2, 0.115F, 0.085F, this.design.rim, false);
        if (!var1) {
            this.tube(
                List.of(new Vector3f(1.25F, 21.0F, 1.65F), new Vector3f(2.2F, 20.5F, 2.4F), new Vector3f(2.86603F, 20.29358F, 3.2519F)), 
                0.26F, 
                0.23F, 
                this.design.metal, 
                false);
            ArrayList list3 = new ArrayList();
            for (int index2 = 0; index2 <= 16; index2++) {
                double var15 = index2 * Math.PI * 2.0 / 16.0;
                list3.add(new Vector3f(2.86603F + (float) Math.cos(var15) * 0.5F, 20.29358F + (float) Math.sin(var15) * 0.55F, 3.2519F));
            }
            this.tube(list3, 0.12F, 0.12F, this.design.metal, false);
            this.horn(new Vector3f(6.36603F, 24.79358F, 3.2519F), new Vector3f(5.86603F, 26.39358F, 3.4519F), new Vector3f(5.0660305F, 27.093578F, 3.3019F), 0.28F);
            this.vein(
                this.surface(0.15F, 0.05F, false, 0.1F), 
                this.surface(0.75F, 0.75F, false, 0.1F), 
                false, 
                0.07F, 
                this.design.metal, 
                false);
        } else {
            for (int index3 = 0; index3 < 2; index3++) {
                Vector3f vector = new Vector3f(6.42603F, 24.693579F, 3.3518999F);
                Vector3f vector2 = new Vector3f(this.design.fingers[index3 * 2], this.design.fingers[index3 * 2 + 1], 3.3518999F);
                this.vein(vector, vector2, true, 0.23F, this.design.metal, false);
                this.horn(vector2, new Vector3f(vector2).add(0.15F, -0.7F, 0.1F), new Vector3f(vector2).add(-0.18F, -1.1F, -0.05F), 0.14F);
            }
            Vector3f vector3 = new Vector3f(this.design.endX, this.design.endY, 3.2519F);
            this.horn(vector3, new Vector3f(vector3).add(0.7F, 0.65F, 0.05F), new Vector3f(vector3).add(0.5F, 1.4F, 0.05F), 0.16F);
        }
    }

    private static int mix(int var0, int var1, float var2) {
        int var3 = -16777216;
        for (int var7 : new int[] { 0, 8, 16 }) {
            var3 |= Math.clamp((long) Math.round((var0 >> var7 & 0xFF) * (1.0F - var2) + (var1 >> var7 & 0xFF) * var2), 0, 255) << var7;
        }
        return var3;
    }

    private void vein(Vector3f vector, Vector3f vector2, boolean var3, float var4, int var5, boolean luminous) {
        ArrayList list = new ArrayList();
        for (int index = 0; index <= 14; index++) {
            float var9 = index / 14.0F;
            float var10 = vector.x + (vector2.x - vector.x) * var9;
            float var11 = vector.y + (vector2.y - vector.y) * var9;
            var10 += 0.12F * (float) Math.sin(Math.PI * var9);
            Vector3f vector3 = this.point(var10, var11, var3, 0.13F);
            list.add(vector3);
        }
        this.tube(list, var4, var4 * 0.35F, var5, luminous);
    }

    private Vector3f point(float var1, float var2, boolean var3, float var4) {
        float var5 = var3 ? 6.36603F : 2.86603F;
        float var6 = var3 ? this.design.endX : 6.36603F;
        float var7 = Math.clamp((var1 - var5) / (var6 - var5), 0.0F, 1.0F);
        float var8 = this.top(var1, var3) - this.bottom(var1, var3);
        float var9 = var8 > 1.0E-4 ? Math.clamp((this.top(var1, var3) - var2) / var8, 0.0F, 1.0F) : 0.0F;
        float var10 = this.design.bow * (float) (Math.sin(var7 * Math.PI) * Math.sin(var9 * Math.PI));
        return new Vector3f(var1, var2, 3.2519F + var10 + var4);
    }

    record Design(float endX, float endY, float bottom, float cut, float bow, float[] fingers, int dark, int skin, int rim, int metal, int light) {
    }
}
