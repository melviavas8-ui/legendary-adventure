package klodovka.klaifmvp.discord;

import com.sun.jna.Library;

public interface DiscordRpcLibrary extends Library {

    void Discord_Shutdown();

    void Discord_ClearPresence();

    void Discord_UpdatePresence(DiscordRichPresence discordRichPresence);

    void Discord_Initialize(String var1, DiscordEventHandlers discordEventHandlers, boolean var3, String var4);

    void Discord_RunCallbacks();
}
