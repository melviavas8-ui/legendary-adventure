package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.optimization.EntityAnimationCache.Holder;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Entity.class)
public interface EntityAnimationAccessor {

    @Accessor("daamky$optimization$anim")
    Holder daamky$optimization$anim();

    @Accessor("daamky$optimization$anim")
    void daamky$optimization$anim(Holder holder);
}
