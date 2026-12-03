package klodovka.klaifmvp.inventory;

import java.util.function.Predicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;

public final class BundleItemSearch {

    private BundleItemSearch() {
    }

    public static Match find(ItemStack stack, Predicate<ItemStack> predicate) {
        if (!(stack.getItem() instanceof BundleItem)) {
            return null;
        } else {
            BundleContents orDefault = stack.getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY);
            for (int index = 0; index < orDefault.size(); index++) {
                ItemStack stack2 = orDefault.items().get(index).create();
                if (predicate.test(stack2)) {
                    return new Match(index, stack2);
                }
            }
            return null;
        }
    }

    public record Match(int index, ItemStack stack) {
    }
}
