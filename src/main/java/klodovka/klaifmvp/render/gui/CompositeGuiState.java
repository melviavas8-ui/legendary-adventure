package klodovka.klaifmvp.render.gui;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.util.List;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2fc;

final class CompositeGuiState extends GuiRenderState {

    private final List<GuiElementRenderState> parts;

    @Override
    public void buildVertices(VertexConsumer vertexConsumer) {
        for (GuiElementRenderState guiElementRenderState : this.parts) {
            guiElementRenderState.buildVertices(vertexConsumer);
        }
    }

    CompositeGuiState(
        Matrix3x2fc pose, 
        ScreenRectangle bounds, 
        float var3, 
        float var4, 
        float var5, 
        float var6, 
        List<GuiElementRenderState> guiElementRenderStates) {
        super(pose, bounds, var3, var4, var5, var6);
        this.parts = List.copyOf(guiElementRenderStates);
    }

    @Override
    public TextureSetup textureSetup() {
        return this.parts.getFirst().textureSetup();
    }

    @Override
    public RenderPipeline pipeline() {
        return this.parts.getFirst().pipeline();
    }
}
