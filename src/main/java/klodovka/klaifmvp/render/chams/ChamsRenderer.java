package klodovka.klaifmvp.render.chams;

import klodovka.klaifmvp.module.impl.visual.ChamsModule;
import net.minecraft.client.renderer.state.level.LevelRenderState;

public final class ChamsRenderer {

    private final EntityMaskRenderer maskRenderer = new EntityMaskRenderer();

    private final ChamsComposite composite = new ChamsComposite();

    public void release() {
        this.maskRenderer.release();
        this.composite.release();
    }

    public void render(LevelRenderState levelRenderState, ChamsModule chamsModule) {
        this.maskRenderer.renderGroups(levelRenderState, chamsModule, maskFrame -> this.composite.render(maskFrame, chamsModule));
    }
}
