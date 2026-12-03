package klodovka.klaifmvp.inventory;

import java.util.function.IntPredicate;
import java.util.function.Predicate;
import klodovka.klaifmvp.event.EventBus;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.screen.ScreenCloseEvent;
import klodovka.klaifmvp.event.screen.ScreenMouseButtonEvent;
import klodovka.klaifmvp.event.screen.ScreenMouseButtonEvent.Action;
import klodovka.klaifmvp.event.screen.ScreenRenderEvent;
import klodovka.klaifmvp.mixin.AbstractContainerScreenAccessor;
import klodovka.klaifmvp.render.RenderContext;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class InventorySlotPicker {

    private String prompt;

    private IntPredicate selected;

    private Predicate<ItemStack> filter;

    private InventoryScreen screen;

    public void open(String prompt, Predicate<ItemStack> filter, IntPredicate selected) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null && 
            client.level != null && 
            client.player.containerMenu == client.player.inventoryMenu && 
            client.player.inventoryMenu.getCarried()
            .isEmpty() && 
            !InventoryActionManager.isBusy()) {
            this.cancel();
            this.prompt = prompt;
            this.filter = filter;
            this.selected = selected;
            this.screen = new InventoryScreen(client.player);
            ClickGuiManager.close(client);
            client.gui.setScreen(this.screen);
            EventBus.subscribe(this);
        }
    }

    @Subscribe(priority = 100)
    public void onClick(ScreenMouseButtonEvent event) {
        if (this.screen != null && event.getScreen() == this.screen && event.getAction() == Action.CLICK) {
            event.cancel();
            if (event.getMouseButtonEvent().button() == 1) {
                Slot hoveredSlot = ((AbstractContainerScreenAccessor) this.screen).getHoveredSlot();
                if (hoveredSlot != null && 
                    hoveredSlot.index >= 9 && 
                    hoveredSlot.index < 45 && 
                    hoveredSlot.hasItem() && 
                    this.filter.test(hoveredSlot.getItem())) {
                    int var3 = hoveredSlot.index;
                    if (this.selected.test(var3)) {
                        this.cancel();
                        Minecraft.getInstance().gui.setScreen(null);
                    }
                }
            }
        }
    }

    // $VF: Removed empty exception range
    @Subscribe
    public void onRender(ScreenRenderEvent event) {
        if (this.screen != null && event.getScreen() == this.screen) {
            Minecraft client = Minecraft.getInstance();
            GuiGraphicsExtractor guiGraphicsExtractor = event.getGuiGraphicsExtractor();
            RenderContext.enter2D(client.gui, guiGraphicsExtractor, client.getDeltaTracker());
            try {
                GuiRenderer.beginFrame();
                SdfFont sdfFont = Fonts.sfPro(500);
                float var5 = ((AbstractContainerScreenAccessor) this.screen).getTopPos() - 28.0F;
                GuiRenderer.text((guiGraphicsExtractor.guiWidth() - sdfFont.measureWidth(this.prompt, 13.0F, 0.0F)) / 2.0F, sdfFont.centeredTextY(var5, 13.0F), 13.0F, this.prompt)
                    .font(sdfFont)
                    .atlasOnly()
                    .color(-329732)
                    .draw();
                GuiRenderer.flush();
            } finally {
                RenderContext.exit2D();
            }
        }
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.cancel();
    }

    public void cancel() {
        EventBus.unsubscribe(this);
        this.screen = null;
        this.filter = null;
        this.selected = null;
    }

    @Subscribe
    public void onClose(ScreenCloseEvent event) {
        if (event.getScreen() == this.screen) {
            this.cancel();
        }
    }
}
