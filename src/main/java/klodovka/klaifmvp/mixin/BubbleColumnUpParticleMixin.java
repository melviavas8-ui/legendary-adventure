package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.lang.ref.WeakReference;
import klodovka.klaifmvp.optimization.OptimizationOptions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.BubbleColumnUpParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BubbleColumnUpParticle.class)
public class BubbleColumnUpParticleMixin {

    @Unique
    private static final Long2ObjectOpenHashMap<FluidState> daamky$optimization$fluids = new Long2ObjectOpenHashMap();

    @Unique
    private static long daamky$optimization$tick = Long.MIN_VALUE;

    @Unique
    private static WeakReference<ClientLevel> daamky$optimization$level = new WeakReference<>(null);

    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getFluidState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/material/FluidState;"))
    private FluidState daamky$optimization$cachedFluid(ClientLevel level, BlockPos pos, Operation<FluidState> operation) {
        if (!OptimizationOptions.microOpts()) {
            return (FluidState) operation.call(new Object[] { level, pos });
        } else {
            long daamky$optimization$tick2 = level.getGameTime();
            if (daamky$optimization$tick2 != daamky$optimization$tick || daamky$optimization$level.get() != level) {
                daamky$optimization$fluids.clear();
                daamky$optimization$tick = daamky$optimization$tick2;
                if (daamky$optimization$level.get() != level) {
                    daamky$optimization$level = new WeakReference<>(level);
                }
            }
            long var6 = pos.asLong();
            FluidState fluidState = (FluidState) daamky$optimization$fluids.get(var6);
            if (fluidState == null) {
                fluidState = (FluidState) operation.call(new Object[] { level, pos });
                daamky$optimization$fluids.put(var6, fluidState);
            }
            return fluidState;
        }
    }
}
