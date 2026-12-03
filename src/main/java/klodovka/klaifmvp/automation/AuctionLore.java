package klodovka.klaifmvp.automation;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

public final class AuctionLore {

    public static OptionalLong listingUnitPrice(ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            long var1 = -1L;
            for (String var4 : lines(stack)) {
                String var5 = ServerAmounts.normalize(var4);
                if (ServerAmounts.containsAny(
                    var5, 
                    "price", 
                    "cost", 
                    "цена", 
                    "стоимость", 
                    "за все", 
                    "за штуку", 
                    "per item", 
                    "each", 
                    "монет", 
                    "$")) {
                    OptionalLong optionalLong = ServerAmounts.largestAmount(var5);
                    if (!optionalLong.isEmpty()) {
                        boolean var7 = ServerAmounts.containsAny(var5, "за штуку", "per item", "each", "1 шт");
                        long var8 = var7 ? optionalLong.getAsLong() : Math.max(1L, optionalLong.getAsLong() / Math.max(1, stack.getCount()));
                        var1 = Math.max(var1, var8);
                    }
                }
            }
            return var1 < 0L ? OptionalLong.empty() : OptionalLong.of(var1);
        } else {
            return OptionalLong.empty();
        }
    }

    public static boolean containsAny(ItemStack stack, String... values) {
        return ServerAmounts.containsAny(combined(stack), values);
    }

    public static List<String> lines(ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            ArrayList<String> list = new ArrayList();
            list.add(stack.getHoverName().getString());
            ItemLore itemLore = stack.get(DataComponents.LORE);
            if (itemLore != null) {
                for (Component text : itemLore.lines()) {
                    list.add(text.getString());
                }
            }
            return List.copyOf(list);
        } else {
            return List.of();
        }
    }

    public static OptionalLong listingPrice(ItemStack stack) {
        long var1 = -1L;
        for (String var4 : lines(stack)) {
            String var5 = ServerAmounts.normalize(var4);
            if (ServerAmounts.containsAny(var5, "price", "cost", "цена", "стоимость", "за все", "за штуку", "монет", "$")) {
                OptionalLong optionalLong = ServerAmounts.largestAmount(var5);
                if (optionalLong.isPresent()) {
                    var1 = Math.max(var1, optionalLong.getAsLong());
                }
            }
        }
        return var1 < 0L ? OptionalLong.empty() : OptionalLong.of(var1);
    }

    private AuctionLore() {
    }

    public static String combined(ItemStack stack) {
        return String.join("\n", lines(stack));
    }
}
