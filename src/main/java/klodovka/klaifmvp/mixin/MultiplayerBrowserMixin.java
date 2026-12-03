package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.lang.System.Logger.Level;
import klodovka.klaifmvp.screen.server.FeaturedServerEntry;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.server.LanServerDetection.LanServerList;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(JoinMultiplayerScreen.class)
public abstract class MultiplayerBrowserMixin extends Screen {

    @Shadow
    @Final
    private Screen lastScreen;

    @Shadow
    private LanServerList lanServerList;

    @Shadow
    protected ServerSelectionList serverSelectionList;

    @Shadow
    private Button editButton;

    @Shadow
    private Button deleteButton;

    @Unique
    private boolean daamky$initializationFailed;

    protected MultiplayerBrowserMixin(Component text) {
        super(text);
    }

    @Inject(method = "onSelectedChange", at = @At("TAIL"))
    private void daamky$protectFeaturedServers(CallbackInfo callback) {
        if (this.serverSelectionList.getSelected() instanceof FeaturedServerEntry) {
            this.editButton.active = false;
            this.deleteButton.active = false;
        }
    }

    @WrapMethod(method = "init")
    private void daamky$initializeServerBrowser(Operation<Void> operation) {
        this.daamky$initializationFailed = false;
        try {
            operation.call(new Object[0]);
        } catch (LinkageError failure) {
            this.daamky$initializationFailed = true;
            System.getLogger("Daamky/ServerBrowser")
                .log(Level.ERROR, "Server browser initialization failed; returning to the previous screen", failure);
            this.minecraft.setScreenAndShow(this.lastScreen);
        }
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void daamky$rejectIncompleteBrowser(CallbackInfo callback) {
        if (this.daamky$initializationFailed || this.lanServerList == null || this.serverSelectionList == null) {
            callback.cancel();
            this.minecraft.setScreenAndShow(this.lastScreen);
        }
    }

    @WrapWithCondition(method = "removed", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/multiplayer/ServerSelectionList;removed()V"))
    private boolean daamky$releaseInitializedList(ServerSelectionList serverSelectionList) {
        return serverSelectionList != null;
    }
}
