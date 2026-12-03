package klodovka.klaifmvp.automation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.OptionalLong;
import klodovka.klaifmvp.inventory.ContainerInventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class AuctionPricing {

    private AuctionPricing() {
    }

    public static OptionalLong competitivePrice(AbstractContainerMenu abstractContainerMenu, Item item, String values, int var3) {
        if (abstractContainerMenu != null && item != null && var3 > 0) {
            ArrayList list = new ArrayList();
            int var5 = ContainerInventory.containerSlotCount(abstractContainerMenu);
            for (int index = 0; index < var5; index++) {
                if (abstractContainerMenu.isValidSlotIndex(index)) {
                    ItemStack item2 = abstractContainerMenu.getSlot(index).getItem();
                    if (!item2.isEmpty() && (item2.is(item) || AuctionLore.containsAny(item2, values))) {
                        AuctionLore.listingUnitPrice(item2).ifPresent(list::add);
                    }
                }
            }
            if (list.isEmpty()) {
                return OptionalLong.empty();
            } else {
                Collections.sort(list);
                long var13 = (Long) list.get(list.size() / 2);
                long var8;
                try {
                    var8 = Math.multiplyExact(var13, var3);
                } catch (ArithmeticException failure) {
                    var8 = 2147483647L;
                }
                long var10 = Math.max(1L, Math.min(2147483647L, var8 - 1L));
                return OptionalLong.of(var10);
            }
        } else {
            return OptionalLong.empty();
        }
    }
}
