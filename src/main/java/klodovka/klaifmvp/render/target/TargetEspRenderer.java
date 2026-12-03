package klodovka.klaifmvp.render.target;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Objects;
import klodovka.klaifmvp.animation.AnimationClock;
import klodovka.klaifmvp.module.impl.visual.TargetESPModule;
import klodovka.klaifmvp.render.VisibilityVolumes;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class TargetEspRenderer {

    private final TargetLighting lighting;

    private LivingEntity lastTarget;

    private String lastMode;

    private final AnimationClock clock;

    private final TargetMeshRenderer mesh = new TargetMeshRenderer();

    private static final int PARTICLES = 30;

    private long animationNanos;

    private float visibility;

    private final Matrix4f lineProjection;

    private final Matrix4f lineInverseProjection;

    private long lastFrame;

    private void crystals(PoseStack pose, Vec3 vector, LivingEntity entity, int var4, float var5, long var6) {
        double var8 = var6 / 1000.0;
        float bbWidth = entity.getBbWidth();
        float bbHeight = entity.getBbHeight();
        Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
        Vec3 vector2 = camera.position();
        PoseStack pose2 = pose;
        int var15 = this.rgba(Math.min(255, Math.round(Colors.red(var4) / 0.75F)), Math.min(255, Math.round(Colors.green(var4) / 0.75F)), Math.min(255, Math.round(Colors.blue(var4) / 0.75F)), 255.0);
        for (int index = 0; index < 3; index++) {
            BufferBuilder builder = this.mesh.begin();
            float var18 = index == 2 ? -0.55F : 1.0F;
            float var19 = index == 0 ? 1.5F : 1.1F;
            for (int index2 = 0; index2 < 30; index2++) {
                float var21 = (float) (index2 / 30.0F * Math.PI * 2.0);
                float var22 = var21 + (float) (var8 * var19 * var18);
                float var23 = bbWidth * (1.02F + 0.13F * (float) Math.sin(var8 * 2.3 + index2 * 0.85F));
                float var24 = (float) (Math.sin(var22) * var23);
                float var25 = (float) (Math.cos(var22) * var23);
                float var26 = 0.5F + 0.5F * (float) Math.sin(index2 * 1.05F - var8 * 3.4F);
                float var27 = bbHeight * (0.1F + 0.8F * var26) + 0.05F * (float) Math.sin(var8 * 5.0 + index2 * 1.3F);
                float var28 = 1.0F + 0.28F * (float) Math.sin(var8 * 4.2 + index2 * 1.7F);
                float var29 = var5 * var28;
                float var30 = 0.5F + 0.5F * (float) Math.sin(var8 * 5.0 - index2 * 0.55F);
                int var31 = Colors.lerp(var4, var15, 0.35F + 0.45F * var30) & 16777215;
                pose2.pushPose();
                pose2.translate(vector.x + var24 - vector2.x, vector.y + var27 - vector2.y, vector.z + var25 - vector2.z);
                if (index == 0) {
                    pose2.rotate(camera.rotation());
                    this.billboardQuad(builder, pose2.last().pose(), 0.55F * var29, var31 | (int) (var5 * 0.35F * 255.0F) << 24);
                } else {
                    pose2.rotate(new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), new Vector3f(-var24, -var27, -var25).normalize()));
                    if (index == 1) {
                        this.cubeFill(builder, pose2.last().pose(), 0.055F * var29, var31 | (int) (var5 * 0.25F * 255.0F) << 24);
                    } else {
                        this.cubeWire(builder, pose2.last().pose(), 0.055F * var29, var31 | (int) (var5 * 255.0F) << 24);
                    }
                }
                pose2.popPose();
            }
            this.mesh.drawRaw(builder, index == 0 ? TargetMeshRenderer.NIGHTIX : null, true);
        }
    }

    private void cubeFill(BufferBuilder builder, Matrix4f matrix, float var3, int var4) {
        float[][] matrix2 = new float[][] { { -var3, -var3, -var3 }, { var3, -var3, -var3 }, { var3, var3, -var3 }, { -var3, var3, -var3 }, { -var3, -var3, var3 }, { var3, -var3, var3 }, { var3, var3, var3 }, { -var3, var3, var3 } };
        int[][] matrix3 = new int[][] { { 0, 3, 2, 1 }, { 4, 5, 6, 7 }, { 0, 1, 5, 4 }, { 3, 7, 6, 2 }, { 0, 4, 7, 3 }, { 1, 2, 6, 5 } };
        for (int[] values : matrix3) {
            for (int index : values) {
                float[] values2 = matrix2[index];
                this.coloredVertex(builder, matrix, values2[0], values2[1], values2[2], 0.5F, 0.5F, var4);
            }
        }
    }

    private Vector4f colorVector(int var1) {
        return new Vector4f(Colors.red(var1) / 255.0F, Colors.green(var1) / 255.0F, Colors.blue(var1) / 255.0F, Colors.alpha(var1) / 255.0F);
    }

    private void vertex(
        BufferBuilder builder, 
        Matrix4f matrix, 
        float var3, 
        float var4, 
        float var5, 
        float var6, 
        float var7, 
        Vector4f vector) {
        builder.addVertex(matrix, var3, var4, var5).setUv(var6, var7).setColor(vector.x, vector.y, vector.z, vector.w);
    }

    private void screenLineView(BufferBuilder builder, Vector3f vector, Vector3f vector2, int var4, int var5, float var6) {
        Vector4f vector3 = this.lineProjection.transform(new Vector4f(vector.x * 0.99609375F, vector.y * 0.99609375F, vector.z * 0.99609375F, 1.0F));
        Vector4f vector4 = this.lineProjection.transform(new Vector4f(vector2.x * 0.99609375F, vector2.y * 0.99609375F, vector2.z * 0.99609375F, 1.0F));
        if (!(vector3.w <= 0.001F) && !(vector4.w <= 0.001F)) {
            RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
            float var10 = (vector4.x / vector4.w - vector3.x / vector3.w) * renderTarget.width;
            float var11 = (vector4.y / vector4.w - vector3.y / vector3.w) * renderTarget.height;
            float var12 = (float) Math.sqrt(var10 * var10 + var11 * var11);
            if (!(var12 < 1.0E-4F)) {
                float var13 = -var11 / var12 * (var6 + 2.0F) / renderTarget.width;
                float var14 = var10 / var12 * (var6 + 2.0F) / renderTarget.height;
                for (int index = 0; index < 4; index++) {
                    boolean var16 = index < 2;
                    float var17 = index != 0 && index != 3 ? 1.0F : -1.0F;
                    Vector4f vector5 = new Vector4f(var16 ? vector3 : vector4);
                    vector5.x = vector5.x + var13 * var17 * vector5.w;
                    vector5.y = vector5.y + var14 * var17 * vector5.w;
                    this.lineInverseProjection.transform(vector5);
                    vector5.div(vector5.w);
                    builder.addVertex(vector5.x, vector5.y, vector5.z)
                        .setUv(var17 * (var6 * 0.5F + 1.0F), var6 * 0.5F)
                        .setColor(var16 ? var4 : var5);
                }
            }
        }
    }

    private void billboardQuad(BufferBuilder builder, Matrix4f matrix, float var3, int var4) {
        this.lighting.add(matrix, 0.0F, 0.0F, 0.0F, var3, var4);
        Vector4f vector = this.colorVector(var4);
        float var6 = var3 * 0.5F;
        this.vertex(builder, matrix, -var6, -var6, 0.0F, 0.0F, 1.0F, vector);
        this.vertex(builder, matrix, -var6, var6, 0.0F, 0.0F, 0.0F, vector);
        this.vertex(builder, matrix, var6, var6, 0.0F, 1.0F, 0.0F, vector);
        this.vertex(builder, matrix, var6, -var6, 0.0F, 1.0F, 1.0F, vector);
    }

    public TargetEspRenderer() {
        this.clock = new AnimationClock();
        this.lighting = new TargetLighting();
        this.lineProjection = new Matrix4f();
        this.lineInverseProjection = new Matrix4f();
    }

    public void reset() {
        this.lastTarget = null;
        this.lastMode = null;
        this.visibility = 0.0F;
        this.lastFrame = 0L;
        this.animationNanos = 0L;
        this.clock.reset();
        this.mesh.release();
        this.lighting.release();
    }

    private void coloredVertex(
        BufferBuilder builder, 
        Matrix4f matrix, 
        float var3, 
        float var4, 
        float var5, 
        float var6, 
        float var7, 
        int var8) {
        this.vertex(builder, matrix, var3, var4, var5, var6, var7, this.colorVector(var8));
    }

    private int rgba(int var1, int var2, int var3, double var4) {
        return Colors.pack(var1, var2, var3, (int) var4);
    }

    private void cubeWire(BufferBuilder builder, Matrix4f matrix, float var3, int var4) {
        for (int index = 0; index < 3; index++) {
            for (byte var6 = -1; var6 <= 1; var6 += 2) {
                for (byte var7 = -1; var7 <= 1; var7 += 2) {
                    float[] values = new float[3];
                    float[] values2 = new float[3];
                    values[index] = -var3;
                    values2[index] = var3;
                    values[(index + 1) % 3] = values2[(index + 1) % 3] = var6 * var3;
                    values[(index + 2) % 3] = values2[(index + 2) % 3] = var7 * var3;
                    Vector3f vector = matrix.transformPosition(values[0], values[1], values[2], new Vector3f());
                    Vector3f vector2 = matrix.transformPosition(values2[0], values2[1], values2[2], new Vector3f());
                    this.screenLineView(builder, vector, vector2, var4, var4, 1.0F);
                }
            }
        }
    }

    public void render(TargetESPModule targetESPModule, LivingEntity lastTarget, float var3) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || 
            !targetESPModule.usesCrystalsTargetEsp() || 
            this.lastTarget != null && 
            this.lastTarget.level() != client.level) {
            if (this.lastTarget != null || this.lastFrame != 0L) {
                this.reset();
            }
        } else {
            long lastFrame = System.nanoTime();
            double var7 = this.lastFrame == 0L ? 0.0 : Math.clamp((lastFrame - this.lastFrame) / 1.0E9, 0.0, 0.1);
            this.lastFrame = lastFrame;
            if (!Objects.equals(this.lastMode, targetESPModule.mode.getValue())) {
                this.reset();
                this.lastFrame = lastFrame;
                this.lastMode = targetESPModule.mode.getValue();
            }
            boolean var9 = lastTarget != null && lastTarget.isAlive() && !lastTarget.isRemoved() && lastTarget.level() == client.level;
            if (var9 && lastTarget != this.lastTarget) {
                this.visibility = 0.0F;
                this.lastTarget = lastTarget;
            }
            if (!client.isPaused()) {
                this.visibility = this.visibility + ((var9 ? 1 : 0) - this.visibility) * (float) Math.sin(Math.min(var7 / 0.15, 1.0) * Math.PI * 0.5);
            }
            this.animationNanos = (long) (this.clock.advance(lastFrame, client.isPaused()) * 1.0E9);
            if (this.lastTarget != null && !(this.visibility <= 0.001F)) {
                Vec3 vector = WorldProjection.interpolatedPosition(this.lastTarget, var3);
                if (VisibilityVolumes.visible(this.lastTarget.getBoundingBox().inflate(3.0))) {
                    PoseStack pose = new PoseStack();
                    pose.mulPose(WorldProjection.cameraViewPose(client.gameRenderer.mainCamera()));
                    this.lineProjection.set(WorldProjection.levelProjection());
                    this.lineInverseProjection.set(this.lineProjection).invert();
                    this.mesh.beginFrame();
                    this.lighting.begin(targetESPModule.surfaceLighting.getValue(), pose.last().pose());
                    try {
                        this.crystals(
                            pose, 
                            vector, 
                            this.lastTarget, 
                            targetESPModule.getMarkerColor(), 
                            this.visibility, 
                            this.animationNanos / 1000000L);
                        this.lighting.finish();
                    } finally {
                        this.lighting.endFrame();
                    }
                }
            } else {
                if (!var9) {
                    this.lastTarget = null;
                }
            }
        }
    }
}
