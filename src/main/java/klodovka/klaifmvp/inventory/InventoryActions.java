package klodovka.klaifmvp.inventory;

import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.mixin.GameModeBlockAccessor;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class InventoryActions implements MinecraftAccess {

    public static void switchToHotbarSlot(int var0) {
        if (mc.player != null && var0 >= 0 && var0 <= 8) {
            if (mc.player.getInventory().getSelectedSlot() != var0) {
                mc.player.getInventory().setSelectedSlot(var0);
                syncCurrentPlayItem();
            }
        }
    }

    public static int getSlot(Item item) {
        if (mc.player == null) {
            return -1;
        } else {
            for (int index = 0; index < 36; index++) {
                ItemStack item2 = mc.player.getInventory().getItem(index);
                if (!item2.isEmpty() && item2.getItem() == item) {
                    return index;
                }
            }
            return -1;
        }
    }

    public static void useItem(InteractionHand interactionHand) {
        if (mc.player != null && mc.gameMode != null && interactionHand != null) {
            mc.gameMode.useItem(mc.player, interactionHand);
        }
    }

    public static void inventorySwapClick(Item item) {
        if (mc.player != null && mc.gameMode != null) {
            if (mc.player.getMainHandItem().is(item)) {
                useItem(InteractionHand.MAIN_HAND);
            } else if (mc.player.getOffhandItem().is(item)) {
                useItem(InteractionHand.OFF_HAND);
            } else {
                int slot = getSlot(item);
                if (slot != -1) {
                    int selectedSlot = mc.player.getInventory().getSelectedSlot();
                    if (slot < 9) {
                        if (slot != selectedSlot) {
                            switchToHotbarSlot(slot);
                        }
                        useItem(InteractionHand.MAIN_HAND);
                        if (slot != selectedSlot) {
                            switchToHotbarSlot(selectedSlot);
                            InventoryClickCoordinator.requestClose();
                        }
                    } else {
                        int var3 = mc.player.containerMenu.containerId;
                        clickSlotId(var3, slot, selectedSlot, ContainerInput.SWAP);
                        useItem(InteractionHand.MAIN_HAND);
                        clickSlotId(var3, slot, selectedSlot, ContainerInput.SWAP);
                    }
                }
            }
        }
    }

    public static void findItemAndThrow(Item item) {
        if (mc.player != null && mc.gameMode != null) {
            int slot = getSlot(item);
            if (slot != -1) {
                if (slot < 9) {
                    int selectedSlot = mc.player.getInventory().getSelectedSlot();
                    mc.player.getInventory().setSelectedSlot(slot);
                    syncCurrentPlayItem();
                    useItem(InteractionHand.MAIN_HAND);
                    mc.player.getInventory().setSelectedSlot(selectedSlot);
                    syncCurrentPlayItem();
                    if (selectedSlot != slot) {
                        InventoryClickCoordinator.requestClose();
                    }
                } else {
                    int var2 = mc.player.containerMenu.containerId;
                    int var3 = slot < 9 ? slot + 36 : slot;
                    int selectedSlot2 = mc.player.getInventory().getSelectedSlot();
                    clickSlotId(var2, var3, selectedSlot2, ContainerInput.SWAP);
                    useItem(InteractionHand.MAIN_HAND);
                    clickSlotId(var2, var3, selectedSlot2, ContainerInput.SWAP);
                }
            }
        }
    }

    public static void clickSlotId(int var0, int var1, int var2, ContainerInput containerInput) {
        if (mc.player != null && mc.gameMode != null) {
            InventoryClickCoordinator.click(mc.gameMode, var0, var1, var2, containerInput, mc.player);
        }
    }

    private InventoryActions() {
    }

    public static int getItemSlot(Item item) {
        if (mc.player == null) {
            return -1;
        } else {
            int var1 = -1;
            for (int index = 0; index < 36; index++) {
                ItemStack item2 = mc.player.getInventory().getItem(index);
                if (!item2.isEmpty() && item2.getItem() == item) {
                    var1 = index;
                    break;
                }
            }
            if (var1 != -1 && var1 < 9) {
                var1 += 36;
            }
            return var1;
        }
    }

    public static void syncCurrentPlayItem() {
        if (mc.gameMode != null) {
            ((GameModeBlockAccessor) mc.gameMode).daamky$syncCarriedItem();
        }
    }
}
