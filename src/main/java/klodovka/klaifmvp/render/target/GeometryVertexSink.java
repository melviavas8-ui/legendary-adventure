package klodovka.klaifmvp.render.target;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@FunctionalInterface
@Environment(EnvType.CLIENT)
public interface GeometryVertexSink {

    void vertex(float x, float y, float z, float u, float v, int color);
}
