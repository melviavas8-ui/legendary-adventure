package klodovka.klaifmvp.render.world;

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
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import klodovka.klaifmvp.render.MeshBuffer;
import klodovka.klaifmvp.render.TextureRegistry.Shader;
import klodovka.klaifmvp.render.VisibilityVolumes;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.render.post.PostProcessing;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;

public final class WorldSpriteRenderer {

    private static final int UNIFORM_SIZE = new Std140SizeCalculator().putVec4().get();

    private static final float NEAR_CLIP = 0.05F;

    private float[] ribbonNx;

    private static final BindGroupLayout LAYOUT = BindGroupLayout.builder()
        .withUniform("BloomSampler", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("WorldParticleUniforms", UniformType.UNIFORM_BUFFER)
        .build();

    private static final RenderPipeline PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/world/world_particle"))
        .withVertexShader(Identifier.parse("daamky:core/world_particle"))
        .withFragmentShader(Identifier.parse("daamky:core/world_particle"))
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(LAYOUT)
        .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ONE)))
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    private static final RenderPipeline THROUGH_WALLS_PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/world/world_particle_through_walls"))
        .withVertexShader(Identifier.parse("daamky:core/world_particle"))
        .withFragmentShader(Identifier.parse("daamky:core/world_particle"))
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(WorldSpriteRenderer.LAYOUT)
        .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ONE)))
        .withDepthStencilState(Optional.empty())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    private Identifier spriteTexture;

    public static final int SOUL_TRAIL_POINTS = 49;

    private final boolean continuousGhostTrail;

    private float[] ribbonNy;

    private static final RenderPipeline ALPHA_PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/world/world_particle_alpha"))
        .withVertexShader(Identifier.parse("daamky:core/world_particle"))
        .withFragmentShader(Identifier.parse("daamky:core/world_particle"))
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(LAYOUT)
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    private static final RenderPipeline ALPHA_THROUGH_WALLS_PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/world/world_particle_alpha_through_walls"))
        .withVertexShader(Identifier.parse("daamky:core/world_particle"))
        .withFragmentShader(Identifier.parse("daamky:core/world_particle"))
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(WorldSpriteRenderer.LAYOUT)
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withDepthStencilState(Optional.empty())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    private final boolean softGlow;

    public static final RenderPipeline SOULS_PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/world/target_souls"))
        .withVertexShader(Identifier.parse("daamky:core/world_particle"))
        .withFragmentShader(Identifier.parse("daamky:core/target_souls"))
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(LAYOUT)
        .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ONE)))
        .withDepthStencilState(Optional.empty())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    private Vector4f[] ribbonPoints;

    private GpuBuffer vertexBuffer;

    private static final RenderPipeline GHOSTS_PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/world/target_ghosts"))
        .withVertexShader(Identifier.parse("daamky:core/world_particle"))
        .withFragmentShader(Identifier.parse("daamky:core/target_ghosts"))
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(LAYOUT)
        .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ONE)))
        .withDepthStencilState(Optional.empty())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    public static final RenderPipeline GHOSTS_DEPTH_PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/world/ghosts_depth"))
        .withVertexShader(Identifier.parse("daamky:core/world_particle"))
        .withFragmentShader(Identifier.parse("daamky:core/spheres"))
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(LAYOUT)
        .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ONE)))
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    public static final RenderPipeline SPHERES_THROUGH_PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/world/spheres_through"))
        .withVertexShader(Identifier.parse("daamky:core/world_particle"))
        .withFragmentShader(Identifier.parse("daamky:core/spheres"))
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(LAYOUT)
        .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ONE)))
        .withDepthStencilState(Optional.empty())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    public static final RenderPipeline SPRITE_DEPTH_PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/world/ghost_sprite"))
        .withVertexShader(Identifier.parse("daamky:core/world_particle"))
        .withFragmentShader(Identifier.parse("daamky:core/ghost_sprite"))
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(WorldSpriteRenderer.LAYOUT)
        .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ONE)))
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    public static final RenderPipeline SPRITE_THROUGH_PIPELINE = RenderPipeline.builder()
        .withLocation(Identifier.parse("daamky:pipeline/world/ghost_sprite_through"))
        .withVertexShader(Identifier.parse("daamky:core/world_particle"))
        .withFragmentShader(Identifier.parse("daamky:core/ghost_sprite"))
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(LAYOUT)
        .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ONE)))
        .withDepthStencilState(Optional.empty())
        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .build();

    private final boolean souls;

    private final boolean ghosts;

    private GpuSampler linearSampler;

    private GpuBuffer uniformBuffer;

    private final MeshBuffer meshScratch = new MeshBuffer();

    public WorldSpriteRenderer(boolean souls) {
        this(souls, false, false);
    }

    private WorldSpriteRenderer(boolean souls, boolean ghosts, boolean softGlow, boolean continuousGhostTrail) {
        this.souls = souls;
        this.ghosts = ghosts;
        this.softGlow = softGlow;
        this.continuousGhostTrail = continuousGhostTrail;
    }

    private GpuSampler linearSampler() {
        if (this.linearSampler == null) {
            this.linearSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        }
        return this.linearSampler;
    }

    private void addVertex(BufferBuilder builder, Vector4f vector, float var3, float var4, float var5, float var6, int var7) {
        builder.addVertex(vector.x + var3, vector.y + var4, vector.z).setUv(var5, var6).setColor(var7);
    }

    public static WorldSpriteRenderer softGlow() {
        return new WorldSpriteRenderer(false, false, true);
    }

    private void ghostQuad(BufferBuilder builder, Vector4f vector, float var3, int var4, float var5) {
        this.addVertex(builder, vector, -var3, -var3, 0.0F, var5, var4);
        this.addVertex(builder, vector, -var3, var3, 0.0F, var5 + 1.0F, var4);
        this.addVertex(builder, vector, var3, var3, 1.0F, var5 + 1.0F, var4);
        this.addVertex(builder, vector, -var3, -var3, 0.0F, var5, var4);
        this.addVertex(builder, vector, var3, var3, 1.0F, var5 + 1.0F, var4);
        this.addVertex(builder, vector, var3, -var3, 1.0F, var5, var4);
    }

    private void prepareRibbonStorage() {
        if (this.ribbonPoints == null) {
            this.ribbonPoints = new Vector4f[49];
            for (int index = 0; index < 49; index++) {
                this.ribbonPoints[index] = new Vector4f();
            }
            this.ribbonNx = new float[49];
            this.ribbonNy = new float[49];
        }
    }

    private WorldSpriteRenderer(boolean souls, boolean ghosts, boolean softGlow) {
        this(souls, ghosts, softGlow, false);
    }

    private void buildSoulRibbons(BufferBuilder builder, List<Sprite> sprites, Vec3 vector, Matrix4f matrix) {
        this.prepareRibbonStorage();
        Vector4f[] vectors = this.ribbonPoints;
        float[] values = this.ribbonNx;
        float[] values2 = this.ribbonNy;
        for (byte var8 = 0; var8 + 49 <= sprites.size(); var8 += 49) {
            if (visibleTrail(sprites, var8)) {
                for (int index = 0; index < 49; index++) {
                    Vec3 vector2 = ((Sprite) sprites.get(var8 + index)).position();
                    vectors[index].set((float) (vector2.x - vector.x), (float) (vector2.y - vector.y), (float) (vector2.z - vector.z), 1.0F)
                        .mul(matrix);
                }
                for (int index2 = 0; index2 < 49; index2++) {
                    Vector4f vector3 = vectors[Math.max(0, index2 - 1)];
                    Vector4f vector4 = vectors[Math.min(48, index2 + 1)];
                    float var12 = vector4.x - vector3.x;
                    float var13 = vector4.y - vector3.y;
                    float var14 = (float) Math.sqrt(var12 * var12 + var13 * var13);
                    float var15;
                    float var16;
                    if (var14 > 1.0E-4F) {
                        var15 = -var13 / var14;
                        var16 = var12 / var14;
                    } else if (index2 > 0) {
                        var15 = values[index2 - 1];
                        var16 = values2[index2 - 1];
                    } else {
                        var15 = 1.0F;
                        var16 = 0.0F;
                    }
                    if (index2 > 0 && var15 * values[index2 - 1] + var16 * values2[index2 - 1] < 0.0F) {
                        var15 = -var15;
                        var16 = -var16;
                    }
                    values[index2] = var15;
                    values2[index2] = var16;
                }
                for (int index3 = 0; index3 < 48; index3++) {
                    Vector4f vector5 = vectors[index3];
                    Vector4f vector6 = vectors[index3 + 1];
                    if (!(vector5.z > -0.05F) && !(vector6.z > -0.05F)) {
                        float var25 = ((Sprite) sprites.get(var8 + index3)).halfSize();
                        float var27 = ((Sprite) sprites.get(var8 + index3 + 1)).halfSize();
                        float var28 = index3 / 48.0F;
                        float var29 = (index3 + 1) / 48.0F;
                        int var30 = ((Sprite) sprites.get(var8 + index3)).color();
                        this.addVertex(builder, vector5, -values[index3] * var25, -values2[index3] * var25, 0.0F, var28, var30);
                        this.addVertex(builder, vector5, values[index3] * var25, values2[index3] * var25, 1.0F, var28, var30);
                        this.addVertex(builder, vector6, values[index3 + 1] * var27, values2[index3 + 1] * var27, 1.0F, var29, var30);
                        this.addVertex(builder, vector5, -values[index3] * var25, -values2[index3] * var25, 0.0F, var28, var30);
                        this.addVertex(builder, vector6, values[index3 + 1] * var27, values2[index3 + 1] * var27, 1.0F, var29, var30);
                        this.addVertex(builder, vector6, -values[index3 + 1] * var27, -values2[index3 + 1] * var27, 0.0F, var29, var30);
                    }
                }
                Sprite sprite = (Sprite) sprites.get(var8 + 49 - 1);
                Vector4f vector7 = vectors[48];
                if (!(vector7.z > -0.05F)) {
                    float var24 = sprite.halfSize() * 1.35F;
                    int var26 = sprite.color();
                    this.addVertex(builder, vector7, -var24, -var24, 0.0F, 2.0F, var26);
                    this.addVertex(builder, vector7, -var24, var24, 0.0F, 3.0F, var26);
                    this.addVertex(builder, vector7, var24, var24, 1.0F, 3.0F, var26);
                    this.addVertex(builder, vector7, -var24, -var24, 0.0F, 2.0F, var26);
                    this.addVertex(builder, vector7, var24, var24, 1.0F, 3.0F, var26);
                    this.addVertex(builder, vector7, var24, -var24, 1.0F, 2.0F, var26);
                }
            }
        }
    }

    public WorldSpriteRenderer() {
        this(false);
    }

    public static WorldSpriteRenderer texturedSprites(Identifier spriteTexture) {
        WorldSpriteRenderer worldSpriteRenderer = new WorldSpriteRenderer(false, false, false);
        worldSpriteRenderer.spriteTexture = spriteTexture;
        return worldSpriteRenderer;
    }

    public static WorldSpriteRenderer smoothGhosts() {
        return new WorldSpriteRenderer(false, true, false);
    }

    private static boolean visibleTrail(List<Sprite> sprites, int var1) {
        Sprite sprite = (Sprite) sprites.get(var1);
        double var3 = sprite.position().x;
        double var5 = sprite.position().y;
        double var7 = sprite.position().z;
        double var9 = var3;
        double var11 = var5;
        double var13 = var7;
        double var15 = 0.0;
        for (int index = 0; index < 49; index++) {
            Sprite sprite2 = (Sprite) sprites.get(var1 + index);
            var3 = Math.min(var3, sprite2.position().x);
            var5 = Math.min(var5, sprite2.position().y);
            var7 = Math.min(var7, sprite2.position().z);
            var9 = Math.max(var9, sprite2.position().x);
            var11 = Math.max(var11, sprite2.position().y);
            var13 = Math.max(var13, sprite2.position().z);
            var15 = Math.max(var15, sprite2.halfSize() * 1.5);
        }
        return VisibilityVolumes.visible(new AABB(var3 - var15, var5 - var15, var7 - var15, var9 + var15, var11 + var15, var13 + var15));
    }

    private void buildGhostRibbons(BufferBuilder builder, List<Sprite> sprites, Vec3 vector, Matrix4f matrix) {
        this.prepareRibbonStorage();
        Vector4f[] vectors = this.ribbonPoints;
        float[] values = this.ribbonNx;
        float[] values2 = this.ribbonNy;
        for (byte var8 = 0; var8 + 49 <= sprites.size(); var8 += 49) {
            if (visibleTrail(sprites, var8)) {
                for (int index = 0; index < 49; index++) {
                    WorldProjection.toViewSpace(((Sprite) sprites.get(var8 + index)).position(), vector, matrix, vectors[index]);
                }
                for (int index2 = 0; index2 < 49; index2++) {
                    Vector4f vector2 = vectors[Math.max(0, index2 - 1)];
                    Vector4f vector3 = vectors[Math.min(48, index2 + 1)];
                    float var12 = vector3.x - vector2.x;
                    float var13 = vector3.y - vector2.y;
                    float var14 = (float) Math.sqrt(var12 * var12 + var13 * var13);
                    float var15 = var14 > 1.0E-5F ? -var13 / var14 : (index2 > 0 ? values[index2 - 1] : 1.0F);
                    float var16 = var14 > 1.0E-5F ? var12 / var14 : (index2 > 0 ? values2[index2 - 1] : 0.0F);
                    if (index2 > 0 && var15 * values[index2 - 1] + var16 * values2[index2 - 1] < 0.0F) {
                        var15 = -var15;
                        var16 = -var16;
                    }
                    values[index2] = var15;
                    values2[index2] = var16;
                }
                for (int index3 = 0; index3 < 48; index3++) {
                    Vector4f vector4 = vectors[index3];
                    Vector4f vector5 = vectors[index3 + 1];
                    if (!(vector4.z > -0.05F) && !(vector5.z > -0.05F)) {
                        float var27 = vector5.x - vector4.x;
                        float var28 = vector5.y - vector4.y;
                        float var29 = (float) Math.sqrt(var27 * var27 + var28 * var28);
                        if (!(var29 < 1.0E-5F)) {
                            Sprite sprite = (Sprite) sprites.get(var8 + index3);
                            Sprite sprite2 = (Sprite) sprites.get(var8 + index3 + 1);
                            float var17 = sprite.halfSize();
                            float var18 = sprite2.halfSize();
                            int var19 = sprite.color();
                            int var20 = sprite2.color();
                            this.addVertex(builder, vector4, -values[index3] * var17, -values2[index3] * var17, 0.0F, 4.0F, var19);
                            this.addVertex(builder, vector4, values[index3] * var17, values2[index3] * var17, 1.0F, 4.0F, var19);
                            this.addVertex(builder, vector5, values[index3 + 1] * var18, values2[index3 + 1] * var18, 1.0F, 5.0F, var20);
                            this.addVertex(builder, vector4, -values[index3] * var17, -values2[index3] * var17, 0.0F, 4.0F, var19);
                            this.addVertex(builder, vector5, values[index3 + 1] * var18, values2[index3 + 1] * var18, 1.0F, 5.0F, var20);
                            this.addVertex(builder, vector5, -values[index3 + 1] * var18, -values2[index3 + 1] * var18, 0.0F, 5.0F, var20);
                        }
                    }
                }
                Sprite sprite3 = (Sprite) sprites.get(var8 + 49 - 1);
                Vector4f vector6 = vectors[48];
                if (vector6.z <= -0.05F) {
                    this.ghostQuad(builder, vector6, sprite3.halfSize(), sprite3.color(), 2.0F);
                }
            }
        }
    }

    public static WorldSpriteRenderer smoothGhostTrails() {
        return new WorldSpriteRenderer(false, true, false, true);
    }

    public void release() {
        this.meshScratch.close();
        if (this.vertexBuffer != null) {
            this.vertexBuffer.close();
            this.vertexBuffer = null;
        }
        if (this.uniformBuffer != null) {
            this.uniformBuffer.close();
            this.uniformBuffer = null;
        }
        this.linearSampler = null;
    }

    private MeshData buildMesh(Minecraft client, List<Sprite> sprites) {
        Camera camera = client.gameRenderer.mainCamera();
        Vec3 vector = camera.position();
        Matrix4f matrix = WorldProjection.cameraViewPose(camera);
        BufferBuilder builder = new BufferBuilder(this.meshScratch.begin((sprites.size() + (this.ghosts ? sprites.size() / 49 : 0)) * 6 * DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize()), PrimitiveTopology.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR);
        if (this.ghosts) {
            if (this.continuousGhostTrail) {
                this.buildGhostRibbons(builder, sprites, vector, matrix);
            } else {
                this.buildGhostGlow(builder, sprites, vector, matrix);
            }
            return builder.build();
        } else if (this.souls) {
            this.buildSoulRibbons(builder, sprites, vector, matrix);
            return builder.build();
        } else {
            for (Sprite sprite : sprites) {
                if (VisibilityVolumes.visible(sprite.position(), sprite.halfSize() * 1.5)) {
                    Vector4f vector2 = WorldProjection.toViewSpace(sprite.position(), vector, matrix);
                    float var10 = sprite.halfSize();
                    int var11 = sprite.color();
                    this.addVertex(builder, vector2, -var10, -var10, 0.0F, 0.0F, var11);
                    this.addVertex(builder, vector2, -var10, var10, 0.0F, 1.0F, var11);
                    this.addVertex(builder, vector2, var10, var10, 1.0F, 1.0F, var11);
                    this.addVertex(builder, vector2, -var10, -var10, 0.0F, 0.0F, var11);
                    this.addVertex(builder, vector2, var10, var10, 1.0F, 1.0F, var11);
                    this.addVertex(builder, vector2, var10, -var10, 1.0F, 0.0F, var11);
                }
            }
            return builder.build();
        }
    }

    private void buildGhostGlow(BufferBuilder builder, List<Sprite> sprites, Vec3 vector, Matrix4f matrix) {
        for (byte var5 = 0; var5 + 49 <= sprites.size(); var5 += 49) {
            if (visibleTrail(sprites, var5)) {
                for (int index = 0; index < 49; index++) {
                    Sprite sprite = (Sprite) sprites.get(var5 + index);
                    if (VisibilityVolumes.visible(sprite.position(), sprite.halfSize() * 1.5)) {
                        Vector4f vector2 = WorldProjection.toViewSpace(sprite.position(), vector, matrix);
                        if (!(vector2.z > -0.05F) && !(sprite.halfSize() <= 0.001F)) {
                            Vec3 vector3 = ((Sprite) sprites.get(var5 + Math.max(0, index - 1))).position();
                            Vec3 vector4 = ((Sprite) sprites.get(var5 + Math.min(48, index + 1))).position();
                            float var11 = (float) vector3.distanceTo(vector4) / (index != 0 && index != 48 ? 2.0F : 1.0F);
                            float var12 = Math.clamp(var11 / (0.886227F * sprite.halfSize()), 0.0F, 1.0F);
                            int var13 = Colors.multiplyAlpha(sprite.color(), var12);
                            this.ghostQuad(builder, vector2, sprite.halfSize(), var13, 0.0F);
                        }
                    }
                }
                Sprite sprite2 = (Sprite) sprites.get(var5 + 49 - 1);
                Vector4f vector5 = WorldProjection.toViewSpace(sprite2.position(), vector, matrix);
                if (vector5.z <= -0.05F) {
                    this.ghostQuad(builder, vector5, sprite2.halfSize(), sprite2.color(), 2.0F);
                }
            }
        }
    }

    public void render(List<Sprite> sprites, float var2) {
        this.render(sprites, var2, false, true);
    }

    public void render(List<Sprite> sprites, float var2, boolean var3, boolean var4) {
        Minecraft client = Minecraft.getInstance();
        if (!sprites.isEmpty() && client.level != null) {
            RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
            GpuTextureView gpuTextureView = renderTarget != null ? renderTarget.getColorTextureView() : null;
            if (gpuTextureView != null) {
                AbstractTexture texture = client.getTextureManager()
                    .getTexture(this.spriteTexture != null ? this.spriteTexture : Shader.BLOOM);
                GpuTextureView gpuTextureView2 = texture != null ? texture.getTextureView() : null;
                if (gpuTextureView2 != null) {
                    MeshData meshData = this.buildMesh(client, sprites);
                    if (meshData != null) {
                        GpuDevice device = RenderSystem.getDevice();
                        try {
                            ByteBuffer buffer = meshData.vertexBuffer();
                            int var13 = buffer.remaining();
                            if (this.vertexBuffer == null || this.vertexBuffer.size() < var13) {
                                if (this.vertexBuffer != null) {
                                    this.vertexBuffer.close();
                                }
                                this.vertexBuffer = device.createBuffer(() -> "Daamky World Particles Vertices", 40, Math.max(4096, var13 + var13 / 2));
                            }
                            if (this.uniformBuffer == null) {
                                this.uniformBuffer = device.createBuffer(() -> "Daamky World Particles UBO", 136, UNIFORM_SIZE);
                            }
                            CommandEncoder commandEncoder = device.createCommandEncoder();
                            commandEncoder.writeToBuffer(this.vertexBuffer.slice(0L, var13), buffer);
                            MemoryStack memoryStack = MemoryStack.stackPush();
                            try {
                                ByteBuffer buffer2 = Std140Builder.onStack(memoryStack, UNIFORM_SIZE)
                                    .putVec4(var2, PostProcessing.shaderTime(), 0.0F, 0.0F)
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
                            GpuSampler gpuSampler = this.linearSampler();
                            GpuTextureView depthTextureView = renderTarget.getDepthTextureView();
                            RenderPass renderPass = !var3 && 
                                depthTextureView != null ? commandEncoder.createRenderPass(
                                () -> "Daamky World Particles Pass", 
                                gpuTextureView, 
                                Optional.empty(), 
                                depthTextureView, 
                                OptionalDouble.empty()) : commandEncoder.createRenderPass(() -> "Daamky World Particles Pass", gpuTextureView, Optional.empty());
                            try {
                                RenderPipeline renderPipeline = this.spriteTexture != null ? (!var3 && 
                                    depthTextureView != null ? SPRITE_DEPTH_PIPELINE : SPRITE_THROUGH_PIPELINE) : (this.continuousGhostTrail ? (!var3 && 
                                    depthTextureView != null ? GHOSTS_DEPTH_PIPELINE : SPHERES_THROUGH_PIPELINE) : (this.ghosts ? GHOSTS_PIPELINE : (this.softGlow ? GHOSTS_PIPELINE : (this.souls ? SOULS_PIPELINE : (var4 ? (var3 ? THROUGH_WALLS_PIPELINE : PIPELINE) : (var3 ? ALPHA_THROUGH_WALLS_PIPELINE : ALPHA_PIPELINE))))));
                                renderPass.setPipeline(RenderSystem.getCompiledPipeline(renderPipeline));
                                renderPass.setUniform("Projection", RenderSystem.getProjectionMatrixBuffer());
                                renderPass.setUniform("WorldParticleUniforms", this.uniformBuffer);
                                renderPass.setUniform("BloomSampler", gpuTextureView2, gpuSampler);
                                renderPass.setVertexBuffer(0, this.vertexBuffer.slice(0L, var13));
                                renderPass.draw(meshData.drawState().vertexCount(), 1, 0, 0);
                            } finally {
                                renderPass.close();
                            }
                        } finally {
                            meshData.close();
                        }
                    }
                }
            }
        }
    }

    public void render(List<Sprite> sprites, float var2, boolean var3) {
        this.render(sprites, var2, var3, true);
    }

    public record Sprite(Vec3 position, float halfSize, int color) {
    }
}
