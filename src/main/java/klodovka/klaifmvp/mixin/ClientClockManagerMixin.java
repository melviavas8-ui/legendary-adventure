package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.module.impl.visual.AmbienceModule;
import net.minecraft.client.ClientClockManager;
import net.minecraft.client.ClientClockManager.ClientClockInstance;
import net.minecraft.core.Holder;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientClockManager.class)
public abstract class ClientClockManagerMixin {

    private static ClientClockInstance cachedOriginal;

    private static long cachedForcedTicks;

    private static AmbienceClockInstance cachedAmbienceClock;

    @Inject(method = "getInstance(Lnet/minecraft/core/Holder;)Lnet/minecraft/client/ClientClockManager$ClientClockInstance;", at = @At("RETURN"), cancellable = true)
    private void onGetInstance(Holder<WorldClock> holder, CallbackInfoReturnable<ClientClockInstance> callback) {
        if (holder.is(WorldClocks.OVERWORLD)) {
            AmbienceModule enabled = AmbienceModule.getEnabled();
            if (enabled != null && enabled.changeTime.getValue()) {
                ClientClockInstance cachedOriginal2 = (ClientClockInstance) callback.getReturnValue();
                if (cachedOriginal2 != null) {
                    long cachedForcedTicks2 = enabled.time.getValue().longValue();
                    if (cachedAmbienceClock == null || cachedOriginal != cachedOriginal2 || cachedForcedTicks != cachedForcedTicks2) {
                        cachedOriginal = cachedOriginal2;
                        cachedForcedTicks = cachedForcedTicks2;
                        cachedAmbienceClock = new AmbienceClockInstance(cachedOriginal2, cachedForcedTicks2);
                    }
                    callback.setReturnValue(cachedAmbienceClock);
                }
            }
        }
    }

    private static final class AmbienceClockInstance extends ClientClockInstance {

        private final ClientClockInstance delegate;

        private final long forcedTicks;

        private AmbienceClockInstance(ClientClockInstance delegate, long forcedTicks) {
            this.delegate = delegate;
            this.forcedTicks = forcedTicks;
        }

        @Override
        public long totalTicks() {
            return this.forcedTicks;
        }

        @Override
        public float partialTick() {
            return this.delegate.partialTick();
        }

        @Override
        public float rate() {
            return this.delegate.rate();
        }

        @Override
        public boolean isPaused() {
            return this.delegate.isPaused();
        }
    }
}
