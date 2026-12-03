package klodovka.klaifmvp.hud;

import java.util.ArrayList;
import java.util.List;

final class HealthBubbleGeometry {

    static final int BUBBLE_COUNT = 32;

    private HealthBubbleGeometry() {
    }

    static List<Bubble> sample(float var0, double var1) {
        ArrayList<Bubble> bubbles = new ArrayList(32);
        float var4 = Math.clamp(var0, 0.0F, 1.0F);
        if (var4 == 0.0F) {
            return bubbles;
        } else {
            for (int index = 0; index < 32; index++) {
                double var6 = index / 32.0 + var1 * 0.075;
                float turn = (float) (var6 - Math.floor(var6));
                if (!(turn < 1.0F - var4)) {
                    double var9 = var1 * 0.38 + index * 0.61803398875;
                    float var11 = (float) Math.sin(Math.PI * (var9 - Math.floor(var9)));
                    float radius = 1.4F + index % 5 * 0.2F;
                    float radialOffset = (index % 2 == 0 ? 1.7F : -0.4F) + 1.2F * (float) Math.sin(var1 * 2.1 + index * 2.4);
                    bubbles.add(new Bubble(turn, radius, radialOffset, 0.35F + 0.65F * var11 * var11));
                }
            }
            return bubbles;
        }
    }

    static List<Light> lighting(float var0, double var1) {
        ArrayList<Light> lights = new ArrayList();
        float var4 = Math.clamp(var0, 0.0F, 1.0F);
        double var5 = var1 / 2.4 - Math.floor(var1 / 2.4);
        for (int index = 0; index < 96 && var4 > 0.0F; index++) {
            float start = Math.max(index / 96.0F, 1.0F - var4);
            float end = (index + 1) / 96.0F;
            if (!(end <= start)) {
                double var10 = Math.abs((start + end) * 0.5 - var5);
                var10 = Math.min(var10, 1.0 - var10);
                float strength = (float) Math.exp(-var10 * var10 / 0.009);
                lights.add(new Light(start, end, strength));
            }
        }
        return lights;
    }

    record Bubble(float turn, float radius, float radialOffset, float opacity) {
    }

    record Light(float start, float end, float strength) {
    }
}
