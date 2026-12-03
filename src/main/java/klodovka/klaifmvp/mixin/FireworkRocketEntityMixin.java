package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import klodovka.klaifmvp.combat.elytra.ElytraPursuit;
import klodovka.klaifmvp.combat.elytra.SmartElytraTargeting;
import klodovka.klaifmvp.event.EventBus;
import klodovka.klaifmvp.event.player.FireworkBoostEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(FireworkRocketEntity.class)
public abstract class FireworkRocketEntityMixin extends Projectile {

    @Unique
    private Vec3 rotation;

    @Unique
    private int daamky$fireworkAge;

    @Shadow
    private LivingEntity attachedToEntity;

    public FireworkRocketEntityMixin(EntityType<? extends Projectile> entityType, Level level) {
        super(entityType, level);
    }

    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getLookAngle()Lnet/minecraft/world/phys/Vec3;"))
    public Vec3 daamky$captureRotation(Vec3 rotation) {
        this.rotation = rotation;
        return this.rotation;
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;add(DDD)Lnet/minecraft/world/phys/Vec3;", ordinal = 0))
    public Vec3 daamky$elytraBoost(Vec3 vector, double var2, double var4, double var6) {
        Minecraft client = Minecraft.getInstance();
        boolean var9 = this.attachedToEntity instanceof LocalPlayer && 
            client.player != null && 
            this.attachedToEntity == client.player && 
            client.player.isFallFlying();
        if (var9 && this.rotation != null) {
            FireworkBoostEvent event = new FireworkBoostEvent(1.5F, 1.5F, this.daamky$fireworkAge++);
            SmartElytraTargeting smartElytraTargeting = SmartElytraTargeting.active();
            EventBus.call(event);
            ElytraPursuit.observeRocket(client.player, this, event);
            if (event.isCancelled()) {
                return vector;
            } else {
                if (smartElytraTargeting != null) {
                    smartElytraTargeting.notifyFirework();
                }
                float speed = event.getSpeed();
                float ySpeed = event.getYSpeed();
                return vector.add(this.rotation.x * 0.1 + (this.rotation.x * speed - vector.x) * 0.5, this.rotation.y * 0.1 + (this.rotation.y * ySpeed - vector.y) * 0.5, this.rotation.z * 0.1 + (this.rotation.z * speed - vector.z) * 0.5);
            }
        } else {
            this.daamky$fireworkAge = 0;
            return vector.add(var2, var4, var6);
        }
    }
}
