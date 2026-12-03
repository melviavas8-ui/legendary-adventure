package klodovka.klaifmvp.render.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import klodovka.klaifmvp.util.math.InterpolationMath;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import org.joml.Matrix3x2fc;

public final class RoundedTextureState extends GuiRenderState {

    private final float radius;

    private final float x1;

    private final float y0;

    private final TextureSetup textureSetup;

    private final int tintColor;

    private final float x0;

    private final float y1;

    private final float opacity;

    @Override
    public void buildVertices(VertexConsumer vertexConsumer) {
        float var2 = (this.x1 - this.x0) * 0.5F;
        float var3 = (this.y1 - this.y0) * 0.5F;
        int var4 = PackedGuiAttributes.packSize(var2 * 2.0F);
        int var5 = PackedGuiAttributes.packSize(var3 * 2.0F);
        int var6 = PackedGuiAttributes.packRadius(this.radius);
        int var7 = InterpolationMath.clampByte(Math.round(this.opacity * 255.0F));
        this.addVertex(vertexConsumer, this.x0, this.y0, -var2, -var3, var4, var5, var6, var7);
        this.addVertex(vertexConsumer, this.x0, this.y1, -var2, var3, var4, var5, var6, var7);
        this.addVertex(vertexConsumer, this.x1, this.y1, var2, var3, var4, var5, var6, var7);
        this.addVertex(vertexConsumer, this.x1, this.y0, var2, -var3, var4, var5, var6, var7);
    }

    @Override
    public TextureSetup textureSetup() {
        return this.textureSetup;
    }

    @Override
    public RenderPipeline pipeline() {
        return GuiPipelines.BLUR_RECT;
    }

    RoundedTextureState(
        Matrix3x2fc pose, 
        float x0, 
        float y0, 
        float x1, 
        float y1, 
        int tintColor, 
        float radius, 
        float var8, 
        float opacity, 
        GpuTextureView gpuTextureView, 
        ScreenRectangle bounds) {
        super(pose, bounds, x0, y0, x1 - x0, y1 - y0);
        this.x0 = x0;
        this.y0 = y0;
        this.x1 = x1;
        this.y1 = y1;
        this.tintColor = tintColor;
        this.radius = radius;
        this.opacity = opacity;
        this.textureSetup = TextureSetup.singleTexture(gpuTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
        BackdropBlur.requestBlurRadius(var8);
    }

    private void addVertex(
        VertexConsumer vertexConsumer, 
        float var2, 
        float var3, 
        float var4, 
        float var5, 
        int var6, 
        int var7, 
        int var8, 
        int var9) {
        vertexConsumer.addVertex(this.transformX(var2, var3), this.transformY(var2, var3), 0.0F)
            .setColor(this.tintColor)
            .setUv(var4, var5)
            .setUv1(var6, var7)
            .setUv2(var8, var9)
            .setNormal(0.0F, 0.0F, 1.0F)
            .setLineWidth(0.0F);
    }
}
