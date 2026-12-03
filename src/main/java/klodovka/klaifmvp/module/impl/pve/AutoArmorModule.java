package klodovka.klaifmvp.module.impl.pve;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.automation.AutomationCoordinator;
import klodovka.klaifmvp.automation.AutomationModule;
import klodovka.klaifmvp.automation.AutomationPriority;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.inventory.InventoryActionManager;
import klodovka.klaifmvp.inventory.InventoryCleanup;
import klodovka.klaifmvp.inventory.InventoryClickCoordinator;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.Equippable;

public final class AutoArmorModule extends AutomationModule implements MinecraftAccess {

    private static final EquipmentSlot[] ARMOR_SLOTS = new EquipmentSlot[] { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };

    private long lastSwapNanos;

    public final NumberSetting swapDelay = this.register(new NumberSetting("Swap Delay", 100.0, 0.0, 1000.0, 25.0, "ms"));

    private void click(LocalPlayer player, int var2) {
        InventoryClickCoordinator.pickup(mc.gameMode, player.inventoryMenu.containerId, var2, 0, ContainerInput.PICKUP, player);
    }

    private boolean canManageInventory(LocalPlayer player) {
        return player != null && 
            player.isAlive() && 
            mc.gameMode != null && 
            player.containerMenu == player.inventoryMenu && 
            player.inventoryMenu.getCarried()
            .isEmpty() && 
            !InventoryCleanup.blocksInventoryOperations() && 
            (mc.gui.screen() == null || 
            mc.gui.screen() instanceof InventoryScreen);
    }

    private static int enchantmentLevel(ItemStack stack, String var1) {
        if (stack.isEmpty()) {
            return 0;
        } else {
            for (it.unimi.dsi.fastutil.objects.Object2IntMap.Entry entry : stack.getEnchantments().entrySet()) {
                var optional = ((Holder<?>) entry.getKey()).unwrapKey();
                if (optional.isPresent() && ((ResourceKey) optional.get()).identifier().getPath().equals(var1)) {
                    return entry.getIntValue();
                }
            }
            return 0;
        }
    }

    private boolean equipUpgrade(LocalPlayer player, Upgrade upgrade) {
        if (player.inventoryMenu.isValidSlotIndex(upgrade.sourceSlot()) && 
            player.inventoryMenu.isValidSlotIndex(upgrade.armorSlot()) && 
            player.inventoryMenu.getCarried()
            .isEmpty()) {
            ItemStack item = player.inventoryMenu.getSlot(upgrade.sourceSlot()).getItem();
            ItemStack item2 = player.inventoryMenu.getSlot(upgrade.armorSlot()).getItem();
            if (isArmorFor(item, upgrade.equipmentSlot()) && 
                !hasBindingCurse(item) && 
                !hasBindingCurse(item2) && 
                (item2.isEmpty() || 
                !(armorScore(item) <= armorScore(item2)))) {
                this.click(player, upgrade.sourceSlot());
                if (player.inventoryMenu.getCarried().isEmpty()) {
                    return false;
                } else {
                    this.click(player, upgrade.armorSlot());
                    if (!player.inventoryMenu.getCarried().isEmpty()) {
                        this.click(player, upgrade.sourceSlot());
                    }
                    return player.inventoryMenu.getCarried().isEmpty();
                }
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private boolean delayElapsed(long var1) {
        long var3 = (long) (this.swapDelay.getValue() * 1000000.0);
        return this.lastSwapNanos == 0L || var1 - this.lastSwapNanos >= var3;
    }

    private static int armorMenuSlot(EquipmentSlot equipmentSlot) {
        return switch(equipmentSlot) {
            case HEAD ->
                5;
            case CHEST ->
                6;
            case LEGS ->
                7;
            case FEET ->
                8;
            default ->
                throw new IllegalArgumentException("Not a humanoid armor slot: " + equipmentSlot);
        };
    }

    private List<Upgrade> findUpgrades(LocalPlayer player) {
        ArrayList<Upgrade> upgrades = new ArrayList(ARMOR_SLOTS.length);
        for (EquipmentSlot equipmentSlot : ARMOR_SLOTS) {
            int armorSlot = armorMenuSlot(equipmentSlot);
            ItemStack item = player.inventoryMenu.getSlot(armorSlot).getItem();
            if (!hasBindingCurse(item)) {
                double var9 = item.isEmpty() ? Double.NEGATIVE_INFINITY : armorScore(item);
                ArrayList<ScoredSlot> scoredSlots = new ArrayList();
                for (int index = 9; index < 45; index++) {
                    ItemStack item2 = player.inventoryMenu.getSlot(index).getItem();
                    if (isArmorFor(item2, equipmentSlot) && !hasBindingCurse(item2)) {
                        scoredSlots.add(new ScoredSlot(index, armorScore(item2)));
                    }
                }
                OptionalInt optionalInt = selectBestUpgrade(var9, scoredSlots);
                if (optionalInt.isPresent()) {
                    upgrades.add(new Upgrade(optionalInt.getAsInt(), armorSlot, equipmentSlot));
                }
            }
        }
        return upgrades;
    }

    private static double armorScore(ItemStack stack) {
        double var1 = 0.0;
        double var3 = 0.0;
        ItemAttributeModifiers itemAttributeModifiers = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (itemAttributeModifiers != null) {
            for (net.minecraft.world.item.component.ItemAttributeModifiers.Entry entry : itemAttributeModifiers.modifiers()) {
                if (entry.attribute().equals(Attributes.ARMOR)) {
                    var1 += entry.modifier().amount();
                } else if (entry.attribute().equals(Attributes.ARMOR_TOUGHNESS)) {
                    var3 += entry.modifier().amount();
                }
            }
        }
        return score(
            var1, 
            var3, 
            enchantmentLevel(stack, "protection"), 
            enchantmentLevel(stack, "unbreaking"), 
            enchantmentLevel(stack, "mending"));
    }

    static double score(double var0, double var2, int var4, int var5, int var6) {
        return var0 + var2 + var4 + var5 * 0.1 + var6 * 0.2;
    }

    // $VF: Removed empty exception range
    @Subscribe
    public void onTick(GameTickEvent event) {
        LocalPlayer player = event.getClient().player;
        if (this.canManageInventory(player) && !InventoryActionManager.isBusy() && this.delayElapsed(System.nanoTime())) {
            List<Upgrade> upgrades = this.findUpgrades(player);
            if (!upgrades.isEmpty() && this.claim(AutomationResource.INVENTORY)) {
                boolean var4 = false;
                try {
                    if (this.canManageInventory(player) && !InventoryActionManager.isBusy()) {
                        for (Upgrade upgrade : upgrades) {
                            var4 |= this.equipUpgrade(player, upgrade);
                        }
                    }
                } finally {
                    AutomationCoordinator.INSTANCE.release(this);
                }
                if (var4) {
                    this.lastSwapNanos = System.nanoTime();
                }
            }
        }
    }

    public AutoArmorModule() {
        super("AutoArmor", "Equips the strongest armor in your inventory", -1, AutomationPriority.FEATURE);
    }

    @Override
    protected void onPveEnable() {
        this.lastSwapNanos = 0L;
    }

    private static boolean hasBindingCurse(ItemStack stack) {
        return enchantmentLevel(stack, "binding_curse") > 0;
    }

    private static boolean isArmorFor(ItemStack stack, EquipmentSlot equipmentSlot) {
        if (stack.isEmpty()) {
            return false;
        } else {
            Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
            return equippable != null && equippable.slot() == equipmentSlot;
        }
    }

    static OptionalInt selectBestUpgrade(double var0, List<ScoredSlot> scoredSlots) {
        int var3 = -1;
        double var4 = var0;
        for (ScoredSlot scoredSlot : scoredSlots) {
            if (scoredSlot.score() > var4) {
                var4 = scoredSlot.score();
                var3 = scoredSlot.slot();
            }
        }
        return var3 < 0 ? OptionalInt.empty() : OptionalInt.of(var3);
    }

    record ScoredSlot(int slot, double score) {
    }

    record Upgrade(int sourceSlot, int armorSlot, EquipmentSlot equipmentSlot) {
    }
}
