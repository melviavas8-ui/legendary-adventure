package klodovka.klaifmvp.cosmetic;

import java.util.ArrayList;
import java.util.List;
import klodovka.klaifmvp.cosmetic.AnimatedCosmeticModel.Quad;
import org.joml.Vector3f;

public final class AnimalHatGeometry {

    private static final float[] UV = new float[] { 0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.5F };

    private final List<Quad> quads = new ArrayList<>();

    private void frog() {
        this.cap(7511114, 9155676, 5602105);
        for (int var4 : new int[] { -1, 1 }) {
            float var5 = var4 * 2.8F;
            this.box(var5 - 1.6F, 2.1F, -3.9F, 3.2F, 2.7F, 2.7F, 8629333);
            this.box(var5 - 1.15F, 4.8F, -3.6F, 2.3F, 0.65F, 2.1F, 9747049);
            this.box(var5 - 1.17F, 2.65F, -4.03F, 2.34F, 2.05F, 0.2F, 15920077);
            this.box(var5 - 0.51F, 2.82F, -4.2F, 1.02F, 1.54F, 0.22F, 2635818);
            this.box(var5 - 0.36F, 3.85F, -4.35F, 0.36F, 0.38F, 0.15F, 16777215);
            this.box(var4 * 3.3F - 0.6F, -0.35F, -5.15F, 1.2F, 0.55F, 0.17F, 13413507);
            this.box(var4 * 0.63F - 0.12F, 0.9F, -5.16F, 0.24F, 0.25F, 0.18F, 3561780);
        }
        this.box(-1.75F, -0.85F, -5.18F, 3.5F, 0.22F, 0.2F, 3561780);
        for (int var9 : new int[] { -1, 1 }) {
            this.box(var9 * 1.75F - 0.1F, -0.63F, -5.18F, 0.22F, 0.4F, 0.2F, 3561780);
        }
        this.box(-2.8F, 0.2F, 5.0F, 1.1F, 0.6F, 0.12F, 5602105);
        this.box(1.6F, 1.3F, 5.0F, 1.5F, 0.8F, 0.12F, 5602105);
    }

    private void face(int var1, float... values) {
        ArrayList list = new ArrayList(4);
        for (byte index = 0; index < 12; index += 3) {
            list.add(new Vector3f(values[index], values[index + 1], values[index + 2]));
        }
        this.quads.add(new Quad(List.copyOf(list), UV, var1 | 0xFF000000, false));
    }

    private void pig() {
        this.cap(14259618, 15576247, 12220555);
        for (int var4 : new int[] { -1, 1 }) {
            float var5 = var4 * 3.6F;
            this.box(var5 - 1.2F, 2.7F, -2.8F, 2.4F, 1.65F, 1.6F, 14259618);
            this.box(var5 - 0.9F, 4.35F, -2.75F, 1.8F, 0.8F, 1.4F, 15576247);
            this.box(var5 - 0.75F, 3.1F, -2.94F, 1.5F, 1.25F, 0.19F, 11889280);
            this.box(var5 - 0.65F, 4.45F, -3.03F, 1.3F, 0.47F, 0.35F, 15246768);
            float var6 = var4 * 2.9F;
            this.box(var6 - 0.43F, 0.45F, -5.16F, 0.86F, 1.15F, 0.19F, 3681080);
            this.box(var6 - 0.28F, 1.14F, -5.29F, 0.28F, 0.29F, 0.14F, 16774381);
            this.box(var4 * 3.6F - 0.48F, -0.57F, -5.12F, 0.96F, 0.43F, 0.15F, 13204370);
        }
        this.box(-1.8F, -1.13F, -5.66F, 3.6F, 1.93F, 0.91F, 15510965);
        this.box(-1.5F, -0.85F, -5.77F, 3.0F, 1.35F, 0.18F, 16039362);
        for (int var10 : new int[] { -1, 1 }) {
            this.box(var10 * 0.78F - 0.23F, -0.47F, -5.94F, 0.46F, 0.64F, 0.2F, 10049135);
        }
        this.box(-0.25F, -0.2F, 4.9F, 0.5F, 0.5F, 1.1F, 13074325);
        this.box(-0.25F, 0.3F, 5.5F, 0.5F, 1.3F, 0.5F, 15049391);
        this.box(0.25F, 1.1F, 5.5F, 1.0F, 0.5F, 0.5F, 15049391);
        this.box(0.75F, 0.25F, 5.5F, 0.5F, 0.85F, 0.5F, 14259618);
        this.box(0.2F, 0.25F, 5.5F, 0.55F, 0.45F, 0.5F, 14259618);
    }

    public static List<Quad> create(HatStyle hatStyle) {
        if (hatStyle == HatStyle.CROWN) {
            return CrownGeometry.create();
        } else {
            AnimalHatGeometry animalHatGeometry = new AnimalHatGeometry();
            switch(hatStyle) {
                case PANDA:
                    animalHatGeometry.panda();
                    break;
                case SHEEP:
                    animalHatGeometry.sheep();
                    break;
                case FROG:
                    animalHatGeometry.frog();
                    break;
                case PIG:
                    animalHatGeometry.pig();
            }
            return List.copyOf(animalHatGeometry.quads);
        }
    }

    private void cap(int var1, int var2, int var3) {
        this.box(-5.0F, -2.0F, -5.0F, 10.0F, 4.6F, 10.0F, var1);
        this.box(-4.6F, 2.6F, -4.6F, 9.2F, 0.55F, 9.2F, var2);
        this.box(-4.0F, 3.15F, -4.0F, 8.0F, 0.35F, 8.0F, var2);
        this.box(-5.08F, -2.05F, -5.08F, 10.16F, 0.5F, 10.16F, var3);
    }

    private void box(float values, float var2, float var3, float var4, float var5, float var6, int var7) {
        float values2 = values + var4;
        float var9 = var2 + var5;
        float var10 = var3 + var6;
        this.face(var7, values2, var9, var3, values, var9, var3, values, var2, var3, values2, var2, var3);
        this.face(var7, values, var9, var10, values2, var9, var10, values2, var2, var10, values, var2, var10);
        this.face(var7, values2, var9, var10, values2, var9, var3, values2, var2, var3, values2, var2, var10);
        this.face(var7, values, var9, var3, values, var9, var10, values, var2, var10, values, var2, var3);
        this.face(var7, values, var9, var3, values2, var9, var3, values2, var9, var10, values, var9, var10);
        this.face(var7, values, var2, var10, values2, var2, var10, values2, var2, var3, values, var2, var3);
    }

    private void sheep() {
        this.cap(14473161, 15789277, 14011577);
        for (int index = 0; index < 4; index++) {
            for (int index2 = 0; index2 < 4; index2++) {
                float var3 = (index + index2) % 3 * 0.16F;
                this.box(
                    -4.85F + index * 2.43F, 
                    2.6F, 
                    -4.85F + index2 * 2.43F, 
                    2.3F, 
                    1.0F + var3, 
                    2.3F, 
                    (index + index2) % 2 == 0 ? 16052452 : 15196885);
            }
        }
        for (int var4 : new int[] { -1, 1 }) {
            float var5 = var4 * 5.15F;
            this.box(var5 - (var4 < 0 ? 1.65F : 0.0F), 0.2F, -1.3F, 1.65F, 1.25F, 2.9F, 11112316);
            this.box(var5 - (var4 < 0 ? 1.4F : -0.12F), 0.38F, -1.36F, 1.15F, 0.73F, 0.12F, 13872288);
            for (int index3 = 0; index3 < 4; index3++) {
                this.box(var4 < 0 ? -5.28F : 4.78F, -0.9F + index3 % 2 * 0.35F, -4.7F + index3 * 2.4F, 0.5F, 2.8F, 2.23F, 15657434);
            }
        }
        this.box(-3.65F, -1.5F, -5.22F, 7.3F, 3.15F, 0.3F, 11968908);
        for (int index4 = 0; index4 < 4; index4++) {
            this.box(-4.8F + index4 * 2.42F, 1.1F - index4 % 2 * 0.26F, -5.3F, 2.27F, 1.7F, 0.65F, index4 % 2 == 0 ? 15986655 : 15065038);
        }
        for (int var14 : new int[] { -1, 1 }) {
            this.box(var14 * 2.1F - 0.42F, -0.35F, -5.58F, 0.84F, 1.08F, 0.15F, 3025706);
            this.box(var14 * 2.1F - 0.27F, 0.32F, -5.69F, 0.23F, 0.27F, 0.12F, 16777215);
        }
        this.box(-0.75F, -0.65F, -5.53F, 1.5F, 0.76F, 0.25F, 14071718);
        this.box(-0.18F, -1.05F, -5.6F, 0.36F, 0.55F, 0.15F, 7955543);
    }

    private void panda() {
        this.cap(15263451, 16250347, 14079177);
        for (int var4 : new int[] { -1, 1 }) {
            float var5 = var4 * 3.9F;
            this.box(var5 - 1.35F, 2.65F, -1.9F, 2.7F, 2.4F, 1.9F, 2369585);
            this.box(var5 - 0.9F, 5.05F, -1.7F, 1.8F, 0.55F, 1.5F, 2369585);
            this.box(var5 - 0.8F, 3.3F, -1.98F, 1.6F, 1.5F, 0.12F, 4408909);
            float var6 = var4 * 2.7F;
            this.box(var6 - 1.1F, -0.25F, -5.12F, 2.2F, 2.4F, 0.16F, 2698548);
            this.box(var6 - 0.7F, 2.15F, -5.12F, 1.4F, 0.35F, 0.16F, 2698548);
            this.box(var6 - 0.7F, -0.6F, -5.12F, 1.4F, 0.35F, 0.16F, 2698548);
            this.box(var6 - 0.48F, 0.5F, -5.23F, 0.96F, 1.05F, 0.14F, 16447727);
            this.box(var6 - 0.2F, 0.54F, -5.3F, 0.5F, 0.72F, 0.1F, 1514275);
            this.box(var6 - 0.17F, 1.0F, -5.37F, 0.21F, 0.23F, 0.08F, 16777215);
        }
        this.box(-1.55F, -1.15F, -5.48F, 3.1F, 1.5F, 0.65F, 16183781);
        this.box(-0.55F, -0.05F, -5.66F, 1.1F, 0.55F, 0.27F, 3158073);
        this.box(-0.13F, -0.61F, -5.68F, 0.26F, 0.61F, 0.1F, 5788503);
        this.box(-0.72F, -0.83F, -5.68F, 1.44F, 0.22F, 0.1F, 5788503);
        this.box(-1.05F, -0.4F, 4.8F, 2.1F, 1.6F, 1.0F, 2698548);
    }
}
