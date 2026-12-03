package klodovka.klaifmvp.render.target;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.util.Optional;
import java.util.OptionalDouble;
import klodovka.klaifmvp.animation.Animation;
import klodovka.klaifmvp.animation.Animation.Easing;
import klodovka.klaifmvp.render.HurtFlashColors;
import klodovka.klaifmvp.render.MeshBuffer;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;

public final class TargetPentagramRenderer {

    private static final int CURTAIN_SEGMENTS = 72;

    private GpuBuffer vertexBuffer;

    private static final float CURTAIN_FLARE = 0.05F;

    private final MeshBuffer meshScratch = new MeshBuffer();

    private GpuBuffer uniformBuffer;

    private static final float RING_FRACTION = 0.8F;

    private static final int UNIFORM_SIZE = new Std140SizeCalculator().putVec4().putVec4().get();

    private final Animation appear = new Animation(700L, Easing.EASE_OUT_EXPO);

    private float clock;

    private static final BindGroupLayout LAYOUT = BindGroupLayout.builder()
        .withUniform("PentagramUniforms", UniformType.UNIFORM_BUFFER)
        .build();

    public static final RenderPipeline PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/world/target_pentagram"))
        .withVertexShader(Identifier.parse("daamky:core/jump_circle"))
        .withFragmentShader(Identifier.parse("daamky:core/target_pentagram"))
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(LAYOUT)
        .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ONE, BlendFactor.ZERO, BlendFactor.ONE)))
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    private long lastFrameNanos;

    private static final double LIFT = 0.015;

    private boolean animationTarget;

    private static final float STAR_FRACTION = 0.62F;

    private float groundFade;

    private LivingEntity lastTarget;

    private double groundY = Double.NaN;

    private static final double MAX_DROP = 4.0;

    private void draw(Minecraft client, Vec3 vector, float var3, float var4, int var5, float var6, float var7, float var8) {
        RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
        GpuTextureView gpuTextureView = renderTarget != null ? renderTarget.getColorTextureView() : null;
        if (gpuTextureView != null) {
            GpuDevice device = RenderSystem.getDevice();
            MeshData meshData = this.buildMesh(client, vector, var3, var4);
            try {
                ByteBuffer buffer = meshData.vertexBuffer();
                int var14 = buffer.remaining();
                if (this.vertexBuffer == null || this.vertexBuffer.size() < var14) {
                    if (this.vertexBuffer != null) {
                        this.vertexBuffer.close();
                    }
                    this.vertexBuffer = device.createBuffer(() -> "Daamky Target Pentagram Vertices", 40, var14);
                }
                if (this.uniformBuffer == null) {
                    this.uniformBuffer = device.createBuffer(() -> "Daamky Target Pentagram UBO", 136, UNIFORM_SIZE);
                }
                CommandEncoder commandEncoder = device.createCommandEncoder();
                commandEncoder.writeToBuffer(this.vertexBuffer.slice(0L, var14), buffer);
                MemoryStack memoryStack = MemoryStack.stackPush();
                try {
                    ByteBuffer buffer2 = Std140Builder.onStack(memoryStack, UNIFORM_SIZE)
                        .putVec4(Colors.red(var5) / 255.0F, Colors.green(var5) / 255.0F, Colors.blue(var5) / 255.0F, var3)
                        .putVec4(this.clock, var6, var7, var8)
                        .get();
                    commandEncoder.writeToBuffer(this.uniformBuffer.slice(), buffer2);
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
                GpuTextureView depthTextureView = renderTarget.getDepthTextureView();
                RenderPass renderPass = depthTextureView != null ? commandEncoder.createRenderPass(
                    () -> "Daamky Target Pentagram Pass", 
                    gpuTextureView, 
                    Optional.empty(), 
                    depthTextureView, 
                    OptionalDouble.empty()) : commandEncoder.createRenderPass(() -> "Daamky Target Pentagram Pass", gpuTextureView, Optional.empty());
                try {
                    renderPass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE));
                    renderPass.setUniform("Projection", RenderSystem.getProjectionMatrixBuffer());
                    renderPass.setUniform("PentagramUniforms", this.uniformBuffer);
                    renderPass.setVertexBuffer(0, this.vertexBuffer.slice(0L, var14));
                    renderPass.draw(meshData.drawState().vertexCount(), 1, 0, 0);
                } finally {
                    renderPass.close();
                }
            } finally {
                meshData.close();
            }
        }
    }

    public void render(LivingEntity lastTarget, float var2, int var3, boolean var4, float var5) {
        long lastFrameNanos = System.nanoTime();
        float var8 = this.lastFrameNanos == 0L ? 0.016F : Math.min(0.1F, (float) (lastFrameNanos - this.lastFrameNanos) / 1.0E9F);
        this.lastFrameNanos = lastFrameNanos;
        boolean animationTarget = lastTarget != null && lastTarget.isAlive() && !lastTarget.isRemoved();
        if (animationTarget && lastTarget != this.lastTarget) {
            this.lastTarget = lastTarget;
            this.groundY = Double.NaN;
        }
        this.updateAnimation(animationTarget);
        float var10 = this.appear.getValue();
        if (this.lastTarget != null && !(var10 <= 0.005F)) {
            Minecraft client = Minecraft.getInstance();
            if (client.level != null) {
                if (!client.isPaused()) {
                    this.clock += var8;
                }
                Vec3 vector = WorldProjection.interpolatedPosition(this.lastTarget, var2);
                this.updateGround(client, vector, var8);
                if (!Double.isNaN(this.groundY)) {
                    float var13 = 1.0F - Mth.clamp((float) ((vector.y - this.groundY - 1.0) / 3.0), 0.0F, 1.0F);
                    float var14 = var10 * this.groundFade * var13 * var13;
                    if (!(var14 <= 0.004F)) {
                        float var15 = 0.0F;
                        int var16 = var4 ? HurtFlashColors.blend(var3, this.lastTarget, 1.0F) : var3;
                        float var17 = Mth.clamp(var5, 0.6F, 1.8F);
                        float var18 = Math.max(0.85F, this.lastTarget.getBbWidth() * 1.55F) * var17;
                        float var19 = 0.55F + 0.45F * var10;
                        float var20 = var18 / 0.62F * var19;
                        float var21 = this.clock * 0.35F + (1.0F - var10) * 2.6F;
                        float var22 = Mth.clamp((var10 - 0.25F) / 0.75F, 0.0F, 1.0F);
                        float var23 = var18 * 0.45F * var22 * var22 * (3.0F - 2.0F * var22);
                        this.draw(client, new Vec3(vector.x, this.groundY + 0.015, vector.z), var20, var23, var16, var14, var15, var21);
                    }
                }
            }
        } else {
            if (!animationTarget) {
                this.lastTarget = null;
                this.groundY = Double.NaN;
            }
        }
    }

    private void updateAnimation(boolean animationTarget) {
        if (animationTarget != this.animationTarget) {
            this.animationTarget = animationTarget;
            this.appear.animate(this.appear.getValue(), animationTarget ? 1.0F : 0.0F, animationTarget ? 700L : 420L, animationTarget ? Easing.EASE_OUT_EXPO : Easing.EASE_OUT_QUAD);
        }
    }

    private MeshData buildMesh(Minecraft client, Vec3 vector, float var3, float var4) {
        Camera camera = client.gameRenderer.mainCamera();
        Vec3 vector2 = camera.position();
        Matrix4f matrix = WorldProjection.cameraViewPose(camera);
        Vector4f vector3 = WorldProjection.toViewSpace(vector.add(var3, 0.0, var3), vector2, matrix);
        Vector4f vector4 = WorldProjection.toViewSpace(vector.add(var3, 0.0, -var3), vector2, matrix);
        Vector4f vector5 = WorldProjection.toViewSpace(vector.add(-var3, 0.0, -var3), vector2, matrix);
        Vector4f vector6 = WorldProjection.toViewSpace(vector.add(-var3, 0.0, var3), vector2, matrix);
        boolean var12 = var4 > 0.01F;
        int var13 = 6 + (var12 ? 432 : 0);
        BufferBuilder builder = new BufferBuilder(this.meshScratch.begin(var13 * DefaultVertexFormat.POSITION_TEX.getVertexSize()), PrimitiveTopology.TRIANGLES, DefaultVertexFormat.POSITION_TEX);
        vertex(builder, vector3, 1.0F, 1.0F);
        vertex(builder, vector4, 1.0F, 0.0F);
        vertex(builder, vector5, 0.0F, 0.0F);
        vertex(builder, vector3, 1.0F, 1.0F);
        vertex(builder, vector5, 0.0F, 0.0F);
        vertex(builder, vector6, 0.0F, 1.0F);
        if (var12) {
            float var15 = var3 * 0.8F;
            float var16 = var15 * 1.05F;
            Vector4f vector7 = null;
            Vector4f vector8 = null;
            for (int index = 0; index <= 72; index++) {
                float var20 = index / 72.0F;
                double var21 = var20 * Math.PI * 2.0;
                double var23 = Math.cos(var21);
                double var25 = Math.sin(var21);
                Vector4f vector9 = WorldProjection.toViewSpace(vector.add(var23 * var15, 0.0, var25 * var15), vector2, matrix);
                Vector4f vector10 = WorldProjection.toViewSpace(vector.add(var23 * var16, var4, var25 * var16), vector2, matrix);
                if (vector7 != null) {
                    float var29 = (index - 1) / 72.0F;
                    vertex(builder, vector7, var29, 2.0F);
                    vertex(builder, vector9, var20, 2.0F);
                    vertex(builder, vector10, var20, 3.0F);
                    vertex(builder, vector7, var29, 2.0F);
                    vertex(builder, vector10, var20, 3.0F);
                    vertex(builder, vector8, var29, 3.0F);
                }
                vector7 = vector9;
                vector8 = vector10;
            }
        }
        return builder.buildOrThrow();
    }

    private void updateGround(Minecraft client, Vec3 vector, float var3) {
        Vec3 vector2 = vector.add(0.0, 0.25, 0.0);
        Vec3 vector3 = vector.subtract(0.0, 4.0, 0.0);
        BlockHitResult blockHitResult = client.level.clip(new ClipContext(vector2, vector3, Block.COLLIDER, Fluid.NONE, this.lastTarget));
        boolean var7 = blockHitResult.getType() != Type.MISS;
        if (var7) {
            double groundY = blockHitResult.getLocation().y;
            if (!Double.isNaN(this.groundY) && !(Math.abs(groundY - this.groundY) > 1.25)) {
                this.groundY = this.groundY + (groundY - this.groundY) * Math.min(1.0F, var3 * 18.0F);
            } else {
                this.groundY = groundY;
            }
        }
        float var10 = var7 ? 1.0F : 0.0F;
        this.groundFade = this.groundFade + (var10 - this.groundFade) * Math.min(1.0F, var3 * 8.0F);
    }

    public void release() {
        this.lastTarget = null;
        this.animationTarget = false;
        this.groundY = Double.NaN;
        this.groundFade = 0.0F;
        this.meshScratch.close();
        if (this.vertexBuffer != null) {
            this.vertexBuffer.close();
            this.vertexBuffer = null;
        }
        if (this.uniformBuffer != null) {
            this.uniformBuffer.close();
            this.uniformBuffer = null;
        }
    }

    private static void vertex(BufferBuilder builder, Vector4f vector, float var2, float var3) {
        builder.addVertex(vector.x, vector.y, vector.z).setUv(var2, var3);
    }
}
