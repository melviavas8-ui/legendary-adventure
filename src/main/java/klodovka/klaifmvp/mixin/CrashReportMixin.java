package klodovka.klaifmvp.mixin;

import java.nio.file.Path;
import java.util.List;
import klodovka.klaifmvp.diagnostic.CrashDiagnostics;
import net.minecraft.CrashReport;
import net.minecraft.ReportType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CrashReport.class)
public abstract class CrashReportMixin {

    @Inject(method = "saveToFile(Ljava/nio/file/Path;Lnet/minecraft/ReportType;Ljava/util/List;)Z", at = @At("HEAD"))
    private void daamky$copyReport(Path path, ReportType reportType, List<String> list, CallbackInfoReturnable<Boolean> callback) {
        if (reportType == ReportType.CRASH) {
            CrashReport crashReport = (CrashReport) (Object) (Object) (Object) this;
            try {
                CrashDiagnostics.recordError(crashReport.getException(), "Minecraft saved report: " + crashReport.getTitle());
            } catch (Throwable failure) {
            }
        }
    }
}
