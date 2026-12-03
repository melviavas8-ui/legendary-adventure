package klodovka.klaifmvp.render.target;

import java.awt.Color;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public final class DonorCrystalGeometry {

    private static final float SPRITE_ROTATION_DEGREES = 90.0F;

    private static final float SPRITE_ALPHA = 38.0F;

    private static final float GLOW_ALPHA = 105.0F;

    private static final float GLOW_SIZE = 0.28F;

    private static final float MODEL_ROTATION_DEGREES = 90.0F;

    private static final float OPAQUE_ALPHA = 255.0F;

    private static final float FRONT_ALPHA = 235.0F;

    private static final float SHADED_BRIGHTNESS = 0.48F;

    private static final float SIDE_ALPHA = 205.0F;

    private static final float TARGET_CENTER_FACTOR = 0.5F;

    private static final float LEAN_FACTOR = 0.5F;

    private static final float MIN_DIRECTION_LENGTH_SQUARED = 1.0E-4F;

    private static final float CRYSTAL_SCALE = 0.07F;

    private static final float FACE_1_VERTEX_1_Y = 1.39F;

    private static final float FACE_1_VERTEX_2_X = 0.89F;

    private static final float FACE_1_VERTEX_3_Z = 0.89F;

    private static final float FACE_2_VERTEX_1_Y = 1.39F;

    private static final float FACE_2_VERTEX_2_Z = 0.89F;

    private static final float FACE_2_VERTEX_3_X = -0.89F;

    private static final float FACE_3_VERTEX_1_Y = 1.39F;

    private static final float FACE_3_VERTEX_2_X = -0.89F;

    private static final float FACE_3_VERTEX_3_Z = -0.89F;

    private static final float FACE_4_VERTEX_1_Y = 1.39F;

    private static final float FACE_4_VERTEX_2_Z = -0.89F;

    private static final float FACE_4_VERTEX_3_X = 0.89F;

    private static final float FACE_5_VERTEX_1_Y = -1.39F;

    private static final float FACE_5_VERTEX_2_Z = 0.89F;

    private static final float FACE_5_VERTEX_3_X = 0.89F;

    private static final float FACE_6_VERTEX_1_Y = -1.39F;

    private static final float FACE_6_VERTEX_2_X = -0.89F;

    private static final float FACE_6_VERTEX_3_Z = 0.89F;

    private static final float FACE_7_VERTEX_1_Y = -1.39F;

    private static final float FACE_7_VERTEX_2_Z = -0.89F;

    private static final float FACE_7_VERTEX_3_X = -0.89F;

    private static final float FACE_8_VERTEX_1_Y = -1.39F;

    private static final float FACE_8_VERTEX_2_X = 0.89F;

    private static final float FACE_8_VERTEX_3_Z = -0.89F;

    private static final float ORBIT_SCALE = 1.5F;

    private static final float BASE_ORBIT_SCALE = 1.2F;

    private static final float VISIBILITY_RADIUS_SHRINK = 0.5F;

    private static final float HIT_RADIUS_SHRINK = 0.3F;

    private static final float MIN_ORBIT_HEIGHT = 0.1F;

    private static final int RGB_MASK = 16777215;

    private static final int ALPHA_MASK = -16777216;

    private static final float HALF_QUAD_SIZE = 0.5F;

    public static void emitSprites(
        TexturedPointSink texturedPointSink, 
        double centerX, 
        double centerY, 
        double centerZ, 
        float baseRadius, 
        float height, 
        float visibility, 
        float hitProgress, 
        float phase, 
        int color, 
        Quaternionfc quaternionfc) {
        float clampedVisibility = clamp01(visibility);
        if (canRender(centerX, centerY, centerZ, baseRadius, height, clampedVisibility)) {
            float radius = orbitRadius(baseRadius, clampedVisibility, clamp01(hitProgress));
            float rotationDegrees = Float.isFinite(phase) ? phase * SPRITE_ROTATION_DEGREES : 0.0F;
            Vector3f vector = new Vector3f(1.0F, 0.0F, 0.0F).rotate(quaternionfc);
            Vector3f vector2 = new Vector3f(0.0F, 1.0F, 0.0F).rotate(quaternionfc);
            int spriteColor = withAlpha(color, (int) (SPRITE_ALPHA * clampedVisibility));
            int glowColor = withAlpha(brighten(color, 80), (int) (GLOW_ALPHA * clampedVisibility));
            float originX = (float) centerX;
            float originY = (float) centerY;
            float originZ = (float) centerZ;
            for (byte angleDegrees = 0; angleDegrees < 360; angleDegrees += 12) {
                float angleRadians = (float) Math.toRadians(angleDegrees + rotationDegrees);
                float offsetX = originX + (float) Math.sin(angleRadians) * radius;
                float offsetY = originY + orbitHeight(angleDegrees, height);
                float offsetZ = originZ + (float) Math.cos(angleRadians) * radius;
                billboardQuad(texturedPointSink, vector, vector2, offsetX, offsetY, offsetZ, 1.0F, spriteColor);
                billboardQuad(texturedPointSink, vector, vector2, offsetX, offsetY, offsetZ, GLOW_SIZE, glowColor);
            }
        }
    }

    private static void billboardQuad(
        TexturedPointSink texturedPointSink, 
        Vector3f right, 
        Vector3f up, 
        float x, 
        float y, 
        float z, 
        float size, 
        int color) {
        float halfSize = size * HALF_QUAD_SIZE;
        float rightX = right.x * halfSize;
        float rightY = right.y * halfSize;
        float rightZ = right.z * halfSize;
        float upX = up.x * halfSize;
        float upY = up.y * halfSize;
        float upZ = up.z * halfSize;
        texturedPointSink.vertex(x - rightX - upX, y - rightY - upY, z - rightZ - upZ, 0.0F, 1.0F, color);
        texturedPointSink.vertex(x - rightX + upX, y - rightY + upY, z - rightZ + upZ, 0.0F, 0.0F, color);
        texturedPointSink.vertex(x + rightX + upX, y + rightY + upY, z + rightZ + upZ, 1.0F, 0.0F, color);
        texturedPointSink.vertex(x + rightX - upX, y + rightY - upY, z + rightZ - upZ, 1.0F, 1.0F, color);
    }

    private DonorCrystalGeometry() {
    }

    private static float orbitRadius(float baseRadius, float visibility, float hitProgress) {
        return baseRadius * ORBIT_SCALE * (BASE_ORBIT_SCALE - VISIBILITY_RADIUS_SHRINK * visibility) * (1.0F - HIT_RADIUS_SHRINK * hitProgress);
    }

    private static int brighten(int color, int amount) {
        int red = Math.min(255, (color >> 16 & 0xFF) + amount);
        int green = Math.min(255, (color >> 8 & 0xFF) + amount);
        int blue = Math.min(255, (color & 0xFF) + amount);
        return color & ALPHA_MASK | red << 16 | green << 8 | blue;
    }

    private static boolean canRender(double var0, double var2, double var4, float var6, float var7, float var8) {
        return var8 > 0.0F && 
            var6 > 0.0F && 
            var7 > 0.0F && 
            Float.isFinite(var6) && 
            Float.isFinite(var7) && 
            Float.isFinite((float) var0) && 
            Float.isFinite((float) var2) && 
            Float.isFinite((float) var4);
    }

    private static int withAlpha(int color, int alpha) {
        return color & RGB_MASK | alpha << 24;
    }

    private static void triangle(
        ModelPointSink modelPointSink, 
        Matrix4f matrix, 
        Vector3f vector, 
        float x1, 
        float y1, 
        float z1, 
        float x2, 
        float y2, 
        float z2, 
        float x3, 
        float y3, 
        float z3, 
        int color) {
        matrix.transformPosition(x1, y1, z1, vector);
        modelPointSink.vertex(vector.x, vector.y, vector.z, color);
        matrix.transformPosition(x2, y2, z2, vector);
        modelPointSink.vertex(vector.x, vector.y, vector.z, color);
        matrix.transformPosition(x3, y3, z3, vector);
        modelPointSink.vertex(vector.x, vector.y, vector.z, color);
    }

    private static int scaleBrightness(int color, float brightness) {
        float[] values = Color.RGBtoHSB(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, null);
        return Color.HSBtoRGB(values[0], values[1], values[2] * brightness);
    }

    public static void emitCrystals(
        ModelPointSink modelPointSink, 
        double centerX, 
        double centerY, 
        double centerZ, 
        float baseRadius, 
        float height, 
        float visibility, 
        float hitProgress, 
        float phase, 
        int color) {
        float clampedVisibility = clamp01(visibility);
        if (canRender(centerX, centerY, centerZ, baseRadius, height, clampedVisibility)) {
            float radius = orbitRadius(baseRadius, clampedVisibility, clamp01(hitProgress));
            float rotationDegrees = Float.isFinite(phase) ? phase * MODEL_ROTATION_DEGREES : 0.0F;
            int highlightColor = withAlpha(brighten(color, 105), (int) (OPAQUE_ALPHA * clampedVisibility));
            int baseColor = withAlpha(color, (int) (FRONT_ALPHA * clampedVisibility));
            int shadedColor = withAlpha(scaleBrightness(color, SHADED_BRIGHTNESS), (int) (SIDE_ALPHA * clampedVisibility));
            float originX = (float) centerX;
            float originY = (float) centerY;
            float originZ = (float) centerZ;
            Vector3f direction = new Vector3f();
            Quaternionf rotation = new Quaternionf();
            Matrix4f transform = new Matrix4f();
            Vector3f scratchPosition = new Vector3f();
            for (byte angleDegrees = 0; angleDegrees < 360; angleDegrees += 12) {
                float angleRadians = (float) Math.toRadians(angleDegrees + rotationDegrees);
                float offsetX = (float) Math.sin(angleRadians) * radius;
                float offsetY = orbitHeight(angleDegrees, height);
                float offsetZ = (float) Math.cos(angleRadians) * radius;
                direction.set(-offsetX, (height * TARGET_CENTER_FACTOR - offsetY) * LEAN_FACTOR, -offsetZ);
                if (direction.lengthSquared() < MIN_DIRECTION_LENGTH_SQUARED) {
                    direction.set(0.0F, 1.0F, 0.0F);
                } else {
                    direction.normalize();
                }
                rotation.rotationTo(0.0F, 1.0F, 0.0F, direction.x, direction.y, direction.z);
                transform.translation(originX + offsetX, originY + offsetY, originZ + offsetZ).rotate(rotation).scale(CRYSTAL_SCALE);
                int faceColorA = angleDegrees / 12 % 2 == 0 ? highlightColor : baseColor;
                int faceColorB = angleDegrees / 12 % 2 == 0 ? baseColor : highlightColor;
                triangle(
                    modelPointSink, 
                    transform, 
                    scratchPosition, 
                    0.0F, 
                    FACE_1_VERTEX_1_Y, 
                    0.0F, 
                    FACE_1_VERTEX_2_X, 
                    0.0F, 
                    0.0F, 
                    0.0F, 
                    0.0F, 
                    FACE_1_VERTEX_3_Z, 
                    faceColorA);
                triangle(
                    modelPointSink, 
                    transform, 
                    scratchPosition, 
                    0.0F, 
                    FACE_2_VERTEX_1_Y, 
                    0.0F, 
                    0.0F, 
                    0.0F, 
                    FACE_2_VERTEX_2_Z, 
                    FACE_2_VERTEX_3_X, 
                    0.0F, 
                    0.0F, 
                    faceColorB);
                triangle(
                    modelPointSink, 
                    transform, 
                    scratchPosition, 
                    0.0F, 
                    FACE_3_VERTEX_1_Y, 
                    0.0F, 
                    FACE_3_VERTEX_2_X, 
                    0.0F, 
                    0.0F, 
                    0.0F, 
                    0.0F, 
                    FACE_3_VERTEX_3_Z, 
                    baseColor);
                triangle(
                    modelPointSink, 
                    transform, 
                    scratchPosition, 
                    0.0F, 
                    FACE_4_VERTEX_1_Y, 
                    0.0F, 
                    0.0F, 
                    0.0F, 
                    FACE_4_VERTEX_2_Z, 
                    FACE_4_VERTEX_3_X, 
                    0.0F, 
                    0.0F, 
                    highlightColor);
                triangle(
                    modelPointSink, 
                    transform, 
                    scratchPosition, 
                    0.0F, 
                    FACE_5_VERTEX_1_Y, 
                    0.0F, 
                    0.0F, 
                    0.0F, 
                    FACE_5_VERTEX_2_Z, 
                    FACE_5_VERTEX_3_X, 
                    0.0F, 
                    0.0F, 
                    shadedColor);
                triangle(
                    modelPointSink, 
                    transform, 
                    scratchPosition, 
                    0.0F, 
                    FACE_6_VERTEX_1_Y, 
                    0.0F, 
                    FACE_6_VERTEX_2_X, 
                    0.0F, 
                    0.0F, 
                    0.0F, 
                    0.0F, 
                    FACE_6_VERTEX_3_Z, 
                    baseColor);
                triangle(
                    modelPointSink, 
                    transform, 
                    scratchPosition, 
                    0.0F, 
                    FACE_7_VERTEX_1_Y, 
                    0.0F, 
                    0.0F, 
                    0.0F, 
                    FACE_7_VERTEX_2_Z, 
                    FACE_7_VERTEX_3_X, 
                    0.0F, 
                    0.0F, 
                    shadedColor);
                triangle(
                    modelPointSink, 
                    transform, 
                    scratchPosition, 
                    0.0F, 
                    FACE_8_VERTEX_1_Y, 
                    0.0F, 
                    FACE_8_VERTEX_2_X, 
                    0.0F, 
                    0.0F, 
                    0.0F, 
                    0.0F, 
                    FACE_8_VERTEX_3_Z, 
                    faceColorB);
            }
        }
    }

    private static float orbitHeight(int angle, float height) {
        float wave = Math.abs((float) Math.sin(angle));
        return MIN_ORBIT_HEIGHT + height * wave * wave;
    }

    private static float clamp01(float value) {
        return Float.isNaN(value) ? 0.0F : Math.max(0.0F, Math.min(1.0F, value));
    }
}
