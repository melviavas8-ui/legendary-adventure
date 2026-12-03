package klodovka.klaifmvp.diagnostic;

import com.mojang.blaze3d.systems.RenderSystem;
import java.io.File;
import java.util.stream.Collectors;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleManager;
import net.minecraft.CrashReport;
import net.minecraft.ReportType;
import net.minecraft.client.Minecraft;

public final class ClientCrashSnapshot {

    private static long nextSnapshot;

    public static void capture(Minecraft client) {
        CrashDiagnostics.gameThread(Thread.currentThread());
        long var1 = System.nanoTime();
        if (var1 >= nextSnapshot) {
            nextSnapshot = var1 + 5000000000L;
            try {
                String var3 = ModuleManager.INSTANCE.getFeatures()
                    .stream()
                    .filter(Module::isEnabled)
                    .map(Module::getName)
                    .sorted()
                    .collect(Collectors.joining(", "));
                String var4 = client.getResourceManager()
                    .listPacks()
                    .map(packResources -> packResources.packId())
                    .collect(Collectors.joining(", "));
                CrashDiagnostics.clientState("Daamky: 26.3\nActive modules: " + var3 + "\nScreen: " + (client.gui.screen() == null ? "none" : client.gui.screen()
                    .getClass()
                    .getName()) + "\nWorld: " + (client.level == null ? "none" : client.level.dimension()) + "\nResource packs: " + var4 + "\nGPU: " + (RenderSystem.tryGetDevice() == null ? "not initialized" : RenderSystem.tryGetDevice()
                    .getDeviceInfo()));
            } catch (Throwable failure) {
            }
        }
    }

    public static void crash(File file, CrashReport crashReport) {
        try {
            CrashDiagnostics.install(file.toPath());
            String var2;
            try {
                var2 = crashReport.getFriendlyReport(ReportType.CRASH);
            } catch (Throwable failure) {
                var2 = "Minecraft could not format its report: " + failure;
            }
            CrashDiagnostics.recordFatal(crashReport.getException(), "Minecraft: " + crashReport.getTitle(), var2);
        } catch (Throwable failure2) {
        }
    }

    private ClientCrashSnapshot() {
    }
}
