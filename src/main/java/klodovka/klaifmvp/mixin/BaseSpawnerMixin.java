package klodovka.klaifmvp.mixin;

import net.minecraft.world.level.BaseSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(BaseSpawner.class)
public class BaseSpawnerMixin implements BaseSpawnerAndBlockEntityInvoker {

    @Unique
    private Object daamky$optimization$cached;

    @Unique
    private long daamky$optimization$cachedTick = Long.MIN_VALUE;

    @Override
    public void daamky$optimization$setCached(Object daamky$optimization$cached, long daamky$optimization$cachedTick) {
        this.daamky$optimization$cached = daamky$optimization$cached;
        this.daamky$optimization$cachedTick = daamky$optimization$cachedTick;
    }

    @Override
    public Object daamky$optimization$cached() {
        return this.daamky$optimization$cached;
    }

    @Override
    public long daamky$optimization$cachedTick() {
        return this.daamky$optimization$cachedTick;
    }
}
