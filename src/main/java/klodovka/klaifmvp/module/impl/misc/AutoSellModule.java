package klodovka.klaifmvp.module.impl.misc;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import klodovka.klaifmvp.automation.AutomationCoordinator;
import klodovka.klaifmvp.automation.AutomationCoordinator.RevocationReason;
import klodovka.klaifmvp.automation.AutomationOwner;
import klodovka.klaifmvp.automation.AutomationPriority;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.autosell.AutoSellInventoryScreen;
import klodovka.klaifmvp.autosell.AutoSellMovementGuard;
import klodovka.klaifmvp.autosell.SellMenuActions;
import klodovka.klaifmvp.autosell.SellMenuActions.Result;
import klodovka.klaifmvp.autosell.SellMenuTitles;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.combat.SentSprintState;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.DisconnectEvent;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.inventory.InventoryActionManager;
import klodovka.klaifmvp.inventory.InventoryCleanup;
import klodovka.klaifmvp.inventory.InventoryClickCoordinator;
import klodovka.klaifmvp.mixin.LocalPlayerSprintAccessor;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.movement.GuiMoveModule;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import klodovka.klaifmvp.setting.ButtonSetting;
import klodovka.klaifmvp.setting.KeySetSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.phys.Vec3;

public final class AutoSellModule extends Module implements AutomationOwner {

    public final ButtonSetting configureSlots;

    private long clickTime;

    private int clickRevision;

    private final List<Transfer> pending;

    private Phase phase;

    private Object tickPlayer;

    private boolean transferred;

    public final KeySetSetting selectedSlots;

    private Object player;

    public final ModeSetting mode = this.register(new ModeSetting("Mode", "DonutSMP", "DonutSMP"));

    private Object connection;

    private Object level;

    private final Queue<Integer> remaining;

    private Vec3 tickStart;

    private final AutoSellMovementGuard stopGate;

    private int revision;

    private Object tickLevel;

    private long nextRun;

    private boolean ready;

    private long deadline;

    private ChestMenu menu;

    private long lastUpdate;

    private int retryBatches;

    public static boolean hideSellScreen(Screen screen) {
        AutoSellModule feature = ModuleManager.INSTANCE.getFeature(AutoSellModule.class);
        if (feature != null && feature.isEnabled() && feature.phase == Phase.OPENING) {
            Minecraft client = Minecraft.getInstance();
            if (feature.sameSession(client) && 
                now() <= feature.deadline && 
                client.gui.screen() == null && 
                !ClickGuiManager.isOpen() && 
                screen instanceof ContainerScreen containerScreen && 
                SellMenuTitles.matchesTitle(screen.getTitle()
                .getString())) {
                feature.menu = containerScreen.getMenu();
                feature.phase = Phase.FILLING;
                feature.deadline = now() + 6000L;
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private Slot findPlayerSlot(int var1) {
        Minecraft client = Minecraft.getInstance();
        for (Slot slot : this.menu.slots) {
            if (slot.container == client.player.getInventory() && slot.getContainerSlot() == var1) {
                return slot;
            }
        }
        return null;
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.reset();
    }

    private void openSlotSelector() {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null && client.level != null) {
            this.finish(1000L);
            if (client.player.containerMenu != client.player.inventoryMenu) {
                ChatMessages.info("AutoSell: закройте текущий контейнер перед выбором слотов.");
            } else {
                ClickGuiManager.close(client);
                client.execute(() -> {
                    if (client.player != null && client.player.containerMenu == client.player.inventoryMenu) {
                        client.setScreenAndShow(new AutoSellInventoryScreen(client.player, this));
                    }
                });
            }
        }
    }

    public static boolean shouldStopMovement() {
        AutoSellModule feature = ModuleManager.INSTANCE.getFeature(AutoSellModule.class);
        return feature != null && feature.isEnabled() && feature.phase != Phase.IDLE && feature.sameSession(Minecraft.getInstance());
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        if (client.player == null || client.level == null || client.gameMode == null) {
            this.reset();
        }
    }

    public static boolean isSlotHighlighted(Slot slot) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null && 
            slot.container == client.player.getInventory() && 
            slot.getContainerSlot() >= 0 && 
            slot.getContainerSlot() < 36) {
            if (client.gui.screen() instanceof AutoSellInventoryScreen autoSellInventoryScreen) {
                return autoSellInventoryScreen.isSelected(slot.getContainerSlot());
            } else {
                AutoSellModule feature = ModuleManager.INSTANCE.getFeature(AutoSellModule.class);
                return feature != null && feature.isEnabled() && feature.selectedSlots.getValue().contains(slot.getContainerSlot());
            }
        } else {
            return false;
        }
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        this.reset();
    }

    private void reset() {
        AutomationCoordinator.INSTANCE.release(this);
        this.phase = Phase.IDLE;
        this.menu = null;
        this.player = null;
        this.level = null;
        this.connection = null;
        this.remaining.clear();
        this.pending.clear();
        this.ready = this.transferred = false;
        this.revision = 0;
        this.retryBatches = 0;
        this.stopGate.reset();
        this.tickStart = null;
        this.tickPlayer = this.tickLevel = null;
    }

    public AutoSellModule() {
        super("AutoSell", "Продажа предметов из выбранных слотов через /sell", ModuleCategory.MISC, -1);
        this.selectedSlots = this.register(new KeySetSetting("Sell Slots"));
        this.configureSlots = this.register(new ButtonSetting("Set Slots", "Установить слоты", this::openSlotSelector).fullWidth());
        this.phase = Phase.IDLE;
        this.remaining = new ArrayDeque<>();
        this.pending = new ArrayList<>();
        this.stopGate = new AutoSellMovementGuard();
    }

    @Override
    public void onDisable() {
        this.finish(0L);
    }

    private int findConfirmation() {
        int var1 = this.menu.getRowCount() * 9;
        for (int index = 0; index < var1; index++) {
            ItemStack item = this.menu.getSlot(index).getItem();
            if (!item.isEmpty()) {
                if (SellMenuTitles.isConfirmation(item.getHoverName().getString())) {
                    return index;
                }
                ItemLore itemLore = item.get(DataComponents.LORE);
                if (itemLore != null && itemLore.lines().stream().anyMatch(text -> SellMenuTitles.isConfirmation(text.getString()))) {
                    return index;
                }
            }
        }
        return -1;
    }

    private void finish(long var1) {
        Minecraft client = Minecraft.getInstance();
        ChestMenu chestMenu = this.menu;
        boolean var5 = chestMenu != null && this.sameSession(client) && client.player.containerMenu == chestMenu;
        this.reset();
        this.nextRun = now() + var1;
        if (var5) {
            client.player.connection.send(new ServerboundContainerClosePacket(chestMenu.containerId));
            client.player.containerMenu = client.player.inventoryMenu;
        }
    }

    private void fail(String var1) {
        ChatMessages.info("AutoSell: " + var1);
        this.finish(10000L);
    }

    @Override
    public void onAutomationRevoked(RevocationReason revocationReason) {
        if (revocationReason == RevocationReason.PREEMPTED) {
            this.finish(2000L);
        } else {
            this.reset();
        }
    }

    private boolean busy() {
        return InventoryActionManager.isBusy() || 
            GuiMoveModule.isClickPipelineBusy() || 
            InventoryCleanup.blocksInventoryOperations() || 
            AutomationCoordinator.INSTANCE.isClaimedByOther(this, AutomationResource.INVENTORY) || 
            AutomationCoordinator.INSTANCE.isClaimedByOther(this, AutomationResource.SCREEN) || 
            AutomationCoordinator.INSTANCE.isClaimedByOther(this, AutomationResource.MOVEMENT);
    }

    private boolean sameSession(Minecraft client) {
        return this.player == client.player && 
            this.level == client.level && 
            client.player != null && 
            this.connection == client.player.connection;
    }

    public static void serverMenuUpdated(int var0, boolean var1) {
        AutoSellModule feature = ModuleManager.INSTANCE.getFeature(AutoSellModule.class);
        if (feature != null && 
            feature.isEnabled() && 
            feature.menu != null && 
            feature.menu.containerId == var0 && 
            feature.sameSession(Minecraft.getInstance())) {
            feature.revision++;
            feature.lastUpdate = now();
            feature.ready |= var1;
        }
    }

    private static long now() {
        return System.nanoTime() / 1000000L;
    }

    private void tickSale(Minecraft client) {
        long clickTime = now();
        if (client.player == null || client.level == null || client.gameMode == null) {
            this.reset();
        } else if (this.phase != Phase.IDLE && !this.sameSession(client)) {
            this.reset();
            this.nextRun = clickTime + 2000L;
        } else if (this.phase == Phase.IDLE) {
            if (clickTime >= this.nextRun && 
                client.gui.screen() == null && 
                !ClickGuiManager.isOpen() && 
                !this.busy() && 
                this.stopGate.isReady() && 
                client.player.isAlive() && 
                client.player.containerMenu == client.player.inventoryMenu && 
                client.player.inventoryMenu.getCarried()
                .isEmpty()) {
                this.remaining.clear();
                this.selectedSlots.getValue()
                    .stream()
                    .sorted()
                    .filter(var1x -> !client.player.getInventory()
                    .getItem(var1x)
                    .isEmpty())
                    .forEach(this.remaining::add);
                if (!this.remaining.isEmpty()) {
                    if (AutomationCoordinator.INSTANCE.acquire(
                        this, 
                        AutomationPriority.BACKGROUND, 
                        AutomationResource.INVENTORY, 
                        AutomationResource.SCREEN, 
                        AutomationResource.MOVEMENT)) {
                        this.player = client.player;
                        this.level = client.level;
                        this.connection = client.player.connection;
                        this.phase = Phase.OPENING;
                        this.deadline = clickTime + 6000L;
                        client.player.connection.sendCommand("sell");
                    }
                }
            }
        } else if (this.phase == Phase.OPENING) {
            if (clickTime > this.deadline) {
                this.fail("меню /sell не открылось.");
            } else if (client.gui.screen() != null || ClickGuiManager.isOpen()) {
                this.finish(2000L);
            }
        } else if (client.player.containerMenu != this.menu) {
            this.reset();
            this.nextRun = clickTime + 300L;
        } else if (client.gui.screen() != null || ClickGuiManager.isOpen() || !client.player.isAlive()) {
            this.finish(2000L);
        } else if (this.phase == Phase.CONFIRMING) {
            if (this.revision > this.clickRevision && clickTime - this.lastUpdate >= 100L) {
                this.finish(300L);
            } else if (clickTime > this.deadline) {
                this.fail("сервер не подтвердил продажу.");
            }
        } else if (clickTime > this.deadline) {
            this.fail("сервер не подтвердил перенос предметов.");
        } else if (this.ready && 
            this.stopGate.isReady() && 
            !this.busy() && 
            this.menu.getCarried()
            .isEmpty() && 
            clickTime - this.lastUpdate >= 100L) {
            int confirmation = this.findConfirmation();
            if (confirmation >= 0) {
                if (!this.pending.isEmpty()) {
                    boolean var5 = false;
                    for (Transfer transfer : this.pending) {
                        ItemStack item = this.menu.getSlot(transfer.menuSlot()).getItem();
                        boolean sameItemSameComponents = ItemStack.isSameItemSameComponents(item, transfer.before());
                        Result result = SellMenuActions.evaluate(
                            this.clickRevision, 
                            this.revision, 
                            clickTime - this.clickTime, 
                            clickTime - this.lastUpdate, 
                            sameItemSameComponents, 
                            transfer.before()
                            .getCount(), 
                            item.getCount());
                        if (result == Result.WAITING) {
                            return;
                        }
                        if (!item.isEmpty() && !sameItemSameComponents) {
                            this.fail("содержимое выбранного слота изменилось во время переноса.");
                            return;
                        }
                        if (result == Result.ACCEPTED) {
                            this.transferred = true;
                        } else {
                            var5 = true;
                        }
                        if (!item.isEmpty()) {
                            this.remaining.add(transfer.inventorySlot());
                        }
                    }
                    this.pending.clear();
                    this.retryBatches = var5 ? this.retryBatches + 1 : 0;
                    if (this.retryBatches >= 3) {
                        this.fail("сервер отклоняет перенос предметов.");
                        return;
                    }
                    this.deadline = clickTime + 6000L;
                }
                this.clickRevision = this.revision;
                SellMenuActions.drainSlots(this.remaining, inventorySlot -> {
                    Slot playerSlot = this.findPlayerSlot(inventorySlot);
                    if (playerSlot == null || !playerSlot.hasItem()) {
                        return true;
                    } else if (!this.hasSpaceFor(playerSlot.getItem())) {
                        return false;
                    } else {
                        this.pending.add(new Transfer(inventorySlot, playerSlot.index, playerSlot.getItem().copy()));
                        InventoryClickCoordinator.click(
                            client.gameMode, 
                            this.menu.containerId, 
                            playerSlot.index, 
                            0, 
                            ContainerInput.QUICK_MOVE, 
                            client.player);
                        return true;
                    }
                });
                if (!this.pending.isEmpty()) {
                    this.clickTime = clickTime;
                } else if (!this.transferred) {
                    this.finish(3000L);
                } else {
                    this.phase = Phase.CONFIRMING;
                    this.clickRevision = this.revision;
                    this.deadline = clickTime + 6000L;
                    InventoryClickCoordinator.click(
                        client.gameMode, 
                        this.menu.containerId, 
                        confirmation, 
                        0, 
                        ContainerInput.PICKUP, 
                        client.player);
                }
            }
        }
    }

    @Override
    public void onEnable() {
        this.reset();
        this.nextRun = 0L;
        if (this.selectedSlots.getValue().isEmpty()) {
            ChatMessages.info("AutoSell: сначала нажмите «Установить слоты».");
        }
    }

    private boolean hasSpaceFor(ItemStack stack) {
        for (int index = 0; index < this.menu.getRowCount() * 9; index++) {
            Slot slot = this.menu.getSlot(index);
            ItemStack item = slot.getItem();
            if (slot.mayPlace(stack) && 
                (item.isEmpty() || 
                ItemStack.isSameItemSameComponents(item, stack) && 
                item.getCount() < slot.getMaxStackSize(stack))) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasMovementInput(Input input) {
        return input.forward() || input.backward() || input.left() || input.right() || input.jump() || input.shift();
    }

    @Subscribe(priority = -10000)
    public void onPlayerTick(PlayerTickEvent event) {
        Minecraft client = Minecraft.getInstance();
        if (event.getPlayer() == client.player && client.level != null) {
            LocalPlayer tickPlayer = event.getPlayer();
            if (event.isPre()) {
                this.tickStart = tickPlayer.position();
                this.tickPlayer = tickPlayer;
                this.tickLevel = client.level;
                if (shouldStopMovement()) {
                    tickPlayer.setSprinting(false);
                    if (tickPlayer instanceof LocalPlayerSprintAccessor localPlayerSprintAccessor) {
                        localPlayerSprintAccessor.daamky$setSprintTriggerTime(0);
                        if (SentSprintState.isServerSprinting()) {
                            localPlayerSprintAccessor.daamky$setWasSprinting(true);
                        }
                    }
                }
            } else if (this.tickStart != null && this.tickPlayer == tickPlayer && this.tickLevel == client.level) {
                Vec3 deltaMovement = tickPlayer.getDeltaMovement();
                double var5 = tickPlayer.onGround() ? 0.0 : deltaMovement.y;
                this.stopGate.tick(hasMovementInput(tickPlayer.input.keyPresses) || 
                    tickPlayer.isPassenger(), tickPlayer.isSprinting() || 
                    SentSprintState.isServerSprinting(), tickPlayer.position()
                    .distanceToSqr(this.tickStart), deltaMovement.horizontalDistanceSqr() + var5 * var5);
                this.tickStart = null;
                this.tickSale(client);
            } else {
                this.stopGate.reset();
            }
        }
    }

    static enum Phase {

        IDLE, OPENING, FILLING, CONFIRMING
    }

    record Transfer(int inventorySlot, int menuSlot, ItemStack before) {
    }
}
