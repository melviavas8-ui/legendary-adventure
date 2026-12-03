package klodovka.klaifmvp.autosell;

import java.util.HashSet;
import java.util.Set;
import klodovka.klaifmvp.module.impl.misc.AutoSellModule;
import klodovka.klaifmvp.render.RenderContext;
import klodovka.klaifmvp.render.font.Fonts;
import klodovka.klaifmvp.render.font.SdfFont;
import klodovka.klaifmvp.render.gui.GuiRenderer;
import klodovka.klaifmvp.render.gui.TextAlignment;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

public final class AutoSellInventoryScreen extends InventoryScreen {

    private final AutoSellModule feature;

    private final Set<Integer> selected;

    @Override
    public boolean keyPressed(KeyEvent keyEvent) {
        if (keyEvent.key() == 41 || this.minecraft.options.keyInventory.matches(keyEvent)) {
            this.onClose();
        }
        return true;
    }

    // $VF: Removed empty exception range
    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphicsExtractor, int var2, int var3, float var4) {
        super.extractRenderState(guiGraphicsExtractor, var2, var3, var4);
        RenderContext.enter2D(this.minecraft.gui, guiGraphicsExtractor, this.minecraft.getDeltaTracker());
        try {
            GuiRenderer.beginFrame();
            this.clientText("AutoSell · выберите слоты", Math.max(12, this.topPos - 24), 10.0F, -1);
            this.clientText("ЛКМ — выбрать · ПКМ — убрать", this.topPos + this.imageHeight + 12, 9.0F, -2692648);
            this.clientText("ESC — сохранить и закрыть · выбрано: " + this.selected.size(), this.topPos + this.imageHeight + 25, 9.0F, -4799816);
            GuiRenderer.flush();
        } finally {
            RenderContext.exit2D();
        }
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent mouseEvent) {
        return true;
    }

    private void clientText(String var1, float var2, float size, int color) {
        SdfFont fontForText = Fonts.getFontForText(var1, 500);
        GuiRenderer.text(this.width / 2.0F, fontForText.centeredTextY(var2, size), size, var1)
            .font(fontForText)
            .align(TextAlignment.CENTER)
            .color(color)
            .draw();
    }

    @Override
    protected void slotClicked(Slot slot, int var2, int var3, ContainerInput containerInput) {
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent mouseEvent, boolean var2) {
        for (Slot slot : this.menu.slots) {
            if (slot.container == this.minecraft.player.getInventory() && slot.getContainerSlot() < 36) {
                double var5 = mouseEvent.x() - this.leftPos - slot.x;
                double var7 = mouseEvent.y() - this.topPos - slot.y;
                if (var5 >= 0.0 && var5 < 16.0 && var7 >= 0.0 && var7 < 16.0) {
                    if (mouseEvent.button() == 1) {
                        this.selected.add(slot.getContainerSlot());
                    } else if (mouseEvent.button() == 3) {
                        this.selected.remove(slot.getContainerSlot());
                    }
                    break;
                }
            }
        }
        return true;
    }

    public boolean isSelected(int var1) {
        return this.selected.contains(var1);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent mouseEvent, double var2, double var4) {
        return true;
    }

    @Override
    public void removed() {
        this.feature.selectedSlots.setValue(Set.copyOf(this.selected));
        super.removed();
    }

    public AutoSellInventoryScreen(Player player, AutoSellModule feature) {
        super(player);
        this.feature = feature;
        this.selected = new HashSet<>(feature.selectedSlots.getValue());
    }
}
