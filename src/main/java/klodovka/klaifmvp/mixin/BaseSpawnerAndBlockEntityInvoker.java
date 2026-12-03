package klodovka.klaifmvp.mixin;

import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin({ BaseSpawner.class, BlockEntity.class })
public interface BaseSpawnerAndBlockEntityInvoker {

    @Invoker("daamky$optimization$cached")
    Object daamky$optimization$cached();

    @Invoker("daamky$optimization$cachedTick")
    long daamky$optimization$cachedTick();

    @Invoker("daamky$optimization$setCached")
    void daamky$optimization$setCached(Object var1, long var2);
}
