package klodovka.klaifmvp.mixin;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(BlockEntity.class)
public class BlockEntityOptimizationMixin implements BaseSpawnerAndBlockEntityInvoker, BlockEntityLightingAccessor, BlockEntityVisibilityAccessor {

    @Unique
    private Object daamky$optimization$cached;

    @Unique
    private long daamky$optimization$cachedTick = Long.MIN_VALUE;

    @Unique
    private int daamky$optimization$light;

    @Unique
    private BlockState daamky$optimization$validState;

    @Unique
    private boolean daamky$optimization$valid;

    @Unique
    private long daamky$optimization$lightTick = Long.MIN_VALUE;

    @Unique
    private long daamky$optimization$distanceTick = Long.MIN_VALUE;

    @Unique
    private boolean daamky$optimization$inDistance;

    @Unique
    private int daamky$optimization$pairLight;

    @Unique
    private long daamky$optimization$pairLightTick = Long.MIN_VALUE;

    @Override
    public void daamky$optimization$setCached(Object daamky$optimization$cached, long daamky$optimization$cachedTick) {
        this.daamky$optimization$cached = daamky$optimization$cached;
        this.daamky$optimization$cachedTick = daamky$optimization$cachedTick;
    }

    @Override
    public void daamky$optimization$setLight(int daamky$optimization$light, long daamky$optimization$lightTick) {
        this.daamky$optimization$light = daamky$optimization$light;
        this.daamky$optimization$lightTick = daamky$optimization$lightTick;
    }

    @Override
    public void daamky$optimization$setPairLight(int daamky$optimization$pairLight, long daamky$optimization$pairLightTick) {
        this.daamky$optimization$pairLight = daamky$optimization$pairLight;
        this.daamky$optimization$pairLightTick = daamky$optimization$pairLightTick;
    }

    @Override
    public void daamky$optimization$setValid(BlockState daamky$optimization$validState, boolean daamky$optimization$valid) {
        this.daamky$optimization$validState = daamky$optimization$validState;
        this.daamky$optimization$valid = daamky$optimization$valid;
    }

    @Override
    public void daamky$optimization$setInDistance(boolean daamky$optimization$inDistance, long daamky$optimization$distanceTick) {
        this.daamky$optimization$inDistance = daamky$optimization$inDistance;
        this.daamky$optimization$distanceTick = daamky$optimization$distanceTick;
    }

    @Override
    public Object daamky$optimization$cached() {
        return this.daamky$optimization$cached;
    }

    @Override
    public long daamky$optimization$cachedTick() {
        return this.daamky$optimization$cachedTick;
    }

    @Override
    public int daamky$optimization$light() {
        return this.daamky$optimization$light;
    }

    @Override
    public BlockState daamky$optimization$validState() {
        return this.daamky$optimization$validState;
    }

    @Override
    public boolean daamky$optimization$valid() {
        return this.daamky$optimization$valid;
    }

    @Override
    public long daamky$optimization$lightTick() {
        return this.daamky$optimization$lightTick;
    }

    @Override
    public long daamky$optimization$distanceTick() {
        return this.daamky$optimization$distanceTick;
    }

    @Override
    public boolean daamky$optimization$inDistance() {
        return this.daamky$optimization$inDistance;
    }

    @Override
    public int daamky$optimization$pairLight() {
        return this.daamky$optimization$pairLight;
    }

    @Override
    public long daamky$optimization$pairLightTick() {
        return this.daamky$optimization$pairLightTick;
    }
}
