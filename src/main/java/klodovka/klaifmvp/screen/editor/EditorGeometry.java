package klodovka.klaifmvp.screen.editor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.joml.Vector2f;

public final class EditorGeometry {

    public static double[] drag(double var0, double var2, double var4, double var6, double[] values) {
        double var9 = values[0] * values[3] - values[1] * values[2];
        return Double.isFinite(var9) && 
            !(Math.abs(var9) < 0.001) ? new double[] { clamp(var0 + (var4 * values[3] - var6 * values[1]) / var9), clamp(var2 + (var6 * values[0] - var4 * values[2]) / var9) } : new double[] { var0, var2 };
    }

    public static boolean contains(List<Vector2f> vectors, double var1, double var3) {
        if (vectors.size() < 3) {
            return false;
        } else {
            Vector2f vector = new Vector2f((float) var1, (float) var3);
            for (int index = 0; index < vectors.size(); index++) {
                if (cross((Vector2f) vectors.get(index), (Vector2f) vectors.get((index + 1) % vectors.size()), vector) < -1.0F) {
                    return false;
                }
            }
            return true;
        }
    }

    public static List<Vector2f> hull(List<Vector2f> vectors) {
        List<Vector2f> vectors2 = vectors.stream()
            .filter(vector -> Float.isFinite(vector.x) && 
            Float.isFinite(vector.y))
            .sorted(Comparator.<Vector2f>comparingDouble(vector2 -> vector2.x)
            .thenComparingDouble(vector3 -> vector3.y))
            .toList();
        if (vectors2.size() < 3) {
            return List.of();
        } else {
            ArrayList<Vector2f> vectors3 = new ArrayList();
            for (Vector2f vector4 : vectors2) {
                while (vectors3.size() >= 2 && 
                    cross((Vector2f) vectors3.get(vectors3.size() - 2), (Vector2f) vectors3.getLast(), vector4) <= 0.0F) {
                    vectors3.removeLast();
                }
                vectors3.add(vector4);
            }
            int var6 = vectors3.size();
            for (int index = vectors2.size() - 2; index >= 0; index--) {
                Vector2f vector5 = (Vector2f) vectors2.get(index);
                while (vectors3.size() > var6 && 
                    cross((Vector2f) vectors3.get(vectors3.size() - 2), (Vector2f) vectors3.getLast(), vector5) <= 0.0F) {
                    vectors3.removeLast();
                }
                vectors3.add(vector5);
            }
            vectors3.removeLast();
            return vectors3.size() < 3 ? List.of() : List.copyOf(vectors3);
        }
    }

    private static float cross(Vector2f vector, Vector2f vector2, Vector2f vector3) {
        return (vector2.x - vector.x) * (vector3.y - vector.y) - (vector2.y - vector.y) * (vector3.x - vector.x);
    }

    private EditorGeometry() {
    }

    public static double clamp(double var0) {
        return Math.clamp(var0, -1.0, 1.0);
    }
}
