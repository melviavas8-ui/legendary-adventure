package klodovka.klaifmvp.render.target;

import com.mojang.blaze3d.vertex.BufferBuilder;
import klodovka.klaifmvp.module.impl.visual.TargetESPModule;
import klodovka.klaifmvp.render.WorldProjection;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public final class DonorCrystalEffect {

    private final TargetMeshRenderer mesh = new TargetMeshRenderer();

    private LivingEntity retained;

    private final TargetScanRenderer scan;

    private final DonorCrystalAnimation animation = new DonorCrystalAnimation();

    private String mode;

    private static final Identifier GLOW = Identifier.parse("daamky:textures/target/donor_crystal_glow.png");

    public DonorCrystalEffect() {
        this.scan = new TargetScanRenderer();
    }

    private static void vertex(
        BufferBuilder builder, 
        Matrix4f matrix, 
        float var2, 
        float var3, 
        float var4, 
        float var5, 
        float var6, 
        int var7) {
        builder.addVertex(matrix, var2, var3, var4).setUv(var5, var6).setColor(var7);
    }

    public void reset() {
        this.retained = null;
        this.mode = null;
        this.animation.reset();
        this.mesh.release();
        this.scan.release();
    }

    public void render(TargetESPModule targetESPModule, LivingEntity retained, float var3, LevelRenderState levelRenderState) {
        Minecraft client = Minecraft.getInstance();
        if (!targetESPModule.usesDonorTargetEsp() || 
            client.level == null || 
            this.retained != null && 
            (this.retained.level() != client.level || 
            !this.retained.isAlive() || 
            this.retained.isRemoved())) {
            this.reset();
            if (!targetESPModule.usesDonorTargetEsp() || client.level == null) {
                return;
            }
        }
        if (!targetESPModule.mode.getValue().equals(this.mode)) {
            this.reset();
            this.mode = targetESPModule.mode.getValue();
        }
        boolean var6 = retained != null && 
            retained != client.player && 
            retained.isAlive() && 
            !retained.isRemoved() && 
            retained.level() == client.level;
        long lastFrameNanos = System.nanoTime();
        float var9 = this.animation.visibility(var6, lastFrameNanos);
        if (var6) {
            this.retained = retained;
        }
        if (var9 <= 0.0F && !var6) {
            this.retained = null;
        }
        if (this.retained != null && !(var9 <= 0.01F)) {
            Camera camera = client.gameRenderer.mainCamera();
            Vec3 vector = WorldProjection.interpolatedPosition(this.retained, var3).subtract(camera.position());
            float bbWidth = this.retained.getBbWidth();
            float bbHeight = this.retained.getBbHeight();
            float var14 = targetESPModule.usesCrystalsTargetEsp() ? 0.0F : Mth.sin(Math.max(0.0F, this.retained.hurtTime - var3) * (float) (Math.PI / 10)) * 0.5F;
            int markerColor = targetESPModule.getMarkerColor();
            int secondaryMarkerColor = targetESPModule.getSecondaryMarkerColor();
            float var17 = targetESPModule.effectHurtColor.getValue() ? var14 : 0.0F;
            if (targetESPModule.usesCrystalsTargetEsp()) {
                markerColor = DonorGeometryMath.mix(markerColor, -65536, var17);
            } else {
                markerColor = DonorGeometryMath.mix(markerColor, -49088, var17);
                secondaryMarkerColor = DonorGeometryMath.mix(secondaryMarkerColor, -49088, var17);
            }
            if (targetESPModule.mode.is("Сканирование")) {
                this.scan.render(
                    levelRenderState, 
                    this.retained, 
                    vector, 
                    bbHeight, 
                    markerColor, 
                    secondaryMarkerColor, 
                    var9, 
                    var3, 
                    targetESPModule);
            } else {
                Matrix4f matrix = WorldProjection.cameraViewPose(camera);
                Quaternionf quaternionf = matrix.getNormalizedRotation(new Quaternionf()).conjugate();
                this.mesh.beginFrame();
                if (targetESPModule.usesCrystalsTargetEsp()) {
                    this.animation.advance(lastFrameNanos);
                    BufferBuilder builder = this.mesh.begin();
                    DonorCrystalGeometry.emitSprites(
                        (var2x, var3x, var4x, var5x, var6x, var7x) -> vertex(
                        builder, 
                        matrix, 
                        var2x, 
                        var3x, 
                        var4x, 
                        var5x, 
                        var6x, 
                        var7x), 
                        vector.x, 
                        vector.y, 
                        vector.z, 
                        bbWidth, 
                        bbHeight, 
                        var9, 
                        var14, 
                        this.animation.phase(), 
                        markerColor, 
                        quaternionf);
                    this.mesh.drawDonor(builder, GLOW, true);
                    BufferBuilder builder2 = this.mesh.beginTriangles();
                    DonorCrystalGeometry.emitCrystals(
                        (var2x, var3x, var4x, var5x) -> vertex(
                        builder2, 
                        matrix, 
                        var2x, 
                        var3x, 
                        var4x, 
                        0.0F, 
                        0.0F, 
                        var5x), 
                        vector.x, 
                        vector.y, 
                        vector.z, 
                        bbWidth, 
                        bbHeight, 
                        var9, 
                        var14, 
                        this.animation.phase(), 
                        markerColor);
                    this.mesh.drawDonor(builder2, null, true);
                }
            }
        }
    }
}
