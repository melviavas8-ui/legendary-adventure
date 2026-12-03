package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList.OnlineServerEntry;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(OnlineServerEntry.class)
public abstract class OnlineServerEntryMixin {

    @Shadow
    @Final
    private JoinMultiplayerScreen screen;

    @Shadow
    @Final
    private ServerData serverData;

    @WrapOperation(method = { "extractContent", "keyPressed", "mouseClicked" }, at = @At(value = "INVOKE", target = "Ljava/util/List;indexOf(Ljava/lang/Object;)I"))
    private int daamky$savedServerIndex(List<?> list, Object var2, Operation<Integer> operation) {
        for (int index = 0; index < this.screen.getServers().size(); index++) {
            if (this.screen.getServers().get(index) == this.serverData) {
                return index;
            }
        }
        return -1;
    }

    @Inject(method = "swap", at = @At("HEAD"), cancellable = true)
    private void daamky$swapSavedServers(int var1, int var2, CallbackInfo callback) {
        callback.cancel();
        ServerList servers = this.screen.getServers();
        if (var1 >= 0 && var2 >= 0 && var1 < servers.size() && var2 < servers.size()) {
            servers.swap(var1, var2);
            this.daamky$getList().updateOnlineServers(servers);
        }
    }

    @Unique
    private ServerSelectionList daamky$getList() {
        return ((MultiplayerServerListAccessor) this.screen).daamky$getServerSelectionList();
    }
}
