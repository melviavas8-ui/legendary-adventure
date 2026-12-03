package klodovka.klaifmvp.combat;

import klodovka.klaifmvp.inventory.InventoryActionManager;
import klodovka.klaifmvp.inventory.InventoryCleanup;
import klodovka.klaifmvp.inventory.InventoryClickCoordinator;
import klodovka.klaifmvp.mixin.GameModeBlockAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.component.Weapon;

public final class ShieldCombat {

    private InteractionHand shieldHand;

    private LocalPlayer shieldOwner;

    private boolean tickBoundarySent;

    public static boolean disablesBlocking(ItemStack stack) {
        Weapon weapon = stack.get(DataComponents.WEAPON);
        return !stack.isEmpty() && (weapon != null && weapon.disableBlockingForSeconds() > 0.0F || stack.is(ItemTags.AXES));
    }

    private static int findAxeSlot(LocalPlayer player, int var1) {
        if (disablesBlocking(player.getInventory().getItem(var1))) {
            return var1;
        } else {
            for (int index = 0; index < 36; index++) {
                if (disablesBlocking(player.getInventory().getItem(index))) {
                    return index;
                }
            }
            return -1;
        }
    }

    public static boolean isUsingShield(LocalPlayer player) {
        return player.isUsingItem() && player.getUseItem().is(Items.SHIELD);
    }

    public void resumeShield(Minecraft client, boolean var2) {
        if (this.isUsePending()) {
            LocalPlayer player = client.player;
            if (!var2 || 
                player != this.shieldOwner || 
                client.level == null || 
                client.gameMode == null || 
                !player.isAlive() || 
                client.gui.screen() != null || 
                !client.options.keyUse.isDown() || 
                !player.getItemInHand(this.shieldHand)
                .is(Items.SHIELD) || 
                InventoryActionManager.isBusy() || 
                InventoryCleanup.blocksInventoryOperations()) {
                this.reset();
            } else if (this.tickBoundarySent) {
                InteractionHand interactionHand = this.shieldHand;
                this.reset();
                if (!player.isUsingItem()) {
                    client.gameMode.useItem(player, interactionHand);
                }
            }
        }
    }

    public void releaseForAttack(Minecraft client, LocalPlayer shieldOwner) {
        if (client.gameMode != null && isUsingShield(shieldOwner)) {
            InteractionHand shieldHand = shieldOwner.getUsedItemHand();
            client.gameMode.releaseUsingItem(shieldOwner);
            if (client.options.keyUse.isDown()) {
                this.shieldOwner = shieldOwner;
                this.shieldHand = shieldHand;
                this.tickBoundarySent = false;
            }
        }
    }

    public void onTickBoundarySent(LocalPlayer player) {
        if (player == this.shieldOwner) {
            this.tickBoundarySent = true;
        }
    }

    // $VF: Removed empty exception range
    public boolean tryBreakShield(Minecraft client, LocalPlayer player, Player player2) {
        if (client.gameMode != null && 
            player2.isBlocking() && 
            !InventoryActionManager.isBusy() && 
            !InventoryCleanup.blocksInventoryOperations()) {
            int selectedSlot = player.getInventory().getSelectedSlot();
            int axeSlot = findAxeSlot(player, selectedSlot);
            if (axeSlot < 0) {
                return false;
            } else {
                boolean var6 = axeSlot >= 9;
                if (!var6 || player.containerMenu == player.inventoryMenu && player.inventoryMenu.getCarried().isEmpty()) {
                    int var7 = var6 ? (selectedSlot == 8 ? 7 : 8) : axeSlot;
                    if (var6) {
                        InventoryClickCoordinator.click(
                            client.gameMode, 
                            player.inventoryMenu.containerId, 
                            axeSlot, 
                            var7, 
                            ContainerInput.SWAP, 
                            player);
                    }
                    boolean var8;
                    try {
                        player.getInventory().setSelectedSlot(var7);
                        client.gameMode.attack(player, player2);
                        player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                        var8 = true;
                    } finally {
                        player.getInventory().setSelectedSlot(selectedSlot);
                        try {
                            ((GameModeBlockAccessor) client.gameMode).daamky$syncCarriedItem();
                        } finally {
                            if (var6) {
                                InventoryClickCoordinator.click(
                                    client.gameMode, 
                                    player.inventoryMenu.containerId, 
                                    axeSlot, 
                                    var7, 
                                    ContainerInput.SWAP, 
                                    player);
                            }
                        }
                    }
                    return var8;
                } else {
                    return false;
                }
            }
        } else {
            return false;
        }
    }

    public boolean isUsePending() {
        return this.shieldHand != null;
    }

    public void reset() {
        this.shieldOwner = null;
        this.shieldHand = null;
        this.tickBoundarySent = false;
    }
}
