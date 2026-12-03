package klodovka.klaifmvp.server;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

public enum ServerProfile {

    GENERIC, FUNTIME, HOLYWORLD, REALLYWORLD;

    // $VF: synthetic field
    public static ServerProfile detect(Minecraft client) {
        ServerData currentServer = client.getCurrentServer();
        return currentServer == null ? GENERIC : detect(currentServer.name, currentServer.ip);
    }

    public static ServerProfile detect(String var0, String var1) {
        String var2 = ((var0 == null ? "" : var0) + " " + (var1 == null ? "" : var1)).toLowerCase(Locale.ROOT);
        if (var2.contains("funtime")) {
            return FUNTIME;
        } else if (var2.contains("holyworld") || var2.contains("holy-world")) {
            return HOLYWORLD;
        } else {
            return !var2.contains("reallyworld") && !var2.contains("spookytime") ? GENERIC : REALLYWORLD;
        }
    }
}
