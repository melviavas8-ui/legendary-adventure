package klodovka.klaifmvp.inventory;

import klodovka.klaifmvp.automation.food.FoodSelection.Candidate;
import klodovka.klaifmvp.automation.food.FoodSelection.Kind;
import klodovka.klaifmvp.automation.food.FoodSelection.Location;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.component.UseRemainder;

public final class ItemUseTransaction {

    private Mode mode = Mode.IDLE;

    private int sourceSlot;

    private InteractionHand directHand = InteractionHand.MAIN_HAND;

    private ItemStack destinationBefore;

    private ItemStack expectedRemainder;

    private ItemStack sourceBefore;

    private ItemStack expectedStack = ItemStack.EMPTY;

    private static final int MAX_USE_TICKS = 200;

    private boolean sawExpectedUse;

    private boolean useIssued;

    private int destinationSlot;

    private boolean waitForCompletion;

    private int destinationHotbarSlot;

    private boolean syntheticUseHeld;

    private int directDelayTicks;

    private int activeTicks;

    private boolean positionsRestored(LocalPlayer player) {
        if (this.sourceSlot < 0) {
            return true;
        } else if (player != null && 
            player.inventoryMenu.isValidSlotIndex(this.sourceSlot) && 
            player.inventoryMenu.isValidSlotIndex(this.destinationSlot)) {
            ItemStack item = player.inventoryMenu.getSlot(this.sourceSlot).getItem();
            ItemStack item2 = player.inventoryMenu.getSlot(this.destinationSlot).getItem();
            return this.matchesConsumedRemainder(item, this.sourceBefore) && ItemStack.matches(item2, this.destinationBefore);
        } else {
            return false;
        }
    }

    public boolean isActive() {
        return this.mode != Mode.IDLE;
    }

    private boolean isExpectedUse(LocalPlayer player) {
        return player != null && player.isUsingItem() && sameItemAndComponents(player.getUseItem(), this.expectedStack);
    }

    public boolean start(Minecraft client, LocalPlayer player, Candidate<ItemStack> candidate, boolean waitForCompletion, int var5) {
        if (!this.isActive() && 
            client.gameMode != null && 
            player != null && 
            player.containerMenu == player.inventoryMenu && 
            player.inventoryMenu.getCarried()
            .isEmpty() && 
            !InventoryCleanup.blocksInventoryOperations() && 
            !InventoryActionManager.isBusy()) {
            this.expectedStack = ((ItemStack) candidate.value()).copy();
            UseRemainder useRemainder = this.expectedStack.get(DataComponents.USE_REMAINDER);
            this.expectedRemainder = useRemainder == null ? ItemStack.EMPTY : useRemainder.convertInto().create();
            this.waitForCompletion = waitForCompletion;
            this.directDelayTicks = Math.max(0, var5);
            this.activeTicks = 0;
            this.useIssued = false;
            this.sawExpectedUse = false;
            if (candidate.location() == Location.OFF_HAND) {
                this.mode = Mode.DIRECT_HAND;
                this.directHand = InteractionHand.OFF_HAND;
                if (this.directDelayTicks == 0) {
                    this.issueDirectUse(client, player);
                }
                return true;
            } else {
                this.mode = Mode.INVENTORY_SWAP;
                this.destinationHotbarSlot = player.getInventory().getSelectedSlot();
                this.destinationSlot = 36 + this.destinationHotbarSlot;
                if (candidate.location() == Location.MAIN_HAND) {
                    this.sourceSlot = -1;
                    InventoryActionManager.useSelected(waitForCompletion);
                } else {
                    this.sourceSlot = candidate.containerSlot();
                    if (!player.inventoryMenu.isValidSlotIndex(this.sourceSlot) || this.sourceSlot == this.destinationSlot) {
                        this.clear();
                        return false;
                    }
                    this.sourceBefore = player.inventoryMenu.getSlot(this.sourceSlot).getItem().copy();
                    this.destinationBefore = player.inventoryMenu.getSlot(this.destinationSlot).getItem().copy();
                    InventoryActionManager.useFromSlot(this.sourceSlot, waitForCompletion);
                }
                if (!InventoryActionManager.isBusy()) {
                    this.clear();
                    return false;
                } else {
                    return true;
                }
            }
        } else {
            return false;
        }
    }

    public boolean tick(Minecraft client, LocalPlayer player) {
        if (!this.isActive()) {
            return false;
        } else if (player != null && client.gameMode != null) {
            this.activeTicks++;
            if (this.activeTicks >= 200) {
                this.cancel(client, player);
                return false;
            } else if (this.mode == Mode.DIRECT_HAND) {
                return this.tickDirect(client, player);
            } else {
                if (this.isExpectedUse(player)) {
                    this.sawExpectedUse = true;
                }
                if (!InventoryActionManager.isBusy()) {
                    if (this.restoreIfNeeded(client, player)) {
                        this.clear();
                        return false;
                    } else {
                        return true;
                    }
                } else if (this.isExpectedUse(player) || !this.positionsRestored(player) || !this.sawExpectedUse && this.activeTicks < 5) {
                    return true;
                } else {
                    this.clear();
                    return false;
                }
            }
        } else {
            this.cancel(client, player);
            return false;
        }
    }

    private static boolean sameItemAndComponents(ItemStack stack, ItemStack stack2) {
        return !stack.isEmpty() && !stack2.isEmpty() && ItemStack.isSameItemSameComponents(stack, stack2);
    }

    private boolean tickDirect(Minecraft client, LocalPlayer player) {
        if (!this.useIssued) {
            if (this.directDelayTicks > 0) {
                this.directDelayTicks--;
            }
            if (this.directDelayTicks == 0) {
                this.issueDirectUse(client, player);
            }
        }
        if (!this.useIssued) {
            return true;
        } else if (this.waitForCompletion && this.isExpectedUse(player)) {
            this.sawExpectedUse = true;
            client.options.keyUse.setDown(true);
            this.syntheticUseHeld = true;
            return true;
        } else {
            this.releaseSyntheticUse(client);
            this.clear();
            return false;
        }
    }

    private void releaseSyntheticUse(Minecraft client) {
        if (this.syntheticUseHeld) {
            client.options.keyUse.setDown(false);
            this.syntheticUseHeld = false;
        }
    }

    private void releaseExpectedUse(Minecraft client, LocalPlayer player) {
        if (client.gameMode != null && player != null && this.isExpectedUse(player)) {
            client.gameMode.releaseUsingItem(player);
        }
    }

    private void clear() {
        this.mode = Mode.IDLE;
        this.directHand = InteractionHand.MAIN_HAND;
        this.expectedStack = ItemStack.EMPTY;
        this.expectedRemainder = ItemStack.EMPTY;
        this.waitForCompletion = false;
        this.useIssued = false;
        this.sawExpectedUse = false;
        this.syntheticUseHeld = false;
        this.directDelayTicks = 0;
        this.activeTicks = 0;
        this.sourceSlot = -1;
        this.destinationSlot = -1;
        this.destinationHotbarSlot = -1;
        this.sourceBefore = ItemStack.EMPTY;
        this.destinationBefore = ItemStack.EMPTY;
    }

    public boolean startFromInventory(Minecraft client, LocalPlayer player, int containerSlot) {
        if (player != null && player.inventoryMenu.isValidSlotIndex(containerSlot)) {
            ItemStack item = player.inventoryMenu.getSlot(containerSlot).getItem();
            if (item.isEmpty()) {
                return false;
            } else {
                boolean var5 = containerSlot == 36 + player.getInventory().getSelectedSlot();
                return this.start(
                    client, 
                    player, 
                    new Candidate<>(
                    item, 
                    Kind.FOOD, 
                    var5 ? Location.MAIN_HAND : Location.INVENTORY, 
                    containerSlot, 
                    0, 
                    0.0F, 
                    true), 
                    true, 
                    0);
            }
        } else {
            return false;
        }
    }

    public void cancel(Minecraft client, LocalPlayer player) {
        if (this.isActive()) {
            if (this.mode == Mode.DIRECT_HAND) {
                this.releaseExpectedUse(client, player);
                this.releaseSyntheticUse(client);
                this.clear();
            } else {
                boolean var3 = player != null && 
                    !this.isExpectedUse(player) && 
                    this.positionsRestored(player) && 
                    (this.sawExpectedUse || 
                    this.activeTicks >= 5);
                if (!var3 && InventoryActionManager.isBusy()) {
                    InventoryActionManager.abort();
                }
                this.releaseExpectedUse(client, player);
                this.restoreIfNeeded(client, player);
                this.clear();
            }
        }
    }

    public ItemUseTransaction() {
        this.expectedRemainder = ItemStack.EMPTY;
        this.sourceSlot = -1;
        this.destinationSlot = -1;
        this.destinationHotbarSlot = -1;
        this.sourceBefore = ItemStack.EMPTY;
        this.destinationBefore = ItemStack.EMPTY;
    }

    private boolean restoreIfNeeded(Minecraft client, LocalPlayer player) {
        if (this.sourceSlot < 0) {
            return true;
        } else if (player == null || 
            client.gameMode == null || 
            player.containerMenu != player.inventoryMenu || 
            !player.inventoryMenu.isValidSlotIndex(this.sourceSlot) || 
            !player.inventoryMenu.isValidSlotIndex(this.destinationSlot)) {
            return false;
        } else if (this.positionsRestored(player)) {
            return true;
        } else {
            ItemStack item = player.inventoryMenu.getSlot(this.sourceSlot).getItem();
            ItemStack item2 = player.inventoryMenu.getSlot(this.destinationSlot).getItem();
            if (ItemStack.matches(item, this.destinationBefore) && this.matchesConsumedRemainder(item2, this.sourceBefore)) {
                InventoryClickCoordinator.click(
                    client.gameMode, 
                    player.inventoryMenu.containerId, 
                    this.sourceSlot, 
                    this.destinationHotbarSlot, 
                    ContainerInput.SWAP, 
                    player);
                return this.positionsRestored(player);
            } else {
                return false;
            }
        }
    }

    private boolean matchesConsumedRemainder(ItemStack stack, ItemStack stack2) {
        if (stack.isEmpty()) {
            return stack2.getCount() == 1 && this.expectedRemainder.isEmpty();
        } else {
            return sameItemAndComponents(stack, stack2) ? stack.getCount() > 0 && 
                stack.getCount() <= stack2.getCount() : stack2.getCount() == 1 && 
                sameItemAndComponents(stack, this.expectedRemainder);
        }
    }

    private void issueDirectUse(Minecraft client, LocalPlayer player) {
        ItemStack itemInHand = player.getItemInHand(this.directHand);
        if (!sameItemAndComponents(itemInHand, this.expectedStack)) {
            this.useIssued = true;
        } else {
            client.gameMode.useItem(player, this.directHand);
            player.swing(this.directHand, SwingAnimation.DEFAULT, false);
            this.useIssued = true;
            if (this.waitForCompletion && this.isExpectedUse(player)) {
                this.sawExpectedUse = true;
                client.options.keyUse.setDown(true);
                this.syntheticUseHeld = true;
            }
        }
    }

    static enum Mode {

        IDLE, DIRECT_HAND, INVENTORY_SWAP
    }
}
