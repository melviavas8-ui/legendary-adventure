package klodovka.klaifmvp.render.gui;

import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.resources.Identifier;

public final class PlayerHeadRenderer {

    private PlayerHeadRenderer() {
    }

    public static void draw(float x, float y, float width, Identifier identifier, float radius, int color) {
        GuiRenderer.texture(
            x, 
            y, 
            width, 
            width, 
            identifier)
            .managed(FilterMode.NEAREST)
            .uv(0.125F, 0.125F, 0.25F, 0.25F)
            .radius(radius)
            .color(color)
            .draw();
        GuiRenderer.texture(
            x, 
            y, 
            width, 
            width, 
            identifier)
            .managed(FilterMode.NEAREST)
            .uv(0.625F, 0.125F, 0.75F, 0.25F)
            .radius(radius)
            .color(color)
            .draw();
    }
}
