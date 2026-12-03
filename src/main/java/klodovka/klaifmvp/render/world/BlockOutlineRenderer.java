package klodovka.klaifmvp.render.world;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import klodovka.klaifmvp.module.impl.visual.BlockOutlineModule;
import klodovka.klaifmvp.render.VisibilityVolumes;
import klodovka.klaifmvp.render.WorldProjection;
import klodovka.klaifmvp.render.post.PostProcessing;
import klodovka.klaifmvp.render.post.WorldPipelines;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.lwjgl.system.MemoryStack;

public final class BlockOutlineRenderer {

    private GpuBuffer cachedVertexBuffer;

    private static final float BOX_EPSILON = 0.0025F;

    private final Matrix4f modelViewProjection;

    private BlockState selectedState;

    private final GpuBuffer transformUniforms;

    private final GpuBuffer styleUniforms;

    private static final int TRANSFORM_SIZE = new Std140SizeCalculator().putMat4f().get();

    private BlockPos selectedPos;

    private int cachedVertexCount;

    private List<AABB> cachedBoxes;

    private static final int STYLE_SIZE = new Std140SizeCalculator().putVec4().putVec4().get();

    private static GpuBuffer uniformBuffer(String var0, int var1) {
        return RenderSystem.getDevice().createBuffer(() -> var0, 136, var1);
    }

    private void rebuildMesh(Minecraft client, BlockPos pos, BlockState blockState) {
        var boundsList = blockState.getShape(client.level, pos).toAabbs();
        if (boundsList.isEmpty()) {
            boundsList = List.of(new AABB(0.0, 0.0, 0.0, 1.0, 1.0, 1.0));
        }
        if (this.cachedVertexBuffer == null || !boundsList.equals(this.cachedBoxes)) {
            this.releaseMesh();
            this.cachedBoxes = List.copyOf(boundsList);
            try (ByteBufferBuilder byteBufferBuilder = new ByteBufferBuilder(Math.max(256, boundsList.size() * 36 * DefaultVertexFormat.POSITION.getVertexSize()));
                MeshData meshData = this.buildMesh(boundsList, byteBufferBuilder)) {
                this.cachedVertexCount = meshData.drawState().vertexCount();
                this.cachedVertexBuffer = RenderSystem.getDevice()
                    .createBuffer(() -> "Daamky Block Outline Vertices", 32, meshData.vertexBuffer());
            }
        }
    }

    public void render(BlockOutlineModule blockOutlineModule, CameraRenderState cameraRenderState) {
        Minecraft client = Minecraft.getInstance();
        if (client.level != null && 
            client.gameRenderer != null && 
            cameraRenderState != null && 
            cameraRenderState.initialized && 
            client.hitResult instanceof BlockHitResult blockHitResult && 
            blockHitResult.getType() == Type.BLOCK) {
            BlockPos blockPos = blockHitResult.getBlockPos();
            if (VisibilityVolumes.visible(new AABB(blockPos).inflate(0.1))) {
                BlockState selectedState = client.level.getBlockState(blockPos);
                if (selectedState.isAir()) {
                    this.resetSelection();
                } else {
                    boolean var7 = !blockPos.equals(this.selectedPos);
                    if (var7) {
                        this.selectedPos = blockPos.immutable();
                    }
                    if (var7 || selectedState != this.selectedState || this.cachedVertexBuffer == null) {
                        this.selectedState = selectedState;
                        this.rebuildMesh(client, blockPos, selectedState);
                    }
                    if (this.cachedVertexBuffer != null && this.cachedVertexCount != 0) {
                        RenderTarget renderTarget = client.gameRenderer.mainRenderTarget();
                        if (renderTarget != null && 
                            renderTarget.getColorTextureView() != null && 
                            renderTarget.getDepthTextureView() != null) {
                            Matrix4fc matrix = WorldProjection.levelProjection();
                            if (matrix != null) {
                                matrix.mul(cameraRenderState.viewRotationMatrix, this.modelViewProjection)
                                    .translate((float) (blockPos.getX() - cameraRenderState.pos.x() + 0.5), (float) (blockPos.getY() - cameraRenderState.pos.y() + 0.5), (float) (blockPos.getZ() - cameraRenderState.pos.z() + 0.5))
                                    .translate(-0.5F, -0.5F, -0.5F);
                                this.writeUniforms(
                                    blockOutlineModule, 
                                    this.modelViewProjection, 
                                    renderTarget.width, 
                                    renderTarget.height, 
                                    1.0F);
                                RenderPass renderPass = RenderSystem.getDevice()
                                    .createCommandEncoder()
                                    .createRenderPass(
                                    () -> "Daamky Block Outline", 
                                    renderTarget.getColorTextureView(), 
                                    Optional.empty(), 
                                    renderTarget.getDepthTextureView(), 
                                    OptionalDouble.empty());
                                try {
                                    renderPass.setPipeline(RenderSystem.getCompiledPipeline(this.pipeline(blockOutlineModule)));
                                    RenderSystem.bindDefaultUniforms(renderPass);
                                    renderPass.setUniform("BlockOutlineTransform", this.transformUniforms);
                                    renderPass.setUniform("BlockOutlineStyle", this.styleUniforms);
                                    renderPass.setVertexBuffer(0, this.cachedVertexBuffer.slice());
                                    renderPass.draw(this.cachedVertexCount, 1, 0, 0);
                                } finally {
                                    renderPass.close();
                                }
                            }
                        }
                    }
                }
            }
        } else {
            this.resetSelection();
        }
    }

    private void vertex(BufferBuilder builder, float var2, float var3, float var4) {
        builder.addVertex(var2, var3, var4);
    }

    private RenderPipeline pipeline(BlockOutlineModule blockOutlineModule) {
        String var2 = blockOutlineModule.variant.getValue();
        return switch(var2) {
            case "Лёд" ->
                WorldPipelines.BLOCK_OUTLINE_CRYSTAL;
            case "Ember" ->
                WorldPipelines.BLOCK_OUTLINE_EMBER;
            default ->
                WorldPipelines.BLOCK_OUTLINE_MERCURY;
        };
    }

    private void writeUniforms(BlockOutlineModule blockOutlineModule, Matrix4f matrix, int var3, int var4, float var5) {
        MemoryStack memoryStack = MemoryStack.stackPush();
        try {
            ByteBuffer buffer = Std140Builder.onStack(memoryStack, TRANSFORM_SIZE).putMat4f(matrix).get();
            RenderSystem.getDevice().createCommandEncoder().writeToBuffer(this.transformUniforms.slice(), buffer);
            int var8 = blockOutlineModule.resolvedTint();
            ByteBuffer buffer2 = Std140Builder.onStack(memoryStack, STYLE_SIZE)
                .putVec4(Colors.red(var8) / 255.0F, Colors.green(var8) / 255.0F, Colors.blue(var8) / 255.0F, var5 * blockOutlineModule.opacity.getValue()
                .floatValue() / 100.0F)
                .putVec4(1.0F, 0.0F, PostProcessing.shaderTime() * blockOutlineModule.shaderSpeed.getValue()
                .floatValue(), blockOutlineModule.shaderIntensity.getValue()
                .floatValue() / 100.0F)
                .get();
            RenderSystem.getDevice().createCommandEncoder().writeToBuffer(this.styleUniforms.slice(), buffer2);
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
    }

    private void releaseMesh() {
        if (this.cachedVertexBuffer != null) {
            this.cachedVertexBuffer.close();
            this.cachedVertexBuffer = null;
        }
        this.cachedVertexCount = 0;
    }

    public void resetSelection() {
        this.selectedPos = null;
        this.selectedState = null;
    }

    public BlockOutlineRenderer() {
        this.transformUniforms = uniformBuffer("Daamky Block Outline Transform UBO", TRANSFORM_SIZE);
        this.styleUniforms = uniformBuffer("Daamky Block Outline Style UBO", STYLE_SIZE);
        this.cachedBoxes = List.of();
        this.modelViewProjection = new Matrix4f();
    }

    private void face(BufferBuilder builder, float var2, float var3, float var4, float var5, float var6, float var7) {
        boolean var8 = var2 == var5;
        boolean var9 = var3 == var6;
        if (var8) {
            this.vertex(builder, var2, var3, var4);
            this.vertex(builder, var2, var3, var7);
            this.vertex(builder, var2, var6, var7);
            this.vertex(builder, var2, var6, var7);
            this.vertex(builder, var2, var6, var4);
            this.vertex(builder, var2, var3, var4);
        } else if (var9) {
            this.vertex(builder, var2, var3, var4);
            this.vertex(builder, var5, var3, var4);
            this.vertex(builder, var5, var3, var7);
            this.vertex(builder, var5, var3, var7);
            this.vertex(builder, var2, var3, var7);
            this.vertex(builder, var2, var3, var4);
        } else {
            this.vertex(builder, var2, var3, var4);
            this.vertex(builder, var5, var3, var4);
            this.vertex(builder, var5, var6, var4);
            this.vertex(builder, var5, var6, var4);
            this.vertex(builder, var2, var6, var4);
            this.vertex(builder, var2, var3, var4);
        }
    }

    public void release() {
        this.resetSelection();
        this.releaseMesh();
        this.cachedBoxes = List.of();
        this.transformUniforms.close();
        this.styleUniforms.close();
    }

    private MeshData buildMesh(List<AABB> boundsList, ByteBufferBuilder byteBufferBuilder) {
        int var3 = boundsList.size() * 36;
        if (var3 == 0) {
            return null;
        } else {
            BufferBuilder builder = new BufferBuilder(byteBufferBuilder, PrimitiveTopology.TRIANGLES, DefaultVertexFormat.POSITION);
            for (AABB bounds : boundsList) {
                float var7 = (float) bounds.minX - 0.0025F;
                float var8 = (float) bounds.minY - 0.0025F;
                float var9 = (float) bounds.minZ - 0.0025F;
                float var10 = (float) bounds.maxX + 0.0025F;
                float var11 = (float) bounds.maxY + 0.0025F;
                float var12 = (float) bounds.maxZ + 0.0025F;
                this.face(builder, var7, var8, var9, var10, var11, var9);
                this.face(builder, var10, var8, var12, var7, var11, var12);
                this.face(builder, var7, var8, var12, var7, var11, var9);
                this.face(builder, var10, var8, var9, var10, var11, var12);
                this.face(builder, var7, var11, var9, var10, var11, var12);
                this.face(builder, var7, var8, var12, var10, var8, var9);
            }
            return builder.buildOrThrow();
        }
    }
}
