package klodovka.klaifmvp.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Entity.class)
public interface EntityRotationAccessor {

    @Accessor("daamky$resolvedYaw")
    float daamky$resolvedYaw();

    @Accessor("daamky$resolvedPitch")
    float daamky$resolvedPitch();

    @Invoker("daamky$resolve")
    void daamky$resolve(float var1, float var2);
}
