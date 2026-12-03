package klodovka.klaifmvp.render.gui;

import klodovka.klaifmvp.util.math.InterpolationMath;

final class PackedGuiAttributes {

    private static final int MODE_FLAG = 4096;

    static final float RADIUS_SCALE = 16.0F;

    static final float SIZE_SCALE = 8.0F;

    static final float MAX_DUAL_RADIUS = 255.9375F;

    static float packDual12(float var0, float var1) {
        int var2 = InterpolationMath.clamp(Math.round(var0 * 16.0F), 0, 4095);
        int var3 = InterpolationMath.clamp(Math.round(var1 * 16.0F), 0, 4095);
        return var2 * 4096.0F + var3;
    }

    static float packDual12Raw(int var0, int var1) {
        return InterpolationMath.clamp(var0, 0, 4095) * 4096.0F + InterpolationMath.clamp(var1, 0, 4095);
    }

    static int packSignedSize(float var0) {
        return InterpolationMath.clamp(Math.round(var0 * 8.0F), -32768, 32767);
    }

    static float packZ(float var0, int var1, boolean var2) {
        int var3 = InterpolationMath.clamp(Math.round(var0 * 16.0F), 0, 4095);
        if (var2) {
            var3 |= 4096;
        }
        return var3 * 256.0F + InterpolationMath.clampByte(var1);
    }

    private PackedGuiAttributes() {
    }

    static float snormChannel(int var0) {
        return var0 / 127.5F - 1.0F;
    }

    static int packU8Pair(int var0, int var1) {
        return InterpolationMath.clampByte(var0) | InterpolationMath.clampByte(var1) << 8;
    }

    static int packRadius(float var0) {
        return InterpolationMath.clamp(Math.round(var0 * 16.0F), 0, 32767);
    }

    static int packSize(float var0) {
        return InterpolationMath.clamp(Math.round(var0 * 8.0F), 0, 32767);
    }
}
