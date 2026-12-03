package klodovka.klaifmvp.render.gui;

import klodovka.klaifmvp.render.RenderContext;
import klodovka.klaifmvp.render.gui.RoundedRectPath.Point;
import org.joml.Matrix3x2fStack;

public final class BorderRenderer {

    // $VF: Removed empty exception range
    private static void stroke(float var0, float var1, float width, float height, float var4, int topLeftColor) {
        Matrix3x2fStack pose = RenderContext.currentGuiGraphicsExtractor().pose();
        pose.pushMatrix();
        try {
            pose.translate(var0, var1);
            pose.rotate(var4);
            GuiRenderer.rect(-width / 2.0F, -height / 2.0F, width, height).radius(height / 2.0F).color(topLeftColor).draw();
        } finally {
            pose.popMatrix();
        }
    }

    private static void drawDashedBorder(float var0, float var1, float var2, float var3, float var4, float height, int topLeftColor) {
        if (!(var2 <= height) && !(var3 <= height) && !(height <= 0.0F)) {
            float var7 = height;
            RoundedRectPath roundedRectPath = new RoundedRectPath(var2 - 2.0F * height, var3 - 2.0F * height, var4 - height);
            int var9 = Math.max(4, Math.round(roundedRectPath.length / (15.0F * height) / 4.0F) * 4);
            float var10 = roundedRectPath.length / var9;
            float var11 = var10 * 0.55F;
            for (int index = 0; index < var9; index++) {
                float var13 = index * var10 + (var10 - var11) / 2.0F;
                int var14 = Math.max(1, (int) Math.ceil(var11 / Math.max(0.5F, height)));
                Point point = roundedRectPath.at(var13);
                for (int index2 = 1; index2 <= var14; index2++) {
                    Point point2 = roundedRectPath.at(var13 + var11 * index2 / var14);
                    float var18 = point2.x() - point.x();
                    float var19 = point2.y() - point.y();
                    stroke(
                        var0 + var7 + (point.x() + point2.x()) / 2.0F, 
                        var1 + var7 + (point.y() + point2.y()) / 2.0F, 
                        (float) Math.hypot(var18, var19) + height * 0.8F, 
                        height, 
                        (float) Math.atan2(var19, var18), 
                        topLeftColor);
                    point = point2;
                }
            }
        }
    }

    public static void arc(float var0, float var1, float var2, float var3, float var4, float height, int topLeftColor) {
        int var7 = Math.max(1, (int) Math.ceil(Math.abs(var4) * var2 / 2.0F));
        float var8 = var4 / var7;
        for (int index = 0; index < var7; index++) {
            float var10 = var3 + (index + 0.5F) * var8;
            stroke(
                var0 + (float) Math.cos(var10) * var2, 
                var1 + (float) Math.sin(var10) * var2, 
                Math.abs(var8) * var2 + 0.35F * height, 
                height, 
                var10 + (float) (Math.PI / 2), 
                topLeftColor);
        }
    }

    public static void dashedBorder(float var0, float var1, float var2, float var3, float var4, float height, int topLeftColor) {
        GuiRenderer.grouped(var0, var1, var2, var3, () -> drawDashedBorder(var0, var1, var2, var3, var4, height, topLeftColor));
    }

    public static void cross(float var0, float var1, float var2, float var3, int topLeftColor) {
        if (!(var2 <= 0.0F) && !(var3 <= 0.0F) && RenderContext.currentGuiGraphicsExtractor() != null) {
            GuiRenderer.cross(var0, var1, var2, var3, topLeftColor);
        }
    }

    private BorderRenderer() {
    }

    public static void roundedProgressBorder(
        float x, 
        float y, 
        float width, 
        float height, 
        float var4, 
        float thickness, 
        float var6, 
        int color) {
        GuiRenderer.roundedProgressBorder(x, y, width, height, var4, thickness, var6, color);
    }
}
