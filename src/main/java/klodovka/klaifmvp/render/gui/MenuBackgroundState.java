package klodovka.klaifmvp.render.gui;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import org.joml.Matrix3x2fc;

public final class MenuBackgroundState extends GuiRenderState {

    private final int primaryColor;

    private final float radius;

    private final float x0;

    private final float seconds;

    private final float y1;

    private final float x1;

    private final int secondaryColor;

    private final int mode;

    private final float y0;

    @Override
    public RenderPipeline pipeline() {
        return GuiPipelines.MENU_BACKGROUND;
    }

    public MenuBackgroundState(
        Matrix3x2fc pose, 
        float x0, 
        float y0, 
        float x1, 
        float y1, 
        float seconds, 
        int mode, 
        float radius, 
        int primaryColor, 
        int secondaryColor, 
        ScreenRectangle bounds) {
        super(pose, bounds, x0, y0, x1 - x0, y1 - y0);
        this.x0 = x0;
        this.y0 = y0;
        this.x1 = x1;
        this.y1 = y1;
        this.seconds = seconds;
        this.mode = mode;
        this.radius = radius;
        this.primaryColor = primaryColor;
        this.secondaryColor = secondaryColor;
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
        float var9) {
        vertexConsumer.addVertex(this.transformX(var2, var3), this.transformY(var2, var3), this.seconds)
            .setColor(this.primaryColor)
            .setUv(var4, var5)
            .setUv1(var6, var7)
            .setUv2(this.mode, var8)
            .setNormal(0.0F, 0.0F, 1.0F)
            .setLineWidth(var9);
    }

    @Override
    public TextureSetup textureSetup() {
        return TextureSetup.noTexture();
    }

    @Override
    public void buildVertices(VertexConsumer vertexConsumer) {
        int var2 = PackedGuiAttributes.packU8Pair(this.secondaryColor >> 16 & 0xFF, this.secondaryColor >> 8 & 0xFF);
        int var3 = PackedGuiAttributes.packU8Pair(this.secondaryColor & 0xFF, this.secondaryColor >>> 24 & 0xFF);
        float var4 = Math.max(1.0F, this.x1 - this.x0);
        float var5 = Math.max(1.0F, this.y1 - this.y0);
        int var6 = PackedGuiAttributes.packRadius(var4 / var5);
        float var7 = Math.min(0.5F, this.radius / var5);
        this.addVertex(vertexConsumer, this.x0, this.y0, 0.0F, 0.0F, var2, var3, var6, var7);
        this.addVertex(vertexConsumer, this.x0, this.y1, 0.0F, 1.0F, var2, var3, var6, var7);
        this.addVertex(vertexConsumer, this.x1, this.y1, 1.0F, 1.0F, var2, var3, var6, var7);
        this.addVertex(vertexConsumer, this.x1, this.y0, 1.0F, 0.0F, var2, var3, var6, var7);
    }
}
