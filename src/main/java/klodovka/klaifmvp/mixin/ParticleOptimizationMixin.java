package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.optimization.OptimizationOptions;
import klodovka.klaifmvp.render.CameraPosition;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.BaseAshSmokeParticle;
import net.minecraft.client.particle.BubbleColumnUpParticle;
import net.minecraft.client.particle.CampfireSmokeParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Particle.class)
public class ParticleOptimizationMixin {

    @Shadow
    @Final
    protected ClientLevel level;

    @Shadow
    protected boolean hasPhysics;

    @Shadow
    protected double x;

    @Shadow
    protected double y;

    @Shadow
    protected double z;

    @Unique
    private boolean daamky$optimization$physicsBefore;

    @Unique
    private long daamky$optimization$lightTick = Long.MIN_VALUE;

    @Unique
    private int daamky$optimization$light;

    @Inject(method = "getLightCoords", at = @At("HEAD"), cancellable = true)
    private void daamky$optimization$cachedLight(float var1, CallbackInfoReturnable<Integer> callback) {
        if (OptimizationOptions.particleLight() && this.daamky$optimization$lightTick == this.level.getGameTime()) {
            callback.setReturnValue(this.daamky$optimization$light);
        }
    }

    @Inject(method = "getLightCoords", at = @At("RETURN"))
    private void daamky$optimization$storeLight(float var1, CallbackInfoReturnable<Integer> callback) {
        if (OptimizationOptions.particleLight()) {
            this.daamky$optimization$light = callback.getReturnValueI();
            this.daamky$optimization$lightTick = this.level.getGameTime();
        }
    }

    @Inject(method = "move", at = @At("HEAD"))
    private void daamky$optimization$cheapPhysics(double var1, double var3, double var5, CallbackInfo callback) {
        this.daamky$optimization$physicsBefore = this.hasPhysics;
        if (this.hasPhysics && OptimizationOptions.particlePhysics() && this.daamky$optimization$skipCollision()) {
            this.hasPhysics = false;
        }
    }

    @Inject(method = "move", at = @At("RETURN"))
    private void daamky$optimization$restorePhysics(double var1, double var3, double var5, CallbackInfo callback) {
        this.hasPhysics = this.daamky$optimization$physicsBefore;
    }

    @Unique
    private boolean daamky$optimization$skipCollision() {
        if (!(((Object) this) instanceof BaseAshSmokeParticle) && 
            !(((Object) this) instanceof CampfireSmokeParticle) && 
            !(((Object) this) instanceof BubbleColumnUpParticle)) {
            Vec3 vector = CameraPosition.get();
            double var3 = this.x - vector.x;
            double var5 = this.y - vector.y;
            double var7 = this.z - vector.z;
            return var3 * var3 + var5 * var5 + var7 * var7 > 256.0;
        } else {
            return true;
        }
    }
}
