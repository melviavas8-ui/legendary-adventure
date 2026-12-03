package klodovka.klaifmvp.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LivingEntity.class)
public interface LivingEntityPhysicsAccessor {

    @Invoker("getEffectiveGravity")
    double daamky$getEffectiveGravity();

    @Accessor("attackStrengthTicker")
    int daamky$getAttackStrengthTicker();

    @Accessor("jumping")
    boolean daamky$isJumping();

    @Accessor("noJumpDelay")
    int getNoJumpDelay();

    @Accessor("noJumpDelay")
    void setNoJumpDelay(int var1);
}
