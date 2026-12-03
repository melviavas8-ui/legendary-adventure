package klodovka.klaifmvp.automation;

import java.util.function.Predicate;
import klodovka.klaifmvp.inventory.InventoryClicks;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class HotbarItems {

    private HotbarItems() {
    }

    public static int count(LocalPlayer player, Item item) {
        if (player != null && item != null) {
            int var2 = 0;
            for (int index = 0; index < 36; index++) {
                ItemStack item2 = player.getInventory().getItem(index);
                if (item2.is(item)) {
                    var2 += item2.getCount();
                }
            }
            return var2;
        } else {
            return 0;
        }
    }

    public static int findHotbar(LocalPlayer player, Predicate<ItemStack> predicate) {
        if (player == null) {
            return -1;
        } else {
            for (int index = 0; index < 9; index++) {
                if (predicate.test(player.getInventory().getItem(index))) {
                    return index;
                }
            }
            return -1;
        }
    }

    public static boolean selectHotbar(LocalPlayer player, int var1) {
        if (player != null && var1 >= 0 && var1 <= 8) {
            if (player.getInventory().getSelectedSlot() != var1) {
                player.getInventory().setSelectedSlot(var1);
                player.connection.send(new ServerboundSetCarriedItemPacket(var1));
            }
            return true;
        } else {
            return false;
        }
    }

    public static boolean hasFreeSlot(LocalPlayer player) {
        if (player == null) {
            return false;
        } else {
            for (int index = 0; index < 36; index++) {
                if (player.getInventory().getItem(index).isEmpty()) {
                    return true;
                }
            }
            return false;
        }
    }

    public static boolean moveFirstToSelectedHotbar(LocalPlayer player, Predicate<ItemStack> predicate) {
        if (player != null && player.containerMenu == player.inventoryMenu) {
            int playerMenuSlot = InventoryClicks.findPlayerMenuSlot(player, predicate);
            if (playerMenuSlot < 0) {
                return false;
            } else {
                int selectedSlot = player.getInventory().getSelectedSlot();
                return playerMenuSlot >= 36 && 
                    playerMenuSlot <= 44 ? selectHotbar(player, playerMenuSlot - 36) : InventoryClicks.swapWithHotbar(playerMenuSlot, selectedSlot);
            }
        } else {
            return false;
        }
    }
}
