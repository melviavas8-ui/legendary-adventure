package klodovka.klaifmvp.inventory;

import java.util.ArrayDeque;
import java.util.Deque;
import klodovka.klaifmvp.automation.AutomationCoordinator;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent.Phase;
import klodovka.klaifmvp.event.screen.ScreenCloseEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.EnderChestBlock;

public final class ChestQuickActions {

    private ContainerScreen screen;

    private Button[] buttons;

    private long pendingPhysicalChestOpenAt;

    private ChestMenu menu;

    private ContainerScreen authorizedScreen;

    private Action action;

    private final Deque<Integer> slots = new ArrayDeque<>();

    public static final ChestQuickActions INSTANCE = new ChestQuickActions();

    @Subscribe
    public void onScreenClose(ScreenCloseEvent event) {
        if (event.getScreen() == this.authorizedScreen) {
            this.authorizedScreen = null;
        }
        if (event.getScreen() == this.screen) {
            this.cancel();
        }
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.cancel();
        this.pendingPhysicalChestOpenAt = 0L;
        this.authorizedScreen = null;
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        if (this.action != null) {
            Minecraft client = event.getClient();
            LocalPlayer player = client.player;
            if (player != null && 
                client.gameMode != null && 
                client.gui.screen() == this.screen && 
                player.containerMenu == this.menu && 
                this.menu.getCarried()
                .isEmpty()) {
                if (!InventoryActionManager.isBusy() && 
                    !InventoryCleanup.blocksInventoryOperations() && 
                    !AutomationCoordinator.INSTANCE.isClaimed(AutomationResource.INVENTORY)) {
                    while (!this.slots.isEmpty()) {
                        int var4 = this.slots.removeFirst();
                        if (this.menu.isValidSlotIndex(var4) && 
                            this.menu.getSlot(var4)
                            .hasItem() && 
                            this.menu.getSlot(var4)
                            .mayPickup(player)) {
                            InventoryClickCoordinator.click(
                                client.gameMode, 
                                this.menu.containerId, 
                                var4, 
                                this.action.button, 
                                this.action.input, 
                                player);
                            return;
                        }
                    }
                    this.cancel();
                }
            } else {
                this.cancel();
            }
        }
    }

    public boolean consumePhysicalChestOpen(ContainerScreen authorizedScreen) {
        if (authorizedScreen == this.authorizedScreen) {
            return true;
        } else {
            boolean var2 = authorizedScreen != null && 
                authorizedScreen.getMenu()
                .getRowCount() >= 3 && 
                this.pendingPhysicalChestOpenAt != 0L && 
                System.nanoTime() - this.pendingPhysicalChestOpenAt <= 5000000000L;
            this.pendingPhysicalChestOpenAt = 0L;
            if (var2) {
                this.authorizedScreen = authorizedScreen;
            }
            return var2;
        }
    }

    public void toggle(ContainerScreen containerScreen, Action action) {
        if (this.action == action && this.screen == containerScreen) {
            this.cancel();
        } else {
            this.start(containerScreen, action);
        }
    }

    private void cancel() {
        this.action = null;
        this.slots.clear();
        this.updateButtons();
        this.screen = null;
        this.menu = null;
    }

    private void updateButtons() {
        if (this.buttons != null) {
            for (Action action : Action.values()) {
                Button button = this.buttons[action.ordinal()];
                if (button != null) {
                    button.setMessage(Component.literal(action == this.action ? "Стоп" : action.label));
                }
            }
        }
    }

    private void start(ContainerScreen screen, Action action) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null && 
            client.gameMode != null && 
            screen != null && 
            client.gui.screen() == screen && 
            client.player.containerMenu == screen.getMenu() && 
            screen.getMenu()
            .getCarried()
            .isEmpty()) {
            this.screen = screen;
            this.menu = screen.getMenu();
            this.action = action;
            this.slots.clear();
            int var4 = this.menu.getRowCount() * 9;
            int var5 = action == Action.DEPOSIT ? var4 : 0;
            int var6 = action == Action.DEPOSIT ? var4 + 36 : var4;
            for (int index = var5; index < var6 && index < this.menu.slots.size(); index++) {
                this.slots.addLast(index);
            }
            if (this.slots.isEmpty()) {
                this.cancel();
            } else {
                this.updateButtons();
            }
        }
    }

    private ChestQuickActions() {
    }

    public void bindButtons(ContainerScreen containerScreen, Button[] buttons) {
        if (this.screen != containerScreen) {
            this.cancel();
        }
        this.buttons = buttons;
        this.updateButtons();
    }

    @Subscribe
    public void onPacketSend(PacketSendEvent event) {
        if (event.getPhase() == Phase.PRE && event.getPacket() instanceof ServerboundUseItemOnPacket serverboundUseItemOnPacket) {
            Minecraft client = Minecraft.getInstance();
            if (client.level != null) {
                Block block = client.level.getBlockState(serverboundUseItemOnPacket.hitResult().getBlockPos()).getBlock();
                if (block instanceof ChestBlock || block instanceof EnderChestBlock) {
                    this.pendingPhysicalChestOpenAt = System.nanoTime();
                }
            }
        }
    }

    public static enum Action {

        TAKE("Забрать всё", ContainerInput.QUICK_MOVE, 0), DEPOSIT("Выложить всё", ContainerInput.QUICK_MOVE, 0), DROP("Выкинуть всё", ContainerInput.THROW, 1);

        private final ContainerInput input;

        private final String label;

        private final int button;

        private Action(String label, ContainerInput input, int button) {
            this.label = label;
            this.input = input;
            this.button = button;
        }
    }
}
