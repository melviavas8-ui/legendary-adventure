package klodovka.klaifmvp.input;

import com.mojang.blaze3d.platform.InputConstants;
import klodovka.klaifmvp.minigame.chicken.ChickenGunScreen;
import net.minecraft.client.Minecraft;
import org.lwjgl.sdl.SDLMouse;

public final class InputState {

    public static boolean isKeyDown(int var0) {
        return miniGameOwnsInput() ? false : InputConstants.isKeyDown(var0);
    }

    private static boolean miniGameOwnsInput() {
        Minecraft client = Minecraft.getInstance();
        return client != null && client.gui != null && client.gui.screen() instanceof ChickenGunScreen;
    }

    public static boolean isMouseButtonDown(int var0) {
        if (miniGameOwnsInput()) {
            return false;
        } else if (var0 >= 1 && var0 <= 8) {
            int var1 = SDLMouse.SDL_GetMouseState(null, null);
            return (var1 & 1 << var0 - 1) != 0;
        } else {
            return false;
        }
    }

    private InputState() {
    }
}
