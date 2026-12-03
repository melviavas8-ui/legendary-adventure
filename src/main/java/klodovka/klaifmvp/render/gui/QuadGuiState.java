package klodovka.klaifmvp.render.gui;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import org.joml.Matrix3x2fc;

final class QuadGuiState extends GuiRenderState {

    private final RoundedRectState quad;

    QuadGuiState(Matrix3x2fc pose, ScreenRectangle bounds, float var3, float var4, float var5, float var6, int topLeftColor) {
        super(pose, bounds, var3 - var5 / 2.0F - 1.0F, var4 - var5 / 2.0F - 1.0F, var5 + 2.0F, var5 + 2.0F);
        this.quad = new RoundedRectState(
            pose, 
            var3 - var5 / 2.0F - 1.0F, 
            var4 - var5 / 2.0F - 1.0F, 
            var3 + var5 / 2.0F + 1.0F, 
            var4 + var5 / 2.0F + 1.0F, 
            topLeftColor, 
            var5 / 2.0F, 
            Math.min(var5, var6), 
            0, 
            bounds);
    }

    @Override
    public void buildVertices(VertexConsumer vertexConsumer) {
        this.quad.buildVertices(vertexConsumer);
    }

    @Override
    public RenderPipeline pipeline() {
        return GuiPipelines.CROSS;
    }

    @Override
    public TextureSetup textureSetup() {
        return TextureSetup.noTexture();
    }
}
