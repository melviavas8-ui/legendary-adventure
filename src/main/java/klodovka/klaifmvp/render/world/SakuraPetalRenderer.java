package klodovka.klaifmvp.render.world;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Random;
import klodovka.klaifmvp.module.impl.visual.AmbienceModule;
import klodovka.klaifmvp.render.MeshBuffer;
import klodovka.klaifmvp.render.VisibilityVolumes;
import klodovka.klaifmvp.render.WorldProjection;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class SakuraPetalRenderer {

    private final ArrayList<SakuraPetal> visiblePetals = new ArrayList<>();

    private static final int SEGMENTS = 8;

    private static final int MAX_PETALS = 384;

    private final MeshBuffer scratch;

    private final Vector4f view;

    private double budget;

    private ClientLevel level;

    private double collisionTime;

    private Vec3 previousCenter;

    public static final RenderPipeline SURFACE = pipeline("sakura_petals", BlendFunction.TRANSLUCENT);

    public static final RenderPipeline GLOW = pipeline("sakura_petals_glow", new BlendFunction(BlendFactor.ONE, BlendFactor.ONE));

    private final ArrayList<SakuraPetal> petals;

    private static final int COLUMNS = 4;

    private final Quaternionf rotation;

    private long previous;

    private final IdentityHashMap<SakuraPetal, Vec3> framePositions = new IdentityHashMap<>(384);

    private GpuBuffer buffer;

    private final Random random;

    private double time;

    private boolean started;

    private final Vector3f vertex;

    public void release() {
        this.visiblePetals.clear();
        this.petals.clear();
        this.framePositions.clear();
        this.level = null;
        this.previous = 0L;
        this.started = false;
        this.previousCenter = null;
        this.time = this.budget = this.collisionTime = 0.0;
        this.scratch.close();
        if (this.buffer != null) {
            this.buffer.close();
            this.buffer = null;
        }
    }

    private static int color(float var0) {
        return (int) (Math.clamp(var0, 0.0F, 1.0F) * 255.0F) << 24 | 16777199;
    }

    public SakuraPetalRenderer() {
        this.petals = new ArrayList<>();
        this.random = new Random();
        this.scratch = new MeshBuffer();
        this.rotation = new Quaternionf();
        this.vertex = new Vector3f();
        this.view = new Vector4f();
    }

    private void surfaceVertex(
        BufferBuilder builder, 
        SakuraPetal sakuraPetal, 
        Vec3 vector, 
        Matrix4f matrix, 
        float var5, 
        float var6, 
        int var7) {
        SakuraPetal.surface(var5, var6, this.vertex).mul(sakuraPetal.size()).rotate(this.rotation);
        this.view.set((float) vector.x + this.vertex.x, (float) vector.y + this.vertex.y, (float) vector.z + this.vertex.z, 1.0F)
            .mul(matrix);
        builder.addVertex(this.view.x, this.view.y, this.view.z).setUv((var5 + 1.0F) * 0.5F, var6).setColor(var7);
    }

    private boolean spawn(Vec3 vector, boolean var2) {
        if (this.petals.size() >= 384) {
            return false;
        } else {
            double var3 = vector.x + (this.random.nextDouble() - 0.5) * 24.0;
            double var5 = vector.z + (this.random.nextDouble() - 0.5) * 24.0;
            double var7 = vector.y + (var2 ? -2 : 1) + this.random.nextDouble() * 6.0;
            BlockPos pos = BlockPos.containing(var3, var7, var5);
            if (this.level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4) && 
                this.level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) <= pos.getY() && 
                this.level.getBlockState(pos)
                .isAir()) {
                float speed = 0.45F + this.random.nextFloat() * 0.35F;
                double var11 = var2 ? 1.0 + this.random.nextDouble() * 5.0 : 0.0;
                this.petals.add(new SakuraPetal(
                    new Vec3(var3, var7 + speed * var11, var5), 
                    this.time - var11, 
                    this.random.nextFloat() * (float) (Math.PI * 2), 
                    0.8F + this.random.nextFloat() * 0.65F, 
                    speed, 
                    14.0F + this.random.nextFloat() * 6.0F));
                return true;
            } else {
                return false;
            }
        }
    }

    public void render(AmbienceModule ambienceModule) {
        Minecraft client = Minecraft.getInstance();
        RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
        if (client.level != null && renderTarget != null && renderTarget.getDepthTextureView() != null) {
            if (this.level != client.level) {
                this.petals.clear();
                this.level = client.level;
                this.previous = 0L;
                this.time = this.budget = this.collisionTime = 0.0;
                this.started = false;
                this.previousCenter = null;
            }
            Camera camera = client.gameRenderer.mainCamera();
            Vec3 previousCenter = camera.position();
            this.framePositions.clear();
            long previous = System.nanoTime();
            double var8 = this.previous != 0L && !client.isPaused() ? Math.min((previous - this.previous) / 1.0E9, 0.05) : 0.0;
            this.previous = previous;
            this.time += var8;
            Vec3 vector = this.previousCenter == null ? Vec3.ZERO : previousCenter.subtract(this.previousCenter);
            this.previousCenter = previousCenter;
            double var11 = vector.length();
            if (var11 > 32.0) {
                this.petals.clear();
                this.started = false;
                vector = Vec3.ZERO;
                var11 = 0.0;
            }
            Vec3 vector2 = var8 > 0.0 ? vector.scale(Math.min(0.28 / var8, 12.0 / Math.max(0.001, vector.length()))) : Vec3.ZERO;
            Vec3 vector3 = previousCenter.add(vector2);
            double var15 = ambienceModule.sakuraDensity.getValue();
            int var17 = (int) (96.0 * var15);
            if (!this.started) {
                this.started = true;
                for (int index = 0; index < var17 * 2 && this.petals.size() < var17; index++) {
                    this.spawn(previousCenter, true);
                }
            }
            boolean var41 = this.time >= this.collisionTime;
            if (var41) {
                this.collisionTime = this.time + 0.1;
            }
            this.petals.removeIf(sakuraPetal -> {
                Vec3 vector4 = this.framePosition(sakuraPetal);
                if (this.time - sakuraPetal.born() > sakuraPetal.life() || vector4.distanceToSqr(previousCenter) > 1024.0) {
                    return true;
                } else if (!var41) {
                    return false;
                } else {
                    BlockPos pos = BlockPos.containing(vector4);
                    return !this.level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4) || 
                        !this.level.getBlockState(pos)
                        .getCollisionShape(this.level, pos)
                        .isEmpty();
                }
            });
            int var19 = 0;
            for (SakuraPetal sakuraPetal2 : this.petals) {
                if (this.framePosition(sakuraPetal2).distanceToSqr(previousCenter) < 324.0) {
                    var19++;
                }
            }
            if (var19 < var17 && this.petals.size() >= 352) {
                this.petals.removeIf(sakuraPetal3 -> this.framePosition(sakuraPetal3).distanceToSqr(previousCenter) > 324.0);
            }
            int var42 = Math.min(48, Math.max(0, var17 - var19));
            if (var41 || var11 > 0.05) {
                int var43 = 0;
                for (int index2 = 0; index2 < var42 * 3 && var43 < var42 && this.petals.size() < 384; index2++) {
                    if (this.spawn(previousCenter, true)) {
                        var43++;
                    }
                }
            }
            this.budget = this.budget + (var8 * 24.0 + Math.min(var11, 16.0) * 8.0) * var15;
            int var44 = (int) this.budget;
            this.budget -= var44;
            for (int index3 = 0; index3 < Math.min(var44, 64) && this.petals.size() < 384; index3++) {
                this.spawn(vector3, var11 > 0.05);
            }
            if (!this.petals.isEmpty()) {
                this.visiblePetals.clear();
                for (SakuraPetal sakuraPetal4 : this.petals) {
                    if (VisibilityVolumes.visible(this.framePosition(sakuraPetal4), sakuraPetal4.size())) {
                        this.visiblePetals.add(sakuraPetal4);
                    }
                }
                if (!this.visiblePetals.isEmpty()) {
                    this.visiblePetals.sort(Comparator.comparingDouble(sakuraPetal5 -> -sakuraPetal5.origin()
                        .distanceToSqr(previousCenter)));
                    Matrix4f matrix = WorldProjection.cameraViewPose(camera);
                    int var48 = this.visiblePetals.size() * 6;
                    int var24 = this.visiblePetals.size() * 8 * 4 * 6;
                    BufferBuilder builder = new BufferBuilder(this.scratch.begin((var48 + var24) * DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize()), PrimitiveTopology.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR);
                    for (SakuraPetal sakuraPetal6 : this.visiblePetals) {
                        Vector4f vector5 = WorldProjection.toViewSpace(sakuraPetal6.position(this.time), previousCenter, matrix, this.view);
                        float var29 = sakuraPetal6.size() * 0.28F;
                        int var30 = color(sakuraPetal6.opacity(this.time) * 0.42F);
                        glowVertex(builder, vector5, -var29, -var29, 2.0F, 0.0F, var30);
                        glowVertex(builder, vector5, -var29, var29, 2.0F, 1.0F, var30);
                        glowVertex(builder, vector5, var29, var29, 3.0F, 1.0F, var30);
                        glowVertex(builder, vector5, -var29, -var29, 2.0F, 0.0F, var30);
                        glowVertex(builder, vector5, var29, var29, 3.0F, 1.0F, var30);
                        glowVertex(builder, vector5, var29, -var29, 3.0F, 0.0F, var30);
                    }
                    for (SakuraPetal sakuraPetal7 : this.visiblePetals) {
                        float var53 = (float) (this.time - sakuraPetal7.born());
                        this.rotation.rotationYXZ(sakuraPetal7.phase() + var53 * 0.8F, (float) Math.sin(var53 * 1.8 + sakuraPetal7.phase()) * 0.8F + 0.45F, var53 * 0.6F + (float) Math.sin(var53 * 2.1 + sakuraPetal7.phase()) * 0.55F);
                        Vec3 vector6 = this.framePosition(sakuraPetal7).subtract(previousCenter);
                        int var57 = color(sakuraPetal7.opacity(this.time) * 0.95F);
                        for (int index4 = 0; index4 < 8; index4++) {
                            for (int index5 = 0; index5 < 4; index5++) {
                                float var33 = index5 * 2.0F / 4.0F - 1.0F;
                                float var34 = var33 + 0.5F;
                                float var35 = index4 / 8.0F;
                                float var36 = (index4 + 1.0F) / 8.0F;
                                this.surfaceVertex(builder, sakuraPetal7, vector6, matrix, var33, var35, var57);
                                this.surfaceVertex(builder, sakuraPetal7, vector6, matrix, var33, var36, var57);
                                this.surfaceVertex(builder, sakuraPetal7, vector6, matrix, var34, var36, var57);
                                this.surfaceVertex(builder, sakuraPetal7, vector6, matrix, var33, var35, var57);
                                this.surfaceVertex(builder, sakuraPetal7, vector6, matrix, var34, var36, var57);
                                this.surfaceVertex(builder, sakuraPetal7, vector6, matrix, var34, var35, var57);
                            }
                        }
                    }
                    try (MeshData meshData = builder.build()) {
                        if (meshData == null) {
                            return;
                        }
                        GpuDevice device = RenderSystem.getDevice();
                        ByteBuffer buffer = meshData.vertexBuffer();
                        int var56 = buffer.remaining();
                        if (this.buffer == null || this.buffer.size() < var56) {
                            if (this.buffer != null) {
                                this.buffer.close();
                            }
                            this.buffer = device.createBuffer(() -> "Sakura curved petal mesh", 40, var56 + var56 / 2);
                        }
                        CommandEncoder commandEncoder = device.createCommandEncoder();
                        commandEncoder.writeToBuffer(this.buffer.slice(0L, var56), buffer);
                        try (RenderPass renderPass = commandEncoder.createRenderPass(
                            () -> "Sakura petals and soft glow", 
                            renderTarget.getColorTextureView(), 
                            Optional.empty(), 
                            renderTarget.getDepthTextureView(), 
                            OptionalDouble.empty())) {
                            renderPass.setPipeline(RenderSystem.getCompiledPipeline(GLOW));
                            renderPass.setUniform("Projection", RenderSystem.getProjectionMatrixBuffer());
                            renderPass.setVertexBuffer(0, this.buffer.slice(0L, var56));
                            renderPass.draw(var48, 1, 0, 0);
                            renderPass.setPipeline(RenderSystem.getCompiledPipeline(SURFACE));
                            renderPass.setUniform("Projection", RenderSystem.getProjectionMatrixBuffer());
                            renderPass.draw(var24, 1, var48, 0);
                        }
                    }
                }
            }
        }
    }

    private Vec3 framePosition(SakuraPetal sakuraPetal) {
        Vec3 vector = this.framePositions.get(sakuraPetal);
        if (vector == null) {
            vector = sakuraPetal.position(this.time);
            this.framePositions.put(sakuraPetal, vector);
        }
        return vector;
    }

    private static void glowVertex(BufferBuilder builder, Vector4f vector, float var2, float var3, float var4, float var5, int var6) {
        builder.addVertex(vector.x + var2, vector.y + var3, vector.z).setUv(var4, var5).setColor(var6);
    }

    private static RenderPipeline pipeline(String var0, BlendFunction blendFunction) {
        return RenderPipeline.builder()
            .withLocation(Identifier.parse("daamky:pipeline/world/" + var0))
            .withVertexShader(Identifier.parse("daamky:core/sakura_petal"))
            .withFragmentShader(Identifier.parse("daamky:core/sakura_petal"))
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withColorTargetState(new ColorTargetState(blendFunction))
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(false)
            .build();
    }
}
