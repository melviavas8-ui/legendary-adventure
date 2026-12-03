package klodovka.klaifmvp.automation;

import java.util.Objects;
import java.util.function.Predicate;
import klodovka.klaifmvp.inventory.ContainerInventory;
import klodovka.klaifmvp.inventory.InventoryClicks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class ContainerActions {

    public static String title(Minecraft client) {
        return client != null && 
            client.gui.screen() instanceof AbstractContainerScreen abstractContainerScreen ? abstractContainerScreen.getTitle()
            .getString() : "";
    }

    public static boolean titleContains(Minecraft client, String... values) {
        return ServerAmounts.containsAny(title(client), values);
    }

    public static boolean quickMove(Minecraft client, AbstractContainerMenu abstractContainerMenu, int var2) {
        return click(client, abstractContainerMenu, var2, 0, ContainerInput.QUICK_MOVE);
    }

    private ContainerActions() {
    }

    public static boolean isCurrent(Minecraft client, AbstractContainerMenu abstractContainerMenu) {
        return client != null && 
            client.player != null && 
            abstractContainerMenu != null && 
            client.player.containerMenu == abstractContainerMenu && 
            currentContainerId(client) == abstractContainerMenu.containerId;
    }

    public static int findContainerSlot(AbstractContainerMenu abstractContainerMenu, Predicate<ItemStack> predicate) {
        Objects.requireNonNull(abstractContainerMenu, "menu");
        Objects.requireNonNull(predicate, "predicate");
        int var2 = ContainerInventory.containerSlotCount(abstractContainerMenu);
        for (int index = 0; index < var2; index++) {
            if (abstractContainerMenu.isValidSlotIndex(index)) {
                Slot slot = abstractContainerMenu.getSlot(index);
                if (slot != null && slot.hasItem() && predicate.test(slot.getItem())) {
                    return index;
                }
            }
        }
        return -1;
    }

    public static boolean click(
        Minecraft client, 
        AbstractContainerMenu abstractContainerMenu, 
        int var2, 
        int var3, 
        ContainerInput containerInput) {
        return isCurrent(client, abstractContainerMenu) && 
            abstractContainerMenu.isValidSlotIndex(var2) && 
            containerInput != null ? InventoryClicks.clickSlot(var2, var3, containerInput) : false;
    }

    public static int currentContainerId(Minecraft client) {
        return client != null && 
            client.player != null && 
            client.player.containerMenu != null ? client.player.containerMenu.containerId : -1;
    }

    public static boolean closeOwned(Minecraft client, int var1) {
        if (client != null && 
            client.player != null && 
            var1 >= 0 && 
            currentContainerId(client) == var1 && 
            client.player.containerMenu != client.player.inventoryMenu) {
            client.player.closeContainer();
            return true;
        } else {
            return false;
        }
    }
}
