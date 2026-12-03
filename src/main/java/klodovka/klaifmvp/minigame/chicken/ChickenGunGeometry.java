package klodovka.klaifmvp.minigame.chicken;

import java.util.Arrays;
import java.util.List;
import org.joml.Matrix4f;

public final class ChickenGunGeometry {

    private final Matrix4f pose = new Matrix4f();

    private static final float[] UNIT_EGG = unitEgg();

    private Mesh mesh;

    public void arena(Mesh mesh, List<String> list) {
        this.begin(mesh);
        for (int index = -3; index < 19; index++) {
            for (int index2 = -3; index2 < 19; index2++) {
                int var5 = Math.floorMod(index2 * 7919 + index * 104729, 11);
                int var6 = 0xFF000000 | 143 + var5 << 16 | 171 + var5 << 8 | 91 + var5;
                if ((index2 == 7 || index2 == 8) && index > 0 && index < 15) {
                    var6 = -2834540;
                }
                this.quad(index2, 0.0, index + 1, index2 + 1, 0.0, index + 1, index2 + 1, 0.0, index, index2, 0.0, index, var6);
            }
        }
        for (int index3 = 0; index3 < list.size(); index3++) {
            for (int index4 = 0; index4 < ((String) list.get(index3)).length(); index4++) {
                char var14 = ((String) list.get(index3)).charAt(index4);
                if (var14 != '0') {
                    boolean var15 = index4 == 0 || index3 == 0 || index4 == 15 || index3 == 15;
                    if (var14 != '2') {
                        double var16 = var15 ? 2.1 : 1.55;
                        this.box(index4 + 0.5, var16 / 2.0, index3 + 0.5, 1.0, var16, 1.0, -3229558);
                        this.box(index4 + 0.5, var16, index3 + 0.5, 1.04, 0.09, 1.04, -1518682);
                        for (double var9 = 0.38; var9 < var16; var9 += 0.4) {
                            this.box(index4 + 0.5, var9, index3 + 0.5, 1.002, 0.022, 1.002, -5269394);
                        }
                    } else {
                        this.box(index4 + 0.5, 0.58, index3 + 0.5, 0.98, 1.16, 0.98, -5146045);
                        for (int index5 = 0; index5 < 3; index5++) {
                            double var8 = 0.18 + index5 * 0.39;
                            this.box(index4 + 0.5, var8, index3 + 0.5, 1.005, 0.045, 1.005, -8170450);
                        }
                        this.box(index4 + 0.13, 0.58, index3 + 0.5, 0.075, 1.17, 1.01, -3303594);
                        this.box(index4 + 0.87, 0.58, index3 + 0.5, 0.075, 1.17, 1.01, -3303594);
                    }
                }
            }
        }
        this.barn(-2.0, 6.0, 3.5, 5.0);
        this.barn(10.0, 18.0, 5.0, 3.5);
        for (int index6 = 0; index6 < 4; index6++) {
            this.transform(-2.0, 0.0, 1 + index6 * 4, 0.0);
            this.box(0.0, 1.0, 0.0, 0.22, 2.0, 0.22, -7707842);
            this.egg(0.0, 2.25, 0.0, 1.0, 1.05, 1.0, -10913219);
            this.egg(0.45, 2.7, 0.2, 0.7, 0.75, 0.7, -9202615);
        }
        this.transform(0.0, 0.0, 0.0, 0.0);
        this.box(8.0, 7.0, 23.0, 14.0, 0.65, 2.0, -1904911);
        this.box(-7.0, 6.0, 7.0, 4.0, 0.6, 8.0, -2627604);
    }

    private static float[] unitEgg() {
        float[] values = new float[1764];
        int var1 = 0;
        for (int index = 0; index < 8; index++) {
            for (int index2 = 0; index2 < 14; index2++) {
                double var4 = (-Math.PI / 2) + Math.PI * index / 8.0;
                double var6 = (-Math.PI / 2) + Math.PI * (index + 1) / 8.0;
                double var8 = (Math.PI * 2) * index2 / 14.0;
                double var10 = (Math.PI * 2) * (index2 + 1) / 14.0;
                if (index > 0) {
                    var1 = unit(values, var1, var4, var8);
                    var1 = unit(values, var1, var4, var10);
                    var1 = unit(values, var1, var6, var10);
                }
                if (index < 7) {
                    var1 = unit(values, var1, var4, var8);
                    var1 = unit(values, var1, var6, var10);
                    var1 = unit(values, var1, var6, var8);
                }
            }
        }
        return values;
    }

    public void chicken(
        double var1, 
        double var3, 
        double var5, 
        int var7, 
        double var8, 
        boolean var10, 
        double var11, 
        double var13, 
        WeaponType weaponType) {
        this.transform(var1, 0.004, var3, (Math.PI / 2) - var5);
        this.egg(0.0, 0.0, 0.0, 0.31, 0.003, 0.25, -9469366);
        this.pose.translate(0.0F, (float) var11, 0.0F).scale(1.0F, (float) var13, 1.0F);
        short var16 = -1821;
        short var17 = -18879;
        double var18 = Math.abs(Math.sin(var8)) * 0.025;
        this.egg(0.0, 0.49 + var18, -0.035, 0.26, 0.29, 0.23, var16);
        this.egg(0.0, 0.53 + var18, -0.02, 0.27, 0.225, 0.239, var7);
        for (double var23 : new double[] { -0.13, 0.13 }) {
            this.box(var23, 0.61 + var18, 0.192, 0.045, 0.23, 0.035, shade(var7, 0.64));
            this.box(var23, 0.49 + var18, 0.225, 0.105, 0.11, 0.04, shade(var7, 0.8));
            this.box(var23, 0.535 + var18, 0.249, 0.09, 0.016, 0.008, -1583707);
        }
        this.egg(0.0, 0.79 + var18, 0.025, 0.13, 0.14, 0.125, var16);
        this.egg(0.0, 0.96 + var18, 0.04, 0.22, 0.205, 0.205, var16);
        this.egg(0.0, 1.09 + var18, 0.015, 0.225, 0.1, 0.215, shade(var7, 0.68));
        this.box(0.0, 1.083 + var18, 0.205, 0.35, 0.028, 0.18, shade(var7, 0.58));
        for (int var40 : new int[] { -1, 1 }) {
            this.egg(var40 * 0.217, 1.005 + var18, 0.015, 0.035, 0.085, 0.068, -13351878);
            this.box(var40 * 0.235, 1.005 + var18, 0.02, 0.018, 0.09, 0.055, -9338763);
            this.box(var40 * 0.105, 0.047, 0.047, 0.13, 0.025, 0.19, -11710143);
        }
        this.egg(0.0, 0.55 + var18, -0.24, 0.17, 0.19, 0.085, shade(var7, 0.64));
        this.box(0.0, 0.57 + var18, -0.31, 0.16, 0.1, 0.035, shade(var7, 0.86));
        for (int index = -1; index <= 1; index++) {
            this.egg(index * 0.075, 1.15 + var18, 0.035, 0.057, 0.092 - Math.abs(index) * 0.015, 0.045, -1026227);
        }
        for (double var41 : new double[] { -0.105, 0.105 }) {
            this.egg(var41, 0.99 + var18, 0.224, 0.066, 0.074, 0.036, -14340552);
            this.egg(var41, 0.997 + var18, 0.25, 0.046, 0.052, 0.021, -1);
            this.egg(var41 + 0.009, 0.995 + var18, 0.269, 0.024, 0.032, 0.011, -15127749);
            this.egg(var41 + 0.002, 1.009 + var18, 0.279, 0.008, 0.012, 0.004, -1);
            this.box(var41, 1.066 + var18, 0.225, 0.085, 0.018, 0.024, -8887994);
            double var25 = Math.sin(var8 + (var41 < 0.0 ? 0.0 : Math.PI)) * 0.4;
            Matrix4f matrix = new Matrix4f(this.pose);
            this.pose.translate((float) var41, 0.255F, -0.01F).rotateX((float) var25);
            this.cylinder(0.0, -0.09, 0.0, 0.028, 0.055, var17);
            this.box(0.0, -0.1, 0.0, 0.044, 0.2, 0.05, var17);
            this.egg(0.0, -0.2, 0.04, 0.065, 0.028, 0.1, var17);
            for (int index2 = -1; index2 <= 1; index2++) {
                this.egg(index2 * 0.035, -0.208, 0.108, 0.016, 0.018, 0.069, var17);
            }
            this.pose.set(matrix);
        }
        this.egg(0.0, 0.905 + var18, 0.29, 0.1, 0.045, 0.102, -15799);
        this.egg(0.0, 0.873 + var18, 0.285, 0.085, 0.022, 0.082, -1338838);
        this.egg(-0.035, 0.806 + var18, 0.225, 0.033, 0.065, 0.025, -1488318);
        this.egg(0.035, 0.806 + var18, 0.225, 0.033, 0.065, 0.025, -827568);
        for (int index3 = -1; index3 <= 1; index3++) {
            this.egg(index3 * 0.07, 0.6 + var18, -0.23, 0.052, 0.15, 0.13, -1578789);
        }
        for (int var42 : new int[] { -1, 1 }) {
            Matrix4f matrix2 = new Matrix4f(this.pose);
            this.pose.translate(var42 * 0.23F, (float) (0.66 + var18), 0.04F).rotateZ(var42 * 0.24F);
            this.egg(0.0, -0.07, 0.035, 0.085, 0.16, 0.11, -463146);
            for (int index4 = 0; index4 < 3; index4++) {
                this.egg(var42 * index4 * 0.012, -0.16 - index4 * 0.01, 0.06 + index4 * 0.025, 0.033, 0.065, 0.04, var16);
            }
            this.pose.set(matrix2);
        }
        this.gun(0.235, 0.57 + var18, 0.12, weaponType, var10, 0.0);
        this.egg(0.245, 0.535 + var18, 0.36, 0.061, 0.055, 0.073, var16);
    }

    private void magazine(double var1, double var3, double var5, double var7) {
        Matrix4f matrix = new Matrix4f(this.pose);
        this.pose.translate((float) var1, (float) (var3 - var7), (float) var5).rotateX(-0.18F - (float) var7 * 0.6F);
        this.box(0.0, -0.07, 0.0, 0.068, 0.14, 0.095, -14075835);
        this.pose.translate(0.0F, -0.115F, -0.018F).rotateX(-0.2F);
        this.box(0.0, -0.035, 0.0, 0.068, 0.1, 0.095, -13351600);
        for (int index = 0; index < 3; index++) {
            this.box(-0.035, -0.05 + index * 0.025, 0.005, 0.003, 0.013, 0.065, -11312790);
        }
        this.pose.set(matrix);
    }

    private void rifle(double var1, double var3, double var5, boolean var7, double var8) {
        int var10 = -12364961;
        int var11 = -6066366;
        this.box(var1, var3 - 0.008, var5 - 0.16, 0.075, 0.105, 0.2, var11);
        this.box(var1, var3 - 0.008, var5 - 0.26, 0.085, 0.115, 0.018, -14142403);
        this.box(var1, var3, var5 + 0.06, 0.082, 0.095, 0.28, var10);
        this.box(var1, var3 + 0.052, var5 + 0.055, 0.065, 0.022, 0.25, -10259069);
        this.box(var1 + 0.044, var3 + 0.008, var5 + 0.065, 0.006, 0.035, 0.075, -14931660);
        this.box(var1 + 0.055, var3 + 0.015, var5 + 0.06, 0.035, 0.012, 0.024, -7496797);
        this.cylinder(var1, var3 + 0.012, var5 + 0.375, 0.016, 0.25, -11050134);
        this.box(var1, var3 + 0.008, var5 + 0.25, 0.075, 0.072, 0.16, var11);
        for (int index = 0; index < 5; index++) {
            this.box(var1, var3 + 0.046, var5 + 0.19 + index * 0.027, 0.078, 0.008, 0.009, -11257043);
        }
        this.cylinder(var1, var3 + 0.012, var5 + 0.5, 0.023, 0.065, -14076352);
        this.cylinder(var1, var3 + 0.012, var5 + 0.535, 0.014, 0.005, -15722464);
        this.box(var1, var3 + 0.049, var5 + 0.43, 0.017, 0.075, 0.02, -13022378);
        this.box(var1, var3 + 0.09, var5 + 0.43, 0.045, 0.016, 0.02, -14075839);
        this.box(var1, var3 + 0.08, var5 - 0.015, 0.045, 0.027, 0.04, -13812407);
        Matrix4f matrix = new Matrix4f(this.pose);
        this.pose.translate((float) var1, (float) (var3 - 0.06), (float) (var5 - 0.035)).rotateX(-0.25F);
        this.box(0.0, -0.045, 0.0, 0.05, 0.1, 0.06, var11);
        this.pose.set(matrix);
        this.box(var1, var3 - 0.09, var5 + 0.02, 0.062, 0.015, 0.085, -14799304);
        this.box(var1, var3 - 0.065, var5 + 0.06, 0.062, 0.06, 0.014, -14338751);
        this.magazine(var1, var3 - 0.055, var5 + 0.09, var8);
        if (var7) {
            this.egg(var1, var3 + 0.012, var5 + 0.61, 0.035, 0.035, 0.105, -3926);
            for (int index2 = 0; index2 < 4; index2++) {
                Matrix4f matrix2 = new Matrix4f(this.pose);
                this.pose.translate((float) var1, (float) (var3 + 0.012), (float) (var5 + 0.59))
                    .rotateZ(index2 * (float) Math.PI / 2.0F)
                    .rotateY(0.35F);
                this.egg(0.045, 0.0, 0.03, 0.06, 0.012, 0.055, -17322);
                this.pose.set(matrix2);
            }
        }
    }

    private void barn(double var1, double var3, double var5, double var7) {
        this.transform(var1, 0.0, var3, 0.0);
        this.box(0.0, 1.4, 0.0, var5, 2.8, var7, -5353151);
        for (double var9 = -var5 / 2.0 + 0.15; var9 < var5 / 2.0; var9 += 0.4) {
            this.box(var9, 1.4, var7 / 2.0 + 0.01, 0.04, 2.8, 0.04, -2524577);
        }
        this.box(0.0, 0.95, var7 / 2.0 + 0.04, 1.3, 1.9, 0.08, -10011342);
        this.box(0.0, 1.9, var7 / 2.0 + 0.1, 1.5, 0.12, 0.1, -994389);
        this.quad(
            -var5 * 0.56, 
            2.8, 
            -var7 * 0.56, 
            -var5 * 0.56, 
            2.8, 
            var7 * 0.56, 
            0.0, 
            4.0, 
            var7 * 0.56, 
            0.0, 
            4.0, 
            -var7 * 0.56, 
            -12366510);
        this.quad(0.0, 4.0, -var7 * 0.56, 0.0, 4.0, var7 * 0.56, var5 * 0.56, 2.8, var7 * 0.56, var5 * 0.56, 2.8, -var7 * 0.56, -11115671);
        this.tri(-var5 / 2.0, 2.8, var7 / 2.0, var5 / 2.0, 2.8, var7 / 2.0, 0.0, 4.0, var7 / 2.0, -4167344);
        this.tri(var5 / 2.0, 2.8, -var7 / 2.0, -var5 / 2.0, 2.8, -var7 / 2.0, 0.0, 4.0, -var7 / 2.0, -4167344);
    }

    private void cylinder(double var1, double var3, double var5, double var7, double var9, int var11) {
        for (int index = 0; index < 12; index++) {
            double var13 = index * Math.PI / 6.0;
            double var15 = (index + 1) * Math.PI / 6.0;
            double var17 = var1 + Math.cos(var13) * var7;
            double var19 = var3 + Math.sin(var13) * var7;
            double var21 = var1 + Math.cos(var15) * var7;
            double var23 = var3 + Math.sin(var15) * var7;
            this.quad(
                var17, 
                var19, 
                var5 - var9 / 2.0, 
                var21, 
                var23, 
                var5 - var9 / 2.0, 
                var21, 
                var23, 
                var5 + var9 / 2.0, 
                var17, 
                var19, 
                var5 + var9 / 2.0, 
                var11);
            this.tri(var1, var3, var5 + var9 / 2.0, var17, var19, var5 + var9 / 2.0, var21, var23, var5 + var9 / 2.0, var11);
            this.tri(var1, var3, var5 - var9 / 2.0, var21, var23, var5 - var9 / 2.0, var17, var19, var5 - var9 / 2.0, var11);
        }
    }

    public void begin(Mesh mesh) {
        this.mesh = mesh;
        mesh.clear();
        this.pose.identity();
    }

    public static double cellHeight(List<String> list, int var1, int var2) {
        if (var2 >= 0 && var2 < list.size() && var1 >= 0 && var1 < ((String) list.get(var2)).length()) {
            char var3 = ((String) list.get(var2)).charAt(var1);
            return var3 == '0' ? 0.0 : (var3 == '2' ? 1.16 : (var1 != 0 && var2 != 0 && var1 != 15 && var2 != 15 ? 1.55 : 2.1));
        } else {
            return 3.0;
        }
    }

    private void vertex(double var1, double var3, double var5, int var7) {
        this.mesh.vertex(this.pose.m00() * var1 + this.pose.m10() * var3 + this.pose.m20() * var5 + this.pose.m30(), this.pose.m01() * var1 + this.pose.m11() * var3 + this.pose.m21() * var5 + this.pose.m31(), this.pose.m02() * var1 + this.pose.m12() * var3 + this.pose.m22() * var5 + this.pose.m32(), var7);
    }

    private static int shade(int var0, double var1) {
        return 0xFF000000 | (int) ((var0 >> 16 & 0xFF) * var1) << 16 | (int) ((var0 >> 8 & 0xFF) * var1) << 8 | (int) ((var0 & 0xFF) * var1);
    }

    private void tri(
        double var1, 
        double var3, 
        double var5, 
        double var7, 
        double var9, 
        double var11, 
        double var13, 
        double var15, 
        double var17, 
        int var19) {
        double var20 = var7 - var1;
        double var22 = var9 - var3;
        double var24 = var11 - var5;
        double var26 = var13 - var1;
        double var28 = var15 - var3;
        double var30 = var17 - var5;
        double var32 = var22 * var30 - var24 * var28;
        double var34 = var24 * var26 - var20 * var30;
        double var36 = var20 * var28 - var22 * var26;
        int var38 = shade(var19, this.light(var32, var34, var36));
        this.vertex(var1, var3, var5, var38);
        this.vertex(var7, var9, var11, var38);
        this.vertex(var13, var15, var17, var38);
    }

    public void tracer(double var1, double var3, double var5, double var7, double var9, double var11) {
        double var13 = var7 - var1;
        double var15 = var9 - var3;
        double var17 = var11 - var5;
        double var19 = Math.sqrt(var13 * var13 + var15 * var15 + var17 * var17);
        if (!(var19 < 0.1) && !(var19 > 40.0)) {
            this.transform((var1 + var7) / 2.0, (var3 + var9) / 2.0, (var5 + var11) / 2.0, Math.atan2(var13, var17));
            this.pose.rotateX((float) (-Math.atan2(var15, Math.hypot(var13, var17))));
            this.box(0.0, 0.0, 0.0, 0.009, 0.009, var19, -7006);
        }
    }

    private void egg(double var1, double var3, double var5, double var7, double var9, double var11, int var13) {
        for (byte index = 0; index < UNIT_EGG.length; index += 3) {
            double var15 = UNIT_EGG[index];
            double var17 = UNIT_EGG[index + 1];
            double var19 = UNIT_EGG[index + 2];
            this.vertex(var1 + var7 * var15, var3 + var9 * var17, var5 + var11 * var19, shade(var13, this.light(var15 / var7, var17 / var9, var19 / var11)));
        }
    }

    private void transform(double var1, double var3, double var5, double var7) {
        this.pose.translation((float) var1, (float) var3, (float) var5).rotateY((float) var7);
    }

    private void quad(
        double var1, 
        double var3, 
        double var5, 
        double var7, 
        double var9, 
        double var11, 
        double var13, 
        double var15, 
        double var17, 
        double var19, 
        double var21, 
        double var23, 
        int var25) {
        this.tri(var1, var3, var5, var7, var9, var11, var13, var15, var17, var25);
        this.tri(var1, var3, var5, var13, var15, var17, var19, var21, var23, var25);
    }

    private void box(double var1, double var3, double var5, double var7, double var9, double var11, int var13) {
        double var14 = var1 - var7 / 2.0;
        double var16 = var1 + var7 / 2.0;
        double var18 = var3 - var9 / 2.0;
        double var20 = var3 + var9 / 2.0;
        double var22 = var5 - var11 / 2.0;
        double var24 = var5 + var11 / 2.0;
        this.quad(var14, var18, var24, var16, var18, var24, var16, var20, var24, var14, var20, var24, var13);
        this.quad(var16, var18, var22, var14, var18, var22, var14, var20, var22, var16, var20, var22, var13);
        this.quad(var16, var18, var24, var16, var18, var22, var16, var20, var22, var16, var20, var24, var13);
        this.quad(var14, var18, var22, var14, var18, var24, var14, var20, var24, var14, var20, var22, var13);
        this.quad(var14, var20, var24, var16, var20, var24, var16, var20, var22, var14, var20, var22, var13);
        this.quad(var14, var18, var22, var16, var18, var22, var16, var18, var24, var14, var18, var24, var13);
    }

    public void weapon(
        Mesh mesh, 
        double var2, 
        double var4, 
        double var6, 
        float var8, 
        double var9, 
        double var11, 
        WeaponType weaponType, 
        double var14) {
        this.begin(mesh);
        double var16 = var8 > 0.0F ? Math.clamp(1.0F - var8 / weaponType.reload(), 0.0F, 1.0F) : 0.0;
        double var18 = var8 > 0.0F ? Math.sin(var16 * Math.PI) : 0.0;
        double var20 = var8 > 0.0F ? Math.sin(Math.PI * Math.clamp((var16 - 0.12) / 0.72, 0.0, 1.0)) : 0.0;
        double var22 = weaponType == WeaponType.DEAGLE ? 1.8 : (weaponType == WeaponType.SHOTGUN ? 1.5 : 1.0);
        this.pose.translation((float) (0.16 * (1.0 - var14) + Math.sin(var2 * 9.0) * 0.007 * var4 * (1.0 - var14) + var9), (float) (-0.195 + var14 * 0.07 + Math.cos(var2 * 18.0) * 0.004 * var4 - var18 * 0.06 + var11), (float) (-0.26 + var6 * 0.045 * var22))
            .rotateZ((float) (-0.035 * (1.0 - var14) - var18 * 0.65))
            .rotateX((float) (var6 * 0.09 * var22 - var18 * 0.25))
            .scale(1.0F, 1.0F, -1.0F);
        this.egg(-0.025, -0.1, -0.025, 0.065, 0.11, 0.08, -3627);
        this.gun(0.0, 0.0, 0.12, weaponType, var6 > 0.4, 0.23 * var20);
        if (weaponType != WeaponType.DEAGLE) {
            this.egg(0.012, -0.035, 0.31 - 0.12 * var20, 0.058, 0.055, 0.072, -2853);
            for (int index = 0; index < 3; index++) {
                this.egg(0.05, -0.015 - index * 0.022, 0.31 - 0.12 * var20, 0.018, 0.02, 0.06, -598090);
            }
        }
    }

    private void gun(double var1, double var3, double var5, WeaponType weaponType, boolean var8, double var9) {
        if (weaponType == WeaponType.AK) {
            this.rifle(var1, var3, var5, var8, var9);
        } else {
            if (weaponType == WeaponType.DEAGLE) {
                double var11 = var8 ? -0.025 : 0.0;
                this.box(var1, var3 + 0.025, var5 + 0.13 + var11, 0.085, 0.085, 0.3, -4406075);
                this.box(var1, var3 - 0.017, var5 + 0.07, 0.075, 0.055, 0.23, -11312540);
                this.box(var1, var3 + 0.072, var5 + 0.135 + var11, 0.07, 0.012, 0.28, -2367524);
                for (int index = 0; index < 5; index++) {
                    this.box(var1 + 0.044, var3 + 0.04, var5 + 0.015 + index * 0.012 + var11, 0.003, 0.035, 0.005, -10128525);
                }
                this.cylinder(var1, var3 + 0.024, var5 + 0.286 + var11, 0.018, 0.005, -15261402);
                this.box(var1, var3 + 0.083, var5 + 0.245 + var11, 0.014, 0.026, 0.014, -14668758);
                this.box(var1, var3 + 0.08, var5 + 0.015 + var11, 0.065, 0.02, 0.018, -14273748);
                Matrix4f matrix = new Matrix4f(this.pose);
                this.pose.translate((float) var1, (float) (var3 - 0.025), (float) (var5 + 0.018)).rotateX(-0.24F);
                this.box(0.0, -0.07, 0.0, 0.073, 0.145, 0.075, -12760513);
                for (int index2 = 0; index2 < 5; index2++) {
                    this.box(0.037, -0.11 + index2 * 0.022, 0.005, 0.003, 0.007, 0.06, -10063521);
                }
                this.box(0.0, -0.15 - var9, 0.0, 0.074, 0.025, 0.078, -7299689);
                this.pose.set(matrix);
                this.box(var1, var3 - 0.09, var5 + 0.1, 0.067, 0.016, 0.095, -13484232);
                this.box(var1, var3 - 0.055, var5 + 0.15, 0.067, 0.07, 0.014, -13484232);
                if (var8) {
                    this.egg(var1, var3 + 0.025, var5 + 0.36, 0.04, 0.04, 0.1, -11926);
                }
            } else {
                this.box(var1, var3, var5 + 0.06, 0.095, 0.105, 0.25, -12364466);
                this.box(var1, var3 - 0.005, var5 - 0.16, 0.075, 0.09, 0.22, -6917301);
                this.box(var1, var3 - 0.005, var5 - 0.28, 0.09, 0.115, 0.025, -14141651);
                this.cylinder(var1, var3 + 0.035, var5 + 0.36, 0.027, 0.4, -9338759);
                this.cylinder(var1, var3 - 0.02, var5 + 0.33, 0.023, 0.31, -12364984);
                this.cylinder(var1, var3 + 0.035, var5 + 0.565, 0.02, 0.006, -15261402);
                this.box(var1, var3 - 0.043, var5 + 0.3, 0.1, 0.085, 0.17, -6523572);
                for (int index3 = 0; index3 < 6; index3++) {
                    this.box(var1, var3 - 0.045, var5 + 0.237 + index3 * 0.025, 0.105, 0.09, 0.006, -11318730);
                }
                this.box(var1, var3 + 0.085, var5 + 0.51, 0.014, 0.035, 0.016, -3554397);
                this.box(var1, var3 - 0.09, var5 + 0.018, 0.035, 0.14, 0.065, -11056073);
                if (var8) {
                    this.egg(var1, var3 + 0.035, var5 + 0.66, 0.075, 0.065, 0.15, -11926);
                }
            }
        }
    }

    private static int unit(float[] values, int var1, double var2, double var4) {
        values[var1++] = (float) (Math.cos(var2) * Math.sin(var4));
        values[var1++] = (float) Math.sin(var2);
        values[var1++] = (float) (Math.cos(var2) * Math.cos(var4));
        return var1;
    }

    private double light(double var1, double var3, double var5) {
        double var7 = this.pose.m00() * var1 + this.pose.m10() * var3 + this.pose.m20() * var5;
        double var9 = this.pose.m01() * var1 + this.pose.m11() * var3 + this.pose.m21() * var5;
        double var11 = this.pose.m02() * var1 + this.pose.m12() * var3 + this.pose.m22() * var5;
        double var13 = Math.sqrt(var7 * var7 + var9 * var9 + var11 * var11);
        return var13 < 1.0E-8 ? 1.0 : 0.5 + 0.5 * Math.max(0.0, (-0.35 * var7 + 0.86 * var9 + 0.37 * var11) / var13);
    }

    public static final class Mesh {

        public float[] xyz = new float[12288];

        public int count;

        public int[] colors = new int[4096];

        public void clear() {
            this.count = 0;
        }

        private void vertex(double var1, double var3, double var5, int var7) {
            if (this.count == this.colors.length) {
                this.colors = Arrays.copyOf(this.colors, this.count * 2);
                this.xyz = Arrays.copyOf(this.xyz, this.count * 6);
            }
            this.xyz[this.count * 3] = (float) var1;
            this.xyz[this.count * 3 + 1] = (float) var3;
            this.xyz[this.count * 3 + 2] = (float) var5;
            this.colors[this.count++] = var7;
        }
    }
}
