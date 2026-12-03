package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.optimization.EntityAnimationCache.Holder;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Entity.class)
public class EntityAnimationStateMixin {

    @Unique
    private Holder daamky$optimization$anim;
}
