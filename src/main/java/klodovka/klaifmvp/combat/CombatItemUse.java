package klodovka.klaifmvp.combat;

import klodovka.klaifmvp.inventory.InventoryClickCoordinator;
import klodovka.klaifmvp.mixin.GameModeBlockAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Items;

public final class CombatItemUse {

    private static void sendUse(InteractionHand interactionHand) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player != null && client.level != null && client.gameMode != null) {
            ((GameModeBlockAccessor) client.gameMode).daamky$startPrediction(client.level, var2x -> new ServerboundUseItemPacket(interactionHand, var2x, player.getYRot(), player.getXRot()));
        }
    }

    private static void useHotbar(int var0, int var1) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && player.connection != null) {
            boolean var3 = player.isUsingItem() && !player.isBlocking();
            if (var0 == var1) {
                sendUse(var3 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
            } else {
                if (var3) {
                    swapSlots(var0, 45);
                    try {
                        sendUse(InteractionHand.OFF_HAND);
                    } finally {
                        swapSlots(var0, 45);
                    }
                } else {
                    player.connection.send(new ServerboundSetCarriedItemPacket(var0));
                    try {
                        sendUse(InteractionHand.MAIN_HAND);
                    } finally {
                        player.connection.send(new ServerboundSetCarriedItemPacket(var1));
                    }
                }
            }
        }
    }

    private CombatItemUse() {
    }

    private static void swapSlots(int var0, int var1) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player != null && client.gameMode != null) {
            if (var0 < 9) {
                var0 += 36;
            }
            if (var1 < 9) {
                var1 += 36;
            }
            InventoryClickCoordinator.click(client.gameMode, 0, var0, 0, ContainerInput.SWAP, player);
            InventoryClickCoordinator.click(client.gameMode, 0, var1, 0, ContainerInput.SWAP, player);
            InventoryClickCoordinator.click(client.gameMode, 0, var0, 0, ContainerInput.SWAP, player);
        }
    }

    public static void use() {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player != null && client.level != null && client.gameMode != null && player.containerMenu == player.inventoryMenu) {
            int var2 = -1;
            for (int index = 0; index < 36; index++) {
                if (player.getInventory().getItem(index).is(Items.FIREWORK_ROCKET)) {
                    var2 = index;
                    break;
                }
            }
            if (var2 >= 0) {
                int selectedSlot = player.getInventory().getSelectedSlot();
                if (var2 < 9) {
                    useHotbar(var2, selectedSlot);
                } else {
                    int var4 = selectedSlot % 8 + 1;
                    InventoryClickCoordinator.click(client.gameMode, 0, var2, var4, ContainerInput.SWAP, player);
                    try {
                        useHotbar(var4, selectedSlot);
                    } finally {
                        InventoryClickCoordinator.click(client.gameMode, 0, var2, var4, ContainerInput.SWAP, player);
                    }
                }
            }
        }
    }
}
