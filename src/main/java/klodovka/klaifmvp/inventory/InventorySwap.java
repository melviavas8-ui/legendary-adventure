package klodovka.klaifmvp.inventory;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class InventorySwap {

    private static void click(Minecraft client, LocalPlayer player, int var2, int var3) {
        InventoryClickCoordinator.click(client.gameMode, player.inventoryMenu.containerId, var2, var3, ContainerInput.SWAP, player);
    }

    public static boolean swap(Minecraft client, LocalPlayer player, int var2, int var3) {
        if (client.gameMode != null && canSwap(player, var2, var3)) {
            if (hotbar(var3)) {
                click(client, player, var2, var3 - 36);
            } else if (hotbar(var2)) {
                click(client, player, var3, var2 - 36);
            } else {
                if (armor(var2)) {
                    int var4 = var2;
                    var2 = var3;
                    var3 = var4;
                }
                int var5 = player.getInventory().getSelectedSlot() == 8 ? 7 : 8;
                click(client, player, var2, var5);
                click(client, player, var3, var5);
                click(client, player, var2, var5);
            }
            return true;
        } else {
            return false;
        }
    }

    private static boolean armor(int var0) {
        return var0 >= 5 && var0 < 9;
    }

    private InventorySwap() {
    }

    private static boolean hotbar(int var0) {
        return var0 >= 36 && var0 < 45;
    }

    private static boolean allowed(int var0) {
        return armor(var0) || var0 >= 9 && var0 < 45;
    }

    public static boolean canSwap(LocalPlayer player, int var1, int var2) {
        if (player != null && 
            var1 != var2 && 
            allowed(var1) && 
            allowed(var2) && 
            player.containerMenu == player.inventoryMenu && 
            player.inventoryMenu.getCarried()
            .isEmpty()) {
            Slot slot = player.inventoryMenu.getSlot(var1);
            Slot slot2 = player.inventoryMenu.getSlot(var2);
            ItemStack item = slot.getItem();
            ItemStack item2 = slot2.getItem();
            return (!item.isEmpty() || 
                !item2.isEmpty()) && 
                slot.mayPickup(player) && 
                slot2.mayPickup(player) && 
                (item2.isEmpty() || 
                slot.mayPlace(item2) && 
                item2.getCount() <= slot.getMaxStackSize(item2)) && 
                (item.isEmpty() || 
                slot2.mayPlace(item) && 
                item.getCount() <= slot2.getMaxStackSize(item));
        } else {
            return false;
        }
    }
}
