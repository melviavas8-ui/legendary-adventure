package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.module.impl.visual.ParticlesModule;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ThrownEnderpearl.class)
public abstract class ThrownEnderpearlMixin {

    @Unique
    private boolean blade$burstEmitted;

    @Inject(method = "onHit", at = @At("HEAD"))
    private void blade$pearlBurst(HitResult hitResult, CallbackInfo callback) {
        ThrownEnderpearl thrownEnderpearl = (ThrownEnderpearl) (Object) (Object) this;
        Minecraft client = Minecraft.getInstance();
        if (thrownEnderpearl.level() == client.level && !this.blade$burstEmitted) {
            this.blade$burstEmitted = true;
            ParticlesModule enabled = ParticlesModule.getEnabled();
            if (enabled != null) {
                enabled.pearlImpact(thrownEnderpearl.getId(), hitResult.getLocation());
            }
        }
    }
}
