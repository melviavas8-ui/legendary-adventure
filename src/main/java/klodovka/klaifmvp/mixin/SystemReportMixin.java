package klodovka.klaifmvp.mixin;

import net.minecraft.SystemReport;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import oshi.software.os.OSProcess;

@Mixin(SystemReport.class)
public abstract class SystemReportMixin {

    @Inject(method = "putProcessDetails", at = @At("HEAD"), cancellable = true)
    private void daamky$skipUnavailableProcess(OSProcess oSProcess, CallbackInfo callback) {
        if (oSProcess == null) {
            callback.cancel();
        }
    }
}
