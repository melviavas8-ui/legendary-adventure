package klodovka.klaifmvp.render.world;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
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
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Optional;
import java.util.OptionalDouble;
import klodovka.klaifmvp.render.VisibilityVolumes;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.render.post.PostProcessing;
import klodovka.klaifmvp.render.world.ParticleSystem.Particle;
import klodovka.klaifmvp.render.world.ParticleSystem.Source;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class AtmosphereRenderer {

    private final float[] ny;

    private GpuBuffer instances;

    private ByteBuffer staging;

    private static final int STRIDE = 80;

    private static final int UNIFORM_SIZE = new Std140SizeCalculator().putVec4().putVec4().putMat4f().putMat4f().get();

    private final float[] nx;

    private final Long2IntOpenHashMap lightDensity;

    private static final VertexFormat FORMAT = VertexFormat.builder(1)
        .addAttribute("Start", GpuFormat.RGBA32_FLOAT)
        .addAttribute("End", GpuFormat.RGBA32_FLOAT)
        .addAttribute("Color", GpuFormat.RGBA32_FLOAT)
        .addAttribute("Data", GpuFormat.RGBA32_FLOAT)
        .addAttribute("Sides", GpuFormat.RGBA32_FLOAT)
        .build();

    private final Matrix4f inverseProjection;

    private GpuSampler nearestSampler;

    private final Vector4f[] points;

    private final WorldDepthSnapshot depth = new WorldDepthSnapshot();

    private static final BindGroupLayout LAYOUT = BindGroupLayout.builder()
        .withUniform("DepthSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("AtmosphereUniforms", UniformType.UNIFORM_BUFFER)
        .build();

    private int count;

    private static final RenderPipeline PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/world/atmosphere"))
        .withVertexShader(Identifier.parse("daamky:core/atmosphere"))
        .withFragmentShader(Identifier.parse("daamky:core/atmosphere"))
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(AtmosphereRenderer.LAYOUT)
        .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ONE_MINUS_SRC_ALPHA)))
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .withVertexBinding(0, AtmosphereRenderer.FORMAT)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    private GpuBuffer uniforms;

    private float visibilityExtent;

    private int capacity;

    private void ensure(int var1, int var2, int var3) {
        if (this.capacity < var1) {
            if (this.instances != null) {
                this.instances.close();
            }
            if (this.staging != null) {
                MemoryUtil.memFree(this.staging);
            }
            this.capacity = Integer.highestOneBit(Math.max(var1, 64) - 1) << 1;
            this.staging = MemoryUtil.memAlloc(this.capacity * 80).order(ByteOrder.nativeOrder());
            this.instances = RenderSystem.getDevice().createBuffer(() -> "Atmosphere instances", 40, this.capacity * 80);
        }
        if (this.uniforms == null) {
            this.uniforms = RenderSystem.getDevice().createBuffer(() -> "Atmosphere uniforms", 136, UNIFORM_SIZE);
        }
    }

    private void vec(float var1, float var2, float var3, float var4) {
        this.staging.putFloat(var1).putFloat(var2).putFloat(var3).putFloat(var4);
    }

    private GpuSampler nearestSampler() {
        if (this.nearestSampler == null) {
            this.nearestSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        }
        return this.nearestSampler;
    }

    private static void viewPoint(Vector4f vector, Vec3 vector2, Vec3 vector3, Matrix4f matrix) {
        vector.set((float) (vector2.x - vector3.x), (float) (vector2.y - vector3.y), (float) (vector2.z - vector3.z), 1.0F).mul(matrix);
    }

    private void put(
        Vector4f vector, 
        Vector4f vector2, 
        float var3, 
        float var4, 
        int var5, 
        int var6, 
        float var7, 
        float var8, 
        float var9, 
        float var10, 
        float var11, 
        float var12, 
        float var13) {
        if (VisibilityVolumes.viewSegment(
            vector.x, 
            vector.y, 
            vector.z, 
            vector2.x, 
            vector2.y, 
            vector2.z, 
            Math.max(var3, var4) * (var6 != 4 && 
            var6 != 6 ? (var6 == 8 ? 2.0 : this.visibilityExtent) : 1.5))) {
            this.vec(vector.x, vector.y, vector.z, var3);
            this.vec(vector2.x, vector2.y, vector2.z, var4);
            this.vec(Colors.red(var5) / 255.0F, Colors.green(var5) / 255.0F, Colors.blue(var5) / 255.0F, Colors.alpha(var5) / 255.0F);
            this.vec(var6, var7, var8, var9);
            this.vec(var10, var11, var12, var13);
            this.count++;
        }
    }

    public void release() {
        this.depth.close();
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
        this.capacity = 0;
        this.nearestSampler = null;
    }

    public void render(ParticleSystem particleSystem, float var2, float var3, boolean var4, int var5, float var6, boolean var7, int var8) {
        Minecraft client = Minecraft.getInstance();
        if (client.level != null && particleSystem.size() != 0) {
            RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
            if (renderTarget != null && renderTarget.getDepthTexture() != null) {
                this.ensure(particleSystem.size() * 20, renderTarget.width, renderTarget.height);
                this.staging.clear();
                this.count = 0;
                this.visibilityExtent = (1.0F + Math.clamp(var3, 0.0F, 1.0F) * 2.5F) * 1.6F;
                Camera camera = client.gameRenderer.mainCamera();
                Vec3 vector = camera.position();
                Matrix4f matrix = WorldProjection.cameraViewPose(camera);
                for (Particle particle : particleSystem.particles()) {
                    Vec3 vector2 = particle.previous.lerp(particle.position, var2);
                    double var17 = particle.source == Source.RING ? 2.0 : (particle.source == Source.PORTAL ? 2.0 : particle.size * this.visibilityExtent);
                    if (VisibilityVolumes.visible(vector2, var17)) {
                        Vector4f vector3 = WorldProjection.toViewSpace(vector2, vector, matrix);
                        float var20 = particle.opacity(var2);
                        if (!(var20 < 0.005F)) {
                            int var21 = Colors.multiplyAlpha(var8 != 0 ? var8 : particle.color, var20);
                            boolean var22 = particle.source == Source.RING;
                            float var23 = var22 ? 0.18F + 1.15F * (1.0F - (float) Math.exp(-(particle.age + var2) * 0.12F)) : particle.size;
                            Vector4f vector4 = WorldProjection.toViewSpace(particle.previous, vector, matrix);
                            boolean var25 = particle.source == Source.PORTAL;
                            if (var25) {
                                var23 = 0.95F * (float) Math.sin(Math.PI * Math.clamp((particle.age + var2) / particle.lifetime, 0.0F, 1.0F));
                            }
                            int var26 = var25 ? 8 : (var22 ? 4 : (particle.source == Source.FLASH ? 5 : 1));
                            this.put(
                                vector3, 
                                vector4, 
                                var23, 
                                var23, 
                                var21, 
                                var26, 
                                (particle.age + var2) * 0.14F, 
                                particle.seed, 
                                Colors.alpha(var21) / 255.0F, 
                                0.0F, 
                                0.0F, 
                                0.0F, 
                                0.0F);
                        }
                    }
                }
                this.lightDensity.clear();
                if (var6 > 0.001F) {
                    for (Particle particle2 : particleSystem.particles()) {
                        if (particle2.ground != null && 
                            particle2.opacity(var2) > 0.01F && 
                            particle2.position.y - particle2.ground.y < 6.0) {
                            int var38 = (int) Math.floor(particle2.ground.x / 2.0);
                            int var42 = (int) Math.floor(particle2.ground.y);
                            int var18 = (int) Math.floor(particle2.ground.z / 2.0);
                            this.lightDensity.addTo(lightCellKey(var38, var42, var18), 1);
                        }
                    }
                }
                if (var6 > 0.001F) {
                    for (Particle particle3 : particleSystem.particles()) {
                        if (particle3.ground != null && particle3.source != Source.PORTAL) {
                            Vec3 vector5 = particle3.previous.lerp(particle3.position, var2);
                            float var43 = (float) (vector5.y - particle3.ground.y);
                            if (!(var43 < 0.0F) && !(var43 >= 6.0F)) {
                                float var47 = 1.0F - var43 / 6.0F;
                                float var53 = particle3.opacity(var2) * var47 * var47 * var6 * 0.8F / this.nearbyLights(particle3.ground);
                                if (!(var53 < 0.003F)) {
                                    float var56 = 0.8F + particle3.size * 3.0F + var43 * 0.14F;
                                    Vector4f vector6 = WorldProjection.toViewSpace(new Vec3(vector5.x, particle3.ground.y + 0.015, vector5.z), vector, matrix);
                                    this.put(
                                        vector6, 
                                        vector6, 
                                        var56, 
                                        var56, 
                                        Colors.multiplyAlpha(var8 != 0 ? var8 : particle3.color, var53), 
                                        6, 
                                        0.0F, 
                                        particle3.seed, 
                                        var53, 
                                        0.0F, 
                                        0.0F, 
                                        0.0F, 
                                        0.0F);
                                }
                            }
                        }
                    }
                }
                int var33 = this.count;
                for (Particle particle4 : particleSystem.particles()) {
                    if (particle4.source != Source.RING && particle4.source != Source.FLASH && particle4.source != Source.PORTAL && var4) {
                        int var44 = Math.min(Math.max(2, particle4.source == Source.PEARL ? 5 : var5), particle4.historyCount);
                        if (var44 >= 2) {
                            viewPoint(this.points[0], particle4.previous.lerp(particle4.position, var2), vector, matrix);
                            for (int index = 0; index < var44; index++) {
                                viewPoint(this.points[index + 1], particle4.history[index], vector, matrix);
                            }
                            for (int index2 = 0; index2 <= var44; index2++) {
                                Vector4f vector7 = this.points[Math.max(0, index2 - 1)];
                                Vector4f vector8 = this.points[Math.min(var44, index2 + 1)];
                                float var60 = vector8.x - vector7.x;
                                float var62 = vector8.y - vector7.y;
                                float var64 = (float) Math.sqrt(var60 * var60 + var62 * var62);
                                if (var64 > 1.0E-4F) {
                                    this.nx[index2] = -var62 / var64;
                                    this.ny[index2] = var60 / var64;
                                } else if (index2 > 0) {
                                    this.nx[index2] = this.nx[index2 - 1];
                                    this.ny[index2] = this.ny[index2 - 1];
                                } else {
                                    this.nx[index2] = 1.0F;
                                    this.ny[index2] = 0.0F;
                                }
                                if (index2 > 0 && this.nx[index2] * this.nx[index2 - 1] + this.ny[index2] * this.ny[index2 - 1] < 0.0F) {
                                    this.nx[index2] = -this.nx[index2];
                                    this.ny[index2] = -this.ny[index2];
                                }
                            }
                            int var50 = Colors.multiplyAlpha(var8 != 0 ? var8 : particle4.color, particle4.opacity(var2));
                            float var55 = Colors.alpha(var50) / 255.0F;
                            for (int index3 = 0; index3 < var44; index3++) {
                                float var61 = 1.0F - (float) index3 / var44;
                                float var63 = 1.0F - (float) (index3 + 1) / var44;
                                this.put(
                                    this.points[index3], 
                                    this.points[index3 + 1], 
                                    particle4.size * 0.32F * var61, 
                                    particle4.size * 0.32F * var63, 
                                    var50, 
                                    3, 
                                    (particle4.age + var2 - index3) * 0.45F, 
                                    particle4.seed, 
                                    var55 * var63, 
                                    this.nx[index3], 
                                    this.ny[index3], 
                                    this.nx[index3 + 1], 
                                    this.ny[index3 + 1]);
                            }
                        }
                    }
                }
                if (this.count != 0) {
                    this.staging.flip();
                    CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
                    commandEncoder.writeToBuffer(this.instances.slice(), this.staging);
                    Matrix4fc matrix2 = WorldProjection.levelProjection();
                    if (matrix2 != null) {
                        matrix2.invert(this.inverseProjection);
                        MemoryStack memoryStack = MemoryStack.stackPush();
                        try {
                            ByteBuffer buffer = Std140Builder.onStack(memoryStack, UNIFORM_SIZE)
                                .putVec4(PostProcessing.shaderTime(), Math.clamp(var3, 0.0F, 1.0F), renderTarget.width, renderTarget.height)
                                .putVec4(0.0025F, RenderSystem.getDevice()
                                .getDeviceInfo()
                                .isZZeroToOne() ? 1.0F : 0.0F, var7 ? 1.0F : 0.0F, 0.0F)
                                .putMat4f(matrix)
                                .putMat4f(this.inverseProjection)
                                .get();
                            commandEncoder.writeToBuffer(this.uniforms.slice(), buffer);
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
                        GpuTextureView gpuTextureView = WorldEffectRegistry.worldDepth(renderTarget);
                        this.depth.capture(renderTarget, gpuTextureView.texture());
                        try (RenderPass renderPass = commandEncoder.createRenderPass(
                            () -> "Blade atmosphere", 
                            renderTarget.getColorTextureView(), 
                            Optional.empty(), 
                            gpuTextureView, 
                            OptionalDouble.empty())) {
                            renderPass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE));
                            renderPass.setUniform("Projection", RenderSystem.getProjectionMatrixBuffer());
                            renderPass.setUniform("AtmosphereUniforms", this.uniforms);
                            renderPass.setUniform("DepthSampler", this.depth.viewFor(renderTarget), this.nearestSampler());
                            renderPass.setVertexBuffer(0, this.instances.slice());
                            if (var33 > 0) {
                                renderPass.draw(6, var33, 0, 0);
                            }
                            if (this.count > var33) {
                                renderPass.draw(6, this.count - var33, 0, var33);
                            }
                        }
                    }
                }
            }
        }
    }

    public AtmosphereRenderer() {
        this.lightDensity = new Long2IntOpenHashMap();
        this.lightDensity.defaultReturnValue(0);
        this.inverseProjection = new Matrix4f();
        this.visibilityExtent = 1.6F;
        this.points = new Vector4f[19];
        this.nx = new float[19];
        this.ny = new float[19];
        for (int index = 0; index < this.points.length; index++) {
            this.points[index] = new Vector4f();
        }
    }

    private int nearbyLights(Vec3 vector) {
        int var2 = (int) Math.floor(vector.x / 2.0);
        int var3 = (int) Math.floor(vector.y);
        int var4 = (int) Math.floor(vector.z / 2.0);
        int var5 = 0;
        for (int index = -1; index <= 1; index++) {
            for (int index2 = -1; index2 <= 1; index2++) {
                var5 += this.lightDensity.get(lightCellKey(var2 + index, var3, var4 + index2));
            }
        }
        return Math.max(1, var5);
    }

    private static long lightCellKey(int var0, int var1, int var2) {
        return (long) (var0 & 2097151) << 42 | (long) (var1 & 2097151) << 21 | var2 & 2097151;
    }

    public static RenderPipeline pipeline() {
        return PIPELINE;
    }
}
