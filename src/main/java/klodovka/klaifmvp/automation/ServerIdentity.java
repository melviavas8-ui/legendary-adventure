package klodovka.klaifmvp.automation;

import java.util.Locale;
import klodovka.klaifmvp.mixin.PlayerTabHeaderAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;

public final class ServerIdentity {

    public static String tabHeader(Minecraft client) {
        if (client != null && client.gui != null && client.gui.hud.getTabList() != null) {
            Component header = ((PlayerTabHeaderAccessor) client.gui.hud.getTabList()).getHeader();
            return header == null ? "" : ServerAmounts.normalize(header.getString());
        } else {
            return "";
        }
    }

    private ServerIdentity() {
    }

    public static String serverHost(Minecraft client) {
        ServerData serverData = client == null ? null : client.getCurrentServer();
        if (serverData != null && serverData.ip != null) {
            String var2 = serverData.ip.trim().toLowerCase(Locale.ROOT);
            if (var2.startsWith("[")) {
                int var4 = var2.indexOf(93);
                return var4 > 0 ? var2.substring(1, var4) : var2;
            } else {
                int var3 = var2.indexOf(58);
                return var3 < 0 ? var2 : var2.substring(0, var3);
            }
        } else {
            return "";
        }
    }
}
