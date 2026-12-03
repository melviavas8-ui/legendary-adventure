package klodovka.klaifmvp.cosmetic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import klodovka.klaifmvp.cosmetic.AnimatedCosmeticModel.Draw;
import klodovka.klaifmvp.cosmetic.AnimatedCosmeticModel.Quad;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class CosmeticDraw {

    private static Vector3f point(int var0, boolean var1, float var2, Matrix4f matrix) {
        double var4 = var0 * Math.PI * 2.0 / 10.0;
        if (!var1) {
            return new Vector3f((var2 * 1.6F + 0.5F * (float) Math.cos(var4)) / 16.0F, (3.7F + 0.5F * (float) Math.sin(var4)) / 16.0F, 0.121875F);
        } else {
            float var6 = 0.65F;
            return new Vector3f(var2 * (3.11603F + var6 * (float) Math.cos(var4)), 21.093578F + var6 * (float) Math.sin(var4), 4.4019F).mulPosition(matrix);
        }
    }

    static Draw draw(WingStyle wingStyle, float var1, Matrix4f matrix) {
        int color = switch(wingStyle) {
            case SERAPH ->
                -1776417;
            case BUTTERFLY ->
                -9139575;
            case MECHA ->
                -7102804;
            case REVENANT ->
                -6650763;
            case OBSIDIAN ->
                -12172977;
            case INFERNO ->
                -11457228;
            case GLACIER ->
                -10253411;
            case ASTRAL ->
                -9808265;
        };
        float var4 = switch(wingStyle) {
            case SERAPH, BUTTERFLY ->
                0.25F;
            case MECHA, REVENANT ->
                0.75F;
            default ->
                0.5F;
        };
        float var5 = switch(wingStyle) {
            case SERAPH, MECHA ->
                0.25F;
            case BUTTERFLY, REVENANT ->
                0.75F;
            default ->
                0.5F;
        };
        ArrayList list = new ArrayList();
        for (int index = 0; index < 10; index++) {
            ArrayList list2 = new ArrayList<>(List.of(point(index, false, var1, matrix), point(index + 1, false, var1, matrix), point(index + 1, true, var1, matrix), point(index, true, var1, matrix)));
            float[] values = new float[] { var4, var5, var4, var5, var4, var5, var4, var5 };
            list.add(new Quad(List.copyOf(list2), values, color, false));
            Collections.reverse(list2);
            list.add(new Quad(List.copyOf(list2), values, color, false));
        }
        return new Draw(new Matrix4f(), List.copyOf(list));
    }

    private CosmeticDraw() {
    }
}
