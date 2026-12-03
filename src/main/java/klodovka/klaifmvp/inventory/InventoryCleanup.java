package klodovka.klaifmvp.inventory;

import java.util.ArrayDeque;
import java.util.Deque;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.screen.ScreenCloseEvent;
import klodovka.klaifmvp.i18n.Translations;
import klodovka.klaifmvp.module.impl.movement.GuiMoveModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.InventoryMenu;

public final class InventoryCleanup implements MinecraftAccess {

    private Button button;

    private InventoryScreen screen;

    private final Deque<Integer> slots = new ArrayDeque<>();

    private boolean running;

    private InventoryMenu menu;

    public static final InventoryCleanup INSTANCE = new InventoryCleanup();

    @Subscribe
    public void onScreenClose(ScreenCloseEvent event) {
        if (event.getScreen() == this.screen) {
            this.cancel();
        }
    }

    private void finish() {
        this.running = false;
        this.slots.clear();
        this.updateButton();
    }

    private void updateButton() {
        if (this.button != null) {
            this.button.setMessage(Component.literal(Translations.ui(this.running ? "Stop" : "Drop All")));
        }
    }

    public static void bindButton(Button button) {
        INSTANCE.button = button;
        INSTANCE.updateButton();
    }

    private InventoryCleanup() {
    }

    public static void toggle(InventoryScreen inventoryScreen) {
        if (INSTANCE.running) {
            INSTANCE.cancel();
        } else {
            INSTANCE.start(inventoryScreen);
        }
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.cancel();
    }

    public static boolean blocksInventoryOperations() {
        return INSTANCE.running || GuiMoveModule.isClickPipelineBusy();
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        if (this.running) {
            Minecraft client = event.getClient();
            if (client != null && 
                client.player != null && 
                client.gui.screen() == this.screen && 
                client.player.containerMenu == this.menu && 
                !InventoryClicks.hasCarriedItem()) {
                if (!InventoryActionManager.isBusy()) {
                    while (!this.slots.isEmpty()) {
                        int var3 = this.slots.removeFirst();
                        if (this.menu.isValidSlotIndex(var3) && this.menu.getSlot(var3).hasItem()) {
                            InventoryClicks.dropStack(var3);
                            return;
                        }
                    }
                    this.finish();
                }
            } else {
                this.cancel();
            }
        }
    }

    private void cancel() {
        this.finish();
        this.screen = null;
        this.menu = null;
        this.button = null;
    }

    private void start(InventoryScreen screen) {
        Minecraft client = Minecraft.getInstance();
        if (client != null && 
            client.player != null && 
            screen != null && 
            client.player.containerMenu == screen.getMenu() && 
            !InventoryClicks.hasCarriedItem() && 
            !InventoryActionManager.isBusy()) {
            this.screen = screen;
            this.menu = screen.getMenu();
            this.slots.clear();
            for (int index = 0; index < this.menu.slots.size(); index++) {
                if (this.menu.getSlot(index).hasItem()) {
                    this.slots.addLast(index);
                }
            }
            this.running = !this.slots.isEmpty();
            this.updateButton();
        }
    }
}
