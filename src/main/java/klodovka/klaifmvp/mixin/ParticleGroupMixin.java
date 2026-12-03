package klodovka.klaifmvp.mixin;

import java.util.Queue;
import klodovka.klaifmvp.optimization.OptimizationOptions;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleGroup;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleGroup.class)
public abstract class ParticleGroupMixin<P extends Particle> {

    @Shadow
    @Final
    protected Queue<P> particles;

    @Inject(method = "add", at = @At("HEAD"), cancellable = true)
    private void daamky$optimization$cap(Particle particle, CallbackInfoReturnable<Boolean> callback) {
        int var3 = OptimizationOptions.particleCap();
        if (var3 > 0 && this.particles.size() >= var3) {
            callback.setReturnValue(false);
        }
    }
}
