package klodovka.klaifmvp.render;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

public final class EntityRenderFrame {

    private static final List<EntityRenderState> frameStates = new ArrayList<>();

    private static long frame;

    public static synchronized void capture(List<EntityRenderState> entityRenderStates) {
        frameStates.clear();
        frame++;
        if (entityRenderStates != null && !entityRenderStates.isEmpty()) {
            frameStates.addAll(entityRenderStates);
        }
    }

    private EntityRenderFrame() {
    }

    public static synchronized void clear() {
        frameStates.clear();
    }

    public static synchronized List<EntityRenderState> currentStates() {
        return frameStates;
    }

    public static synchronized long frame() {
        return frame;
    }
}
