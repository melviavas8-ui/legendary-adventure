package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import klodovka.klaifmvp.combat.elytra.SmartElytraTargeting;
import klodovka.klaifmvp.module.impl.movement.ElytraMotionModule;
import klodovka.klaifmvp.module.impl.movement.GrimGlideModule;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
public abstract class LivingEntityGlideVelocityMixin {

    @ModifyReturnValue(method = "updateFallFlyingMovement", at = @At("RETURN"))
    private Vec3 daamky$grimGlideVelocity(Vec3 vector) {
        if (!(((Object) this) instanceof LocalPlayer player)) {
            return vector;
        } else {
            GrimGlideModule enabled = GrimGlideModule.getEnabled();
            Vec3 vector2;
            if (enabled != null && enabled.shouldUseVanillaGlideLook()) {
                vector2 = enabled.flightVelocity(player, vector);
            } else {
                SmartElytraTargeting smartElytraTargeting = SmartElytraTargeting.active();
                vector2 = smartElytraTargeting != null ? smartElytraTargeting.applyFlightVelocity(player, vector) : vector;
            }
            return ElytraMotionModule.applyGlideVelocity(player, vector2);
        }
    }
}
