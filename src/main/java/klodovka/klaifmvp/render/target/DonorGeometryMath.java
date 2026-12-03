package klodovka.klaifmvp.render.target;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public final class DonorGeometryMath {

    private static final int RGB_MASK = 16777215;

    private static final int ALPHA_MASK = -16777216;

    private static final float HALF_QUAD_SIZE = 0.5F;

    private static final float ALPHA_MAX = 255.0F;

    private DonorGeometryMath() {
    }

    public static int withAlpha(int color, float alpha) {
        return color & 16777215 | Math.round(clamp01(alpha) * 255.0F) << 24;
    }

    public static int mix(int fromColor, int toColor, float progress) {
        float clampedProgress = clamp01(progress);
        int red = Math.round((fromColor >> 16 & 0xFF) * (1.0F - clampedProgress) + (toColor >> 16 & 0xFF) * clampedProgress);
        int green = Math.round((fromColor >> 8 & 0xFF) * (1.0F - clampedProgress) + (toColor >> 8 & 0xFF) * clampedProgress);
        int blue = Math.round((fromColor & 0xFF) * (1.0F - clampedProgress) + (toColor & 0xFF) * clampedProgress);
        return 0xFF000000 | red << 16 | green << 8 | blue;
    }

    public static float clamp01(float var0) {
        return Float.isNaN(var0) ? 0.0F : Math.max(0.0F, Math.min(1.0F, var0));
    }

    public static void billboardQuad(
        GeometryVertexSink geometryVertexSink, 
        Vector3f vector, 
        Vector3f vector2, 
        float var3, 
        float var4, 
        float var5, 
        float var6, 
        int var7) {
        float var8 = var6 * 0.5F;
        float var9 = vector.x * var8;
        float var10 = vector.y * var8;
        float var11 = vector.z * var8;
        float var12 = vector2.x * var8;
        float var13 = vector2.y * var8;
        float var14 = vector2.z * var8;
        geometryVertexSink.vertex(var3 - var9 - var12, var4 - var10 - var13, var5 - var11 - var14, 0.0F, 1.0F, var7);
        geometryVertexSink.vertex(var3 - var9 + var12, var4 - var10 + var13, var5 - var11 + var14, 0.0F, 0.0F, var7);
        geometryVertexSink.vertex(var3 + var9 + var12, var4 + var10 + var13, var5 + var11 + var14, 1.0F, 0.0F, var7);
        geometryVertexSink.vertex(var3 + var9 - var12, var4 + var10 - var13, var5 + var11 - var14, 1.0F, 1.0F, var7);
    }

    public static boolean canRender(double var0, double var2, double var4, float var6, float var7, float var8, float var9) {
        return clamp01(var9) > 0.0F && 
            var6 > 0.0F && 
            var7 > 0.0F && 
            var8 > 0.0F && 
            Float.isFinite(var6) && 
            Float.isFinite(var7) && 
            Float.isFinite(var8) && 
            Float.isFinite((float) var0) && 
            Float.isFinite((float) var2) && 
            Float.isFinite((float) var4);
    }
}
