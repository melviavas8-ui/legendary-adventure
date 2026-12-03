package klodovka.klaifmvp.module.impl.player;

import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import klodovka.klaifmvp.automation.AuctionLore;
import klodovka.klaifmvp.automation.AutomationCoordinator;
import klodovka.klaifmvp.automation.AutomationCoordinator.RevocationReason;
import klodovka.klaifmvp.automation.AutomationModule;
import klodovka.klaifmvp.automation.AutomationPriority;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.automation.ContainerActions;
import klodovka.klaifmvp.automation.HotbarItems;
import klodovka.klaifmvp.automation.ServerAmounts;
import klodovka.klaifmvp.automation.ServerChatText;
import klodovka.klaifmvp.automation.ServerIdentity;
import klodovka.klaifmvp.automation.mining.AnarchyMenuPage;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.DisconnectEvent;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldJoinEvent;
import klodovka.klaifmvp.event.input.KeyboardInputEvent;
import klodovka.klaifmvp.event.input.MouseButtonInputEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase;
import klodovka.klaifmvp.inventory.InventoryClickCoordinator;
import klodovka.klaifmvp.inventory.InventoryClicks;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.server.ServerAdapters;
import klodovka.klaifmvp.server.ServerProfile;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.MouseBindSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.HashedStack;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;

public final class GriefJoinerModule extends AutomationModule {

    private static final long SPOOKY_ACTION_DELAY_MS = 500L;

    private long targetClickedAtMs;

    private AbstractContainerMenu hiddenMenu;

    private Object hiddenConnection;

    public final NumberSetting grief;

    private boolean joining;

    private static final long MENU_TRANSITION_RETRY_MS = 250L;

    private static final long FULL_SERVER_RETRY_MS = 20000L;

    private long retryAtMs;

    public final NumberSetting speed;

    private long pageClickedAtMs;

    private boolean resourcesClaimed;

    private long lastProgressAtMs;

    private long categoryClickedAtMs;

    private static final long SPOOKY_MENU_TIMEOUT_MS = 5000L;

    private int ownedContainerId;

    private Object hiddenLevel;

    private static final long COMPASS_DELAY_MS = 250L;

    public static final String MODE_SPOOKYTIME = "SpookyTime";

    private int pageBeforeSwitch;

    public final ModeSetting mode = this.register(new ModeSetting("Mode", "ReallyWorld", "ReallyWorld", "SpookyTime"));

    private long lastCompassAtMs;

    public final MouseBindSetting disableKey;

    private long lastClickAtMs;

    private static final long SPOOKY_COMPASS_DELAY_MS = 2000L;

    private boolean serverSelectionDone;

    public final BooleanSetting keepEnabled;

    private static final long MENU_TIMEOUT_MS = 10000L;

    public static final String MODE_REALLYWORLD = "ReallyWorld";

    private String hiddenTitle;

    private LocalPlayer hiddenPlayer;

    @Override
    protected void onPveDisable() {
        this.resetRuntime(true);
    }

    private boolean hasHiddenMenu(Minecraft client) {
        return this.hiddenMenu != null && 
            client.player == this.hiddenPlayer && 
            client.level == this.hiddenLevel && 
            client.player != null && 
            client.player.connection == this.hiddenConnection && 
            client.player.containerMenu == this.hiddenMenu;
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        if (this.joining) {
            Minecraft client = event.getClient();
            LocalPlayer player = client.player;
            if (player != null && client.level != null && client.gameMode != null && this.isSupported(client)) {
                if (this.mode.is("SpookyTime") && this.hasJoinedSpookyTime(client)) {
                    this.setEnabled(false);
                } else {
                    long lastCompassAtMs = System.currentTimeMillis();
                    if (lastCompassAtMs >= this.retryAtMs && this.claimResources()) {
                        if (client.gui.screen() instanceof AbstractContainerScreen abstractContainerScreen && 
                            this.captureSelectorScreen(client, abstractContainerScreen)) {
                            client.gui.setScreen(null);
                        }
                        if (this.hiddenMenu != null && !this.hasHiddenMenu(client)) {
                            this.ownedContainerId = -1;
                            this.clearHiddenMenu();
                        }
                        boolean var8 = player.containerMenu != player.inventoryMenu && 
                            (this.hasHiddenMenu(client) || 
                            client.gui.screen() instanceof AbstractContainerScreen);
                        if (this.targetClickedAtMs != 0L && !var8) {
                            if (this.mode.is("SpookyTime")) {
                                if (lastCompassAtMs - this.targetClickedAtMs >= 5000L) {
                                    this.resetAttempt();
                                }
                                return;
                            }
                            if (AnarchyMenuPage.griefNumber(ServerIdentity.tabHeader(client)) == this.grief.getValue()
                                .intValue() && 
                                !ServerAmounts.containsAny(
                                ServerIdentity.tabHeader(client), 
                                "хаб", 
                                "hub", 
                                "лобби", 
                                "lobby")) {
                                this.completeJoining();
                                return;
                            }
                            if (lastCompassAtMs - this.lastClickAtMs < 250L) {
                                return;
                            }
                        }
                        if (!var8) {
                            this.useCompass(client, player, lastCompassAtMs);
                        } else {
                            AbstractContainerMenu abstractContainerMenu = player.containerMenu;
                            if (abstractContainerMenu != player.inventoryMenu) {
                                this.handleMenu(client, abstractContainerMenu, lastCompassAtMs);
                            }
                        }
                    }
                }
            }
        }
    }

    private boolean claimResources() {
        if (this.resourcesClaimed) {
            return true;
        } else if (!this.claim(AutomationResource.INVENTORY, AutomationResource.SCREEN)) {
            return false;
        } else {
            this.resourcesClaimed = true;
            return true;
        }
    }

    private boolean captureSelectorScreen(Minecraft client, Screen screen) {
        if (this.joining && 
            this.mode.is("ReallyWorld") && 
            client.player != null && 
            client.level != null && 
            this.isSupported(client) && 
            screen instanceof AbstractContainerScreen abstractContainerScreen && 
            abstractContainerScreen.getMenu() != client.player.inventoryMenu && 
            abstractContainerScreen.getMenu() == client.player.containerMenu && 
            AnarchyMenuPage.isSelectorTitle(screen.getTitle()
            .getString()) && 
            this.claimResources()) {
            this.hiddenMenu = abstractContainerScreen.getMenu();
            this.hiddenPlayer = client.player;
            this.hiddenLevel = client.level;
            this.hiddenConnection = client.player.connection;
            this.hiddenTitle = screen.getTitle().getString();
            this.ownedContainerId = this.hiddenMenu.containerId;
            return true;
        } else {
            return false;
        }
    }

    @Subscribe
    public void onMouseInput(MouseButtonInputEvent event) {
        if (this.mode.is("ReallyWorld") && event.getAction() == 1 && this.disableKey.matchesMouse(event.getButton())) {
            this.setEnabled(false);
            event.cancel();
        }
    }

    @Subscribe
    public void onWorldJoin(WorldJoinEvent event) {
        if (this.joining && this.mode.is("ReallyWorld") && this.targetClickedAtMs != 0L) {
            this.completeJoining();
        }
    }

    private boolean hasJoinedSpookyTime(Minecraft client) {
        String var2 = ServerIdentity.tabHeader(client);
        return var2.contains("spookytime") && !ServerAmounts.containsAny(var2, "хаб", "hub", "лобби", "lobby");
    }

    private void useCompass(Minecraft client, LocalPlayer player, long lastCompassAtMs) {
        long var5 = this.mode.is("SpookyTime") ? 2000L : 250L;
        if (lastCompassAtMs - this.lastCompassAtMs >= var5) {
            int playerMenuSlot = InventoryClicks.findPlayerMenuSlot(player, stack -> this.mode.is("SpookyTime") ? stack.is(Items.COMPASS) : isSelectorCompass(stack));
            if (playerMenuSlot >= 0) {
                int selectedSlot = player.getInventory().getSelectedSlot();
                boolean var9 = false;
                int var10;
                if (playerMenuSlot >= 36 && playerMenuSlot <= 44) {
                    var10 = playerMenuSlot - 36;
                } else {
                    if (playerMenuSlot < 9 || playerMenuSlot >= 36 || player.containerMenu != player.inventoryMenu) {
                        return;
                    }
                    ItemStack stack2 = player.getMainHandItem().copy();
                    InventoryClickCoordinator.click(
                        client.gameMode, 
                        player.inventoryMenu.containerId, 
                        playerMenuSlot, 
                        selectedSlot, 
                        ContainerInput.SWAP, 
                        player);
                    if (this.mode.is("SpookyTime") ? !player.getMainHandItem()
                        .is(Items.COMPASS) : !isSelectorCompass(player.getMainHandItem())) {
                        if (ItemStack.matches(player.inventoryMenu.getSlot(playerMenuSlot).getItem(), stack2)) {
                            InventoryClickCoordinator.click(
                                client.gameMode, 
                                player.inventoryMenu.containerId, 
                                playerMenuSlot, 
                                selectedSlot, 
                                ContainerInput.SWAP, 
                                player);
                        }
                        return;
                    }
                    var10 = selectedSlot;
                    var9 = true;
                }
                try {
                    HotbarItems.selectHotbar(player, var10);
                    client.gameMode.useItem(player, InteractionHand.MAIN_HAND);
                    player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                } finally {
                    HotbarItems.selectHotbar(player, selectedSlot);
                    if (var9 && player.containerMenu == player.inventoryMenu) {
                        InventoryClickCoordinator.click(
                            client.gameMode, 
                            player.inventoryMenu.containerId, 
                            playerMenuSlot, 
                            selectedSlot, 
                            ContainerInput.SWAP, 
                            player);
                    }
                }
                this.lastCompassAtMs = lastCompassAtMs;
                this.lastProgressAtMs = lastCompassAtMs;
                this.serverSelectionDone = false;
                this.pageBeforeSwitch = 0;
                this.pageClickedAtMs = 0L;
                this.categoryClickedAtMs = 0L;
            }
        }
    }

    @Subscribe
    public void onKeyboardInput(KeyboardInputEvent event) {
        if (this.mode.is("ReallyWorld") && event.getAction() == 1 && this.disableKey.matches(event.getKey())) {
            this.setEnabled(false);
            event.cancel();
        }
    }

    private static boolean isSelectorCompass(ItemStack stack) {
        return stack.is(Items.COMPASS) || 
            stack.is(Items.RECOVERY_COMPASS) || 
            ServerAmounts.containsAny(AuctionLore.combined(stack), "компас", "выбор сервера");
    }

    private void handleSpookyTimeMenu(Minecraft client, AbstractContainerMenu abstractContainerMenu, long targetClickedAtMs) {
        if (this.targetClickedAtMs == 0L) {
            int containerSlot = ContainerActions.findContainerSlot(abstractContainerMenu, stack -> {
                String var1x = ServerAmounts.normalize(AuctionLore.combined(stack));
                return ServerAmounts.containsAny(var1x, "гриф", "grief") && 
                    !ServerAmounts.containsAny(
                    var1x, 
                    "хаб", 
                    "hub", 
                    "лобби", 
                    "lobby");
            });
            if (containerSlot >= 0) {
                if (this.click(client, abstractContainerMenu, containerSlot)) {
                    this.targetClickedAtMs = targetClickedAtMs;
                    this.lastClickAtMs = targetClickedAtMs;
                    this.lastProgressAtMs = targetClickedAtMs;
                }
            } else if (!this.serverSelectionDone) {
                int containerSlot2 = ContainerActions.findContainerSlot(abstractContainerMenu, stack2 -> AuctionLore.containsAny(
                    stack2, 
                    "гриферское выживание", 
                    "grief survival", 
                    "spookytime", 
                    "reallyworld"));
                if (this.click(client, abstractContainerMenu, containerSlot2)) {
                    this.serverSelectionDone = true;
                    this.lastClickAtMs = targetClickedAtMs;
                    this.lastProgressAtMs = targetClickedAtMs;
                }
            }
        }
    }

    public GriefJoinerModule() {
        super("GriefJoiner", "Automatically joins the selected grief server", ModuleCategory.PLAYER, -1, AutomationPriority.FEATURE);
        this.grief = this.register(new NumberSetting("Гриф", 1.0, 1.0, 88.0, 1.0, "").visibleWhen(() -> this.mode.is("ReallyWorld")));
        this.speed = this.register(new NumberSetting(
            "Кликов в секунду", 
            20.0, 
            1.0, 
            20.0, 
            1.0, 
            "").visibleWhen(() -> this.mode.is("ReallyWorld")));
        this.disableKey = this.register(new MouseBindSetting("Кнопка отключения", -1).visibleWhen(() -> this.mode.is("ReallyWorld")));
        this.keepEnabled = this.register(new BooleanSetting("Не выключать после захода", false).visibleWhen(() -> this.mode.is("ReallyWorld")));
        this.ownedContainerId = -1;
        this.hiddenTitle = "";
    }

    @Override
    protected void onPveEnable() {
        this.resetRuntime(false);
        this.joining = true;
    }

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        if (this.joining && !this.mode.is("ReallyWorld") && event.getPhase() == Phase.PRE) {
            String var2 = ServerChatText.incomingText(event.getPacket());
            if (var2 != null && 
                ServerAmounts.containsAny(
                var2, 
                "к сожалению сервер переполнен", 
                "подождите 20 секунд", 
                "большой поток игроков", 
                "imperator", 
                "подождите несколько секунд", 
                "server is full", 
                "too many players")) {
                Minecraft.getInstance().execute(() -> {
                    if (this.isEnabled() && this.joining) {
                        this.closeOwned(Minecraft.getInstance());
                        this.resetAttempt();
                        this.retryAtMs = System.currentTimeMillis() + 20000L;
                        this.releaseResources();
                    }
                });
            }
        }
    }

    private void resetAttempt() {
        this.clearHiddenMenu();
        this.serverSelectionDone = false;
        this.pageBeforeSwitch = 0;
        this.pageClickedAtMs = 0L;
        this.categoryClickedAtMs = 0L;
        this.targetClickedAtMs = 0L;
        this.lastProgressAtMs = 0L;
        this.lastCompassAtMs = 0L;
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        boolean joining = this.joining;
        boolean var3 = this.targetClickedAtMs != 0L && event.isTransferring();
        this.resetRuntime(false);
        this.joining = joining;
        if (var3) {
            this.targetClickedAtMs = System.currentTimeMillis();
        }
    }

    private void completeJoining() {
        this.setEnabled(false);
    }

    private boolean click(Minecraft client, AbstractContainerMenu abstractContainerMenu, int var3) {
        if (var3 >= 0 && var3 < abstractContainerMenu.slots.size()) {
            if (this.mode.is("ReallyWorld")) {
                if (!ContainerActions.isCurrent(client, abstractContainerMenu) || 
                    client.player == null || 
                    client.player.connection == null) {
                    return false;
                }
                HashedStack hashedStack = abstractContainerMenu.getCarried()
                    .isEmpty() ? HashedStack.EMPTY : HashedStack.create(abstractContainerMenu.getCarried(), client.player.connection.decoratedHashOpsGenenerator());
                client.player.connection.send(new ServerboundContainerClickPacket(
                    abstractContainerMenu.containerId, 
                    abstractContainerMenu.getStateId(), 
                    (short) var3, 
                    (byte) 0, 
                    ContainerInput.PICKUP, 
                    Int2ObjectMaps.emptyMap(), 
                    hashedStack));
            } else if (!ContainerActions.click(client, abstractContainerMenu, var3, 0, ContainerInput.PICKUP)) {
                return false;
            }
            this.ownedContainerId = abstractContainerMenu.containerId;
            return true;
        } else {
            return false;
        }
    }

    private void closeOwned(Minecraft client) {
        if (this.hasHiddenMenu(client) && this.hiddenMenu.containerId == this.ownedContainerId) {
            client.player.connection.send(new ServerboundContainerClosePacket(this.ownedContainerId));
            client.player.containerMenu = client.player.inventoryMenu;
        } else if (this.hiddenMenu == null) {
            ContainerActions.closeOwned(client, this.ownedContainerId);
        }
        this.clearHiddenMenu();
        this.ownedContainerId = -1;
    }

    private void handleMenu(Minecraft client, AbstractContainerMenu abstractContainerMenu, long lastProgressAtMs) {
        if (this.lastProgressAtMs == 0L) {
            this.lastProgressAtMs = lastProgressAtMs;
        }
        long var5 = this.mode.is("SpookyTime") ? 5000L : 10000L;
        if (lastProgressAtMs - this.lastProgressAtMs > var5) {
            this.closeOwned(client);
            this.resetAttempt();
        } else if (this.mode.is("SpookyTime")) {
            if (lastProgressAtMs - this.lastClickAtMs >= 500L) {
                this.handleSpookyTimeMenu(client, abstractContainerMenu, lastProgressAtMs);
            }
        } else {
            this.handleReallyWorldMenu(client, abstractContainerMenu, lastProgressAtMs);
        }
    }

    private String menuTitle(Minecraft client, AbstractContainerMenu abstractContainerMenu) {
        return this.hasHiddenMenu(client) && abstractContainerMenu == this.hiddenMenu ? this.hiddenTitle : ContainerActions.title(client);
    }

    private void releaseResources() {
        if (this.resourcesClaimed) {
            this.resourcesClaimed = false;
            AutomationCoordinator.INSTANCE.release(this);
        }
    }

    private void handleReallyWorldMenu(Minecraft client, AbstractContainerMenu abstractContainerMenu, long targetClickedAtMs) {
        int var5 = this.grief.getValue().intValue();
        int var6 = AnarchyMenuPage.pageFor(var5);
        int pageBeforeSwitch = AnarchyMenuPage.pageNumber(this.menuTitle(client, abstractContainerMenu));
        if (pageBeforeSwitch != 0) {
            int containerSlot = ContainerActions.findContainerSlot(abstractContainerMenu, stack -> AnarchyMenuPage.griefNumber(stack.getHoverName()
                .getString()) > 0);
            if (containerSlot >= 0 && 
                AnarchyMenuPage.pageFor(AnarchyMenuPage.griefNumber(abstractContainerMenu.getSlot(containerSlot)
                .getItem()
                .getHoverName()
                .getString())) == pageBeforeSwitch) {
                if (pageBeforeSwitch == var6) {
                    long var13 = Math.max(1L, 1000L / this.speed.getValue().intValue());
                    if (targetClickedAtMs - this.lastClickAtMs >= var13) {
                        int containerSlot2 = ContainerActions.findContainerSlot(abstractContainerMenu, stack2 -> AnarchyMenuPage.griefNumber(stack2.getHoverName()
                            .getString()) == var5);
                        if (this.click(client, abstractContainerMenu, containerSlot2)) {
                            if (this.targetClickedAtMs == 0L) {
                                this.targetClickedAtMs = targetClickedAtMs;
                            }
                            this.lastClickAtMs = targetClickedAtMs;
                            this.lastProgressAtMs = targetClickedAtMs;
                        }
                    }
                } else if (this.pageClickedAtMs == 0L || 
                    pageBeforeSwitch != this.pageBeforeSwitch || 
                    targetClickedAtMs - this.pageClickedAtMs >= 250L) {
                    boolean var9 = pageBeforeSwitch < var6;
                    int containerSlot3 = ContainerActions.findContainerSlot(abstractContainerMenu, stack3 -> AnarchyMenuPage.isPageArrow(AuctionLore.combined(stack3), var9));
                    if (this.click(client, abstractContainerMenu, containerSlot3)) {
                        this.pageBeforeSwitch = pageBeforeSwitch;
                        this.pageClickedAtMs = targetClickedAtMs;
                        this.lastClickAtMs = targetClickedAtMs;
                        this.lastProgressAtMs = targetClickedAtMs;
                    }
                }
            }
        } else {
            int containerSlot4 = ContainerActions.findContainerSlot(abstractContainerMenu, stack4 -> stack4.is(Items.CRAFTING_TABLE) && 
                AuctionLore.containsAny(stack4, "гриф выживание", "гриферское выживание", "grief survival"));
            if (containerSlot4 >= 0 && 
                (this.categoryClickedAtMs == 0L || 
                targetClickedAtMs - this.categoryClickedAtMs >= 250L) && 
                this.click(client, abstractContainerMenu, containerSlot4)) {
                this.categoryClickedAtMs = targetClickedAtMs;
                this.lastClickAtMs = targetClickedAtMs;
                this.lastProgressAtMs = targetClickedAtMs;
                this.pageClickedAtMs = 0L;
                this.targetClickedAtMs = 0L;
            }
        }
    }

    private void clearHiddenMenu() {
        this.hiddenMenu = null;
        this.hiddenPlayer = null;
        this.hiddenLevel = null;
        this.hiddenConnection = null;
        this.hiddenTitle = "";
    }

    private void resetRuntime(boolean var1) {
        if (var1) {
            this.closeOwned(Minecraft.getInstance());
        }
        this.joining = false;
        this.resetAttempt();
        this.lastClickAtMs = 0L;
        this.retryAtMs = 0L;
        this.ownedContainerId = -1;
        this.releaseResources();
    }

    @Override
    protected void onPvePreempted(RevocationReason revocationReason) {
        this.resetRuntime(true);
    }

    private boolean isSupported(Minecraft client) {
        if (this.mode.is("ReallyWorld")) {
            return ServerAdapters.current().profile() == ServerProfile.REALLYWORLD;
        } else {
            String var2 = ServerIdentity.serverHost(client);
            return var2.equals("spookytime.net") || var2.endsWith(".spookytime.net");
        }
    }

    public static boolean hideSelectorScreen(Screen screen) {
        GriefJoinerModule enabled = ModuleManager.INSTANCE.getEnabled(GriefJoinerModule.class);
        return enabled != null && enabled.captureSelectorScreen(Minecraft.getInstance(), screen);
    }
}
