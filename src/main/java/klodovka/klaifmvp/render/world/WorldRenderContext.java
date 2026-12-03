package klodovka.klaifmvp.render.world;

import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;

public record WorldRenderContext(LevelRenderState levelRenderState, CameraRenderState cameraRenderState, float tickDelta) {
}
