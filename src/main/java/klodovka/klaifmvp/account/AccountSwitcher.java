package klodovka.klaifmvp.account;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.services.ProfileResult;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import klodovka.klaifmvp.config.MenuConfig;
import klodovka.klaifmvp.mixin.MinecraftAccountAccessor;
import klodovka.klaifmvp.mixin.MinecraftServerAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.server.IntegratedServer;

public final class AccountSwitcher {

    private static boolean startupApplied;

    public static final String DEFAULT_NAME = "Daamky" + ThreadLocalRandom.current().nextInt(1, 1001);

    public static void applyStartupAccount() {
        if (!startupApplied) {
            startupApplied = true;
            if (!MenuConfig.getString("selectedAccountType", "offline").equals("microsoft")) {
                String string = MenuConfig.getString("selectedAccount", "");
                if (string.isEmpty() || !string.matches("^[a-zA-Z0-9_]{3,16}$")) {
                    string = DEFAULT_NAME;
                }
                switchTo(string);
            }
        }
    }

    public static void switchTo(String var0) {
        Minecraft client = Minecraft.getInstance();
        UUID uUID = UUID.nameUUIDFromBytes(("OfflinePlayer:" + var0).getBytes(StandardCharsets.UTF_8));
        User user = new User(var0, uUID, "0", Optional.empty(), Optional.empty());
        MinecraftAccountAccessor minecraftAccountAccessor = (MinecraftAccountAccessor) client;
        minecraftAccountAccessor.setUser(user);
        minecraftAccountAccessor.setProfileFuture(CompletableFuture.completedFuture(new ProfileResult(new GameProfile(uUID, var0))));
        client.updateTitle();
    }

    private AccountSwitcher() {
    }

    public static void relogin(String var0) {
        Minecraft client = Minecraft.getInstance();
        ServerData currentServer = client.getCurrentServer();
        String var3 = null;
        IntegratedServer singleplayerServer = client.getSingleplayerServer();
        if (client.isLocalServer() && singleplayerServer != null) {
            var3 = ((MinecraftServerAccessor) singleplayerServer).getStorageSource().getLevelId();
        }
        switchTo(var0);
        if (client.level != null) {
            client.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE);
            if (var3 != null) {
                client.createWorldOpenFlows().openWorld(var3, () -> client.setScreenAndShow(new TitleScreen()));
            } else if (currentServer != null && !currentServer.isLan() && !currentServer.isRealm()) {
                ConnectScreen.startConnecting(
                    new TitleScreen(), 
                    client, 
                    ServerAddress.parseString(currentServer.ip), 
                    currentServer, 
                    false, 
                    null);
            }
        }
    }
}
