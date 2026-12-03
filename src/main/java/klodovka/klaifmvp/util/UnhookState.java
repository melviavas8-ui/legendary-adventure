package klodovka.klaifmvp.util;

import com.google.gson.JsonObject;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import klodovka.klaifmvp.command.CommandManager;
import klodovka.klaifmvp.discord.DiscordPresence;
import klodovka.klaifmvp.inventory.InventoryActionManager;
import klodovka.klaifmvp.irc.IrcClient;
import klodovka.klaifmvp.mixin.ChatRefreshInvoker;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.misc.UnhookClientModule;
import klodovka.klaifmvp.prank.BugPrankRenderer;
import klodovka.klaifmvp.prank.PrankController;
import klodovka.klaifmvp.prank.PrankOverlay;
import klodovka.klaifmvp.render.WindowIcon;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

public final class UnhookState {

    private static volatile Thread restoreThread;

    private static volatile boolean active;

    private static boolean changePackFolder;

    private static String returnText = "Вернуть";

    private static volatile JsonObject savedConfiguration;

    private static UnhookClientModule owner;

    private static boolean restartRpc;

    private static void refreshWindow() {
        Minecraft client = Minecraft.getInstance();
        if (client != null && client.getWindow() != null) {
            client.updateTitle();
            WindowIcon.ensureApplied();
        }
    }

    static Path folderToOpen(Path path, Path path2) {
        if (active && changePackFolder && path != null && path.getFileName() != null) {
            String var2 = path.getFileName().toString();
            if (!var2.equalsIgnoreCase("resourcepacks") && !var2.equalsIgnoreCase("shaderpacks")) {
                return path;
            } else {
                String var8 = var2.equalsIgnoreCase("resourcepacks") ? "resourcepacks" : "shaderpacks";
                for (Path path3 : new Path[] { path2.resolve(".minecraft"), path2.resolve(".tlegacy/game") }) {
                    Path path4 = path3.resolve(var8);
                    if (Files.isDirectory(path4)) {
                        return path4;
                    }
                }
                return path;
            }
        } else {
            return path;
        }
    }

    private UnhookState() {
    }

    public static boolean isTransitioning() {
        return active || restoreThread != null;
    }

    public static Path folderToOpen(Path path) {
        String var1 = System.getenv("APPDATA");
        return var1 != null && !var1.isBlank() ? folderToOpen(path, Path.of(var1)) : path;
    }

    // $VF: Removed empty exception range
    public static void restore() {
        if (active) {
            restoreThread = Thread.currentThread();
            try {
                ModuleManager.INSTANCE.restoreConfiguration(savedConfiguration);
            } finally {
                active = false;
                savedConfiguration = null;
                owner = null;
                restoreThread = null;
            }
            refreshChat(false);
            refreshWindow();
            IrcClient.INSTANCE.setSuspended(false);
            if (restartRpc) {
                DiscordPresence.INSTANCE.startAsync();
            }
            restartRpc = false;
            ModuleManager.INSTANCE.save();
        }
    }

    public static boolean isActive() {
        return active;
    }

    public static boolean tryRestore(String var0) {
        if (active && var0 != null && !var0.isBlank() && normalizeReturnText(var0).equalsIgnoreCase(returnText)) {
            owner.setEnabled(false);
            return true;
        } else {
            return false;
        }
    }

    public static boolean isClientMessage(Component text) {
        if (text == null) {
            return false;
        } else {
            String var1 = text.getString().stripLeading();
            return var1.startsWith("Daamky Client ⇨") || var1.startsWith("[Daamky]");
        }
    }

    public static void activate(UnhookClientModule owner2) {
        if (!active) {
            owner = owner2;
            returnText = normalizeReturnText(owner2.returnText.getValue());
            changePackFolder = owner2.changePackFolder.getValue();
            ModuleManager.INSTANCE.releaseHeldBinds();
            savedConfiguration = ModuleManager.INSTANCE.snapshotConfiguration();
            active = true;
            try {
                for (Module module : ModuleManager.INSTANCE.getFeatures()) {
                    if (module != owner2 && module.isEnabled()) {
                        module.setEnabled(false);
                    }
                }
                Minecraft client = Minecraft.getInstance();
                ClickGuiManager.close(client);
                if (client.gui != null && 
                    client.gui.screen() != null && 
                    client.gui.screen()
                    .getClass()
                    .getName()
                    .startsWith("klodovka.klaifmvp.")) {
                    client.setScreenAndShow(client.player == null ? new TitleScreen() : null);
                }
                InventoryActionManager.abort();
                IrcClient.INSTANCE.setSuspended(true);
                PrankController.INSTANCE.suspend();
                BugPrankRenderer.INSTANCE.clear();
                PrankOverlay.INSTANCE.clear();
                restartRpc = DiscordPresence.INSTANCE.isRunning();
                DiscordPresence.INSTANCE.stop();
                refreshChat(true);
                refreshWindow();
            } catch (Error | RuntimeException failure) {
                restore();
                throw failure;
            }
        }
    }

    public static JsonObject savedConfiguration() {
        return savedConfiguration;
    }

    private static void refreshChat(boolean var0) {
        Minecraft client = Minecraft.getInstance();
        if (client != null && client.gui != null && client.gui.hud != null) {
            ChatComponent chat = client.gui.hud.getChat();
            if (chat instanceof ChatRefreshInvoker chatRefreshInvoker) {
                chatRefreshInvoker.daamky$refreshUnhookChat(var0);
            }
            if (var0) {
                String prefix = CommandManager.INSTANCE.getPrefix();
                chat.getRecentChat().removeIf(var1x -> var1x.startsWith(prefix) || normalizeReturnText(var1x).equalsIgnoreCase(returnText));
                chat.discardDraft();
            }
        }
    }

    public static boolean allowsFeatureEnable() {
        return !active || restoreThread == Thread.currentThread();
    }

    // $VF: Removed empty exception range
    public static URI folderUriToOpen(URI uRI) {
        if (active && uRI != null && "file".equalsIgnoreCase(uRI.getScheme())) {
            try {
                Path path = Path.of(uRI);
                Path path2 = folderToOpen(path);
                return path2.equals(path) ? uRI : path2.toUri();
            } catch (IllegalArgumentException failure) {
                return uRI;
            }
        } else {
            return uRI;
        }
    }

    static String normalizeReturnText(String var0) {
        return var0 != null && !var0.isBlank() ? var0.strip().replaceAll("\\s+", " ") : "Вернуть";
    }
}
