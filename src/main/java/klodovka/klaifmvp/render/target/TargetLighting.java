package klodovka.klaifmvp.render.target;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.render.post.PostProcessing;
import klodovka.klaifmvp.render.world.WorldEffectRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

public final class TargetLighting {

    private final float[] radii;

    private final float[] weights;

    private final Vector3f[] positions = new Vector3f[4];

    private int count;

    private GpuBuffer uniforms;

    private TextureTarget scene;

    private final float[] powers;

    private final Matrix4f inverseProjection;

    private final Matrix4f projection;

    private final Matrix4f inverseView;

    private final Vector3f transformed;

    private final Matrix4f view;

    private final TargetOcclusionGrid grid;

    private final Vector3f[] colors = new Vector3f[4];

    private boolean enabled;

    public TargetLighting() {
        this.weights = new float[4];
        this.powers = new float[4];
        this.radii = new float[4];
        this.transformed = new Vector3f();
        this.view = new Matrix4f();
        this.inverseView = new Matrix4f();
        this.projection = new Matrix4f();
        this.inverseProjection = new Matrix4f();
        this.grid = new TargetOcclusionGrid();
        for (int index = 0; index < 4; index++) {
            this.positions[index] = new Vector3f();
            this.colors[index] = new Vector3f();
        }
    }

    void addView(float var1, float var2, float var3, float var4, int var5) {
        this.add(this.view, var1, var2, var3, var4, var5);
    }

    public void add(Matrix4f matrix, float var2, float var3, float var4, float var5, int var6) {
        if (this.enabled && !(var5 <= 0.02F)) {
            float var7 = (var6 >>> 24) / 255.0F;
            if (!(var7 <= 0.025F)) {
                matrix.transformPosition(var2, var3, var4, this.transformed);
                if (this.transformed.isFinite() && !(this.transformed.lengthSquared() > 6400.0F)) {
                    float var8 = Math.min(var5, 1.2F) * var7;
                    int index = -1;
                    float var10 = Float.POSITIVE_INFINITY;
                    for (int index2 = 0; index2 < this.count; index2++) {
                        float var12 = this.positions[index2].distanceSquared(this.transformed);
                        if (var12 < var10) {
                            var10 = var12;
                            index = index2;
                        }
                    }
                    float var17 = (var6 >> 16 & 0xFF) / 255.0F;
                    float var18 = (var6 >> 8 & 0xFF) / 255.0F;
                    float var13 = (var6 & 0xFF) / 255.0F;
                    float var14 = Math.clamp(1.6F + var5 * 1.6F, 1.8F, 3.8F);
                    if (index < 0 || !(var10 <= 0.64F) && this.count < 4) {
                        int index3 = this.count++;
                        this.positions[index3].set(this.transformed);
                        this.colors[index3].set(var17, var18, var13);
                        this.weights[index3] = this.powers[index3] = var8;
                        this.radii[index3] = var14;
                    } else {
                        float var15 = this.weights[index] + var8;
                        float var16 = var8 / var15;
                        this.positions[index].lerp(this.transformed, var16);
                        this.colors[index].lerp(new Vector3f(var17, var18, var13), var16);
                        this.weights[index] = var15;
                        this.powers[index] = Math.max(this.powers[index], var8);
                        this.radii[index] = Math.max(this.radii[index], var14);
                    }
                }
            }
        }
    }

    public void endFrame() {
        this.enabled = false;
        this.count = 0;
    }

    public void begin(boolean var1, Matrix4f matrix) {
        this.enabled = false;
        this.count = 0;
        if (var1) {
            RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
            if (renderTarget != null && renderTarget.getDepthTexture() != null && renderTarget.getColorTexture() != null) {
                if (this.scene == null || 
                    this.scene.width != renderTarget.width || 
                    this.scene.height != renderTarget.height || 
                    this.scene.getColorTexture()
                    .getFormat() != renderTarget.getColorTexture()
                    .getFormat() || 
                    this.scene.getDepthTexture()
                    .getFormat() != renderTarget.getDepthTexture()
                    .getFormat()) {
                    this.release();
                    this.scene = new TextureTarget(
                        "Daamky target lighting scene", 
                        renderTarget.width, 
                        renderTarget.height, 
                        renderTarget.getColorTexture()
                        .getFormat(), 
                        renderTarget.getDepthTexture()
                        .getFormat());
                }
                CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
                commandEncoder.copyTextureToTexture(
                    renderTarget.getColorTexture(), 
                    this.scene.getColorTexture(), 
                    0, 
                    0, 
                    0, 
                    0, 
                    0, 
                    renderTarget.width, 
                    renderTarget.height);
                GpuTextureView gpuTextureView = WorldEffectRegistry.worldDepth(renderTarget);
                commandEncoder.copyTextureToTexture(
                    gpuTextureView.texture(), 
                    this.scene.getDepthTexture(), 
                    0, 
                    0, 
                    0, 
                    0, 
                    0, 
                    renderTarget.width, 
                    renderTarget.height);
                this.view.set(matrix);
                this.inverseView.set(matrix).invert();
                this.enabled = true;
            }
        }
    }

    public void finish() {
        if (this.enabled && this.count != 0) {
            this.enabled = false;
            Minecraft client = Minecraft.getInstance();
            RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
            Matrix4fc matrix = WorldProjection.levelProjection();
            if (matrix != null) {
                this.projection.set(matrix);
                this.inverseProjection.set(matrix).invert();
                Vec3 vector = client.gameRenderer.mainCamera().position();
                this.grid.update(this.inverseView, this.positions, this.radii, this.count, vector);
                if (this.uniforms == null) {
                    this.uniforms = PostProcessing.createUniforms("Target surface lighting", 4448);
                }
                float var5 = RenderSystem.getDevice().getDeviceInfo().isZZeroToOne() ? this.count : -this.count;
                PostProcessing.writeUniforms(this.uniforms, 4448, std140Builder -> {
                    std140Builder.putMat4f(this.projection)
                        .putMat4f(this.inverseProjection)
                        .putVec4(1.0F / renderTarget.width, 1.0F / renderTarget.height, var5, 4.5F);
                    for (int index = 0; index < 4; index++) {
                        std140Builder.putVec4(this.positions[index].x, this.positions[index].y, this.positions[index].z, this.radii[index]);
                    }
                    for (int index2 = 0; index2 < 4; index2++) {
                        std140Builder.putVec4(this.colors[index2].x, this.colors[index2].y, this.colors[index2].z, this.powers[index2]);
                    }
                    std140Builder.putMat4f(this.inverseView)
                        .putVec4(this.grid.originX(vector), this.grid.originY(vector), this.grid.originZ(vector), 2.0F);
                    int[] values = this.grid.words();
                    for (byte index3 = 0; index3 < values.length; index3 += 4) {
                        std140Builder.putIVec4(values[index3], values[index3 + 1], values[index3 + 2], values[index3 + 3]);
                    }
                });
                TargetBloomRenderer.pass(TargetBloomRenderer.SURFACE, renderTarget, false, renderPass -> {
                    renderPass.setUniform("TargetLighting", this.uniforms);
                    TargetBloomRenderer.sampler(renderPass, "DepthSampler", this.scene.getDepthTextureView(), false);
                    TargetBloomRenderer.sampler(renderPass, "SceneSampler", this.scene.getColorTextureView(), false);
                });
            }
        }
    }

    public void release() {
        this.enabled = false;
        this.count = 0;
        this.grid.clear();
        if (this.scene != null) {
            this.scene.deklaifmvpBuffers();
            this.scene = null;
        }
        if (this.uniforms != null) {
            this.uniforms.close();
            this.uniforms = null;
        }
    }
}
