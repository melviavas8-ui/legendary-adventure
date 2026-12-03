package klodovka.klaifmvp.mixin;

import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(BlockEntity.class)
public interface BlockEntityLightingAccessor {

    @Invoker("daamky$optimization$light")
    int daamky$optimization$light();

    @Invoker("daamky$optimization$lightTick")
    long daamky$optimization$lightTick();

    @Invoker("daamky$optimization$setLight")
    void daamky$optimization$setLight(int var1, long var2);

    @Invoker("daamky$optimization$pairLight")
    int daamky$optimization$pairLight();

    @Invoker("daamky$optimization$pairLightTick")
    long daamky$optimization$pairLightTick();

    @Invoker("daamky$optimization$setPairLight")
    void daamky$optimization$setPairLight(int var1, long var2);
}
