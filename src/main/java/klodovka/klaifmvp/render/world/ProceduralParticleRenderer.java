package klodovka.klaifmvp.render.world;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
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
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Random;
import klodovka.klaifmvp.render.VisibilityVolumes;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.render.post.PostProcessing;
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

public final class ProceduralParticleRenderer {

    private GpuBuffer instanceBuffer;

    private static final int INSTANCE_STRIDE = 64;

    private ByteBuffer staging;

    private static final int UNIFORM_SIZE = new Std140SizeCalculator().putVec4().putVec4().get();

    private static final VertexFormat INSTANCE_FORMAT = VertexFormat.builder(1)
        .addAttribute("PosSize", GpuFormat.RGBA32_FLOAT)
        .addAttribute("Dynamics", GpuFormat.RGBA32_FLOAT)
        .addAttribute("Color", GpuFormat.RGBA32_FLOAT)
        .addAttribute("Params", GpuFormat.RGBA32_FLOAT)
        .build();

    private static final BindGroupLayout LAYOUT = BindGroupLayout.builder()
        .withUniform("DepthSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("ProceduralParticleUniforms", UniformType.UNIFORM_BUFFER)
        .build();

    private GpuBuffer uniformBuffer;

    private final ArrayList<Sprite> visibleSprites = new ArrayList<>();

    private static final RenderPipeline PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/world/procedural_particles"))
        .withVertexShader(Identifier.parse("daamky:core/procedural_particle"))
        .withFragmentShader(Identifier.parse("daamky:core/procedural_particle"))
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(LAYOUT)
        .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ONE_MINUS_SRC_ALPHA)))
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .withVertexBinding(0, ProceduralParticleRenderer.INSTANCE_FORMAT)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    private GpuSampler nearestSampler;

    private final WorldDepthSnapshot depthCopy = new WorldDepthSnapshot();

    private ByteBuffer buildInstances(Minecraft client, List<Sprite> sprites) {
        int var3 = sprites.size() * 64;
        if (this.staging == null || this.staging.capacity() < var3) {
            if (this.staging != null) {
                MemoryUtil.memFree(this.staging);
            }
            this.staging = MemoryUtil.memAlloc(Math.max(4096, Integer.highestOneBit(var3 - 1) << 1)).order(ByteOrder.nativeOrder());
        }
        ByteBuffer buffer = this.staging.clear();
        Camera camera = client.gameRenderer.mainCamera();
        Vec3 vector = camera.position();
        Matrix4f matrix = WorldProjection.cameraViewPose(camera);
        for (Sprite sprite : sprites) {
            Vector4f vector2 = WorldProjection.toViewSpace(sprite.position(), vector, matrix);
            Shape shape = sprite.shape() == Shape.RANDOM ? Shape.STAR : sprite.shape();
            putVec4(buffer, vector2.x, vector2.y, vector2.z, sprite.halfSize());
            putVec4(buffer, sprite.rotation(), Math.clamp(sprite.normalizedLife(), 0.0F, 1.0F), sprite.seed(), sprite.phase());
            int var12 = sprite.color();
            putVec4(
                buffer, 
                Colors.red(var12) / 255.0F, 
                Colors.green(var12) / 255.0F, 
                Colors.blue(var12) / 255.0F, 
                Colors.alpha(var12) / 255.0F);
            putVec4(buffer, shape.shapeId, shape.additivity, shape.glow, 0.0F);
        }
        return buffer.flip();
    }

    private static void putVec4(ByteBuffer buffer, float var1, float var2, float var3, float var4) {
        buffer.putFloat(var1).putFloat(var2).putFloat(var3).putFloat(var4);
    }

    public static RenderPipeline pipeline() {
        return PIPELINE;
    }

    public void render(List<Sprite> sprites, float var2, boolean var3) {
        Minecraft client = Minecraft.getInstance();
        if (!sprites.isEmpty() && client.level != null) {
            this.visibleSprites.clear();
            for (Sprite sprite : sprites) {
                if (VisibilityVolumes.visible(sprite.position(), sprite.halfSize() * 1.5)) {
                    this.visibleSprites.add(sprite);
                }
            }
            if (!this.visibleSprites.isEmpty()) {
                var sprites2 = this.visibleSprites;
                RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
                if (renderTarget != null && 
                    renderTarget.getColorTextureView() != null && 
                    renderTarget.getDepthTexture() != null && 
                    renderTarget.getDepthTextureView() != null && 
                    renderTarget.width > 0 && 
                    renderTarget.height > 0) {
                    GpuTextureView gpuTextureView = WorldEffectRegistry.worldDepth(renderTarget);
                    this.depthCopy.capture(renderTarget, gpuTextureView.texture());
                    ByteBuffer buffer = this.buildInstances(client, sprites2);
                    if (this.instanceBuffer == null || this.instanceBuffer.size() < buffer.remaining()) {
                        if (this.instanceBuffer != null) {
                            this.instanceBuffer.close();
                        }
                        this.instanceBuffer = RenderSystem.getDevice()
                            .createBuffer(() -> "Daamky Procedural Particle Instances", 40, this.staging.capacity());
                    }
                    RenderSystem.getDevice()
                        .createCommandEncoder()
                        .writeToBuffer(this.instanceBuffer.slice(0L, buffer.remaining()), buffer);
                    GpuBuffer buffer2 = this.uploadUniforms(renderTarget.width, renderTarget.height, Math.clamp(var2, 0.0F, 1.0F), var3);
                    GpuSampler gpuSampler = this.nearestSampler();
                    try (RenderPass renderPass = RenderSystem.getDevice()
                        .createCommandEncoder()
                        .createRenderPass(
                        () -> "Daamky Procedural Particles", 
                        renderTarget.getColorTextureView(), 
                        Optional.empty(), 
                        gpuTextureView, 
                        OptionalDouble.empty())) {
                        renderPass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE));
                        renderPass.setUniform("Projection", RenderSystem.getProjectionMatrixBuffer());
                        renderPass.setUniform("ProceduralParticleUniforms", buffer2);
                        renderPass.setUniform("DepthSampler", this.depthCopy.viewFor(renderTarget), gpuSampler);
                        renderPass.setVertexBuffer(0, this.instanceBuffer.slice());
                        renderPass.draw(6, sprites2.size(), 0, 0);
                    }
                }
            }
        }
    }

    public void release() {
        this.depthCopy.close();
        this.visibleSprites.clear();
        if (this.instanceBuffer != null) {
            this.instanceBuffer.close();
            this.instanceBuffer = null;
        }
        if (this.uniformBuffer != null) {
            this.uniformBuffer.close();
            this.uniformBuffer = null;
        }
        if (this.staging != null) {
            MemoryUtil.memFree(this.staging);
            this.staging = null;
        }
        this.nearestSampler = null;
    }

    private GpuBuffer uploadUniforms(int var1, int var2, float var3, boolean var4) {
        if (this.uniformBuffer == null) {
            this.uniformBuffer = RenderSystem.getDevice().createBuffer(() -> "Daamky Procedural Particle UBO", 136, UNIFORM_SIZE);
        }
        GpuBuffer buffer = this.uniformBuffer;
        MemoryStack memoryStack = MemoryStack.stackPush();
        try {
            ByteBuffer buffer2 = Std140Builder.onStack(memoryStack, UNIFORM_SIZE)
                .putVec4(PostProcessing.shaderTime(), var3, var4 ? 1.0F : 0.0F, 0.0025F)
                .putVec4(var1, var2, 1.0F, 0.0F)
                .get();
            RenderSystem.getDevice().createCommandEncoder().writeToBuffer(buffer.slice(), buffer2);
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
        return buffer;
    }

    private GpuSampler nearestSampler() {
        if (this.nearestSampler == null) {
            this.nearestSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        }
        return this.nearestSampler;
    }

    public static enum Shape {

        RANDOM("Random", -1, 0.4F, 0.5F),
        STAR("Stars", 0, 0.5F, 0.8F),
        DOLLAR("Dollars", 1, 0.3F, 0.55F),
        SNOWFLAKE("Snowflakes", 2, 0.25F, 0.5F),
        GLOW("Glow", 3, 1.0F, 0.9F),
        PUMPKIN("Pumpkins", 4, 0.2F, 0.35F),
        HEART("Hearts", 5, 0.35F, 0.55F),
        SPARK("Sparks", 6, 0.8F, 0.85F),
        EMBER("Embers", 7, 0.9F, 0.8F),
        CRYSTAL_3D("3D Crystals", 8, 0.7F, 0.85F),
        CUBES("Кубики", 9, 0.65F, 1.0F);

        private final int shapeId;

        private final String displayName;

        private final float additivity;

        private static final Shape[] CONCRETE = new Shape[] { 
            STAR, Shape.DOLLAR, SNOWFLAKE, Shape.GLOW, PUMPKIN, Shape.HEART, SPARK, Shape.EMBER, 
            CUBES };

        // $VF: synthetic field
        private final float glow;

        public Shape resolve(Random random) {
            return this == RANDOM ? CONCRETE[random.nextInt(CONCRETE.length)] : this;
        }

        public static Shape fromDisplayName(String var0) {
            for (Shape shape : values()) {
                if (shape.displayName.equals(var0)) {
                    return shape;
                }
            }
            return RANDOM;
        }

        public static String[] displayNames() {
            Shape[] shapes = values();
            String[] values2 = new String[shapes.length];
            for (int index = 0; index < shapes.length; index++) {
                values2[index] = shapes[index].displayName;
            }
            return values2;
        }

        public String displayName() {
            return this.displayName;
        }

        public Shape resolve(float var1) {
            if (this != RANDOM) {
                return this;
            } else {
                int index = Math.clamp((long) ((int) (var1 * CONCRETE.length)), 0, CONCRETE.length - 1);
                return CONCRETE[index];
            }
        }

        private Shape(String displayName, int shapeId, float additivity, float glow) {
            this.displayName = displayName;
            this.shapeId = shapeId;
            this.additivity = additivity;
            this.glow = glow;
        }
    }

    public record Sprite(Vec3 position, float halfSize, int color, Shape shape, float rotation, float normalizedLife, float seed, float phase) {
    }
}
