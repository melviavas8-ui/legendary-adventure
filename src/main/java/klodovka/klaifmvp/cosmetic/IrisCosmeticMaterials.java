package klodovka.klaifmvp.cosmetic;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.RenderPipelines;
import org.slf4j.LoggerFactory;

final class IrisCosmeticMaterials {

    static void register(RenderPipeline renderPipeline) {
        if (FabricLoader.getInstance().isModLoaded("iris")) {
            try {
                Class type = Class.forName("net.irisshaders.iris.pipeline.IrisPipelines");
                type.getMethod("copyPipeline", RenderPipeline.class, RenderPipeline.class)
                    .invoke(null, RenderPipelines.ENTITY_CUTOUT, renderPipeline);
            } catch (LinkageError | ReflectiveOperationException failure) {
                LoggerFactory.getLogger(IrisCosmeticMaterials.class)
                    .error("Could not register Daamky cosmetic material with Iris", failure);
            }
        }
    }

    private IrisCosmeticMaterials() {
    }
}
