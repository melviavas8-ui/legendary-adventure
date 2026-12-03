package klodovka.klaifmvp.module.impl.combat;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.Objects;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.automation.AutomationCoordinator;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.config.MenuConfig;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.input.KeyboardInputEvent;
import klodovka.klaifmvp.event.input.KeyboardMovementEvent;
import klodovka.klaifmvp.event.input.MouseButtonInputEvent;
import klodovka.klaifmvp.event.render.Render2DEvent;
import klodovka.klaifmvp.event.screen.ScreenCloseEvent;
import klodovka.klaifmvp.event.screen.ScreenMouseButtonEvent;
import klodovka.klaifmvp.event.screen.ScreenMouseButtonEvent.Action;
import klodovka.klaifmvp.event.screen.ScreenRenderEvent;
import klodovka.klaifmvp.hud.NotificationsHud;
import klodovka.klaifmvp.inventory.InventoryActionManager;
import klodovka.klaifmvp.inventory.InventoryClicks;
import klodovka.klaifmvp.mixin.AbstractContainerScreenAccessor;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.render.AccentColors;
import klodovka.klaifmvp.render.RenderContext;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.MouseBindSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.util.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3x2fStack;

public final class AutoSwapModule extends Module implements MinecraftAccess {

    private final ItemStack[] assignedStacks;

    private int hoveredSlot;

    private int pendingContainerSlot;

    private static final int MAX_SLOTS = 8;

    private static final String CONFIG_KEY_PREFIX = "autoswap.item.";

    public final BooleanSetting notifications;

    public final BooleanSetting strict;

    public final MouseBindSetting swapKey;

    private static final int BYPASS_STILL_TICKS = 2;

    private static final float PIE_INNER = 48.0F;

    private static final float PIE_OUTER = 120.0F;

    public final ModeSetting secondItem;

    public final BooleanSetting ignoreVanillaTotems;

    private static final int INVENTORY_SLOTS_END = 45;

    private int pickTargetSlot;

    private final Item[] assignedItems;

    public final NumberSetting slots;

    public final ModeSetting firstItem;

    private static final String STACK_CONFIG_KEY_PREFIX = "autoswap.stack.";

    private int freezeTicks;

    private static final float PIE_ICON = 24.0F;

    public final ModeSetting swapMode;

    public final ModeSetting mode = this.register(new ModeSetting("Мод", "Обычный", "Обычный", "Кольцо"));

    public final MouseBindSetting key = this.register(new MouseBindSetting("Key", -1).visibleWhen(() -> this.mode.is("Кольцо")));

    private static final float PIE_ICON_RING = 84.0F;

    private boolean spaceOpen;

    private static final int INVENTORY_SLOTS_START = 9;

    private boolean assignedLoaded;

    private void applyHoveredSlot(int index) {
        LocalPlayer player = this.player();
        if (player != null && 
            index >= 0 && 
            index < this.slotCount() && 
            !AutomationCoordinator.INSTANCE.isClaimed(AutomationResource.INVENTORY)) {
            int pendingContainerSlot = this.findAssignedSlot(player, index);
            if (pendingContainerSlot >= 0) {
                if (this.swapMode.is("Обход")) {
                    this.pendingContainerSlot = pendingContainerSlot;
                    this.freezeTicks = 2;
                    return;
                }
                this.equipWithNotification(pendingContainerSlot);
            }
        }
    }

    private void setAssignedStack(int index, ItemStack stack) {
        this.ensureAssignedLoaded();
        if (index >= 0 && index < 8) {
            ItemStack stack2 = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
            Item item = stack2.isEmpty() ? null : stack2.getItem();
            this.assignedStacks[index] = stack2;
            this.assignedItems[index] = item;
            String var5 = item == null ? "" : BuiltInRegistries.ITEM.getKey(item).toString();
            String var6 = serializeAssignedStack(stack2);
            MenuConfig.save(json -> {
                json.addProperty("autoswap.item." + index, var5);
                json.addProperty("autoswap.stack." + index, var6);
            });
        }
    }

    private boolean handleBindAction(int var1) {
        if (var1 == 1) {
            if (this.spaceOpen) {
                this.closeSpace();
                return true;
            } else {
                return this.openSpace();
            }
        } else if (var1 == 0 && this.spaceOpen) {
            int index = this.hoveredSlot;
            this.closeSpace();
            this.applyHoveredSlot(index);
            return true;
        } else {
            return var1 == -1 && this.spaceOpen;
        }
    }

    // $VF: Removed empty exception range
    private static void drawPieIcon(
        GuiGraphicsExtractor guiGraphicsExtractor, 
        LocalPlayer player, 
        ItemStack stack, 
        float var3, 
        float var4, 
        int var5) {
        GuiRenderer.flush();
        Matrix3x2fStack pose = guiGraphicsExtractor.pose();
        pose.pushMatrix();
        try {
            pose.translate(var3 - 12.0F, var4 - 12.0F);
            pose.scale(1.5F);
            guiGraphicsExtractor.item(player, stack, 0, 0, var5);
        } finally {
            pose.popMatrix();
        }
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        if (this.pendingContainerSlot != -1) {
            LocalPlayer player = event.getClient().player;
            if (player == null || event.getClient().level == null) {
                this.pendingContainerSlot = -1;
                this.freezeTicks = 0;
            } else if (!InventoryActionManager.isBusy()) {
                if (this.freezeTicks > 0) {
                    this.freezeTicks--;
                    stopPlayerMovement(player);
                }
                if (this.freezeTicks <= 0) {
                    if (this.pendingContainerSlot != -1) {
                        int sourceSlot = this.pendingContainerSlot;
                        this.pendingContainerSlot = -1;
                        if (!AutomationCoordinator.INSTANCE.isClaimed(AutomationResource.INVENTORY)) {
                            this.equipWithNotification(sourceSlot);
                        }
                    }
                }
            }
        }
    }

    private static int findBestFoodSlot(LocalPlayer player) {
        int var1 = -1;
        int var2 = -1;
        for (int index = 9; index < 45; index++) {
            ItemStack item = player.inventoryMenu.getSlot(index).getItem();
            FoodProperties foodProperties = item.get(DataComponents.FOOD);
            if (foodProperties != null && foodProperties.nutrition() > var2) {
                var2 = foodProperties.nutrition();
                var1 = index;
            }
        }
        return var1;
    }

    private int slotCount() {
        return (int) Math.round(this.slots.getValue());
    }

    private static boolean sameVisualItem(ItemStack stack, ItemStack stack2) {
        return !stack2.isEmpty() && 
            stack2.is(stack.getItem()) && 
            Objects.equals(stack.get(DataComponents.ITEM_MODEL), stack2.get(DataComponents.ITEM_MODEL)) && 
            Objects.equals(stack.get(DataComponents.CUSTOM_MODEL_DATA), stack2.get(DataComponents.CUSTOM_MODEL_DATA)) && 
            Objects.equals(stack.get(DataComponents.CUSTOM_NAME), stack2.get(DataComponents.CUSTOM_NAME)) && 
            Objects.equals(stack.get(DataComponents.ITEM_NAME), stack2.get(DataComponents.ITEM_NAME)) && 
            Objects.equals(stack.get(DataComponents.PROFILE), stack2.get(DataComponents.PROFILE)) && 
            Objects.equals(stack.get(DataComponents.CUSTOM_DATA), stack2.get(DataComponents.CUSTOM_DATA)) && 
            Objects.equals(stack.get(DataComponents.POTION_CONTENTS), stack2.get(DataComponents.POTION_CONTENTS)) && 
            Objects.equals(stack.get(DataComponents.DYED_COLOR), stack2.get(DataComponents.DYED_COLOR)) && 
            Objects.equals(stack.get(DataComponents.TRIM), stack2.get(DataComponents.TRIM)) && 
            Objects.equals(stack.get(DataComponents.EQUIPPABLE), stack2.get(DataComponents.EQUIPPABLE)) && 
            Objects.equals(stack.get(DataComponents.ENCHANTMENTS), stack2.get(DataComponents.ENCHANTMENTS)) && 
            Objects.equals(stack.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE), stack2.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE));
    }

    private int getClassicOffhandTarget(LocalPlayer player) {
        ItemStack offhandItem = player.getOffhandItem();
        Item item = classicItem(this.firstItem.getValue());
        Item item2 = classicItem(this.secondItem.getValue());
        if (offhandItem.isEmpty()) {
            int classicItemSlot = this.findClassicItemSlot(player, item);
            return classicItemSlot >= 0 ? classicItemSlot : this.findClassicItemSlot(player, item2);
        } else {
            boolean var5 = item == null ? isFoodStack(offhandItem) : offhandItem.is(item);
            boolean var6 = item2 == null ? isFoodStack(offhandItem) : offhandItem.is(item2);
            if (var5) {
                return this.findClassicItemSlot(player, item2);
            } else if (var6) {
                return this.findClassicItemSlot(player, item);
            } else {
                int classicItemSlot2 = this.findClassicItemSlot(player, item);
                return classicItemSlot2 >= 0 ? classicItemSlot2 : this.findClassicItemSlot(player, item2);
            }
        }
    }

    @Subscribe
    public void onRender2D(Render2DEvent event) {
        if (this.spaceOpen) {
            if (!this.mode.is("Кольцо")) {
                this.closeSpace();
            } else {
                Minecraft client = event.getClient();
                LocalPlayer player = client.player;
                if (player != null && client.gui.screen() == null && !ClickGuiManager.isOpen()) {
                    GuiGraphicsExtractor guiGraphicsExtractor = event.getGuiGraphicsExtractor();
                    int var5 = this.slotCount();
                    float scaledXPos = (float) client.mouseHandler.getScaledXPos(client.getWindow());
                    float scaledYPos = (float) client.mouseHandler.getScaledYPos(client.getWindow());
                    float var8 = guiGraphicsExtractor.guiWidth() / 2.0F;
                    float var9 = guiGraphicsExtractor.guiHeight() / 2.0F;
                    this.hoveredSlot = this.pieSelection(scaledXPos - var8, scaledYPos - var9, var5);
                    float width = 240.0F;
                    GuiRenderer.rect(var8 - 120.0F, var9 - 120.0F, width, width)
                        .radius(120.0F)
                        .color(-886035416)
                        .border(2.0F, -450288608)
                        .draw();
                    if (this.hoveredSlot >= 0) {
                        Matrix3x2fStack pose = guiGraphicsExtractor.pose();
                        pose.pushMatrix();
                        try {
                            pose.translate(var8, var9);
                            pose.rotate((float) (this.hoveredSlot * Math.PI * 2.0 / var5));
                            GuiRenderer.texture(
                                -120.0F, 
                                -120.0F, 
                                width, 
                                width, 
                                Identifier.parse("daamky:textures/emote/sector_" + var5 + ".svg"))
                                .color(Colors.multiplyAlpha(AccentColors.getAccent(), 0.85F))
                                .draw();
                        } finally {
                            pose.popMatrix();
                        }
                    }
                    GuiRenderer.rect(var8 - 48.0F, var9 - 48.0F, 96.0F, 96.0F).radius(48.0F).color(-1524819689).draw();
                    GuiRenderer.flush();
                    for (int index = 0; index < var5; index++) {
                        float var12 = (float) ((-Math.PI / 2) + index * Math.PI * 2.0 / var5);
                        float var13 = var8 + (float) Math.cos(var12) * 84.0F;
                        float var14 = var9 + (float) Math.sin(var12) * 84.0F;
                        ItemStack assignedStack = this.findAssignedStack(player, index);
                        if (assignedStack.isEmpty()) {
                            pieText(var13, var14, "Пусто", 11.0F, -1);
                        } else {
                            drawPieIcon(guiGraphicsExtractor, player, assignedStack, var13, var14, index);
                        }
                    }
                    ItemStack offhandItem = player.getOffhandItem();
                    if (!offhandItem.isEmpty()) {
                        drawPieIcon(guiGraphicsExtractor, player, offhandItem, var8, var9, 8);
                    }
                    pieText(
                        var8, 
                        var9 - 120.0F - 20.0F, 
                        "Наведитесь и отпустите " + this.key.getDisplayValue() + " для свапа", 
                        13.0F, 
                        -329732);
                    pieText(var8, var9 + 120.0F + 14.0F, "ЛКМ - добавить, ПКМ - удалить", 13.0F, -329732);
                    GuiRenderer.flush();
                } else {
                    this.closeSpace();
                }
            }
        }
    }

    private int findClassicItemSlot(LocalPlayer player, Item item) {
        if (item == null) {
            return findBestFoodSlot(player);
        } else {
            if (item == Items.TOTEM_OF_UNDYING && this.ignoreVanillaTotems.getValue()) {
                int playerMenuSlot = InventoryClicks.findPlayerMenuSlot(player, stack -> stack.is(Items.TOTEM_OF_UNDYING) && 
                    stack.isEnchanted());
                if (playerMenuSlot >= 0) {
                    return playerMenuSlot;
                }
            }
            return InventoryClicks.findPlayerMenuSlot(player, stack2 -> stack2.is(item));
        }
    }

    private static boolean isFoodStack(ItemStack stack) {
        return !stack.isEmpty() && stack.has(DataComponents.FOOD);
    }

    private static void pieText(float var0, float var1, String var2, float size, int color) {
        SdfFont sdfFont = Fonts.sfPro(500);
        GuiRenderer.text(var0 - sdfFont.measureWidth(var2, size, 0.0F) / 2.0F, sdfFont.centeredTextY(var1, size), size, var2)
            .font(sdfFont)
            .atlasOnly()
            .color(color)
            .draw();
    }

    @Subscribe
    public void onMouseInput(MouseButtonInputEvent event) {
        if (this.mode.is("Обычный")) {
            if (event.getAction() == 1) {
                if (this.swapKey.matchesMouse(event.getButton())) {
                    this.requestClassicOffhandSwap();
                    event.cancel();
                }
            }
        } else if (this.key.matchesMouse(event.getButton()) && this.handleBindAction(event.getAction())) {
            event.cancel();
        } else if (this.spaceOpen) {
            if (event.getAction() == 1 && this.hoveredSlot >= 0) {
                if (event.getButton() == 1) {
                    this.beginAssign(this.hoveredSlot);
                } else if (event.getButton() == 3) {
                    this.setAssignedStack(this.hoveredSlot, ItemStack.EMPTY);
                }
            }
            event.cancel();
        }
    }

    private void requestClassicOffhandSwap() {
        LocalPlayer player = this.player();
        if (player != null && !InventoryActionManager.isBusy() && !AutomationCoordinator.INSTANCE.isClaimed(AutomationResource.INVENTORY)) {
            int pendingContainerSlot = this.getClassicOffhandTarget(player);
            if (pendingContainerSlot >= 0) {
                if (this.swapMode.is("Обход")) {
                    this.pendingContainerSlot = pendingContainerSlot;
                    this.freezeTicks = 2;
                } else {
                    this.equipWithNotification(pendingContainerSlot);
                }
            }
        }
    }

    @Subscribe
    public void onScreenMouseButton(ScreenMouseButtonEvent event) {
        if (this.pickTargetSlot >= 0 && event.getAction() == Action.CLICK && event.getScreen() instanceof InventoryScreen inventoryScreen) {
            Slot hoveredSlot = ((AbstractContainerScreenAccessor) inventoryScreen).getHoveredSlot();
            if (hoveredSlot != null && hoveredSlot.hasItem() && hoveredSlot.index >= 9 && hoveredSlot.index < 45) {
                this.setAssignedStack(this.pickTargetSlot, hoveredSlot.getItem());
                this.pickTargetSlot = -1;
                event.cancel();
                mc.gui.setScreen(null);
            }
        }
    }

    private static void stopPlayerMovement(LocalPlayer player) {
        player.setSprinting(false);
    }

    private static Item classicItem(String var0) {
        return switch(var0) {
            case "Щит" ->
                Items.SHIELD;
            case "Фейерверк" ->
                Items.FIREWORK_ROCKET;
            case "Яблоко" ->
                Items.GOLDEN_APPLE;
            case "Голова" ->
                Items.PLAYER_HEAD;
            case "Любая еда" ->
                null;
            default ->
                Items.TOTEM_OF_UNDYING;
        };
    }

    @Subscribe
    public void onKeyboardInput(KeyboardInputEvent event) {
        if (mc.gui.screen() == null) {
            if (this.mode.is("Обычный")) {
                if (event.getAction() == 1) {
                    if (this.swapKey.matches(event.getKey())) {
                        this.requestClassicOffhandSwap();
                        event.cancel();
                    }
                }
            } else {
                if (this.key.matches(event.getKey()) && this.handleBindAction(event.getAction())) {
                    event.cancel();
                }
            }
        }
    }

    private void closeSpace() {
        if (this.spaceOpen) {
            this.spaceOpen = false;
            this.hoveredSlot = -1;
            if (this.inGame() && this.screen() == null && !ClickGuiManager.isOpen()) {
                mc.mouseHandler.grabMouse();
            }
        }
    }

    private Item assignedItem(int index) {
        this.ensureAssignedLoaded();
        return index >= 0 && index < 8 ? this.assignedItems[index] : null;
    }

    private void equipWithNotification(int sourceSlot) {
        LocalPlayer player = this.player();
        if (player != null) {
            InventoryActionManager.equip(sourceSlot, var2x -> {
                if (var2x && this.isEnabled() && this.notifications.getValue() && player == this.player()) {
                    NotificationsHud.item(player.getOffhandItem());
                }
            });
        }
    }

    private static String serializeAssignedStack(ItemStack stack) {
        if (!stack.isEmpty() && Minecraft.getInstance().level != null) {
            try {
                RegistryOps<JsonElement> registryOps = RegistryOps.create(JsonOps.INSTANCE, Minecraft.getInstance().level.registryAccess());
                return ItemStack.CODEC.encodeStart(registryOps, stack).result().<String>map(JsonElement::toString).orElse("");
            } catch (RuntimeException failure) {
                return "";
            }
        } else {
            return "";
        }
    }

    private boolean openSpace() {
        if (!this.spaceOpen && this.inGame() && this.screen() == null && !ClickGuiManager.isOpen() && mc.mouseHandler.isMouseGrabbed()) {
            mc.mouseHandler.releaseMouse();
            this.spaceOpen = true;
            this.hoveredSlot = -1;
            this.pickTargetSlot = -1;
            return true;
        } else {
            return false;
        }
    }

    public AutoSwapModule() {
        super("AutoSwap", "Pick a hotbar item on screen while holding a key", ModuleCategory.COMBAT, -1);
        this.slots = this.register(new NumberSetting("Slots", 4.0, 2.0, 8.0, 1.0, "").visibleWhen(() -> this.mode.is("Кольцо")));
        this.strict = this.register(new BooleanSetting("Strict", false).visibleWhen(() -> this.mode.is("Кольцо")));
        this.swapKey = this.register(new MouseBindSetting("Кнопка свапа", -1).visibleWhen(() -> this.mode.is("Обычный")));
        this.firstItem = this.register(new ModeSetting(
            "Первый предмет", 
            "Тотем", 
            "Тотем", 
            "Щит", 
            "Фейерверк", 
            "Яблоко", 
            "Любая еда", 
            "Голова").visibleWhen(() -> this.mode.is("Обычный")));
        this.secondItem = this.register(new ModeSetting(
            "Второй предмет", 
            "Голова", 
            "Тотем", 
            "Щит", 
            "Фейерверк", 
            "Яблоко", 
            "Любая еда", 
            "Голова").visibleWhen(() -> this.mode.is("Обычный")));
        this.ignoreVanillaTotems = this.register(new BooleanSetting("Игнор обычных тотемов", true).visibleWhen(() -> this.mode.is("Обычный")));
        this.swapMode = this.register(new ModeSetting("Режим свапа", "Быстрый", "Быстрый", "Обход") {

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
                Objects.requireNonNull(AutoSwapModule.this);
            }
        });
        this.notifications = this.register(new BooleanSetting("Notifications", true));
        this.assignedItems = new Item[8];
        this.assignedStacks = new ItemStack[8];
        this.hoveredSlot = -1;
        this.pickTargetSlot = -1;
        this.pendingContainerSlot = -1;
        this.freezeTicks = 0;
    }

    private void ensureAssignedLoaded() {
        if (!this.assignedLoaded) {
            this.assignedLoaded = true;
            for (int index = 0; index < 8; index++) {
                String string = MenuConfig.getString("autoswap.item." + index, "");
                if (!string.isEmpty()) {
                    Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(string));
                    this.assignedItems[index] = item == Items.AIR ? null : item;
                    String string2 = MenuConfig.getString("autoswap.stack." + index, "");
                    if (!string2.isEmpty() && mc.level != null) {
                        try {
                            RegistryOps<JsonElement> registryOps = RegistryOps.create(JsonOps.INSTANCE, mc.level.registryAccess());
                            ItemStack stack = ItemStack.CODEC.parse(registryOps, JsonParser.parseString(string2))
                                .result()
                                .orElse(ItemStack.EMPTY);
                            if (!stack.isEmpty() && stack.is(item)) {
                                this.assignedStacks[index] = stack.copyWithCount(1);
                            }
                        } catch (RuntimeException failure) {
                        }
                    }
                }
            }
        }
    }

    private static int findItemSlot(LocalPlayer player, Item item) {
        return InventoryClicks.findPlayerMenuSlot(player, stack -> stack.is(item));
    }

    private void beginAssign(int pickTargetSlot) {
        LocalPlayer player = this.player();
        if (player != null) {
            this.pickTargetSlot = pickTargetSlot;
            this.closeSpace();
            mc.gui.setScreen(new InventoryScreen(player));
        }
    }

    @Override
    public void onDisable() {
        this.closeSpace();
        this.pickTargetSlot = -1;
        this.pendingContainerSlot = -1;
        this.freezeTicks = 0;
    }

    // $VF: Removed empty exception range
    @Subscribe
    public void onScreenRender(ScreenRenderEvent event) {
        if (this.pickTargetSlot >= 0 && event.getScreen() instanceof InventoryScreen) {
            Minecraft client = Minecraft.getInstance();
            GuiGraphicsExtractor guiGraphicsExtractor = event.getGuiGraphicsExtractor();
            int topPos = ((AbstractContainerScreenAccessor) event.getScreen()).getTopPos();
            RenderContext.enter2D(client.gui, guiGraphicsExtractor, client.getDeltaTracker());
            try {
                GuiRenderer.beginFrame();
                pieText(guiGraphicsExtractor.guiWidth() / 2.0F, topPos - 34.0F, "Нажмите на нужный вам предмет (AutoSwap)", 13.0F, -329732);
                GuiRenderer.flush();
            } finally {
                RenderContext.exit2D();
            }
        }
    }

    @Subscribe(priority = -100)
    public void onPlayerInput(KeyboardMovementEvent event) {
        if (this.isEnabled()) {
            if (this.swapMode.is("Обход") && (this.freezeTicks > 0 || this.pendingContainerSlot != -1)) {
                event.clearMovement(false, false);
            }
        }
    }

    @Subscribe
    public void onScreenClose(ScreenCloseEvent event) {
        if (event.getScreen() instanceof InventoryScreen) {
            this.pickTargetSlot = -1;
        }
    }

    private int pieSelection(double var1, double var3, int var5) {
        double var6 = Math.hypot(var1, var3);
        if (var6 < 48.0) {
            return -1;
        } else if (this.strict.getValue() && var6 > 120.0) {
            return -1;
        } else {
            double var8 = Math.atan2(var3, var1) + (Math.PI / 2) + Math.PI / var5;
            var8 = (var8 + (Math.PI * 2)) % (Math.PI * 2);
            return (int) (var8 / (Math.PI * 2) * var5);
        }
    }

    private int findAssignedSlot(LocalPlayer player, int index) {
        Item item = this.assignedItem(index);
        if (item == null) {
            return -1;
        } else {
            ItemStack stack = this.assignedStacks[index];
            return stack != null && 
                !stack.isEmpty() ? InventoryClicks.findPlayerMenuSlot(player, stack2 -> sameVisualItem(stack, stack2)) : findItemSlot(player, item);
        }
    }

    private ItemStack findAssignedStack(LocalPlayer player, int index) {
        int assignedSlot = this.findAssignedSlot(player, index);
        if (assignedSlot >= 0) {
            return player.inventoryMenu.getSlot(assignedSlot).getItem();
        } else {
            Item item = this.assignedItem(index);
            ItemStack offhandItem = player.getOffhandItem();
            return item == null || 
                (this.assignedStacks[index] == null ? !offhandItem.is(item) : !sameVisualItem(this.assignedStacks[index], offhandItem)) ? ItemStack.EMPTY : offhandItem;
        }
    }
}
