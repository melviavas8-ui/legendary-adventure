package klodovka.klaifmvp.bootstrap;

import java.util.stream.Collectors;
import klodovka.klaifmvp.diagnostic.CrashDiagnostics;
import klodovka.klaifmvp.diagnostic.CrashLogAppender;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

public final class DaamkyPreLaunch implements PreLaunchEntrypoint {

    public void onPreLaunch() {
        CrashDiagnostics.install(FabricLoader.getInstance().getGameDir());
        CrashDiagnostics.platform("Fabric mods: " + FabricLoader.getInstance()
            .getAllMods()
            .stream()
            .map(modContainer -> modContainer.getMetadata()
            .getId() + " " + modContainer.getMetadata()
            .getVersion()
            .getFriendlyString())
            .sorted()
            .collect(Collectors.joining(", ")));
        try {
            CrashLogAppender.install();
        } catch (Throwable failure) {
            CrashDiagnostics.recordError(failure, "Installing crash log observer");
        }
    }
}
