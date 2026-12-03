package klodovka.klaifmvp.module.impl.misc;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import klodovka.klaifmvp.autosell.AutoSellInventoryScreen;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.screen.ScreenMouseButtonEvent;
import klodovka.klaifmvp.event.screen.ScreenMouseButtonEvent.Action;
import klodovka.klaifmvp.event.screen.ScreenRenderEvent;
import klodovka.klaifmvp.input.InputState;
import klodovka.klaifmvp.inventory.InventoryClicks;
import klodovka.klaifmvp.mixin.AbstractContainerScreenAccessor;
import klodovka.klaifmvp.mixin.KeyMappingAccessor;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class ItemScrollerModule extends Module {

    public final NumberSetting delay = this.register(new NumberSetting("Delay", 50.0, 0.0, 200.0, 5.0, "ms"));

    private int lastSlotIndex = -1;

    private long lastActionAt;

    private static final long MATCH_ALL_THROTTLE_MS = 50L;

    private static boolean isShiftDown(Minecraft client) {
        return InputConstants.isKeyDown(225) || InputConstants.isKeyDown(229);
    }

    private static boolean isDropDown(Minecraft client) {
        KeyMapping map = client.options.keyDrop;
        Key key = ((KeyMappingAccessor) map).getKey();
        return key.getType() == Type.MOUSE ? InputState.isMouseButtonDown(key.getValue()) : InputConstants.isKeyDown(key.getValue());
    }

    private static boolean isCtrlDown(Minecraft client) {
        return InputConstants.isKeyDown(224) || InputConstants.isKeyDown(228);
    }

    private void handleHoverMove(Minecraft client, AbstractContainerScreen<?> abstractContainerScreen, double var3, double var5) {
        Slot hoveredSlot = this.findHoveredSlot(abstractContainerScreen, var3, var5);
        if (hoveredSlot != null) {
            this.handleSlotAction(client, hoveredSlot);
        } else if (!isLmbDown(client) && !isDropDown(client)) {
            this.lastSlotIndex = -1;
        }
    }

    public ItemScrollerModule() {
        super("ItemScroller", "Quickly moves or drops hovered items in containers", ModuleCategory.MISC, -1);
    }

    @Override
    public void onDisable() {
        this.lastSlotIndex = -1;
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        if (!(client.gui.screen() instanceof AutoSellInventoryScreen)) {
            if (client.player != null && client.gameMode != null) {
                if (client.gui.screen() instanceof AbstractContainerScreen abstractContainerScreen) {
                    Slot hoveredSlot = ((AbstractContainerScreenAccessor) abstractContainerScreen).getHoveredSlot();
                    if (hoveredSlot != null) {
                        this.handleSlotAction(client, hoveredSlot);
                    }
                } else {
                    this.lastSlotIndex = -1;
                }
            }
        }
    }

    private void handleMatchAll(
        Minecraft client, 
        LocalPlayer player, 
        AbstractContainerScreen<?> abstractContainerScreen, 
        double var4, 
        double var6) {
        Slot hoveredSlot = this.findHoveredSlot(abstractContainerScreen, var4, var6);
        if (hoveredSlot != null && hoveredSlot.hasItem()) {
            AbstractContainerMenu menu = abstractContainerScreen.getMenu();
            if (menu != null && menu == player.containerMenu) {
                long lastActionAt = System.currentTimeMillis();
                if (lastActionAt - this.lastActionAt >= 50L) {
                    this.lastActionAt = lastActionAt;
                    ItemStack item = hoveredSlot.getItem();
                    for (Slot slot : menu.slots) {
                        if (slot != null && 
                            slot != hoveredSlot && 
                            slot.hasItem() && 
                            slot.container == hoveredSlot.container && 
                            ItemStack.isSameItem(slot.getItem(), item)) {
                            InventoryClicks.quickMoveSlot(slot.index);
                        }
                    }
                    InventoryClicks.quickMoveSlot(hoveredSlot.index);
                }
            }
        }
    }

    private Slot findHoveredSlot(AbstractContainerScreen<?> abstractContainerScreen, double var2, double var4) {
        Slot hoveredSlot = ((AbstractContainerScreenAccessor) abstractContainerScreen).getHoveredSlot();
        if (hoveredSlot != null) {
            return hoveredSlot;
        } else {
            AbstractContainerScreenAccessor abstractContainerScreenAccessor = (AbstractContainerScreenAccessor) abstractContainerScreen;
            int leftPos = abstractContainerScreenAccessor.getLeftPos();
            int topPos = abstractContainerScreenAccessor.getTopPos();
            double var10 = var2 - leftPos;
            double var12 = var4 - topPos;
            AbstractContainerMenu menu = abstractContainerScreen.getMenu();
            if (menu != null) {
                for (Slot slot : menu.slots) {
                    if (var10 >= slot.x && var10 < slot.x + 16 && var12 >= slot.y && var12 < slot.y + 16) {
                        return slot;
                    }
                }
            }
            return null;
        }
    }

    @Subscribe
    public void onScreenRender(ScreenRenderEvent event) {
        if (!(event.getScreen() instanceof AutoSellInventoryScreen)) {
            if (event.getScreen() instanceof AbstractContainerScreen abstractContainerScreen) {
                Minecraft client = Minecraft.getInstance();
                if (client.player != null && client.gameMode != null) {
                    this.handleHoverMove(client, abstractContainerScreen, event.getMouseX(), event.getMouseY());
                }
            }
        }
    }

    private void handleSlotAction(Minecraft client, Slot slot) {
        if (isShiftDown(client) && !isCtrlDown(client)) {
            boolean lmbDown = isLmbDown(client);
            boolean dropDown = isDropDown(client);
            if (!lmbDown && !dropDown) {
                this.lastSlotIndex = -1;
            } else if (!slot.hasItem()) {
                this.lastSlotIndex = slot.index;
            } else {
                long lastActionAt = System.currentTimeMillis();
                long var7 = this.delay.getValue().longValue();
                if (slot.index != this.lastSlotIndex) {
                    if (lastActionAt - this.lastActionAt < var7) {
                        return;
                    }
                } else if (lastActionAt - this.lastActionAt < Math.max(var7, 100L)) {
                    return;
                }
                if (dropDown) {
                    if (InventoryClicks.dropStack(slot.index)) {
                        this.lastSlotIndex = slot.index;
                        this.lastActionAt = lastActionAt;
                    }
                } else if (lmbDown && InventoryClicks.quickMoveSlot(slot.index)) {
                    this.lastSlotIndex = slot.index;
                    this.lastActionAt = lastActionAt;
                }
            }
        } else {
            this.lastSlotIndex = -1;
        }
    }

    private static boolean isLmbDown(Minecraft client) {
        return InputState.isMouseButtonDown(1);
    }

    @Subscribe
    public void onScreenMouseButton(ScreenMouseButtonEvent event) {
        if (!(event.getScreen() instanceof AutoSellInventoryScreen)) {
            if (event.getScreen() instanceof AbstractContainerScreen abstractContainerScreen) {
                Minecraft client = Minecraft.getInstance();
                LocalPlayer player = client.player;
                if (player != null && client.gameMode != null) {
                    if (event.getAction() == Action.RELEASE) {
                        this.lastSlotIndex = -1;
                    } else if (event.getAction() != Action.DRAG) {
                        if (event.getAction() == Action.CLICK && isShiftDown(client) && isCtrlDown(client)) {
                            this.handleMatchAll(
                                client, 
                                player, 
                                abstractContainerScreen, 
                                event.getMouseButtonEvent()
                                .x(), 
                                event.getMouseButtonEvent()
                                .y());
                            event.cancel();
                        }
                    } else {
                        if (isShiftDown(client) && !isCtrlDown(client) && (isLmbDown(client) || isDropDown(client))) {
                            event.cancel();
                            this.handleHoverMove(client, abstractContainerScreen, event.getMouseButtonEvent()
                                .x(), event.getMouseButtonEvent()
                                .y());
                        }
                    }
                }
            }
        }
    }
}
