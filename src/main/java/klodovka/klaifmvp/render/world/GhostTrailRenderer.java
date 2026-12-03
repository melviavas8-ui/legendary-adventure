package klodovka.klaifmvp.render.world;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Optional;
import klodovka.klaifmvp.render.VisibilityVolumes;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class GhostTrailRenderer {

    private final Vector4f[][] points = new Vector4f[4][85];

    private int count;

    private final float[] widths = new float[85];

    private static final int CAPACITY = 5440;

    private GpuBuffer uniforms;

    private static final VertexFormat FORMAT = VertexFormat.builder(1)
        .addAttribute("Start", GpuFormat.RGBA32_FLOAT)
        .addAttribute("End", GpuFormat.RGBA32_FLOAT)
        .addAttribute("Color", GpuFormat.RGBA32_FLOAT)
        .addAttribute("Data", GpuFormat.RGBA32_FLOAT)
        .addAttribute("Sides", GpuFormat.RGBA32_FLOAT)
        .build();

    private final Matrix4f view;

    private GpuBuffer instances;

    private static final int STRIDE = 80;

    private static final int TRAIL_SUBDIVISIONS = 16;

    private ByteBuffer staging;

    private static final float NEAR_CLIP = 0.08F;

    private final Vector4f trailSample = new Vector4f();

    private static final int UNIFORM_SIZE = 16;

    private static final BindGroupLayout LAYOUT = BindGroupLayout.builder()
        .withUniform("SpheresUniforms", UniformType.UNIFORM_BUFFER)
        .build();

    private static final RenderPipeline PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/target/ghosts2"))
        .withVertexShader(Identifier.parse("daamky:core/spheres_orbit"))
        .withFragmentShader(Identifier.parse("daamky:core/target_ghosts2"))
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(GhostTrailRenderer.LAYOUT)
        .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ONE)))
        .withDepthStencilState(Optional.empty())
        .withVertexBinding(0, GhostTrailRenderer.FORMAT)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    public GhostTrailRenderer() {
        this.view = new Matrix4f();
        for (int index = 0; index < this.points.length; index++) {
            for (int index2 = 0; index2 < this.points[index].length; index2++) {
                this.points[index][index2] = new Vector4f();
            }
        }
    }

    private void vec(float var1, float var2, float var3, float var4) {
        this.staging.putFloat(var1).putFloat(var2).putFloat(var3).putFloat(var4);
    }

    public void release() {
        if (this.instances != null) {
            this.instances.close();
            this.instances = null;
        }
        if (this.uniforms != null) {
            this.uniforms.close();
            this.uniforms = null;
        }
        if (this.staging != null) {
            MemoryUtil.memFree(this.staging);
            this.staging = null;
        }
    }

    private void put(
        Vector4f vector, 
        Vector4f vector2, 
        float var3, 
        float var4, 
        int var5, 
        float var6, 
        float var7, 
        int var8, 
        float var9, 
        float var10, 
        float var11, 
        float var12, 
        float var13, 
        float var14) {
        if (VisibilityVolumes.viewSegment(vector.x, vector.y, vector.z, vector2.x, vector2.y, vector2.z, Math.max(var3, var4) * 1.5)) {
            this.vec(vector.x, vector.y, vector.z, var3);
            this.vec(vector2.x, vector2.y, vector2.z, var4);
            this.vec(Colors.red(var5) / 255.0F, Colors.green(var5) / 255.0F, Colors.blue(var5) / 255.0F, var6);
            this.vec(var8, var9, var10, var7);
            this.vec(var11, var12, var13, var14);
            this.count++;
        }
    }

    public void render(OrbitTrailHistory orbitTrailHistory, int var2) {
        Minecraft client = Minecraft.getInstance();
        RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
        if (orbitTrailHistory.pointCount() != 0 && 
            renderTarget != null && 
            renderTarget.getColorTextureView() != null && 
            !(orbitTrailHistory.fade() < 0.001F) && 
            Colors.alpha(var2) != 0) {
            this.ensureBuffers();
            this.staging.clear();
            this.count = 0;
            Camera camera = client.gameRenderer.mainCamera();
            Vec3 vector = camera.position();
            camera.getViewRotationMatrix(this.view);
            float var7 = Colors.alpha(var2) / 255.0F * orbitTrailHistory.fade();
            int var8 = orbitTrailHistory.pointCount();
            float var9 = orbitTrailHistory.time();
            for (int index = 0; index < 4; index++) {
                for (int index2 = 0; index2 < var8; index2++) {
                    this.points[index][index2].set((float) (orbitTrailHistory.x(index, index2) - vector.x), (float) (orbitTrailHistory.y(index, index2) - vector.y), (float) (orbitTrailHistory.z(index, index2) - vector.z), 1.0F)
                        .mul(this.view);
                }
                this.buildTrail(this.points[index], var8, var2, var7);
            }
            for (int index3 = 0; index3 < 4; index3++) {
                Vector4f vector2 = this.points[index3][0];
                if (!(vector2.z > -0.08F)) {
                    float var12 = 0.36F;
                    this.put(vector2, vector2, var12, var12, var2, var7, var7, 0, index3 * 2.1F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
                }
            }
            if (this.count != 0) {
                this.staging.flip();
                int var20 = this.staging.remaining();
                CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
                commandEncoder.writeToBuffer(this.instances.slice(0L, var20), this.staging);
                MemoryStack memoryStack = MemoryStack.stackPush();
                try {
                    commandEncoder.writeToBuffer(this.uniforms.slice(), Std140Builder.onStack(memoryStack, 16)
                        .putVec4(var9, 1.0F, 0.0F, 0.0F)
                        .get());
                } catch (Throwable failure) {
                    if (memoryStack != null) {
                        try {
                            memoryStack.close();
                        } catch (Throwable failure2) {
                            failure.addSuppressed(failure2);
                        }
                    }
                    throw failure;
                }
                if (memoryStack != null) {
                    memoryStack.close();
                }
                try (RenderPass renderPass = commandEncoder.createRenderPass(() -> "Daamky Ghosts 2", renderTarget.getColorTextureView(), Optional.empty())) {
                    renderPass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE));
                    renderPass.setUniform("Projection", RenderSystem.getProjectionMatrixBuffer());
                    renderPass.setUniform("SpheresUniforms", this.uniforms);
                    renderPass.setVertexBuffer(0, this.instances.slice(0L, var20));
                    renderPass.draw(6, this.count, 0, 0);
                }
            }
        }
    }

    private void ensureBuffers() {
        if (this.staging == null) {
            this.staging = MemoryUtil.memAlloc(435200).order(ByteOrder.nativeOrder());
        }
        if (this.instances == null) {
            this.instances = RenderSystem.getDevice().createBuffer(() -> "Daamky Ghosts 2 Instances", 40, 435200L);
        }
        if (this.uniforms == null) {
            this.uniforms = RenderSystem.getDevice().createBuffer(() -> "Daamky Ghosts 2 Uniforms", 136, 16L);
        }
    }

    private void buildTrail(Vector4f[] vectors, int var2, int var3, float var4) {
        for (int index = 0; index < var2; index++) {
            float var6 = (float) index / Math.max(1, var2 - 1);
            this.widths[index] = 0.012F + 0.348F * (float) Math.pow(1.0F - var6, 0.85);
        }
        for (int index2 = var2 - 2; index2 >= 0; index2--) {
            Vector4f vector = vectors[index2];
            Vector4f vector2 = vectors[index2 + 1];
            if (!(vector.z > -0.08F) && 
                !(vector2.z > -0.08F) && 
                !(vector.distanceSquared(vector2) < 1.0E-8F) && 
                VisibilityVolumes.viewSegment(
                vector.x, 
                vector.y, 
                vector.z, 
                vector2.x, 
                vector2.y, 
                vector2.z, 
                0.55)) {
                float var8 = -vector.z;
                float var9 = -vector2.z;
                float var10 = vector2.x / var9 - vector.x / var8;
                float var11 = vector2.y / var9 - vector.y / var8;
                float var12 = (float) Math.sqrt(var10 * var10 + var11 * var11) * (var8 + var9) * 0.5F;
                if (!(var12 < 1.0E-6F)) {
                    float var13 = (float) index2 / Math.max(1, var2 - 1);
                    float var14 = (float) (index2 + 1) / Math.max(1, var2 - 1);
                    float var15 = var4 * (float) Math.pow(1.0F - var13, 1.0) * 0.95F;
                    float var16 = var4 * (float) Math.pow(1.0F - var14, 1.0) * 0.95F;
                    float var17 = Math.clamp(var13 / 0.045F, 0.0F, 1.0F);
                    float var18 = Math.clamp(var14 / 0.045F, 0.0F, 1.0F);
                    float var28 = var15 * (var17 * var17 * (3.0F - 2.0F * var17));
                    float var29 = var16 * (var18 * var18 * (3.0F - 2.0F * var18));
                    int var19 = Math.clamp((long) ((int) Math.ceil(var12 / (Math.min(this.widths[index2], this.widths[index2 + 1]) * 0.18F))), 1, 16);
                    float var20 = var12 / var19;
                    for (int index3 = 0; index3 < var19; index3++) {
                        float var22 = (index3 + 0.5F) / var19;
                        float var23 = this.widths[index2] + (this.widths[index2 + 1] - this.widths[index2]) * var22;
                        float var24 = (var28 + (var29 - var28) * var22) * var20 / var23;
                        float var25 = var13 + (var14 - var13) * var22;
                        this.trailSample.set(vector.x + (vector2.x - vector.x) * var22, vector.y + (vector2.y - vector.y) * var22, vector.z + (vector2.z - vector.z) * var22, 1.0F);
                        this.put(
                            this.trailSample, 
                            this.trailSample, 
                            var23, 
                            var23, 
                            var3, 
                            var24, 
                            var24, 
                            1, 
                            var25, 
                            var25, 
                            0.0F, 
                            0.0F, 
                            0.0F, 
                            0.0F);
                    }
                }
            }
        }
    }
}
