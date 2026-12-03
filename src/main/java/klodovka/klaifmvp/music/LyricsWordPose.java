package klodovka.klaifmvp.music;

public final class LyricsWordPose {

    public static Pose sample(int var0, float var1, float var2) {
        float var3 = ease(var1 / 0.28F);
        float var4 = var2 < 0.0F ? 0.0F : 1.0F - (float) Math.exp(-Math.max(0.0F, var2) * 1.4F);
        float var5 = var0 * 2.3999631F;
        return new Pose(
            (float) Math.cos(var5) * 2.8F, 
            (float) Math.sin(var5) * 1.2F + 0.5F, 
            Math.max(0.0F, var1) * 0.055F, 
            0.9F + 0.1F * var3, 
            (float) Math.sin(var5) * 0.12F, 
            (float) Math.cos(var5) * 0.035F, 
            (0.85F + 0.15F * var3) * (1.0F - 0.8F * var4));
    }

    private static float ease(float var0) {
        var0 = Math.clamp(var0, 0.0F, 1.0F);
        return 1.0F - (1.0F - var0) * (1.0F - var0) * (1.0F - var0);
    }

    private LyricsWordPose() {
    }

    public record Pose(float x, float y, float depth, float scale, float yaw, float roll, float opacity) {
    }
}
