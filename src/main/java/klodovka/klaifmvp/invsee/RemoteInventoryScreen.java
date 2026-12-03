package klodovka.klaifmvp.invsee;

import klodovka.klaifmvp.mixin.MenuScreensInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityEquipment;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

public final class RemoteInventoryScreen extends Screen {

    private final Screen nativeScreen;

    private final RemoteInventoryClient owner;

    private final MenuType<?> type;

    private final AbstractContainerMenu remoteMenu;

    RemoteInventoryScreen(RemoteInventoryClient owner, InventoryFrame inventoryFrame) {
        super(inventoryFrame.title());
        this.owner = owner;
        Minecraft client = Minecraft.getInstance();
        this.type = BuiltInRegistries.MENU.getValue(inventoryFrame.menuType());
        if (this.type == null) {
            throw new IllegalArgumentException("Тип окна отсутствует в этом клиенте: " + inventoryFrame.menuType());
        } else {
            Inventory inventory = new Inventory(client.player, new EntityEquipment());
            this.remoteMenu = this.type.create(-1, inventory);
            ScreenConstructor screenConstructor = MenuScreensInvoker.daamky$invseeConstructor(this.type);
            if (screenConstructor == null) {
                throw new IllegalArgumentException("Нет экрана для " + inventoryFrame.menuType());
            } else {
                this.nativeScreen = screenConstructor.create(this.remoteMenu, inventory, inventoryFrame.title());
                this.apply(inventoryFrame);
            }
        }
    }

    @Override
    public boolean isInGameUi() {
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent mouseEvent, double var2, double var4) {
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent mouseEvent) {
        return true;
    }

    boolean matches(InventoryFrame inventoryFrame) {
        return this.type == BuiltInRegistries.MENU.getValue(inventoryFrame.menuType()) && this.title.equals(inventoryFrame.title());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean mouseScrolled(double var1, double var3, double var5, double var7) {
        return true;
    }

    @Override
    public void removed() {
        this.owner.screenClosed(this);
    }

    void apply(InventoryFrame inventoryFrame) {
        if (this.remoteMenu.slots.size() != inventoryFrame.items().size()) {
            throw new IllegalArgumentException("Размер окна отправителя не совпадает с типом меню");
        } else {
            this.remoteMenu.initializeContents(0, inventoryFrame.items(), inventoryFrame.carried());
            for (int index = 0; index < inventoryFrame.data().length; index++) {
                this.remoteMenu.setData(index, inventoryFrame.data()[index]);
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent mouseEvent, boolean var2) {
        return true;
    }

    @Override
    protected void init() {
        this.nativeScreen.init(this.width, this.height);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphicsExtractor, int var2, int var3, float var4) {
        this.nativeScreen.extractRenderState(guiGraphicsExtractor, var2, var3, var4);
    }

    @Override
    public boolean keyPressed(KeyEvent keyEvent) {
        if (keyEvent.key() == 41 || this.minecraft.options.keyInventory.matches(keyEvent)) {
            this.onClose();
        }
        return true;
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(null);
    }
}
