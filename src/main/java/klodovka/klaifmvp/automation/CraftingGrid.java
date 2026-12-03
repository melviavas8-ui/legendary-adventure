package klodovka.klaifmvp.automation;

import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class CraftingGrid {

    private static final int GRID_LAST = 9;

    private static final int RESULT_SLOT = 0;

    private static final int PLAYER_FIRST = 10;

    private int actionCount;

    private static final int GRID_FIRST = 1;

    private int sourceSlot = -1;

    private int resultWaitTicks;

    public void reset() {
        this.sourceSlot = -1;
        this.actionCount = 0;
        this.resultWaitTicks = 0;
    }

    private static int missingGridSlot(CraftingMenu craftingMenu, Recipe recipe) {
        for (int index = 1; index <= 9; index++) {
            if (!craftingMenu.getSlot(index).getItem().is(recipe.ingredient(index - 1))) {
                return index;
            }
        }
        return -1;
    }

    public Result tick(Minecraft client, CraftingMenu craftingMenu, Recipe recipe) {
        if (ContainerActions.isCurrent(client, craftingMenu) && craftingMenu.slots.size() > 9 && this.actionCount++ <= 120) {
            int var4 = invalidGridSlot(craftingMenu, recipe);
            if (var4 < 0) {
                int var5 = missingGridSlot(craftingMenu, recipe);
                if (var5 >= 0) {
                    Item item = recipe.ingredient(var5 - 1);
                    ItemStack carried = craftingMenu.getCarried();
                    if (!carried.isEmpty() && !carried.is(item)) {
                        return this.returnCarried(client, craftingMenu) ? Result.IN_PROGRESS : Result.FAILED;
                    } else if (carried.isEmpty()) {
                        int sourceSlot = findIngredient(craftingMenu, item);
                        if (sourceSlot < 0) {
                            return Result.FAILED;
                        } else {
                            this.sourceSlot = sourceSlot;
                            return ContainerActions.click(
                                client, 
                                craftingMenu, 
                                sourceSlot, 
                                0, 
                                ContainerInput.PICKUP) ? Result.IN_PROGRESS : Result.FAILED;
                        }
                    } else {
                        return ContainerActions.click(
                            client, 
                            craftingMenu, 
                            var5, 
                            1, 
                            ContainerInput.PICKUP) ? Result.IN_PROGRESS : Result.FAILED;
                    }
                } else if (!craftingMenu.getCarried().isEmpty()) {
                    return this.returnCarried(client, craftingMenu) ? Result.IN_PROGRESS : Result.FAILED;
                } else {
                    ItemStack item2 = craftingMenu.getSlot(0).getItem();
                    if (item2.is(recipe.output())) {
                        this.resultWaitTicks = 0;
                        return ContainerActions.quickMove(client, craftingMenu, 0) ? Result.CRAFTED : Result.FAILED;
                    } else {
                        return ++this.resultWaitTicks <= 20 ? Result.IN_PROGRESS : Result.FAILED;
                    }
                }
            } else if (!craftingMenu.getCarried().isEmpty()) {
                return this.returnCarried(client, craftingMenu) ? Result.IN_PROGRESS : Result.FAILED;
            } else {
                return ContainerActions.quickMove(client, craftingMenu, var4) ? Result.IN_PROGRESS : Result.FAILED;
            }
        } else {
            return Result.FAILED;
        }
    }

    private static int invalidGridSlot(CraftingMenu craftingMenu, Recipe recipe) {
        for (int index = 1; index <= 9; index++) {
            ItemStack item = craftingMenu.getSlot(index).getItem();
            Item item2 = recipe.ingredient(index - 1);
            if (!item.isEmpty() && (!item.is(item2) || item.getCount() != 1)) {
                return index;
            }
        }
        return -1;
    }

    private boolean returnCarried(Minecraft client, CraftingMenu craftingMenu) {
        ItemStack carried = craftingMenu.getCarried();
        if (carried.isEmpty()) {
            this.sourceSlot = -1;
            return true;
        } else if (canAccept(craftingMenu, this.sourceSlot, carried)) {
            boolean var6 = ContainerActions.click(client, craftingMenu, this.sourceSlot, 0, ContainerInput.PICKUP);
            if (var6) {
                this.sourceSlot = -1;
            }
            return var6;
        } else {
            for (int index = 10; index < craftingMenu.slots.size(); index++) {
                if (canAccept(craftingMenu, index, carried)) {
                    boolean var5 = ContainerActions.click(client, craftingMenu, index, 0, ContainerInput.PICKUP);
                    if (var5) {
                        this.sourceSlot = -1;
                    }
                    return var5;
                }
            }
            return false;
        }
    }

    public boolean cleanup(Minecraft client, CraftingMenu craftingMenu) {
        return craftingMenu != null && !craftingMenu.getCarried().isEmpty() ? this.returnCarried(client, craftingMenu) : true;
    }

    private static boolean canAccept(CraftingMenu craftingMenu, int var1, ItemStack stack) {
        if (craftingMenu.isValidSlotIndex(var1) && var1 >= 10) {
            Slot slot = craftingMenu.getSlot(var1);
            ItemStack item = slot.getItem();
            return slot.mayPlace(stack) && 
                (item.isEmpty() || 
                ItemStack.isSameItemSameComponents(item, stack) && 
                item.getCount() < item.getMaxStackSize());
        } else {
            return false;
        }
    }

    private static int findIngredient(CraftingMenu craftingMenu, Item item) {
        for (int index = 10; index < craftingMenu.slots.size(); index++) {
            if (craftingMenu.getSlot(index).getItem().is(item)) {
                return index;
            }
        }
        return -1;
    }

    public static enum Recipe {

        ENCHANTED_GOLDEN_APPLE(Items.GOLD_BLOCK, Items.GOLD_BLOCK, Items.GOLD_BLOCK, Items.GOLD_BLOCK, Items.APPLE, Items.GOLD_BLOCK, Items.GOLD_BLOCK, Items.GOLD_BLOCK, Items.GOLD_BLOCK), GOLD_BLOCK(Items.GOLD_INGOT, Items.GOLD_INGOT, Items.GOLD_INGOT, Items.GOLD_INGOT, Items.GOLD_INGOT, Items.GOLD_INGOT, Items.GOLD_INGOT, Items.GOLD_INGOT, Items.GOLD_INGOT);

        private final Item[] ingredients;

        Item ingredient(int index) {
            return this.ingredients[index];
        }

        Item output() {
            return this == ENCHANTED_GOLDEN_APPLE ? Items.ENCHANTED_GOLDEN_APPLE : Items.GOLD_BLOCK;
        }

        private Recipe(Item... ingredients) {
            this.ingredients = ingredients;
        }
    }

    public static enum Result {

        IN_PROGRESS, CRAFTED, FAILED
    }
}
