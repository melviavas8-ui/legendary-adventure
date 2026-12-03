package klodovka.klaifmvp.module.impl.combat;

import com.google.gson.JsonElement;
import java.util.Objects;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.input.KeyboardInputEvent;
import klodovka.klaifmvp.event.input.MouseButtonInputEvent;
import klodovka.klaifmvp.hud.NotificationsHud;
import klodovka.klaifmvp.i18n.Translations;
import klodovka.klaifmvp.inventory.InventoryActionManager;
import klodovka.klaifmvp.inventory.InventorySlotPicker;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ButtonSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.MouseBindSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ArrowSwapModule extends Module {

    public final NumberSetting secondSlot;

    public final NumberSetting firstSlot;

    public final MouseBindSetting swapKey;

    public final ModeSetting swapMode;

    public final ButtonSetting firstButton;

    public final ButtonSetting secondButton;

    public final BooleanSetting notifications;

    private final InventorySlotPicker picker = new InventorySlotPicker();

    public ArrowSwapModule() {
        super("ArrowSwap", "Меняет стрелы между двумя выбранными слотами", ModuleCategory.COMBAT, -1);
        this.swapKey = this.register(new MouseBindSetting("Бинд", -1));
        this.firstButton = this.register(new ButtonSetting("Первый слот", () -> this.slotLabel(true), () -> this.beginPick(true)));
        this.secondButton = this.register(new ButtonSetting("Второй слот", () -> this.slotLabel(false), () -> this.beginPick(false)));
        this.swapMode = this.register(new ModeSetting("Тип свапа", "Быстрый", "Быстрый", "Обход") {

            {
                Objects.requireNonNull(ArrowSwapModule.this);
            }

            @Override
            public String readValue(JsonElement element) {
                String asString = element.getAsString();
                if ("Обычный".equalsIgnoreCase(asString) || "Быстрый".equalsIgnoreCase(asString)) {
                    return "Быстрый";
                } else {
                    return !"Обход".equalsIgnoreCase(asString) && !"Обход".equalsIgnoreCase(asString) ? super.readValue(element) : "Обход";
                }
            }
        });
        this.firstSlot = this.register(new NumberSetting(
            "Первый слот ID", 
            -1.0, 
            -1.0, 
            44.0, 
            1.0, 
            "").configKey("firstSlot")
            .visibleWhen(() -> false));
        this.secondSlot = this.register(new NumberSetting(
            "Второй слот ID", 
            -1.0, 
            -1.0, 
            44.0, 
            1.0, 
            "").configKey("secondSlot")
            .visibleWhen(() -> false));
        this.notifications = this.register(new BooleanSetting("Notifications", true));
    }

    @Override
    public void onDisable() {
        this.picker.cancel();
        InventoryActionManager.cancelSlotSwap(this);
    }

    private String slotLabel(boolean var1) {
        int var2 = (var1 ? this.firstSlot : this.secondSlot).getValue().intValue();
        return var2 >= 9 ? "Слот " + var2 : "Кнопка";
    }

    @Subscribe
    public void onMouseInput(MouseButtonInputEvent event) {
        if (event.getAction() == 1 && this.swapKey.matchesMouse(event.getButton()) && this.requestSwap()) {
            event.cancel();
        }
    }

    private void beginPick(boolean var1) {
        this.picker.open("ArrowSwap: нажмите на стрелы — " + (var1 ? "первый" : "второй") + " слот (Esc — отмена)", ArrowSwapModule::isArrow, var2 -> {
            NumberSetting numberSetting = var1 ? this.firstSlot : this.secondSlot;
            NumberSetting numberSetting2 = var1 ? this.secondSlot : this.firstSlot;
            if (var2 == numberSetting2.getValue().intValue()) {
                return false;
            } else {
                numberSetting.setValue((double) var2);
                return true;
            }
        });
    }

    public static boolean isArrow(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ArrowItem;
    }

    @Subscribe
    public void onKeyboardInput(KeyboardInputEvent event) {
        if (event.getAction() == 1 && this.swapKey.matches(event.getKey()) && this.requestSwap()) {
            event.cancel();
        }
    }

    private boolean requestSwap() {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null && client.gui.screen() == null && !ClickGuiManager.isOpen()) {
            int slotSwapFirst = this.firstSlot.getValue().intValue();
            int slotSwapSecond = this.secondSlot.getValue().intValue();
            if (slotSwapFirst != slotSwapSecond && slotSwapFirst >= 9 && slotSwapSecond >= 9 && slotSwapFirst < 45 && slotSwapSecond < 45) {
                ItemStack item = client.player.inventoryMenu.getSlot(slotSwapFirst).getItem();
                ItemStack item2 = client.player.inventoryMenu.getSlot(slotSwapSecond).getItem();
                return (item.isEmpty() || 
                    isArrow(item)) && 
                    (item2.isEmpty() || 
                    isArrow(item2)) ? InventoryActionManager.swapSlots(
                    this, 
                    slotSwapFirst, 
                    slotSwapSecond, 
                    this.swapMode.is("Обход"), 
                    var1x -> {
                    if (var1x && this.notifications.getValue()) {
                        NotificationsHud.item(new ItemStack(Items.ARROW), Translations.localized("Swapped arrows", "Свапнул стрелы"));
                    }
                }) : false;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }
}
