package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import klodovka.klaifmvp.module.impl.misc.OptimizationModule;
import klodovka.klaifmvp.module.impl.visual.RemovalsModule;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleEngine.class)
public abstract class ParticleEngineMixin {

    @Inject(method = "createParticle", at = @At("HEAD"), cancellable = true)
    private void onCreateParticle(
        ParticleOptions particleOptions, 
        double var2, 
        double var4, 
        double var6, 
        double var8, 
        double var10, 
        double var12, 
        CallbackInfoReturnable<Particle> callback) {
        if (particleOptions.getType() != ParticleTypes.FIREWORK && 
            (RemovalsModule.shouldRemoveParticle(particleOptions) || 
            OptimizationModule.shouldRemoveParticle(particleOptions))) {
            callback.setReturnValue(null);
        }
    }

    @WrapWithCondition(method = "createParticle", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/ParticleEngine;add(Lnet/minecraft/client/particle/Particle;)V"))
    private boolean daamky$addVisibleParticle(ParticleEngine particleEngine, Particle particle, @Local(argsOnly = true) ParticleOptions particleOptions) {
        return !RemovalsModule.shouldRemoveParticle(particleOptions) && !OptimizationModule.shouldRemoveParticle(particleOptions);
    }
}
