package klodovka.klaifmvp.render.world;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Builder;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import klodovka.klaifmvp.render.VisibilityVolumes;
import klodovka.klaifmvp.render.world.HitEffectParticles.Kind;
import klodovka.klaifmvp.render.world.HitEffectParticles.Particle;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryUtil;

public final class HitEffectRenderer {

    private static final VertexFormat FORMAT = VertexFormat.builder(1)
        .addAttribute("PosSize", GpuFormat.RGBA32_FLOAT)
        .addAttribute("Motion", GpuFormat.RGBA32_FLOAT)
        .addAttribute("Color", GpuFormat.RGBA32_FLOAT)
        .addAttribute("Params", GpuFormat.RGBA32_FLOAT)
        .addAttribute("Normal", GpuFormat.RGBA32_FLOAT)
        .build();

    private final Vector3f velocity;

    private Vec3 sortEye;

    private GpuBuffer instances;

    private static final RenderPipeline DEPTH = pipeline(true);

    private final ArrayList<Particle> drawOrder;

    private static final int STRIDE = 80;

    private ByteBuffer staging;

    private final Vector3f normal;

    private static final RenderPipeline NO_DEPTH = pipeline(false);

    private final Matrix4f view = new Matrix4f();

    private final Comparator<Particle> order;

    public HitEffectRenderer() {
        this.velocity = new Vector3f();
        this.normal = new Vector3f();
        this.drawOrder = new ArrayList<>(384);
        this.sortEye = Vec3.ZERO;
        this.order = (particle, particle2) -> Double.compare(particle2.position.distanceToSqr(this.sortEye), particle.position.distanceToSqr(this.sortEye));
    }

    private void vec(float var1, float var2, float var3, float var4) {
        this.staging.putFloat(var1).putFloat(var2).putFloat(var3).putFloat(var4);
    }

    public void release() {
        this.drawOrder.clear();
        if (this.instances != null) {
            this.instances.close();
            this.instances = null;
        }
        if (this.staging != null) {
            MemoryUtil.memFree(this.staging);
            this.staging = null;
        }
    }

    public void render(HitEffectParticles hitEffectParticles, float var2) {
        Minecraft client = Minecraft.getInstance();
        if (hitEffectParticles.size() != 0 && client != null && client.level != null && client.gameRenderer != null) {
            RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
            if (renderTarget != null && renderTarget.getColorTextureView() != null) {
                boolean var5 = renderTarget.getDepthTextureView() != null;
                CompiledRenderPipeline compiledPipelineNullable = RenderSystem.getCompiledPipelineNullable(var5 ? DEPTH : NO_DEPTH);
                if (compiledPipelineNullable != null) {
                    Camera camera = client.gameRenderer.mainCamera();
                    Vec3 sortEye = camera.position();
                    camera.getViewRotationMatrix(this.view);
                    this.sortEye = sortEye;
                    this.drawOrder.clear();
                    for (Particle particle : hitEffectParticles.particles()) {
                        if (VisibilityVolumes.visible(particle.previous.lerp(particle.position, var2), particle.size * 14.0F)) {
                            this.drawOrder.add(particle);
                        }
                    }
                    if (!this.drawOrder.isEmpty()) {
                        this.drawOrder.sort(this.order);
                        if (this.staging == null) {
                            this.staging = MemoryUtil.memAlloc(30720).order(ByteOrder.nativeOrder());
                        }
                        if (this.instances == null) {
                            this.instances = RenderSystem.getDevice().createBuffer(() -> "Daamky HitEffect instances", 40, 30720L);
                        }
                        this.staging.clear();
                        int var22 = 0;
                        for (Particle particle2 : this.drawOrder) {
                            float var12 = particle2.opacity(var2) * Colors.alpha(particle2.color) / 255.0F;
                            if (!(var12 < 0.002F) && var22 != 384) {
                                double var13 = particle2.previous.x + (particle2.position.x - particle2.previous.x) * var2 - sortEye.x;
                                double var15 = particle2.previous.y + (particle2.position.y - particle2.previous.y) * var2 - sortEye.y;
                                double var17 = particle2.previous.z + (particle2.position.z - particle2.previous.z) * var2 - sortEye.z;
                                this.view.transformPosition((float) var13, (float) var15, (float) var17, this.normal);
                                if (!(this.normal.z > -0.03F)) {
                                    this.vec(this.normal.x, this.normal.y, this.normal.z, particle2.size);
                                    this.view.transformDirection((float) particle2.velocity.x, (float) particle2.velocity.y, (float) particle2.velocity.z, this.velocity);
                                    this.vec(this.velocity.x, this.velocity.y, this.velocity.z, particle2.rotation + (particle2.resting ? 0.0F : particle2.spin * (particle2.age + var2) * 0.05F));
                                    this.vec(Colors.red(particle2.color) / 255.0F, Colors.green(particle2.color) / 255.0F, Colors.blue(particle2.color) / 255.0F, var12);
                                    float var19 = particle2.kind == Kind.SPARK ? Math.min(5.0F, this.velocity.length() * 0.4F) : (particle2.kind == Kind.BLOOD ? Math.min(2.0F, this.velocity.length() * 0.14F) : 0.0F);
                                    this.vec(particle2.kind.ordinal(), particle2.life(var2), particle2.seed, var19);
                                    this.view.transformDirection((float) particle2.normal.x, (float) particle2.normal.y, (float) particle2.normal.z, this.normal);
                                    this.vec(this.normal.x, this.normal.y, this.normal.z, particle2.resting ? 1.0F : 0.0F);
                                    var22++;
                                }
                            }
                        }
                        if (var22 != 0) {
                            this.staging.flip();
                            int var24 = this.staging.remaining();
                            CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
                            commandEncoder.writeToBuffer(this.instances.slice(0L, var24), this.staging);
                            try (RenderPass renderPass = var5 ? commandEncoder.createRenderPass(
                                () -> "Daamky HitEffect", 
                                renderTarget.getColorTextureView(), 
                                Optional.empty(), 
                                renderTarget.getDepthTextureView(), 
                                OptionalDouble.empty()) : commandEncoder.createRenderPass(() -> "Daamky HitEffect", renderTarget.getColorTextureView(), Optional.empty())) {
                                renderPass.setPipeline(compiledPipelineNullable);
                                renderPass.setUniform("Projection", RenderSystem.getProjectionMatrixBuffer());
                                renderPass.setVertexBuffer(0, this.instances.slice(0L, var24));
                                renderPass.draw(6, var22, 0, 0);
                            }
                        }
                    }
                }
            }
        }
    }

    public static List<RenderPipeline> pipelines() {
        return List.of(DEPTH, NO_DEPTH);
    }

    private static RenderPipeline pipeline(boolean var0) {
        Builder builder = RenderPipeline.builder()
            .withLocation(Identifier.parse("daamky:pipeline/world/hit_effect" + (var0 ? "" : "_no_depth")))
            .withVertexShader(Identifier.parse("daamky:core/hit_effect"))
            .withFragmentShader(Identifier.parse("daamky:core/hit_effect"))
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ONE_MINUS_SRC_ALPHA)))
            .withVertexBinding(0, FORMAT)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(false);
        if (var0) {
            builder.withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false));
        } else {
            builder.withDepthStencilState(Optional.empty());
        }
        return builder.build();
    }
}
