package klodovka.klaifmvp.inventory;

import java.util.function.Predicate;
import klodovka.klaifmvp.api.ContainerAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class InventoryClicks implements ContainerAccess {

    private static final InventoryClicks CONTEXT = new InventoryClicks();

    private static final int INVENTORY_SLOTS_START = 9;

    private InventoryClicks() {
    }

    public static AbstractContainerMenu getOpenMenu() {
        return CONTEXT.menu();
    }

    public static boolean swapWithHotbar(int var0, int var1) {
        return var1 >= 0 && var1 <= 8 ? clickSlot(var0, var1, ContainerInput.SWAP) : false;
    }

    public static boolean hasCarriedItem() {
        AbstractContainerMenu openMenu = getOpenMenu();
        return openMenu != null && !openMenu.getCarried().isEmpty();
    }

    public static boolean pickupAll(int var0) {
        return clickSlot(var0, 0, ContainerInput.PICKUP_ALL);
    }

    public static ItemStack getSlotItem(int var0) {
        AbstractContainerMenu openMenu = getOpenMenu();
        return openMenu != null && openMenu.isValidSlotIndex(var0) ? openMenu.getSlot(var0).getItem() : ItemStack.EMPTY;
    }

    public static ItemStack getCarriedItem() {
        AbstractContainerMenu openMenu = getOpenMenu();
        return openMenu != null ? openMenu.getCarried() : ItemStack.EMPTY;
    }

    public static boolean hasOpenMenu() {
        return CONTEXT.hasMenu();
    }

    public static boolean clickSlot(int var0, ClickAction clickAction, ContainerInput containerInput) {
        return clickSlot(var0, clickButton(clickAction), containerInput);
    }

    public static AbstractContainerScreen<?> getContainerScreen() {
        return CONTEXT.containerScreen();
    }

    public static boolean dropPlayerStack(LocalPlayer player, int var1) {
        Minecraft client = Minecraft.getInstance();
        if (client.gameMode != null && 
            player != null && 
            player.containerMenu == player.inventoryMenu && 
            player.inventoryMenu.isValidSlotIndex(var1) && 
            !player.inventoryMenu.getSlot(var1)
            .getItem()
            .isEmpty()) {
            InventoryClickCoordinator.click(client.gameMode, player.inventoryMenu.containerId, var1, 1, ContainerInput.THROW, player);
            return true;
        } else {
            return false;
        }
    }

    private static int clickButton(ClickAction clickAction) {
        return clickAction == ClickAction.SECONDARY ? 1 : 0;
    }

    public static boolean clickSlot(int var0, int var1, ContainerInput containerInput) {
        AbstractContainerMenu openMenu = getOpenMenu();
        return openMenu != null && clickMenu(openMenu, var0, var1, containerInput);
    }

    public static boolean leftClickSlot(int var0) {
        return clickSlot(var0, ClickAction.PRIMARY, ContainerInput.PICKUP);
    }

    public static Screen getCurrentScreen() {
        return CONTEXT.screen();
    }

    public static int findPlayerMenuSlot(LocalPlayer player, Predicate<ItemStack> predicate) {
        for (int index = 36; index < 45; index++) {
            if (predicate.test(player.inventoryMenu.getSlot(index).getItem())) {
                return index;
            }
        }
        for (int index2 = 9; index2 < 36; index2++) {
            if (predicate.test(player.inventoryMenu.getSlot(index2).getItem())) {
                return index2;
            }
        }
        return -1;
    }

    public static boolean dropStack(int var0) {
        return clickSlot(var0, 1, ContainerInput.THROW);
    }

    private static boolean clickMenu(AbstractContainerMenu abstractContainerMenu, int var1, int var2, ContainerInput containerInput) {
        return clickMenu(abstractContainerMenu, var1, var2, containerInput, false);
    }

    public static boolean moveStack(int var0, int var1) {
        AbstractContainerMenu openMenu = getOpenMenu();
        if (openMenu == null || var0 == var1) {
            return false;
        } else if (!openMenu.isValidSlotIndex(var0) || !openMenu.isValidSlotIndex(var1)) {
            return false;
        } else if (!openMenu.getCarried().isEmpty()) {
            return false;
        } else {
            Slot slot = openMenu.getSlot(var0);
            if (slot != null && slot.hasItem()) {
                boolean var4 = var0 >= 5 && var1 >= 5;
                if (!clickMenu(openMenu, var0, 0, ContainerInput.PICKUP, var4)) {
                    return false;
                } else if (openMenu.getCarried().isEmpty()) {
                    return false;
                } else if (!clickMenu(openMenu, var1, 0, ContainerInput.PICKUP, var4)) {
                    clickMenu(openMenu, var0, 0, ContainerInput.PICKUP, var4);
                    return false;
                } else {
                    if (!openMenu.getCarried().isEmpty()) {
                        clickMenu(openMenu, var0, 0, ContainerInput.PICKUP, var4);
                    }
                    return true;
                }
            } else {
                return false;
            }
        }
    }

    public static boolean rightClickSlot(int var0) {
        return clickSlot(var0, ClickAction.SECONDARY, ContainerInput.PICKUP);
    }

    public static int findInventorySlot(LocalPlayer player, Predicate<ItemStack> predicate) {
        for (int index = 9; index < 36; index++) {
            if (predicate.test(player.inventoryMenu.getSlot(index).getItem())) {
                return index;
            }
        }
        return -1;
    }

    public static boolean dropOne(int var0) {
        return clickSlot(var0, 0, ContainerInput.THROW);
    }

    public static boolean quickMoveSlot(int var0) {
        return clickSlot(var0, 0, ContainerInput.QUICK_MOVE);
    }

    private static boolean clickMenu(
        AbstractContainerMenu abstractContainerMenu, 
        int var1, 
        int var2, 
        ContainerInput containerInput, 
        boolean var4) {
        MultiPlayerGameMode multiPlayerGameMode = CONTEXT.gameMode();
        LocalPlayer player = CONTEXT.player();
        if (multiPlayerGameMode != null && player != null) {
            if (var4) {
                InventoryClickCoordinator.pickup(
                    multiPlayerGameMode, 
                    abstractContainerMenu.containerId, 
                    var1, 
                    var2, 
                    containerInput, 
                    player);
            } else {
                InventoryClickCoordinator.click(multiPlayerGameMode, abstractContainerMenu.containerId, var1, var2, containerInput, player);
            }
            return true;
        } else {
            return false;
        }
    }

    public static boolean pickupOutside() {
        AbstractContainerMenu openMenu = getOpenMenu();
        return openMenu != null && clickMenu(openMenu, -999, 0, ContainerInput.PICKUP);
    }

    public static boolean isContainerScreenOpen() {
        return CONTEXT.hasContainerScreen();
    }
}
