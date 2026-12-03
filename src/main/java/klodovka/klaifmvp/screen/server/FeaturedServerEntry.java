package klodovka.klaifmvp.screen.server;

import java.util.Locale;
import java.util.Objects;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList.OnlineServerEntry;
import net.minecraft.client.multiplayer.ServerData;

public final class FeaturedServerEntry extends OnlineServerEntry {
    @Override
    public void extractContent(GuiGraphicsExtractor guiGraphicsExtractor, int var2, int var3, boolean var4, float var5) {
        int var6 = this.getX() + 2;
        int var7 = this.getY() + 2;
        int var8 = this.getX() + this.getWidth() - 2;
        int var9 = this.getY() + this.getHeight() - 2;
        String var10 = this.getServerData().ip.toLowerCase(Locale.ROOT);
        boolean var11 = var10.equals("mc.holyworld.ru");
        boolean var12 = var10.equals("phb.bravohvh.fun");
        boolean var13 = var10.equals("mc.reallyworld.me") || var10.equals("mc.reallyworld.ru");
        guiGraphicsExtractor.fillGradient(
            var6,
            var7,
            var8,
            var9,
            var12 ? -15073280 : -1,
            var12 ? -16250872 : (var11 ? -13388315 : (var13 ? -30208 : -2088928))
        );
        super.extractContent(guiGraphicsExtractor, var2, var3, var4, var5);
    }

    public FeaturedServerEntry(ServerSelectionList serverSelectionList, JoinMultiplayerScreen joinMultiplayerScreen, ServerData serverData) {
        Objects.requireNonNull(serverSelectionList);
        serverSelectionList.super(joinMultiplayerScreen, serverData);
    }
}
