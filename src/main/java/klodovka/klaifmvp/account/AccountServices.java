package klodovka.klaifmvp.account;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.minecraft.UserApiService.UserProperties;
import com.mojang.authlib.services.FriendsService;
import com.mojang.authlib.services.MinecraftServicesDiscoveryService;
import com.mojang.authlib.services.ProfileResult;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.BooleanSupplier;
import klodovka.klaifmvp.account.auth.MicrosoftAuthConfig;
import klodovka.klaifmvp.mixin.MinecraftAccountAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.social.PlayerSocialManager;
import net.minecraft.client.gui.screens.social.RemoteFriendListUpdateHandler;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.client.multiplayer.chat.report.ReportEnvironment;
import net.minecraft.client.multiplayer.chat.report.ReportingContext;
import net.minecraft.client.telemetry.ClientTelemetryManager;
import net.minecraft.server.Services;

public final class AccountServices {

    public static CompletableFuture<Void> apply(String var0, UUID uUID, String var2, boolean var3, BooleanSupplier booleanSupplier) {
        Minecraft client = Minecraft.getInstance();
        return client.level == null && 
            client.player == null && 
            client.getConnection() == null && 
            client.getSingleplayerServer() == null ? CompletableFuture.<Prepared>supplyAsync(() -> {
            if (booleanSupplier.getAsBoolean()) {
                throw new CancellationException();
            } else {
                MinecraftServicesDiscoveryService minecraftServicesDiscoveryService = var3 ? MinecraftServicesDiscoveryService.create(client.getProxy()) : MinecraftServicesDiscoveryService.createOffline(client.getProxy());
                Services services = Services.create(minecraftServicesDiscoveryService, client.gameDirectory);
                UserApiService userApiService = var3 ? minecraftServicesDiscoveryService.createUserApiService(var2) : UserApiService.OFFLINE;
                ProfileResult profileResult = var3 ? services.sessionService()
                    .fetchProfile(uUID, true) : new ProfileResult(new GameProfile(uUID, var0));
                UserProperties userProperties;
                try {
                    userProperties = userApiService.fetchProperties();
                } catch (Exception failure) {
                    throw new CompletionException(failure);
                }
                return new Prepared(services, userApiService, profileResult, userProperties, minecraftServicesDiscoveryService);
            }
        }, MicrosoftAuthConfig.executor()).thenCompose(prepared -> {
            CompletableFuture completableFuture = new CompletableFuture();
            client.execute(() -> {
                try {
                    if (booleanSupplier.getAsBoolean()) {
                        throw new CancellationException();
                    }
                    if (client.level != null || client.player != null) {
                        throw new IllegalStateException("Выйдите из мира перед сменой аккаунта.");
                    }
                    User user = new User(var0, uUID, var2, Optional.empty(), Optional.empty());
                    FriendsService friendsService = prepared.discovery.createFriendsService(var3 ? var2 : "0");
                    RemoteFriendListUpdateHandler remoteFriendListUpdateHandler = new RemoteFriendListUpdateHandler(friendsService, client);
                    PlayerSocialManager playerSocialManager = new PlayerSocialManager(client, prepared.api, friendsService, remoteFriendListUpdateHandler);
                    ProfileKeyPairManager profileKeyPairManager = ProfileKeyPairManager.create(prepared.api, user, client.gameDirectory.toPath());
                    ReportingContext reportingContext = ReportingContext.create(ReportEnvironment.local(), prepared.api);
                    ClientTelemetryManager clientTelemetryManager = new ClientTelemetryManager(client, prepared.api, user);
                    MinecraftAccountAccessor minecraftAccountAccessor = (MinecraftAccountAccessor) client;
                    minecraftAccountAccessor.getRemoteFriendListUpdateHandler().close();
                    client.getTelemetryManager().close();
                    minecraftAccountAccessor.setServices(prepared.services);
                    minecraftAccountAccessor.setUser(user);
                    minecraftAccountAccessor.setProfileFuture(CompletableFuture.completedFuture(prepared.profile));
                    minecraftAccountAccessor.setUserApiService(prepared.api);
                    minecraftAccountAccessor.setUserPropertiesFuture(CompletableFuture.completedFuture(prepared.properties));
                    minecraftAccountAccessor.setRemoteFriendListUpdateHandler(remoteFriendListUpdateHandler);
                    minecraftAccountAccessor.setPlayerSocialManager(playerSocialManager);
                    minecraftAccountAccessor.setProfileKeyPairManager(profileKeyPairManager);
                    minecraftAccountAccessor.setReportingContext(reportingContext);
                    minecraftAccountAccessor.setTelemetryManager(clientTelemetryManager);
                    if (playerSocialManager.isFriendListEnabled()) {
                        remoteFriendListUpdateHandler.start();
                    }
                    client.updateTitle();
                    completableFuture.complete(null);
                } catch (Exception failure2) {
                    completableFuture.completeExceptionally(failure2);
                }
            });
            return completableFuture;
        }) : CompletableFuture.failedFuture(new IllegalStateException("Выйдите из мира перед сменой аккаунта."));
    }

    private AccountServices() {
    }

    record Prepared(Services services, UserApiService api, ProfileResult profile, UserProperties properties, MinecraftServicesDiscoveryService discovery) {
    }
}
