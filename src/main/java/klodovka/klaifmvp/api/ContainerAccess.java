package klodovka.klaifmvp.api;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;

public interface ContainerAccess extends ScreenAccess {

    default boolean hasMenu() {
        return this.menu() != null;
    }

    default AbstractContainerMenu menu() {
        AbstractContainerScreen abstractContainerScreen = this.containerScreen();
        return abstractContainerScreen != null ? abstractContainerScreen.getMenu() : null;
    }
}
