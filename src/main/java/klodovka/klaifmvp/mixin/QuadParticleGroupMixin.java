package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import klodovka.klaifmvp.optimization.ParallelParticles;
import klodovka.klaifmvp.optimization.ParticleTickBudget;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.QuadParticleGroup;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.ParticleGroupRenderState;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(QuadParticleGroup.class)
public abstract class QuadParticleGroupMixin extends ParticleGroup<SingleQuadParticle> {

    @Shadow
    @Final
    QuadParticleRenderState particleTypeRenderState;

    private QuadParticleGroupMixin(ParticleEngine particleEngine) {
        super(particleEngine);
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void daamky$optimization$parallel(Frustum frustum, Camera camera, float var3, CallbackInfoReturnable<ParticleGroupRenderState> callback) {
        if (ParallelParticles.extract(this.particles, this.particleTypeRenderState, frustum, camera, var3)) {
            callback.setReturnValue(this.particleTypeRenderState);
        }
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/culling/Frustum;pointInFrustum(DDD)Z"))
    private boolean daamky$optimization$lod(
        Frustum frustum, 
        double var2, 
        double var4, 
        double var6, 
        Operation<Boolean> operation, 
        Frustum frustum2, 
        Camera camera, 
        float var11, 
        @Local SingleQuadParticle singleQuadParticle) {
        return (Boolean) operation.call(new Object[] { frustum, var2, var4, var6 }) && 
            ParticleTickBudget.keep(
            singleQuadParticle, 
            var2, 
            var4, 
            var6, 
            camera.position());
    }
}
