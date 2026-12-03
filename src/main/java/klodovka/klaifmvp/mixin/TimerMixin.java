package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.combat.CriticalsModule;
import klodovka.klaifmvp.module.impl.movement.GrimGlideModule;
import net.minecraft.client.DeltaTracker.Timer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Timer.class)
public abstract class TimerMixin {

    @ModifyExpressionValue(method = "advanceGameTime(J)I", at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/floats/FloatUnaryOperator;apply(F)F"))
    private float daamky$grimGlideTimerTarget(float var1) {
        GrimGlideModule enabled = GrimGlideModule.getEnabled();
        float var3 = enabled != null ? enabled.timerMultiplier() : 1.0F;
        float var4 = CriticalsModule.active() ? ModuleManager.INSTANCE.getEnabled(CriticalsModule.class).timerSpeedOverride() : Float.NaN;
        if (Float.isFinite(var4) && var4 > 0.0F) {
            var3 = var4;
        }
        return Float.isFinite(var3) && !(var3 <= 0.0F) && !(Math.abs(var3 - 1.0F) < 1.0E-6F) ? var1 / var3 : var1;
    }
}
