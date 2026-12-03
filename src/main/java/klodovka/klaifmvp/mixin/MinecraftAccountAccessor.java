package klodovka.klaifmvp.mixin;

import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.minecraft.UserApiService.UserProperties;
import com.mojang.authlib.services.ProfileResult;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.social.PlayerSocialManager;
import net.minecraft.client.gui.screens.social.RemoteFriendListUpdateHandler;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.client.multiplayer.chat.report.ReportingContext;
import net.minecraft.client.telemetry.ClientTelemetryManager;
import net.minecraft.server.Services;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Minecraft.class)
public interface MinecraftAccountAccessor {

    @Accessor("services")
    @Mutable
    void setServices(Services services);

    @Accessor("userApiService")
    @Mutable
    void setUserApiService(UserApiService userApiService);

    @Accessor("userPropertiesFuture")
    @Mutable
    void setUserPropertiesFuture(CompletableFuture<UserProperties> completableFuture);

    @Accessor("playerSocialManager")
    @Mutable
    void setPlayerSocialManager(PlayerSocialManager playerSocialManager);

    @Accessor("remoteFriendListUpdateHandler")
    RemoteFriendListUpdateHandler getRemoteFriendListUpdateHandler();

    @Accessor("remoteFriendListUpdateHandler")
    @Mutable
    void setRemoteFriendListUpdateHandler(RemoteFriendListUpdateHandler remoteFriendListUpdateHandler);

    @Accessor("profileKeyPairManager")
    @Mutable
    void setProfileKeyPairManager(ProfileKeyPairManager profileKeyPairManager);

    @Accessor("telemetryManager")
    @Mutable
    void setTelemetryManager(ClientTelemetryManager clientTelemetryManager);

    @Accessor("reportingContext")
    void setReportingContext(ReportingContext reportingContext);

    @Accessor("rightClickDelay")
    void setRightClickDelay(int var1);

    @Accessor("user")
    @Mutable
    void setUser(User user);

    @Accessor("profileFuture")
    @Mutable
    void setProfileFuture(CompletableFuture<ProfileResult> completableFuture);
}
