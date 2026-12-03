package klodovka.klaifmvp.automation;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;

public final class DepositLedger {

    private final List<Entry> entries = new ArrayList<>();

    public int remaining(ItemStack stack) {
        for (Entry entry : this.entries) {
            if (ItemStack.isSameItemSameComponents(entry.prototype, stack)) {
                return entry.count;
            }
        }
        return 0;
    }

    public void clear() {
        this.entries.clear();
    }

    public boolean matches(ItemStack stack) {
        return this.remaining(stack) > 0;
    }

    public void deposited(ItemStack stack, int var2) {
        var iterator = this.entries.iterator();
        while (iterator.hasNext()) {
            Entry entry = (Entry) iterator.next();
            if (ItemStack.isSameItemSameComponents(entry.prototype, stack)) {
                if (var2 > 0 && var2 <= entry.count) {
                    entry.count -= var2;
                    if (entry.count == 0) {
                        iterator.remove();
                    }
                    return;
                }
                throw new IllegalArgumentException("Depositing untracked potions");
            }
        }
        throw new IllegalArgumentException("Unknown brewing output");
    }

    public void add(ItemStack stack, int count) {
        if (!stack.isEmpty() && count > 0) {
            for (Entry entry : this.entries) {
                if (ItemStack.isSameItemSameComponents(entry.prototype, stack)) {
                    entry.count += count;
                    return;
                }
            }
            this.entries.add(new Entry(stack, count));
        } else {
            throw new IllegalArgumentException("Empty brewing output");
        }
    }

    public boolean isEmpty() {
        return this.entries.isEmpty();
    }

    static final class Entry {

        final ItemStack prototype;

        int count;

        Entry(ItemStack stack, int count) {
            this.prototype = stack.copyWithCount(1);
            this.count = count;
        }
    }
}
