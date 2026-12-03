package klodovka.klaifmvp.automation;

import java.util.List;
import net.minecraft.world.item.ItemStack;

public final class BrewingActions {

    private BrewingActions() {
    }

    public static Action next(BrewingRecipe brewingRecipe, List<ItemStack> stacks, int var2, ItemStack stack, int var4, ItemStack stack2) {
        if (brewingRecipe.minimumStage(stacks) < 0) {
            return Action.SKIP;
        } else {
            boolean var6 = stacks.stream().anyMatch(ItemStack::isEmpty);
            if (var2 > 0) {
                return var6 ? Action.SKIP : Action.READY;
            } else if (!stack.isEmpty()) {
                return Action.CLEAR_REAGENT;
            } else if (var4 <= 0 && stack2.isEmpty()) {
                return Action.FUEL;
            } else {
                return var6 ? Action.WATER : Action.READY;
            }
        }
    }

    public static enum Action {

        SKIP, CLEAR_REAGENT, FUEL, WATER, READY
    }
}
