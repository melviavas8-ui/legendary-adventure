package klodovka.klaifmvp.optimization;

import klodovka.klaifmvp.mixin.BaseSpawnerAndBlockEntityInvoker;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.level.BaseSpawner;

public final class RenderLightCache {

    public static EntityRenderState get(BaseSpawner baseSpawner, long var1) {
        BaseSpawnerAndBlockEntityInvoker baseSpawnerAndBlockEntityInvoker = (BaseSpawnerAndBlockEntityInvoker) baseSpawner;
        return baseSpawnerAndBlockEntityInvoker.daamky$optimization$cachedTick() == var1 ? (EntityRenderState) baseSpawnerAndBlockEntityInvoker.daamky$optimization$cached() : null;
    }

    public static boolean enabled() {
        return OptimizationOptions.spawnerTickCache();
    }

    private RenderLightCache() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static void put(BaseSpawner baseSpawner, long var1, EntityRenderState entityRenderState) {
        ((BaseSpawnerAndBlockEntityInvoker) baseSpawner).daamky$optimization$setCached(entityRenderState, var1);
    }
}
