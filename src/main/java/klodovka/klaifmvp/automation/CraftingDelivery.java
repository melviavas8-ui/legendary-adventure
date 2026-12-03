package klodovka.klaifmvp.automation;

import net.minecraft.world.item.ItemStack;

public final class CraftingDelivery {

    public static boolean delivered(
        BrewingRecipe brewingRecipe, 
        int var1, 
        ItemStack stack, 
        int var3, 
        int var4, 
        int var5, 
        ItemStack stack2, 
        ItemStack stack3) {
        if (!stack3.isEmpty()) {
            return false;
        } else if (var1 == 4 && var5 > var4) {
            return true;
        } else {
            return ItemStack.isSameItemSameComponents(stack2, stack) && 
                stack2.getCount() >= var3 + 1 ? true : var1 >= 0 && 
                var1 < 3 && 
                var3 == 0 && 
                stack2.getCount() >= 1 && 
                brewingRecipe.stage(stack) >= 0 && 
                brewingRecipe.stage(stack2) > brewingRecipe.stage(stack);
        }
    }

    private CraftingDelivery() {
    }
}
