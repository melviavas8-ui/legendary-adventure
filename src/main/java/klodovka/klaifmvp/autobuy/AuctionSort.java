package klodovka.klaifmvp.autobuy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

enum AuctionSort {

    CHEAPEST("сначала дешевые"),
    EXPENSIVE("сначала дорогие"),
    CHEAPEST_PER_UNIT("сначала дешевые за ед. товара"),
    EXPENSIVE_PER_UNIT("сначала дорогие за ед. товара"),
    NEWEST("сначала новые"),
    OLDEST("сначала старые");

    static final String SORT_KEYWORD = "сортировка";

    private static final String NEGATIVE_MARKERS = "✖✕✗✘×-";

    private static final AuctionSort[] ORDER = values();

    private static final AuctionSort[] MATCH_ORDER = new AuctionSort[] { CHEAPEST_PER_UNIT, AuctionSort.EXPENSIVE_PER_UNIT, AuctionSort.CHEAPEST, AuctionSort.EXPENSIVE, NEWEST, AuctionSort.OLDEST };

    private final String normalized;

    private final String label;

    private static final String HOPPER = "minecraft:hopper";

    // $VF: synthetic field
    private static final String POSITIVE_MARKERS = "✔✓☑➜▶►»›>*";

    private static AuctionSort parseMode(String var0) {
        String var1 = AuctionText.normalize(var0);
        if (var1.isEmpty()) {
            return null;
        } else {
            for (AuctionSort auctionSort : MATCH_ORDER) {
                if (var1.contains(auctionSort.normalized)) {
                    return auctionSort;
                }
            }
            return null;
        }
    }

    static AuctionSort current(ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            ItemLore itemLore = stack.get(DataComponents.LORE);
            if (itemLore == null) {
                return null;
            } else {
                ArrayList<ModeLine> modeLines = new ArrayList();
                for (Component text : itemLore.lines()) {
                    String raw = AuctionText.stripFormatting(text.getString()).trim();
                    AuctionSort mode = parseMode(raw);
                    if (mode != null) {
                        modeLines.add(new ModeLine(mode, raw, marker(raw)));
                    }
                }
                if (modeLines.isEmpty()) {
                    return null;
                } else {
                    HashMap<Character, Integer> map = new HashMap();
                    for (ModeLine modeLine : modeLines) {
                        if (modeLine.marker != 0) {
                            map.merge(modeLine.marker, 1, Integer::sum);
                        }
                    }
                    AuctionSort auctionSort = null;
                    int var14 = Integer.MIN_VALUE;
                    boolean var15 = false;
                    for (ModeLine modeLine2 : modeLines) {
                        int var9 = score(modeLine2, map, modeLines.size());
                        if (var9 > var14) {
                            auctionSort = modeLine2.mode;
                            var14 = var9;
                            var15 = false;
                        } else if (var9 == var14) {
                            var15 = true;
                        }
                    }
                    return !var15 && var14 > 0 ? auctionSort : null;
                }
            }
        } else {
            return null;
        }
    }

    static boolean isModeButton(ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            StringBuilder textBuilder = new StringBuilder(AuctionText.stripFormatting(stack.getHoverName().getString()));
            ItemLore itemLore = stack.get(DataComponents.LORE);
            if (itemLore != null) {
                for (Component text : itemLore.lines()) {
                    textBuilder.append(' ').append(AuctionText.stripFormatting(text.getString()));
                }
            }
            return AuctionText.normalize(textBuilder.toString()).contains("чтобы выбрать режим");
        } else {
            return false;
        }
    }

    int clicksTo(AuctionSort auctionSort) {
        return (auctionSort.ordinal() - this.ordinal() + ORDER.length) % ORDER.length;
    }

    private static char marker(String var0) {
        String var1 = var0 == null ? "" : var0.trim();
        if (var1.isEmpty()) {
            return '\u0000';
        } else {
            char var2 = var1.charAt(0);
            return Character.isLetterOrDigit(var2) ? '\u0000' : var2;
        }
    }

    private static int score(ModeLine modeLine, Map<Character, Integer> map, int var2) {
        byte var3 = 1;
        if (modeLine.marker != 0) {
            int orDefault = map.getOrDefault(modeLine.marker, 0);
            if (orDefault == 1 && var2 > 1 && map.size() > 1) {
                var3 += 20;
            }
            if ("✔✓☑➜▶►»›>*".indexOf(modeLine.marker) >= 0) {
                var3 += 20;
            }
            if ("✖✕✗✘×-".indexOf(modeLine.marker) >= 0) {
                var3 -= 20;
            }
        }
        return var3;
    }

    static int findButton(ChestMenu chestMenu) {
        if (chestMenu == null) {
            return -1;
        } else {
            int var1 = chestMenu.getRowCount() * 9;
            for (int index = 0; index < var1; index++) {
                ItemStack item = chestMenu.getSlot(index).getItem();
                if (!item.isEmpty()) {
                    String var4 = BuiltInRegistries.ITEM.getKey(item.getItem()).toString();
                    if (var4.equals("minecraft:hopper") && isSortButton(item)) {
                        return index;
                    }
                }
            }
            for (int index2 = 0; index2 < var1; index2++) {
                ItemStack item2 = chestMenu.getSlot(index2).getItem();
                if (!item2.isEmpty() && isSortButton(item2)) {
                    return index2;
                }
            }
            return -1;
        }
    }

    String label() {
        return this.label;
    }

    private AuctionSort(String label) {
        this.label = label;
        this.normalized = AuctionText.normalize(label);
    }

    private static boolean isSortButton(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        } else if (isModeButton(stack)) {
            return false;
        } else {
            String var1 = AuctionText.stripFormatting(stack.getHoverName().getString()).toLowerCase(Locale.ROOT);
            if (var1.contains("сортировка")) {
                return true;
            } else {
                ItemLore itemLore = stack.get(DataComponents.LORE);
                if (itemLore != null) {
                    int var3 = 0;
                    for (Component text : itemLore.lines()) {
                        String var6 = AuctionText.stripFormatting(text.getString()).toLowerCase(Locale.ROOT);
                        if (parseMode(var6) != null) {
                            var3++;
                        }
                    }
                    if (var3 >= 2) {
                        return true;
                    }
                }
                return false;
            }
        }
    }

    static AuctionSort current(ChestMenu chestMenu) {
        int button = findButton(chestMenu);
        return button < 0 ? null : current(chestMenu.getSlot(button).getItem());
    }

    static final class ModeLine {

        private final char marker;

        private final AuctionSort mode;

        private final String raw;

        private ModeLine(AuctionSort mode, String raw, char marker) {
            this.mode = mode;
            this.raw = raw;
            this.marker = marker;
        }
    }
}
