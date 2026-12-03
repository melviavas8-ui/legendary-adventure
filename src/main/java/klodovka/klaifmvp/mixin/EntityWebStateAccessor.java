package klodovka.klaifmvp.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Entity.class)
public interface EntityWebStateAccessor {

    @Invoker("daamky$isInWeb")
    boolean daamky$isInWeb();

    @Invoker("daamky$setInWeb")
    void daamky$setInWeb(boolean var1);

    @Invoker("daamky$consumeWebContact")
    boolean daamky$consumeWebContact();

    @Invoker("daamky$clearWebSlowdown")
    void daamky$clearWebSlowdown();
}
