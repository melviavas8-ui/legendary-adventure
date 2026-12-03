package klodovka.klaifmvp.mixin;

import java.util.Collection;
import java.util.List;
import klodovka.klaifmvp.screen.server.FeaturedServerEntry;
import klodovka.klaifmvp.screen.server.ServerGroupHeader;
import klodovka.klaifmvp.screen.server.ServerRedirects;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList.Entry;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerData.Type;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ServerSelectionList.class)
public abstract class ServerSelectionListMixin {

    @Shadow
    @Final
    private JoinMultiplayerScreen screen;

    @ModifyArg(method = "refreshEntries", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/multiplayer/ServerSelectionList;replaceEntries(Ljava/util/Collection;)V"), index = 0)
    private Collection<Entry> daamky$addSections(Collection<Entry> entries) {
        ServerSelectionList serverSelectionList = (ServerSelectionList) (Object) (Object) this;
        ((List) entries).addAll(0, List.of(
            new FeaturedServerEntry(serverSelectionList, this.screen, new ServerData("Дуэли", "mc.skytime.su", Type.OTHER)), 
            new FeaturedServerEntry(serverSelectionList, this.screen, new ServerData("Спуки", "spookytime.net", Type.OTHER)), 
            new ServerGroupHeader("Твои сервера:")));
        return entries;
    }
}
