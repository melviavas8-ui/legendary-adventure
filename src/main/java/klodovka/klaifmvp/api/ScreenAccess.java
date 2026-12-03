package klodovka.klaifmvp.api;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

public interface ScreenAccess extends MinecraftAccess {

    default Screen currentScreen() {
        return this.screen();
    }

    default boolean hasScreen() {
        return this.currentScreen() != null;
    }

    default AbstractContainerScreen<?> containerScreen() {
        return this.currentScreen() instanceof AbstractContainerScreen abstractContainerScreen ? abstractContainerScreen : null;
    }

    default boolean hasContainerScreen() {
        return this.currentScreen() instanceof AbstractContainerScreen;
    }
}
