package klodovka.klaifmvp.inventory;

import java.util.Objects;
import java.util.function.Predicate;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class ContainerInventory {

    private static final int PLAYER_INVENTORY_SLOTS = 36;

    public static int findFirst(AbstractContainerMenu abstractContainerMenu, Predicate<ItemStack> predicate) {
        Objects.requireNonNull(abstractContainerMenu, "menu");
        Objects.requireNonNull(predicate, "predicate");
        int var2 = containerSlotCount(abstractContainerMenu);
        for (int index = 0; index < var2; index++) {
            Slot slot = abstractContainerMenu.getSlot(index);
            if (slot.hasItem() && predicate.test(slot.getItem())) {
                return index;
            }
        }
        return -1;
    }

    private ContainerInventory() {
    }

    public static boolean quickMoveFirst(AbstractContainerMenu abstractContainerMenu, Predicate<ItemStack> predicate) {
        int first = findFirst(abstractContainerMenu, predicate);
        if (first < 0) {
            return false;
        } else {
            InventoryClicks.quickMoveSlot(first);
            return true;
        }
    }

    public static int containerSlotCount(AbstractContainerMenu abstractContainerMenu) {
        return Math.max(0, abstractContainerMenu.slots.size() - 36);
    }
}
