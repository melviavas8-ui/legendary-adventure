package klodovka.klaifmvp.music;

import java.nio.FloatBuffer;
import klodovka.klaifmvp.music.LyricsImage.Image;

public final class ExtrudedLyricsGeometry {

    private ExtrudedLyricsGeometry() {
    }

    private static void vertex(
        FloatBuffer buffer, 
        float var1, 
        float var2, 
        float var3, 
        float var4, 
        float var5, 
        float var6, 
        float var7, 
        float var8, 
        float var9) {
        buffer.put(var1).put(var2).put(var3).put(var9);
        buffer.put(var4).put(var5).put(var6).put(0.0F);
        buffer.put(var7).put(var8).put(0.0F).put(0.0F);
    }

    public static float[] create(Image image) {
        FloatBuffer buffer = FloatBuffer.allocate((12 + image.contour().length / 4 * 6) * 12);
        for (int index = 0; index < 2; index++) {
            float var3 = index == 0 ? 0.0F : -1.0F;
            float var4 = index == 0 ? 1.0F : -1.0F;
            vertex(buffer, -0.5F, -0.5F, var3, 0.0F, 0.0F, var4, 0.0F, 1.0F, 0.0F);
            vertex(buffer, 0.5F, -0.5F, var3, 0.0F, 0.0F, var4, 1.0F, 1.0F, 0.0F);
            vertex(buffer, 0.5F, 0.5F, var3, 0.0F, 0.0F, var4, 1.0F, 0.0F, 0.0F);
            vertex(buffer, -0.5F, -0.5F, var3, 0.0F, 0.0F, var4, 0.0F, 1.0F, 0.0F);
            vertex(buffer, 0.5F, 0.5F, var3, 0.0F, 0.0F, var4, 1.0F, 0.0F, 0.0F);
            vertex(buffer, -0.5F, 0.5F, var3, 0.0F, 0.0F, var4, 0.0F, 0.0F, 0.0F);
        }
        float[] values = image.contour();
        for (byte index2 = 0; index2 < values.length; index2 += 4) {
            float var12 = values[index2];
            float var5 = values[index2 + 1];
            float var6 = values[index2 + 2];
            float var7 = values[index2 + 3];
            float var8 = var7 - var5;
            float var9 = var12 - var6;
            vertex(buffer, var12, var5, 0.0F, var8, var9, 0.0F, 0.0F, 0.0F, 1.0F);
            vertex(buffer, var6, var7, 0.0F, var8, var9, 0.0F, 0.0F, 0.0F, 1.0F);
            vertex(buffer, var6, var7, -1.0F, var8, var9, 0.0F, 0.0F, 0.0F, 1.0F);
            vertex(buffer, var12, var5, 0.0F, var8, var9, 0.0F, 0.0F, 0.0F, 1.0F);
            vertex(buffer, var6, var7, -1.0F, var8, var9, 0.0F, 0.0F, 0.0F, 1.0F);
            vertex(buffer, var12, var5, -1.0F, var8, var9, 0.0F, 0.0F, 0.0F, 1.0F);
        }
        return buffer.array();
    }
}
