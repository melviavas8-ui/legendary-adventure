package klodovka.klaifmvp.cosmetic;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import klodovka.klaifmvp.cosmetic.AnimatedCosmeticModel.Quad;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class WingGeometry {

    private final List<Quad> tip;

    private final List<Quad> main = new ArrayList<>();

    private static final float HINGE = 6.36603F;

    private static final float Z = 3.2519F;

    private static void emit(List<Vertex> vertexs, List<Quad> quads, int var2) {
        for (int index = 1; index + 1 < vertexs.size(); index++) {
            Vertex vertex = (Vertex) vertexs.get(0);
            Vertex vertex2 = (Vertex) vertexs.get(index);
            Vertex vertex3 = (Vertex) vertexs.get(index + 1);
            if (!(new Vector3f(vertex2.p).sub(vertex.p).cross(new Vector3f(vertex3.p).sub(vertex.p)).lengthSquared() < 1.0E-12F)) {
                quads.add(new Quad(List.of(vertex.p, vertex2.p, vertex3.p, vertex3.p), new float[] { vertex.u, vertex.v, vertex2.u, vertex2.v, vertex3.u, vertex3.v, vertex3.u, vertex3.v }, var2 | 0xFF000000, false));
                quads.add(new Quad(List.of(vertex3.p, vertex2.p, vertex.p, vertex.p), new float[] { vertex3.u, vertex3.v, vertex2.u, vertex2.v, vertex.u, vertex.v, vertex.u, vertex.v }, var2 | 0xFF000000, false));
            }
        }
    }

    private Vertex lobePoint(
        float[] values, 
        float var2, 
        float var3, 
        float var4, 
        float var5, 
        float var6, 
        float var7, 
        float var8, 
        float var9) {
        float var10 = var2 + (values[0] - var2) * var4;
        float var11 = var3 + (values[1] - var3) * var4;
        float var12 = 1.0F - 0.015F * (float) Math.pow(Math.sin((float) Math.atan2(var11 - var3, var10 - var2) * 14.0F), 2.0) * var4 * var4 * var4;
        var10 = var2 + (var10 - var2) * var12;
        var11 = var3 + (var11 - var3) * var12;
        return this.vertex(
            var10, 
            var11, 
            var9 * (1.0F - var4 * var4), 
            2, 
            (var10 - var5) / (var7 - var5), 
            1.0F - (var11 - var6) / (var8 - var6));
    }

    private static int shade(int var0, float var1) {
        int var2 = -16777216;
        for (int var6 : new int[] { 0, 8, 16 }) {
            var2 |= Math.clamp((long) Math.round((var0 >> var6 & 0xFF) * var1), 0, 255) << var6;
        }
        return var2;
    }

    private void tube(List<Vector3f> vectors, float var2, float var3, int var4) {
        byte var5 = 8;
        for (int index = 0; index < vectors.size() - 1; index++) {
            for (int index2 = 0; index2 < var5; index2++) {
                this.quad(
                    this.tubePoint(
                    vectors, 
                    index, 
                    index2, 
                    var2, 
                    var3), 
                    this.tubePoint(
                    vectors, 
                    index + 1, 
                    index2, 
                    var2, 
                    var3), 
                    this.tubePoint(
                    vectors, 
                    index + 1, 
                    index2 + 1, 
                    var2, 
                    var3), 
                    this.tubePoint(
                    vectors, 
                    index, 
                    index2 + 1, 
                    var2, 
                    var3), 
                    var4);
            }
        }
    }

    private static List<Vertex> clip(List<Vertex> vertexs, boolean var1) {
        ArrayList<Vertex> vertexs2 = new ArrayList();
        for (int index = 0; index < vertexs.size(); index++) {
            Vertex vertex = (Vertex) vertexs.get(index);
            Vertex vertex2 = (Vertex) vertexs.get((index + 1) % vertexs.size());
            boolean var6 = var1 ? vertex.p.x >= 6.36603F : vertex.p.x <= 6.36603F;
            boolean var7 = var1 ? vertex2.p.x >= 6.36603F : vertex2.p.x <= 6.36603F;
            if (var6) {
                vertexs2.add(vertex);
            }
            if (var6 != var7) {
                float var8 = (6.36603F - vertex.p.x) / (vertex2.p.x - vertex.p.x);
                Vector3f vector = new Vector3f(vertex.p).lerp(vertex2.p, var8);
                vector.x = 6.36603F;
                vector.z = 3.2519F;
                vertexs2.add(new Vertex(vector, vertex.u + (vertex2.u - vertex.u) * var8, vertex.v + (vertex2.v - vertex.v) * var8));
            }
        }
        return vertexs2;
    }

    public WingGeometry() {
        this.tip = new ArrayList<>();
    }

    private void feather(float var1, float var2, float var3, float var4, float var5, float var6, float var7, int var8) {
        byte var9 = 10;
        byte var10 = 3;
        for (int index = 0; index < var9; index++) {
            for (int index2 = 0; index2 < var10; index2++) {
                float var13 = (float) index / var9;
                float var14 = (index + 1.0F) / var9;
                float var15 = -1.0F + (float) (2 * index2) / var10;
                float var16 = -1.0F + 2.0F * (index2 + 1.0F) / var10;
                this.quad(
                    this.featherPoint(
                    var1, 
                    var2, 
                    var3, 
                    var4, 
                    var5, 
                    var6, 
                    var7, 
                    var13, 
                    var15), 
                    this.featherPoint(
                    var1, 
                    var2, 
                    var3, 
                    var4, 
                    var5, 
                    var6, 
                    var7, 
                    var14, 
                    var15), 
                    this.featherPoint(
                    var1, 
                    var2, 
                    var3, 
                    var4, 
                    var5, 
                    var6, 
                    var7, 
                    var14, 
                    var16), 
                    this.featherPoint(
                    var1, 
                    var2, 
                    var3, 
                    var4, 
                    var5, 
                    var6, 
                    var7, 
                    var13, 
                    var16), 
                    shade(var8, 0.76F + 0.24F * (index + 0.5F) / var9));
            }
        }
    }

    private void face(Vertex vertex, Vertex vertex2, Vertex vertex3, int var4) {
        var vertexs = List.of(vertex, vertex2, vertex3);
        emit(clip(vertexs, false), this.main, var4);
        emit(clip(vertexs, true), this.tip, var4);
    }

    private Vertex tubePoint(List<Vector3f> vectors, int var2, int var3, float var4, float var5) {
        Vector3f vector = new Vector3f((Vector3fc) vectors.get(Math.min(var2 + 1, vectors.size() - 1))).sub((Vector3fc) vectors.get(Math.max(0, var2 - 1)))
            .normalize();
        Vector3f vector2 = new Vector3f(0.0F, 0.0F, 1.0F).cross(vector).normalize();
        Vector3f vector3 = new Vector3f(vector).cross(vector2).normalize();
        float var9 = var2 / (vectors.size() - 1.0F);
        float var10 = var4 * (1.0F - var9) + var5 * var9;
        double var11 = var3 * Math.PI / 4.0;
        Vector3f vector4 = new Vector3f((Vector3fc) vectors.get(var2)).fma(var10 * (float) Math.cos(var11), vector2)
            .fma(var10 * (float) Math.sin(var11), vector3);
        return this.vertex(vector4.x, vector4.y, vector4.z, 3, var3 / 8.0F, var9);
    }

    private void panel(float[][] matrix, float var2, float var3, int var4) {
        float var5 = 0.0F;
        float var6 = 0.0F;
        for (float[] values : matrix) {
            var5 += values[0];
            var6 += values[1];
        }
        float var14 = var5 / matrix.length;
        float var15 = var6 / matrix.length;
        for (int index = 0; index < matrix.length; index++) {
            float[] values2 = matrix[index];
            float[] values3 = matrix[(index + 1) % matrix.length];
            Vertex vertex = this.metal(values2[0], values2[1], var2);
            Vertex vertex2 = this.metal(values3[0], values3[1], var2);
            Vertex vertex3 = this.metal(var14 + (values2[0] - var14) * 0.91F, var15 + (values2[1] - var15) * 0.91F, var2 + var3);
            Vertex vertex4 = this.metal(var14 + (values3[0] - var14) * 0.91F, var15 + (values3[1] - var15) * 0.91F, var2 + var3);
            this.quad(vertex, vertex2, vertex4, vertex3, shade(var4, 1.13F));
            this.face(vertex3, vertex4, this.metal(var14, var15, var2 + var3), var4);
            this.face(this.metal(var14, var15, var2), vertex2, vertex, shade(var4, 0.67F));
        }
    }

    private Vertex vertex(float var1, float var2, float var3, int var4, float var5, float var6) {
        float var7 = Math.min(1.0F, Math.abs(var1 - 6.36603F) / 0.7F);
        float u = var4 % 2 * 0.5F + 0.007F + 0.486F * Math.clamp(var5, 0.0F, 1.0F);
        float v = var4 / 2 * 0.5F + 0.007F + 0.486F * Math.clamp(var6, 0.0F, 1.0F);
        return new Vertex(new Vector3f(var1, var2, 3.2519F + var3 * var7), u, v);
    }

    private Vertex membrane(float var1, float var2) {
        float var3 = 2.86F + 17.539999F * var1;
        float var4 = this.upper(var3) * (1.0F - var2) + this.lower(var3) * var2;
        float var5 = 0.8F * (float) (Math.sin(var1 * Math.PI) * Math.sin(var2 * Math.PI));
        return this.vertex(var3, var4, var5, 3, var1, var2);
    }

    private Vertex metal(float var1, float var2, float var3) {
        return this.vertex(var1, var2, var3, 1, (var1 - 1.0F) / 22.0F, (var2 - 8.0F) / 24.0F);
    }

    private void revenant() {
        byte var1 = 36;
        byte var2 = 8;
        for (int index = 0; index < var1; index++) {
            for (int index2 = 0; index2 < var2; index2++) {
                float var5 = (float) index / var1;
                float var6 = (index + 1.0F) / var1;
                float var7 = (float) index2 / var2;
                float var8 = (index2 + 1.0F) / var2;
                this.quad(
                    this.membrane(var5, var7), 
                    this.membrane(var6, var7), 
                    this.membrane(var6, var8), 
                    this.membrane(var5, var8), 
                    shade(12826032, 0.86F + 0.13F * (index2 + 0.5F) / var2));
            }
        }
        ArrayList list = new ArrayList();
        for (int index3 = 0; index3 <= 30; index3++) {
            float var17 = 2.86F + 17.539999F * index3 / 30.0F;
            list.add(new Vector3f(var17, this.upper(var17), 0.1F));
        }
        this.tube(list, 0.36F, 0.07F, 11906206);
        for (float[] values : new float[][] { { 6.6F, 11.8F }, { 11.3F, 11.0F }, { 16.1F, 17.2F } }) {
            ArrayList list2 = new ArrayList();
            for (int index4 = 0; index4 <= 16; index4++) {
                float var10 = index4 / 16.0F;
                float var11 = 6.1F + (values[0] - 6.1F) * var10;
                float var12 = 25.0F + (values[1] - 25.0F) * var10;
                list2.add(new Vector3f(var11 + 0.35F * (float) Math.sin(var10 * Math.PI), var12, 0.12F + 0.26F * (float) Math.sin(var10 * Math.PI)));
            }
            this.tube(list2, 0.19F, 0.055F, 9668473);
        }
        ArrayList list3 = new ArrayList();
        for (int index5 = 0; index5 <= 12; index5++) {
            float var21 = index5 / 12.0F;
            list3.add(new Vector3f(6.1F - 1.1F * var21, 24.9F + 3.4F * var21, 0.12F + 0.45F * var21 * var21));
        }
        this.tube(list3, 0.28F, 0.015F, 12760995);
    }

    private float upper(float var1) {
        if (var1 <= 6.36603F) {
            float var3 = (var1 - 2.86F) / 3.5060303F;
            return 20.3F + 4.49358F * (float) Math.sin(var3 * Math.PI / 2.0);
        } else {
            float var2 = (var1 - 6.36603F) / 14.03397F;
            return 24.79358F + 0.80642F * var2 + 4.5F * (float) Math.sin(var2 * Math.PI);
        }
    }

    private float lower(float var1) {
        float[][] matrix = new float[][] { { 2.86F, 20.3F }, { 6.6F, 11.8F }, { 11.3F, 11.0F }, { 16.1F, 17.2F }, { 20.4F, 25.6F } };
        for (int index = 0; index < matrix.length - 1; index++) {
            if (var1 <= matrix[index + 1][0] + 0.001F) {
                float var4 = Math.clamp((var1 - matrix[index][0]) / (matrix[index + 1][0] - matrix[index][0]), 0.0F, 1.0F);
                return matrix[index][1] * (1.0F - var4) + matrix[index + 1][1] * var4 + 2.8F * (float) Math.sin(var4 * Math.PI);
            }
        }
        return 25.6F;
    }

    private void butterfly() {
        float[][] matrix = this.outline(new float[][] { 
            { 3.1F, 20.2F }, { 4.2F, 25.8F }, { 9.5F, 30.7F }, { 17.8F, 30.1F }, { 21.1F, 30.0F }, { 20.8F, 28.1F }, { 19.1F, 25.0F }, { 17.1F, 21.7F }, 
            { 10.0F, 19.4F }, { 3.1F, 20.2F } });
        float[][] matrix2 = this.outline(new float[][] { 
            { 3.3F, 20.2F }, { 7.0F, 21.1F }, { 13.0F, 20.3F }, { 15.3F, 17.1F }, { 18.3F, 12.0F }, { 12.0F, 8.5F }, { 8.6F, 10.7F }, { 5.1F, 12.1F }, 
            { 3.0F, 16.5F }, { 3.3F, 20.2F } });
        this.lobe(matrix, 11.0F, 24.9F, 3.1F, 19.4F, 21.1F, 30.7F, 0.6F);
        this.lobe(matrix2, 9.0F, 16.0F, 3.0F, 8.5F, 18.3F, 21.1F, 0.42F);
    }

    private void mecha() {
        this.panel(new float[][] { { 2.1F, 20.3F }, { 2.1F, 22.1F }, { 6.4F, 25.7F }, { 11.0F, 26.4F }, { 11.4F, 25.4F }, { 6.8F, 24.2F }, { 3.5F, 20.1F } }, 0.2F, 0.38F, 11581119);
        for (int index = 0; index < 5; index++) {
            float var2 = index / 4.0F;
            float var3 = 5.0F + 2.4F * var2;
            float var4 = 24.6F - 1.8F * var2;
            float var5 = 21.4F - 5.8F * var2;
            float var6 = 26.2F - 14.1F * var2;
            float var7 = var5 - var3;
            float var8 = var6 - var4;
            float var9 = (float) Math.hypot(var7, var8);
            float var10 = -var8 / var9;
            float var11 = var7 / var9;
            float var12 = 0.88F + 0.18F * var2;
            this.panel(new float[][] { { var3 + var10 * var12, var4 + var11 * var12 }, { var3 + var7 * 0.76F + var10 * var12, var4 + var8 * 0.76F + var11 * var12 }, { var5 + var10 * var12 * 0.36F, var6 + var11 * var12 * 0.36F }, { var5 - var10 * var12 * 0.42F, var6 - var11 * var12 * 0.42F }, { var3 + var7 * 0.7F - var10 * var12 * 0.8F, var4 + var8 * 0.7F - var11 * var12 * 0.8F }, { var3 - var10 * var12, var4 - var11 * var12 } }, 0.25F + index * 0.035F, 0.23F, index % 2 == 0 ? 12041669 : 9674412);
            for (int index2 = 0; index2 < 2; index2++) {
                float var14 = 0.23F + index2 * 0.37F;
                float var15 = var14 + 0.24F;
                float var16 = 0.12F;
                this.panel(new float[][] { { var3 + var7 * var14 + var10 * var16, var4 + var8 * var14 + var11 * var16 }, { var3 + var7 * var15 + var10 * var16, var4 + var8 * var15 + var11 * var16 }, { var3 + var7 * var15 - var10 * var16, var4 + var8 * var15 - var11 * var16 }, { var3 + var7 * var14 - var10 * var16, var4 + var8 * var14 - var11 * var16 } }, 0.51F + index * 0.035F, 0.012F, 5398123);
            }
            this.disc(var3 + var7 * 0.12F, var4 + var8 * 0.12F, 0.22F, 0.59F + index * 0.035F, 10989497);
        }
        this.disc(3.15F, 21.6F, 0.8F, 0.66F, 9016223);
        this.disc(3.15F, 21.6F, 0.47F, 0.7F, 5134951);
        this.disc(3.15F, 21.6F, 0.2F, 0.74F, 11779009);
    }

    private float[][] outline(float[][] matrix) {
        ArrayList<float[]> valuesList = new ArrayList<>();
        for (byte index = 0; index + 3 < matrix.length; index += 3) {
            for (int index2 = 0; index2 < 20; index2++) {
                float var5 = index2 / 20.0F;
                float var6 = 1.0F - var5;
                float[] values = new float[2];
                for (int index3 = 0; index3 < 2; index3++) {
                    values[index3] = var6 * var6 * var6 * matrix[index][index3] + 3.0F * var6 * var6 * var5 * matrix[index + 1][index3] + 3.0F * var6 * var5 * var5 * matrix[index + 2][index3] + var5 * var5 * var5 * matrix[index + 3][index3];
                }
                valuesList.add(values);
            }
        }
        return valuesList.toArray(float[][]::new);
    }

    private void quad(Vertex vertex, Vertex vertex2, Vertex vertex3, Vertex vertex4, int var5) {
        this.face(vertex, vertex2, vertex3, var5);
        this.face(vertex, vertex3, vertex4, var5);
    }

    private void lobe(float[][] matrix, float var2, float var3, float var4, float var5, float var6, float var7, float var8) {
        for (int index = 0; index < matrix.length; index++) {
            for (int index2 = 0; index2 < 9; index2++) {
                float var11 = index2 / 9.0F;
                float var12 = (index2 + 1.0F) / 9.0F;
                Vertex vertex = this.lobePoint(matrix[index], var2, var3, var11, var4, var5, var6, var7, var8);
                Vertex vertex2 = this.lobePoint(matrix[(index + 1) % matrix.length], var2, var3, var11, var4, var5, var6, var7, var8);
                Vertex vertex3 = this.lobePoint(matrix[(index + 1) % matrix.length], var2, var3, var12, var4, var5, var6, var7, var8);
                Vertex vertex4 = this.lobePoint(matrix[index], var2, var3, var12, var4, var5, var6, var7, var8);
                float var17 = Math.max(0.0F, ((var11 + var12) * 0.5F - 0.79F) / 0.21F);
                float var18 = 0.97F + 0.045F * (float) Math.sin(index * 0.73F);
                this.quad(vertex, vertex2, vertex3, vertex4, shade(14345698, var18 * (1.0F - 0.56F * var17 * var17)));
            }
        }
    }

    private void seraph() {
        for (int index = 0; index < 10; index++) {
            float var2 = index / 9.0F;
            this.feather(
                6.7F + 4.4F * var2, 
                24.2F + 1.15F * var2, 
                12.2F + 8.6F * var2, 
                10.0F + 14.2F * var2, 
                1.0F + 0.2F * var2, 
                0.15F, 
                0.75F - 0.8F * var2, 
                15723750);
        }
        for (int index2 = 0; index2 < 7; index2++) {
            float var6 = index2 / 6.0F;
            this.feather(3.5F + 3.8F * var6, 21.7F + 3.0F * var6, 5.8F + 7.3F * var6, 10.5F + 4.4F * var6, 0.93F, 0.35F, 0.52F, 14145491);
        }
        for (int index3 = 0; index3 < 9; index3++) {
            float var7 = index3 / 8.0F;
            this.feather(3.2F + 7.0F * var7, 21.7F + 4.2F * var7, 5.0F + 10.0F * var7, 17.0F + 6.4F * var7, 0.79F, 0.72F, 0.44F, 15789802);
        }
        for (int index4 = 0; index4 < 7; index4++) {
            float var8 = index4 / 6.0F;
            this.feather(2.8F + 6.6F * var8, 21.1F + 4.8F * var8, 4.5F + 7.4F * var8, 19.5F + 5.1F * var8, 0.65F, 1.06F, 0.3F, 15000799);
        }
    }

    public static Map<String, List<Quad>> create(WingStyle wingStyle) {
        WingGeometry wingGeometry = new WingGeometry();
        switch(wingStyle) {
            case SERAPH:
                wingGeometry.seraph();
                break;
            case BUTTERFLY:
                wingGeometry.butterfly();
                break;
            case MECHA:
                wingGeometry.mecha();
                break;
            case REVENANT:
                wingGeometry.revenant();
                break;
            default:
                throw new IllegalArgumentException("Unsupported wing: " + wingStyle);
        }
        return Map.of(
            "left_wing", 
            List.copyOf(wingGeometry.main), 
            "left_tip", 
            List.copyOf(wingGeometry.tip), 
            "right_wing", 
            mirror(wingGeometry.main), 
            "right_tip", 
            mirror(wingGeometry.tip));
    }

    private static List<Quad> mirror(List<Quad> quads) {
        ArrayList list = new ArrayList();
        for (Quad quad : quads) {
            Vector3f vector = quad.points().get(0);
            Vector3f vector2 = quad.points().get(1);
            Vector3f vector3 = quad.points().get(2);
            Vector3f vector4 = new Vector3f(-vector3.x, vector3.y, vector3.z);
            Vector3f vector5 = new Vector3f(-vector2.x, vector2.y, vector2.z);
            Vector3f vector6 = new Vector3f(-vector.x, vector.y, vector.z);
            float[] values = quad.uv();
            list.add(new Quad(List.of(vector4, vector5, vector6, vector6), new float[] { values[4], values[5], values[2], values[3], values[0], values[1], values[0], values[1] }, quad.color(), false));
        }
        return List.copyOf(list);
    }

    private Vertex featherPoint(
        float var1, 
        float var2, 
        float var3, 
        float var4, 
        float var5, 
        float var6, 
        float var7, 
        float var8, 
        float var9) {
        float var10 = var3 - var1;
        float var11 = var4 - var2;
        float var12 = (float) Math.hypot(var10, var11);
        float var13 = -var11 / var12;
        float var14 = var10 / var12;
        float var15 = var7 * (float) Math.sin(var8 * Math.PI);
        float var16 = (float) Math.sqrt(Math.max(0.0, 1.0 - Math.pow((var8 - 0.4F) / 0.6F, 2.0)));
        var16 *= 0.35F + 0.65F * Math.min(1.0F, var8 * 6.0F);
        float var17 = var5 * var16 * var9 * (var9 < 0.0F ? 0.76F : 1.0F);
        var17 *= 1.0F - 0.028F * (float) Math.pow(Math.sin(var8 * 57.0F + var3), 8.0);
        float var18 = var6 + 0.28F * (1.0F - var9 * var9) * (float) Math.sin(var8 * Math.PI) + 0.24F * var8 * var8;
        return this.vertex(
            var1 + var10 * var8 + var13 * (var15 + var17), 
            var2 + var11 * var8 + var14 * (var15 + var17), 
            var18, 
            0, 
            (var9 + 1.0F) / 2.0F, 
            1.0F - var8);
    }

    private void disc(float var1, float var2, float var3, float var4, int var5) {
        float[][] matrix = new float[16][2];
        for (int index = 0; index < matrix.length; index++) {
            double var8 = index * Math.PI * 2.0 / matrix.length;
            matrix[index] = new float[] { var1 + var3 * (float) Math.cos(var8), var2 + var3 * (float) Math.sin(var8) };
        }
        this.panel(matrix, var4, 0.08F, var5);
    }

    record Vertex(Vector3f p, float u, float v) {
    }
}
