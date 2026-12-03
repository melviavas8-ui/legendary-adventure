package klodovka.klaifmvp.module.impl.combat;

import com.google.gson.JsonElement;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Predicate;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.input.KeyboardInputEvent;
import klodovka.klaifmvp.event.input.MouseButtonInputEvent;
import klodovka.klaifmvp.hud.NotificationsHud;
import klodovka.klaifmvp.inventory.InventoryActionManager;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.MouseBindSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;

public final class HeadSwapModule extends Module {

    public final ModeSetting swapMode;

    public final ModeSetting secondHelmet;

    public final MouseBindSetting swapKey = this.register(new MouseBindSetting("Бинд", -1));

    public final BooleanSetting notifications;

    public final ModeSetting firstHelmet = this.register(new ModeSetting(
        "Первый предмет", 
        "Сфера", 
        "Сфера", 
        "Шлем", 
        "Голова Джека", 
        "Супермен", 
        "Голова"));

    private static int findHelmetByPredicate(LocalPlayer player, Predicate<ItemStack> predicate) {
        for (int index = 9; index < 45; index++) {
            if (predicate.test(player.inventoryMenu.getSlot(index).getItem())) {
                return index;
            }
        }
        return -1;
    }

    @Override
    public void onDisable() {
        InventoryActionManager.cancelSlotSwap(this);
    }

    public static boolean isJackHead(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        } else if (!stack.is(Items.PLAYER_HEAD) && !stack.is(Items.CARVED_PUMPKIN) && !stack.is(Items.JACK_O_LANTERN)) {
            return false;
        } else {
            String var1 = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
            return var1.contains("джек") || var1.contains("голова джека") || var1.contains("jack");
        }
    }

    private boolean requestSwap() {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player != null && client.gui.screen() == null && !ClickGuiManager.isOpen()) {
            int classicHelmetTarget = this.getClassicHelmetTarget(player);
            return classicHelmetTarget >= 0 && 
                InventoryActionManager.swapSlots(
                this, 
                classicHelmetTarget, 
                5, 
                this.swapMode.is("Обход"), 
                var2x -> {
                if (var2x && this.notifications.getValue()) {
                    NotificationsHud.item(player.getItemBySlot(EquipmentSlot.HEAD));
                }
            });
        } else {
            return false;
        }
    }

    private static int findClassicHelmetSlot(LocalPlayer player, String var1) {
        return switch(var1) {
            case "Голова Джека" ->
                findHelmetByPredicate(player, HeadSwapModule::isJackHead);
            case "Шлем" ->
                findBestHelmetSlot(player);
            case "Супермен" ->
                findHelmetByPredicate(player, HeadSwapModule::isSuperman);
            case "Голова" ->
                findHelmetByPredicate(player, stack -> stack.is(Items.PLAYER_HEAD));
            case "Сфера" ->
                findHelmetByPredicate(player, HeadSwapModule::isSphere);
            default ->
                -1;
        };
    }

    @Subscribe
    public void onKeyboardInput(KeyboardInputEvent event) {
        if (event.getAction() == 1 && this.swapKey.matches(event.getKey()) && this.requestSwap()) {
            event.cancel();
        }
    }

    public HeadSwapModule() {
        super("HeadSwap", "Меняет шлем и сферу на голове", ModuleCategory.COMBAT, -1);
        this.secondHelmet = this.register(new ModeSetting("Второй предмет", "Шлем", "Сфера", "Шлем", "Голова Джека", "Супермен", "Голова"));
        this.swapMode = this.register(new ModeSetting("Тип свапа", "Быстрый", "Быстрый", "Обход") {

            @Override
            public String readValue(JsonElement element) {
                String asString = element.getAsString();
                if ("Обычный".equalsIgnoreCase(asString) || "Быстрый".equalsIgnoreCase(asString)) {
                    return "Быстрый";
                } else {
                    return !"Обход".equalsIgnoreCase(asString) && !"Обход".equalsIgnoreCase(asString) ? super.readValue(element) : "Обход";
                }
            }

            {
                Objects.requireNonNull(HeadSwapModule.this);
            }
        });
        this.notifications = this.register(new BooleanSetting("Notifications", true));
    }

    public static boolean isStandardHelmet(ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
            return equippable != null && 
                equippable.slot() == EquipmentSlot.HEAD ? !stack.is(Items.PLAYER_HEAD) && 
                !stack.is(Items.CARVED_PUMPKIN) && 
                !stack.is(Items.JACK_O_LANTERN) && 
                !isJackHead(stack) && 
                !isSuperman(stack) : false;
        } else {
            return false;
        }
    }

    public static boolean isSuperman(ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            String var1 = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
            return var1.contains("супер") || var1.contains("superman") || var1.contains("сила супермена");
        } else {
            return false;
        }
    }

    public static boolean isSphere(ItemStack stack) {
        return stack != null && stack.is(Items.PLAYER_HEAD) && !isJackHead(stack) && !isSuperman(stack);
    }

    private int getClassicHelmetTarget(LocalPlayer player) {
        ItemStack itemBySlot = player.getItemBySlot(EquipmentSlot.HEAD);
        String var3 = this.firstHelmet.getValue();
        String var4 = this.secondHelmet.getValue();
        if (itemBySlot.isEmpty()) {
            int classicHelmetSlot = findClassicHelmetSlot(player, var3);
            return classicHelmetSlot >= 0 ? classicHelmetSlot : findClassicHelmetSlot(player, var4);
        } else if (matchesClassicHelmet(itemBySlot, var3)) {
            return findClassicHelmetSlot(player, var4);
        } else if (matchesClassicHelmet(itemBySlot, var4)) {
            return findClassicHelmetSlot(player, var3);
        } else {
            int classicHelmetSlot2 = findClassicHelmetSlot(player, var3);
            return classicHelmetSlot2 >= 0 ? classicHelmetSlot2 : findClassicHelmetSlot(player, var4);
        }
    }

    private static int findBestHelmetSlot(LocalPlayer player) {
        int var1 = -1;
        byte var2 = -1;
        for (int index = 9; index < 45; index++) {
            ItemStack item = player.inventoryMenu.getSlot(index).getItem();
            if (isStandardHelmet(item)) {
                byte var5 = 0;
                if (item.is(Items.NETHERITE_HELMET)) {
                    var5 = 5;
                } else if (item.is(Items.DIAMOND_HELMET)) {
                    var5 = 4;
                } else if (item.is(Items.IRON_HELMET)) {
                    var5 = 3;
                } else if (item.is(Items.CHAINMAIL_HELMET)) {
                    var5 = 2;
                } else if (item.is(Items.GOLDEN_HELMET)) {
                    var5 = 1;
                }
                if (var5 > var2) {
                    var2 = var5;
                    var1 = index;
                }
            }
        }
        return var1;
    }

    @Subscribe
    public void onMouseInput(MouseButtonInputEvent event) {
        if (event.getAction() == 1 && this.swapKey.matchesMouse(event.getButton()) && this.requestSwap()) {
            event.cancel();
        }
    }

    private static boolean matchesClassicHelmet(ItemStack stack, String var1) {
        if (stack != null && !stack.isEmpty()) {
            return switch(var1) {
                case "Голова Джека" ->
                    isJackHead(stack);
                case "Шлем" ->
                    isStandardHelmet(stack);
                case "Супермен" ->
                    isSuperman(stack);
                case "Голова" ->
                    stack.is(Items.PLAYER_HEAD);
                case "Сфера" ->
                    isSphere(stack);
                default ->
                    false;
            };
        } else {
            return false;
        }
    }
}
