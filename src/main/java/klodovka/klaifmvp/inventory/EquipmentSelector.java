package klodovka.klaifmvp.inventory;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.Equippable;

public final class EquipmentSelector {

    static int compare(ItemStack stack, ItemStack stack2) {
        for (String var5 : new String[] { "protection", "unbreaking", "mending" }) {
            int var6 = Integer.compare(level(stack, var5), level(stack2, var5));
            if (var6 != 0) {
                return var6;
            }
        }
        int var7 = Double.compare(defense(stack), defense(stack2));
        return var7 != 0 ? var7 : Double.compare(condition(stack), condition(stack2));
    }

    private static double defense(ItemStack stack) {
        double var1 = 0.0;
        ItemAttributeModifiers itemAttributeModifiers = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (itemAttributeModifiers != null) {
            for (net.minecraft.world.item.component.ItemAttributeModifiers.Entry entry : itemAttributeModifiers.modifiers()) {
                if (entry.attribute().equals(Attributes.ARMOR) || entry.attribute().equals(Attributes.ARMOR_TOUGHNESS)) {
                    var1 += entry.modifier().amount();
                }
            }
        }
        return var1;
    }

    private EquipmentSelector() {
    }

    private static double condition(ItemStack stack) {
        return stack.isDamageableItem() ? 1.0 - (double) stack.getDamageValue() / stack.getMaxDamage() : 1.0;
    }

    private static int level(ItemStack stack, String var1) {
        for (it.unimi.dsi.fastutil.objects.Object2IntMap.Entry entry : stack.getEnchantments().entrySet()) {
            var optional = ((Holder<?>) entry.getKey()).unwrapKey();
            if (optional.isPresent() && 
                ((ResourceKey) optional.get()).identifier()
                .getNamespace()
                .equals("minecraft") && 
                ((ResourceKey) optional.get()).identifier()
                .getPath()
                .equals(var1)) {
                return entry.getIntValue();
            }
        }
        return 0;
    }

    public static int findBestSlot(LocalPlayer player) {
        if (player == null) {
            return -1;
        } else {
            int var1 = -1;
            for (int index = 9; index < 45; index++) {
                ItemStack item = player.inventoryMenu.getSlot(index).getItem();
                Equippable equippable = item.get(DataComponents.EQUIPPABLE);
                if (!item.isEmpty() && 
                    !item.is(Items.ELYTRA) && 
                    equippable != null && 
                    equippable.slot() == EquipmentSlot.CHEST && 
                    level(item, "binding_curse") <= 0 && 
                    InventorySwap.canSwap(player, index, 6) && 
                    (var1 == -1 || 
                    compare(item, player.inventoryMenu.getSlot(var1)
                    .getItem()) > 0)) {
                    var1 = index;
                }
            }
            return var1;
        }
    }
}
