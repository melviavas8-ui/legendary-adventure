package klodovka.klaifmvp.api;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;

public interface MinecraftAccess {

    Minecraft mc = Minecraft.getInstance();

    default boolean inGame() {
        return this.player() != null && this.level() != null;
    }

    default MultiPlayerGameMode gameMode() {
        return mc.gameMode;
    }

    default LocalPlayer player() {
        return mc.player;
    }

    default ClientLevel level() {
        return mc.level;
    }

    default Minecraft client() {
        return mc;
    }

    default Screen screen() {
        return mc.gui.screen();
    }
}
