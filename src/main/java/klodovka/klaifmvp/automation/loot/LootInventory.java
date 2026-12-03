package klodovka.klaifmvp.automation.loot;

import java.util.Set;
import java.util.function.Predicate;
import klodovka.klaifmvp.inventory.ContainerInventory;
import klodovka.klaifmvp.inventory.InventoryClickCoordinator;
import klodovka.klaifmvp.inventory.InventoryClicks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.CustomData;

public final class LootInventory {

    private static final Set<Item> RESTOCKABLE_FOOD = Set.of(
        Items.COOKED_BEEF, 
        Items.COOKED_PORKCHOP, 
        Items.COOKED_CHICKEN, 
        Items.COOKED_MUTTON, 
        Items.COOKED_RABBIT, 
        Items.GOLDEN_CARROT, 
        Items.BREAD, 
        Items.BAKED_POTATO);

    private static final int PLAYER_INVENTORY_SIZE = 36;

    public static int findPlayerMenuSlot(LocalPlayer player, Predicate<ItemStack> predicate) {
        return InventoryClicks.findPlayerMenuSlot(player, predicate);
    }

    public static int freeSlots(LocalPlayer player) {
        int var1 = 0;
        for (int index = 0; index < 36; index++) {
            if (player.getInventory().getItem(index).isEmpty()) {
                var1++;
            }
        }
        return var1;
    }

    public static boolean isInvisibilityPotion(ItemStack stack) {
        return isPotionWith(stack, MobEffects.INVISIBILITY, true);
    }

    static boolean isSupply(ItemStack stack) {
        return isInvisibilityPotion(stack) || isSpeedPotion(stack) || isRestockableFood(stack);
    }

    static boolean quickMoveFirstPlayerItem(AbstractContainerMenu abstractContainerMenu, Predicate<ItemStack> predicate) {
        int var2 = ContainerInventory.containerSlotCount(abstractContainerMenu);
        if (!abstractContainerMenu.getCarried().isEmpty()) {
            return false;
        } else {
            for (int index = var2; index < abstractContainerMenu.slots.size(); index++) {
                Slot slot = abstractContainerMenu.getSlot(index);
                if (slot.hasItem() && predicate.test(slot.getItem()) && hasRoom(abstractContainerMenu, slot.getItem(), 0, var2)) {
                    return InventoryClicks.quickMoveSlot(index);
                }
            }
            return false;
        }
    }

    public static int transferableLootSlot(AbstractContainerMenu abstractContainerMenu, Predicate<ItemStack> predicate) {
        int var2 = ContainerInventory.containerSlotCount(abstractContainerMenu);
        for (int index = 0; index < var2; index++) {
            ItemStack item = abstractContainerMenu.getSlot(index).getItem();
            if (!item.isEmpty() && predicate.test(item) && hasRoom(abstractContainerMenu, item, var2, abstractContainerMenu.slots.size())) {
                return index;
            }
        }
        return -1;
    }

    public static int findEmptyHotbarSlot(LocalPlayer player, int var1) {
        for (int index = 0; index < 9; index++) {
            if (index != var1 && player.getInventory().getItem(index).isEmpty()) {
                return index;
            }
        }
        return -1;
    }

    public static int transferablePlayerSlot(AbstractContainerMenu abstractContainerMenu, Predicate<ItemStack> predicate) {
        int var2 = ContainerInventory.containerSlotCount(abstractContainerMenu);
        for (int index = var2; index < abstractContainerMenu.slots.size(); index++) {
            ItemStack item = abstractContainerMenu.getSlot(index).getItem();
            if (!item.isEmpty() && predicate.test(item) && hasRoom(abstractContainerMenu, item, 0, var2)) {
                return index;
            }
        }
        return -1;
    }

    static int countValuables(LocalPlayer player) {
        return count(player, LootInventory::isValuable);
    }

    static int findSafeHotbarSlot(LocalPlayer player, int var1) {
        int emptyHotbarSlot = findEmptyHotbarSlot(player, var1);
        if (emptyHotbarSlot >= 0) {
            return emptyHotbarSlot;
        } else {
            for (int index = 0; index < 9; index++) {
                ItemStack item = player.getInventory().getItem(index);
                if (index != var1 && !item.is(Items.TRIPWIRE_HOOK) && !isSupply(item)) {
                    return index;
                }
            }
            return -1;
        }
    }

    public static int matchingCount(LocalPlayer player, ItemStack stack) {
        return count(player, stack2 -> ItemStack.isSameItemSameComponents(stack2, stack));
    }

    public static boolean isRestockableFood(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.has(DataComponents.FOOD) && RESTOCKABLE_FOOD.contains(stack.getItem());
    }

    private static boolean isPotionWith(ItemStack stack, Holder<MobEffect> holder, boolean var2) {
        if (stack == null || stack.isEmpty()) {
            return false;
        } else if (var2 && !stack.is(Items.POTION)) {
            return false;
        } else if (!stack.is(Items.POTION) && !stack.is(Items.SPLASH_POTION) && !stack.is(Items.LINGERING_POTION)) {
            return false;
        } else {
            PotionContents potionContents = stack.get(DataComponents.POTION_CONTENTS);
            if (potionContents == null) {
                return false;
            } else {
                int var4 = 0;
                boolean var5 = false;
                for (MobEffectInstance mobEffectInstance : potionContents.getAllEffects()) {
                    var4++;
                    if (mobEffectInstance.getEffect().equals(holder)) {
                        var5 = true;
                    }
                }
                return var5 && (!var2 || var4 >= 1);
            }
        }
    }

    static boolean dropFirstBottle(LocalPlayer player) {
        Minecraft client = Minecraft.getInstance();
        if (client.gameMode != null && player.containerMenu == player.inventoryMenu) {
            int playerMenuSlot = InventoryClicks.findPlayerMenuSlot(player, stack -> stack.is(Items.GLASS_BOTTLE));
            if (playerMenuSlot < 0) {
                return false;
            } else {
                InventoryClickCoordinator.click(
                    client.gameMode, 
                    player.inventoryMenu.containerId, 
                    playerMenuSlot, 
                    1, 
                    ContainerInput.THROW, 
                    player);
                return true;
            }
        } else {
            return false;
        }
    }

    public static int countSpeed(LocalPlayer player) {
        return count(player, LootInventory::isSpeedPotion);
    }

    public static boolean isSpeedPotion(ItemStack stack) {
        return isPotionWith(stack, MobEffects.SPEED, true);
    }

    public static int matchingContainerCount(AbstractContainerMenu abstractContainerMenu, ItemStack stack) {
        int var2 = 0;
        for (int index = 0; index < ContainerInventory.containerSlotCount(abstractContainerMenu); index++) {
            ItemStack item = abstractContainerMenu.getSlot(index).getItem();
            if (ItemStack.isSameItemSameComponents(item, stack)) {
                var2 += item.getCount();
            }
        }
        return var2;
    }

    public static int countInvisibility(LocalPlayer player) {
        return count(player, LootInventory::isInvisibilityPotion);
    }

    private static boolean hasRoom(AbstractContainerMenu abstractContainerMenu, ItemStack stack, int var2, int var3) {
        for (int index = var2; index < var3; index++) {
            Slot slot = abstractContainerMenu.getSlot(index);
            if (slot.mayPlace(stack)) {
                ItemStack item = slot.getItem();
                if (item.isEmpty() || 
                    ItemStack.isSameItemSameComponents(stack, item) && 
                    item.getCount() < Math.min(item.getMaxStackSize(), slot.getMaxStackSize(stack))) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean isLoot(ItemStack stack, String var1) {
        if (stack != null && !stack.isEmpty() && !stack.is(Items.GLASS_BOTTLE) && !stack.is(Items.TRIPWIRE_HOOK)) {
            CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
            boolean var3 = customData != null && 
                customData.copyTag()
                .getCompound("PublicBukkitValues")
                .flatMap(compoundTag -> compoundTag.getString("minecraft:ftid"))
                .orElse("")
                .equals("potion-popper");
            return LootFilter.accepts(BuiltInRegistries.ITEM.getKey(stack.getItem())
                .getPath(), var1, stack.has(DataComponents.JUKEBOX_PLAYABLE), var3);
        } else {
            return false;
        }
    }

    public static boolean carryingValuables(LocalPlayer player) {
        for (int index = 0; index < 36; index++) {
            if (isValuable(player.getInventory().getItem(index))) {
                return true;
            }
        }
        return false;
    }

    public static int countFood(LocalPlayer player) {
        return count(player, LootInventory::isRestockableFood);
    }

    public static boolean isValuable(ItemStack stack) {
        return stack != null && !stack.isEmpty() && !stack.is(Items.TRIPWIRE_HOOK) && !stack.is(Items.GLASS_BOTTLE) && !isSupply(stack);
    }

    private static int count(LocalPlayer player, Predicate<ItemStack> predicate) {
        int var2 = 0;
        for (int index = 0; index < 36; index++) {
            ItemStack item = player.getInventory().getItem(index);
            if (predicate.test(item)) {
                var2 += item.getCount();
            }
        }
        return var2;
    }

    private LootInventory() {
    }

    static boolean quickMoveFirstContainerItem(AbstractContainerMenu abstractContainerMenu, Predicate<ItemStack> predicate) {
        if (!abstractContainerMenu.getCarried().isEmpty()) {
            return false;
        } else {
            int var2 = ContainerInventory.containerSlotCount(abstractContainerMenu);
            for (int index = 0; index < var2; index++) {
                ItemStack item = abstractContainerMenu.getSlot(index).getItem();
                if (!item.isEmpty() && 
                    predicate.test(item) && 
                    hasRoom(abstractContainerMenu, item, var2, abstractContainerMenu.slots.size())) {
                    return InventoryClicks.quickMoveSlot(index);
                }
            }
            return false;
        }
    }
}
