package klodovka.klaifmvp.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(targets = "net.minecraft.client.renderer.state.level.QuadParticleRenderState$Storage")
public interface StorageAccessor {

    @Invoker("grow")
    void daamky$optimization$grow();

    @Accessor("capacity")
    int daamky$optimization$capacity();

    @Accessor("floatValues")
    float[] daamky$optimization$floats();

    @Accessor("intValues")
    int[] daamky$optimization$ints();

    @Accessor("currentParticleIndex")
    int daamky$optimization$count();

    @Accessor("currentParticleIndex")
    void daamky$optimization$setCount(int var1);
}
