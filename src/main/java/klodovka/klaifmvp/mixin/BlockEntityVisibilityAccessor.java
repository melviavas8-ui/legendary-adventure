package klodovka.klaifmvp.mixin;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(BlockEntity.class)
public interface BlockEntityVisibilityAccessor {

    @Invoker("daamky$optimization$validState")
    BlockState daamky$optimization$validState();

    @Invoker("daamky$optimization$valid")
    boolean daamky$optimization$valid();

    @Invoker("daamky$optimization$setValid")
    void daamky$optimization$setValid(BlockState blockState, boolean var2);

    @Invoker("daamky$optimization$distanceTick")
    long daamky$optimization$distanceTick();

    @Invoker("daamky$optimization$inDistance")
    boolean daamky$optimization$inDistance();

    @Invoker("daamky$optimization$setInDistance")
    void daamky$optimization$setInDistance(boolean var1, long var2);
}
