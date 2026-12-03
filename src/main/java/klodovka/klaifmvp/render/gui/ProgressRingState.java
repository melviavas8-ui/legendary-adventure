package klodovka.klaifmvp.render.gui;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import org.joml.Matrix3x2fc;

final class ProgressRingState extends GuiRenderState {

    private final float thickness;

    private final float y;

    private final float radius;

    private final float x;

    private final int color;

    private final float width;

    private final float height;

    private final float progress;

    private void add(VertexConsumer vertexConsumer, float var2, float var3, float var4, float var5, int var6, int var7) {
        vertexConsumer.addVertex(this.transformX(var2, var3), this.transformY(var2, var3), 0.0F)
            .setColor(this.color)
            .setUv(this.thickness, this.progress)
            .setUv1(PackedGuiAttributes.packSignedSize(var4), PackedGuiAttributes.packSignedSize(var5))
            .setUv2(var6, var7)
            .setNormal(0.0F, 0.0F, 1.0F)
            .setLineWidth(this.radius);
    }

    ProgressRingState(
        Matrix3x2fc pose, 
        float x, 
        float y, 
        float width, 
        float height, 
        float var6, 
        float thickness, 
        float progress, 
        int color, 
        ScreenRectangle bounds) {
        super(pose, bounds, x - thickness, y - thickness, width + thickness * 2.0F, height + thickness * 2.0F);
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.radius = Math.max(0.0F, Math.min(var6, Math.min(width, height) * 0.5F));
        this.thickness = thickness;
        this.progress = progress;
        this.color = color;
    }

    @Override
    public void buildVertices(VertexConsumer vertexConsumer) {
        float var2 = this.thickness * 0.5F + 1.0F;
        float var3 = this.width * 0.5F;
        float var4 = this.height * 0.5F;
        int var5 = PackedGuiAttributes.packSize(this.width);
        int var6 = PackedGuiAttributes.packSize(this.height);
        this.add(vertexConsumer, this.x - var2, this.y - var2, -var3 - var2, -var4 - var2, var5, var6);
        this.add(vertexConsumer, this.x - var2, this.y + this.height + var2, -var3 - var2, var4 + var2, var5, var6);
        this.add(vertexConsumer, this.x + this.width + var2, this.y + this.height + var2, var3 + var2, var4 + var2, var5, var6);
        this.add(vertexConsumer, this.x + this.width + var2, this.y - var2, var3 + var2, -var4 - var2, var5, var6);
    }

    @Override
    public TextureSetup textureSetup() {
        return TextureSetup.noTexture();
    }

    @Override
    public RenderPipeline pipeline() {
        return GuiPipelines.ROUNDED_PROGRESS;
    }
}
