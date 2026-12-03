package klodovka.klaifmvp.hud;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

final class DurabilityWarnings {

    private final List<ItemStack> warnings;

    private final Map<Key, ItemStack> low;

    private final Map<Key, Long> nextWarning = new HashMap<>();

    DurabilityWarnings() {
        this.low = new LinkedHashMap<>();
        this.warnings = new ArrayList<>();
    }

    void reset() {
        this.nextWarning.clear();
    }

    List<ItemStack> poll(Iterable<ItemStack> iterable, long var2) {
        this.low.clear();
        for (ItemStack stack : iterable) {
            if (!stack.isEmpty() && stack.isDamageableItem() && stack.getMaxDamage() > 0) {
                int var6 = Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
                if (var6 * 100L <= stack.getMaxDamage() * 15L) {
                    Key key = new Key(stack.getItem(), stack.getHoverName().getString());
                    this.low.merge(key, stack, (stack2, stack3) -> (ItemStack) (fraction(stack2) <= fraction(stack3) ? stack2 : stack3));
                }
            }
        }
        this.nextWarning.keySet().retainAll(this.low.keySet());
        this.warnings.clear();
        this.low.forEach((key2, stack4) -> {
            Long var5x = this.nextWarning.get(key2);
            if (var5x == null || var2 >= var5x) {
                this.warnings.add(stack4.copy());
                this.nextWarning.put(key2, var2 + 10000L);
            }
        });
        return this.warnings;
    }

    private static double fraction(ItemStack stack) {
        return (double) (stack.getMaxDamage() - stack.getDamageValue()) / stack.getMaxDamage();
    }

    record Key(Item item, String name) {
    }
}
