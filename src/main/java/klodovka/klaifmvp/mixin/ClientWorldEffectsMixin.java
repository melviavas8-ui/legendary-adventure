package klodovka.klaifmvp.mixin;

import java.util.function.BooleanSupplier;
import klodovka.klaifmvp.bot.BotManager;
import klodovka.klaifmvp.module.impl.visual.ParticlesModule;
import klodovka.klaifmvp.module.impl.visual.RemovalsModule;
import klodovka.klaifmvp.render.world.AmbienceRenderer;
import klodovka.klaifmvp.render.world.StormWeather;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public abstract class ClientWorldEffectsMixin {

    @Unique
    private static final ThreadLocal<SoundEvent> blade$sound = new ThreadLocal<>();

    @Inject(method = "pollLightUpdates", at = @At("HEAD"), cancellable = true)
    private void daamky$skipHiddenLightUpdates(CallbackInfo callback) {
        if (BotManager.INSTANCE.background()) {
            callback.cancel();
        }
    }

    @Inject(method = "setSectionRangeDirty", at = @At("HEAD"), cancellable = true)
    private void daamky$skipHiddenSectionRange(int var1, int var2, int var3, int var4, int var5, int var6, CallbackInfo callback) {
        if (!BotManager.INSTANCE.background()) {
            AmbienceRenderer.markHeightmapDirty(var1 << 4, var3 << 4, (var4 << 4) + 15, (var6 << 4) + 15);
        }
        if (BotManager.INSTANCE.background()) {
            callback.cancel();
        }
    }

    @Inject(method = "setBlocksDirty", at = @At("HEAD"), cancellable = true)
    private void daamky$skipHiddenRenderDirty(BlockPos pos, BlockState blockState, BlockState blockState2, CallbackInfo callback) {
        if (!BotManager.INSTANCE.background()) {
            AmbienceRenderer.markHeightmapDirty(pos.getX(), pos.getZ(), pos.getX(), pos.getZ());
        }
        if (BotManager.INSTANCE.background()) {
            callback.cancel();
        }
    }

    @Inject(method = "tickWeatherEffects", at = @At("HEAD"), cancellable = true)
    private void daamky$stormWeatherSounds(CallbackInfo callback) {
        if (StormWeather.visible()) {
            callback.cancel();
        }
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void daamky$tickAmbienceStorm(BooleanSupplier booleanSupplier, CallbackInfo callback) {
        StormWeather.tick((ClientLevel) (Object) (Object) this);
    }

    @Inject(method = "removeEntity", at = @At("HEAD"))
    private void blade$serverPearlImpact(int var1, RemovalReason removalReason, CallbackInfo callback) {
        if (removalReason == RemovalReason.DISCARDED || removalReason == RemovalReason.KILLED) {
            Entity entity = ((ClientLevel) (Object) (Object) this).getEntity(var1);
            if (entity instanceof Projectile) {
                ParticlesModule enabled = ParticlesModule.getEnabled();
                if (enabled != null) {
                    enabled.projectileImpact(var1, entity.position());
                }
            }
        }
    }

    @Inject(method = "playSeededSound(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/Holder;Lnet/minecraft/sounds/SoundSource;FFJ)V", at = @At("HEAD"), cancellable = true)
    private void blade$captureEntitySound(
        Entity entity, 
        Entity entity2, 
        Holder<SoundEvent> holder, 
        SoundSource soundSource, 
        float var5, 
        float var6, 
        long var7, 
        CallbackInfo callback) {
        float soundVolume = RemovalsModule.getSoundVolume((SoundEvent) holder.value());
        if (soundVolume <= 0.0F) {
            callback.cancel();
        } else {
            if (soundVolume < 1.0F) {
                blade$sound.set((SoundEvent) holder.value());
            }
        }
    }

    @ModifyVariable(method = "playSeededSound(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/Holder;Lnet/minecraft/sounds/SoundSource;FFJ)V", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private float blade$scaleEntityVol(float var1) {
        SoundEvent event = blade$sound.get();
        if (event != null) {
            blade$sound.remove();
            return var1 * RemovalsModule.getSoundVolume(event);
        } else {
            return var1;
        }
    }

    @Inject(method = "playSeededSound(Lnet/minecraft/world/entity/Entity;DDDLnet/minecraft/core/Holder;Lnet/minecraft/sounds/SoundSource;FFJ)V", at = @At("HEAD"), cancellable = true)
    private void blade$capturePosSound(
        Entity entity, 
        double var2, 
        double var4, 
        double var6, 
        Holder<SoundEvent> holder, 
        SoundSource soundSource, 
        float var10, 
        float var11, 
        long var12, 
        CallbackInfo callback) {
        float soundVolume = RemovalsModule.getSoundVolume((SoundEvent) holder.value());
        if (soundVolume <= 0.0F) {
            callback.cancel();
        } else {
            if (soundVolume < 1.0F) {
                blade$sound.set((SoundEvent) holder.value());
            }
        }
    }

    @ModifyVariable(method = "playSeededSound(Lnet/minecraft/world/entity/Entity;DDDLnet/minecraft/core/Holder;Lnet/minecraft/sounds/SoundSource;FFJ)V", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private float blade$scalePosVol(float var1) {
        SoundEvent event = blade$sound.get();
        if (event != null) {
            blade$sound.remove();
            return var1 * RemovalsModule.getSoundVolume(event);
        } else {
            return var1;
        }
    }

    @Inject(method = "playLocalSound(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V", at = @At("HEAD"), cancellable = true)
    private void blade$captureLocalEntity(
        Entity entity, 
        SoundEvent event, 
        SoundSource soundSource, 
        float var4, 
        float var5, 
        CallbackInfo callback) {
        float soundVolume = RemovalsModule.getSoundVolume(event);
        if (soundVolume <= 0.0F) {
            callback.cancel();
        } else {
            if (soundVolume < 1.0F) {
                blade$sound.set(event);
            }
        }
    }

    @ModifyVariable(method = "playLocalSound(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private float blade$scaleLocalEntityVol(float var1) {
        SoundEvent event = blade$sound.get();
        if (event != null) {
            blade$sound.remove();
            return var1 * RemovalsModule.getSoundVolume(event);
        } else {
            return var1;
        }
    }

    @Inject(method = "playPlayerSound", at = @At("HEAD"), cancellable = true)
    private void blade$capturePlayerSound(SoundEvent event, SoundSource soundSource, float var3, float var4, CallbackInfo callback) {
        float soundVolume = RemovalsModule.getSoundVolume(event);
        if (soundVolume <= 0.0F) {
            callback.cancel();
        } else {
            if (soundVolume < 1.0F) {
                blade$sound.set(event);
            }
        }
    }

    @ModifyVariable(method = "playPlayerSound", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private float blade$scalePlayerVol(float var1) {
        SoundEvent event = blade$sound.get();
        if (event != null) {
            blade$sound.remove();
            return var1 * RemovalsModule.getSoundVolume(event);
        } else {
            return var1;
        }
    }

    @Inject(method = "playLocalSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V", at = @At("HEAD"), cancellable = true)
    private void blade$captureLocalPos(
        double var1, 
        double var3, 
        double var5, 
        SoundEvent event, 
        SoundSource soundSource, 
        float var9, 
        float var10, 
        boolean var11, 
        CallbackInfo callback) {
        float soundVolume = RemovalsModule.getSoundVolume(event);
        if (soundVolume <= 0.0F) {
            callback.cancel();
        } else {
            if (soundVolume < 1.0F) {
                blade$sound.set(event);
            }
        }
    }

    @ModifyVariable(method = "playLocalSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private float blade$scaleLocalPosVol(float var1) {
        SoundEvent event = blade$sound.get();
        if (event != null) {
            blade$sound.remove();
            return var1 * RemovalsModule.getSoundVolume(event);
        } else {
            return var1;
        }
    }
}
