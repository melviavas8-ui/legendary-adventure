package klodovka.klaifmvp.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector4f;

public final class WorldProjection {

    private static boolean levelProjectionCaptured;

    private static final Matrix4f LEVEL_PROJECTION = new Matrix4f();

    private static final ThreadLocal<Vector4f> CLIP = ThreadLocal.withInitial(Vector4f::new);

    public static ScreenBounds includeInBounds(Minecraft client, ScreenBounds screenBounds, double var2, double var4, double var6) {
        ScreenPoint screenPoint = projectToScreen(client, var2, var4, var6);
        if (screenPoint == null) {
            return screenBounds;
        } else {
            return screenBounds == null ? new ScreenBounds(screenPoint.x(), screenPoint.y(), screenPoint.x(), screenPoint.y()) : new ScreenBounds(Math.min(screenBounds.minX(), screenPoint.x()), Math.min(screenBounds.minY(), screenPoint.y()), Math.max(screenBounds.maxX(), screenPoint.x()), Math.max(screenBounds.maxY(), screenPoint.y()));
        }
    }

    public static ScreenPoint projectToScreen(Minecraft client, Vec3 vector) {
        return vector == null ? null : projectToScreen(client, vector.x, vector.y, vector.z);
    }

    public static Vector4f toViewSpace(Vec3 vector, Vec3 vector2, Matrix4f matrix, Vector4f vector3) {
        return vector3.set((float) (vector.x - vector2.x), (float) (vector.y - vector2.y), (float) (vector.z - vector2.z), 1.0F)
            .mul(matrix);
    }

    public static Vector4f toViewSpace(Vec3 vector, Vec3 vector2, Matrix4f matrix) {
        return toViewSpace(vector, vector2, matrix, new Vector4f());
    }

    private WorldProjection() {
    }

    public static Matrix4fc levelProjection() {
        return levelProjectionCaptured ? LEVEL_PROJECTION : null;
    }

    public static Matrix4f levelProjectionCopy() {
        return levelProjectionCaptured ? new Matrix4f(LEVEL_PROJECTION) : null;
    }

    public static ScreenBounds projectBoxBounds(
        Minecraft client, 
        double var1, 
        double var3, 
        double var5, 
        double var7, 
        double var9, 
        double var11) {
        if (client.getWindow() != null && client.gameRenderer != null && levelProjectionCaptured) {
            CameraRenderState cameraRenderState = client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
            if (!cameraRenderState.initialized) {
                return null;
            } else {
                int guiScaledWidth = client.getWindow().getGuiScaledWidth();
                int guiScaledHeight = client.getWindow().getGuiScaledHeight();
                if (guiScaledWidth > 0 && guiScaledHeight > 0) {
                    float var16 = (float) cameraRenderState.pos.x();
                    float var17 = (float) cameraRenderState.pos.y();
                    float var18 = (float) cameraRenderState.pos.z();
                    Matrix4f matrix = cameraRenderState.viewRotationMatrix;
                    Matrix4f matrix2 = LEVEL_PROJECTION;
                    Vector4f vector = CLIP.get();
                    float minX = Float.POSITIVE_INFINITY;
                    float minY = Float.POSITIVE_INFINITY;
                    float maxX = Float.NEGATIVE_INFINITY;
                    float maxY = Float.NEGATIVE_INFINITY;
                    boolean var26 = false;
                    float var27 = guiScaledWidth * 0.5F;
                    float var28 = guiScaledHeight * 0.5F;
                    for (int index = 0; index < 8; index++) {
                        float var30 = (float) (((index & 1) == 0 ? var1 : var7) - var16);
                        float var31 = (float) (((index & 2) == 0 ? var3 : var9) - var17);
                        float var32 = (float) (((index & 4) == 0 ? var5 : var11) - var18);
                        vector.set(var30, var31, var32, 1.0F);
                        matrix.transform(vector);
                        matrix2.transform(vector);
                        if (!(vector.w <= 1.0E-4F)) {
                            float var33 = vector.x / vector.w;
                            float var34 = vector.y / vector.w;
                            if (!(Math.abs(var33) > 2.0F) && !(Math.abs(var34) > 2.0F)) {
                                float var35 = (var33 + 1.0F) * var27;
                                float var36 = (1.0F - var34) * var28;
                                if (var35 < minX) {
                                    minX = var35;
                                }
                                if (var36 < minY) {
                                    minY = var36;
                                }
                                if (var35 > maxX) {
                                    maxX = var35;
                                }
                                if (var36 > maxY) {
                                    maxY = var36;
                                }
                                var26 = true;
                            }
                        }
                    }
                    return var26 ? new ScreenBounds(minX, minY, maxX, maxY) : null;
                } else {
                    return null;
                }
            }
        } else {
            return null;
        }
    }

    public static void captureLevelProjection(Matrix4fc matrix) {
        LEVEL_PROJECTION.set(matrix);
        levelProjectionCaptured = true;
        Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
        VisibilityVolumes.update(matrix, cameraViewPose(camera), camera.position());
    }

    public static Vec3 interpolatedPosition(Entity entity, float var1) {
        return new Vec3(Mth.lerp((double) var1, entity.xOld, entity.getX()), Mth.lerp((double) var1, entity.yOld, entity.getY()), Mth.lerp((double) var1, entity.zOld, entity.getZ()));
    }

    public static Matrix4f buildBillboardPose(Camera camera, Vec3 vector, double var2, float var4) {
        Vec3 vector2 = camera.position();
        PoseStack pose = new PoseStack();
        pose.rotateDegrees(Axis.XP, camera.xRot());
        pose.rotateDegrees(Axis.YP, camera.yRot() + 180.0F);
        pose.translate(vector.x - vector2.x, vector.y - vector2.y + var2, vector.z - vector2.z);
        pose.rotateDegrees(Axis.YP, -camera.yRot());
        pose.rotateDegrees(Axis.XP, camera.xRot());
        if (var4 != 0.0F) {
            pose.rotateDegrees(Axis.ZP, var4);
        }
        return new Matrix4f(pose.last().pose());
    }

    public static ScreenPoint projectToScreen(Minecraft client, double var1, double var3, double var5) {
        if (client.getWindow() != null && client.gameRenderer != null && levelProjectionCaptured) {
            CameraRenderState cameraRenderState = client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
            if (!cameraRenderState.initialized) {
                return null;
            } else {
                int guiScaledWidth = client.getWindow().getGuiScaledWidth();
                int guiScaledHeight = client.getWindow().getGuiScaledHeight();
                if (guiScaledWidth > 0 && guiScaledHeight > 0) {
                    Vector4f vector = CLIP.get();
                    vector.set((float) (var1 - cameraRenderState.pos.x()), (float) (var3 - cameraRenderState.pos.y()), (float) (var5 - cameraRenderState.pos.z()), 1.0F);
                    cameraRenderState.viewRotationMatrix.transform(vector);
                    LEVEL_PROJECTION.transform(vector);
                    if (vector.w <= 1.0E-4F) {
                        return null;
                    } else {
                        float var11 = vector.x / vector.w;
                        float var12 = vector.y / vector.w;
                        if (!(Math.abs(var11) > 2.0F) && !(Math.abs(var12) > 2.0F)) {
                            float x = (var11 + 1.0F) * 0.5F * guiScaledWidth;
                            float y = (1.0F - var12) * 0.5F * guiScaledHeight;
                            return new ScreenPoint(x, y);
                        } else {
                            return null;
                        }
                    }
                } else {
                    return null;
                }
            }
        } else {
            return null;
        }
    }

    public static Matrix4f cameraViewPose(Camera camera) {
        return camera.getViewRotationMatrix(new Matrix4f());
    }

    public record ScreenBounds(float minX, float minY, float maxX, float maxY) {

        public float height() {
            return this.maxY - this.minY;
        }

        public float width() {
            return this.maxX - this.minX;
        }
    }

    public record ScreenPoint(float x, float y) {
    }
}
