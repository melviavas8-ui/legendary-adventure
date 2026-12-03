package klodovka.klaifmvp.module.impl.misc;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import klodovka.klaifmvp.autobuy.AuctionMessageFilter;
import klodovka.klaifmvp.automation.AutomationCoordinator;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.input.KeyboardInputEvent;
import klodovka.klaifmvp.event.input.MouseButtonInputEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import klodovka.klaifmvp.event.render.Render2DEvent;
import klodovka.klaifmvp.i18n.Translations;
import klodovka.klaifmvp.inventory.BundleItemSearch;
import klodovka.klaifmvp.inventory.BundleItemSearch.Match;
import klodovka.klaifmvp.inventory.InventoryActionManager;
import klodovka.klaifmvp.inventory.InventoryClickCoordinator;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.server.item.DonorItemCatalog;
import klodovka.klaifmvp.server.item.DonorItemCatalog.Category;
import klodovka.klaifmvp.server.item.DonorItemCatalog.DonItem;
import klodovka.klaifmvp.server.item.DonorItemCatalog.FunTime;
import klodovka.klaifmvp.server.item.DonorItemCatalog.HolyWorld;
import klodovka.klaifmvp.server.item.DonorItemCatalog.Server;
import klodovka.klaifmvp.server.trap.TrapTimerOverlay;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.MouseBindSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundDisguisedChatPacket;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerChatPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;
import net.minecraft.network.protocol.game.ServerboundChatCommandSignedPacket;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;

public final class ServerHelperModule extends Module {

    private boolean downwardAction;

    private ItemStack antiFlightOriginalSource;

    public final ModeSetting server = this.register(new ModeSetting("Server", "FunTime", "FunTime", "HolyWorld", "ReallyWorld"));

    public final MouseBindSetting ftRadiationPotion;

    public final MouseBindSetting ftStratum;

    private float savedActionPitch;

    public final BooleanSetting rwChatFilter;

    public final MouseBindSetting ftPaladinPotion;

    private final Map<DonItem, ItemStack> quickUseIconCache;

    private ItemStack antiFlightOriginalOffhand;

    public final MouseBindSetting hwWinnerPotion;

    private static final List<DonItem> BACKPACK_PRIORITY = List.of(
        HolyWorld.INFINITY_BACKPACK, 
        HolyWorld.BACKPACK_IV, 
        HolyWorld.BACKPACK_III, 
        HolyWorld.BACKPACK_II, 
        HolyWorld.BACKPACK_I);

    public final MouseBindSetting hwC4;

    public final MouseBindSetting hwOpenBackpack;

    public final MouseBindSetting ftTrap;

    public final MouseBindSetting hwStun;

    private volatile long fixDueAt;

    public final MouseBindSetting hwBlastWave;

    public final MouseBindSetting hwStealer;

    public final MouseBindSetting rwTrap;

    public final MouseBindSetting hwExplosiveTrap;

    private int antiFlightStep;

    public final BooleanSetting rwFixAfterPvp;

    public final MouseBindSetting ftDrowsinessPotion;

    private boolean throwBallKeyDown;

    private final List<QuickAction> funTimeActions;

    public final MouseBindSetting ftAssassinPotion;

    public final MouseBindSetting rwThrowBall;

    public final MouseBindSetting ftHolyWater;

    public final MouseBindSetting ftSheerDust;

    private Input antiFlightInput;

    private final List<QuickAction> holyWorldActions;

    public final MouseBindSetting rwAntiFlight;

    public final MouseBindSetting ftRagePotion;

    private PendingAction pendingAction;

    public final MouseBindSetting ftFieryTornado;

    private boolean antiFlightSwapped;

    public final BooleanSetting ftTrapTimers = this.register(new BooleanSetting("Таймер трапок", false).configKey("funtime.trap_timers")
        .visibleWhen(this::showFunTimeSettings));

    public final MouseBindSetting ftGodsAura;

    private ReallyWorldAction pendingReallyWorldAction;

    private final TrapTimerOverlay trapTimers;

    public final MouseBindSetting ftDisorientation = this.register(this.funTimeBind("Дезориентация"));

    public final MouseBindSetting hwTrap;

    public final MouseBindSetting hwReliableStealer;

    public final BooleanSetting rwCloseMenu;

    private int antiFlightSourceSlot;

    public final MouseBindSetting ftFreezeSnowball;

    private boolean showHolyWorldSettings() {
        return this.server.is("HolyWorld");
    }

    @Subscribe
    public void onKeyboardInput(KeyboardInputEvent event) {
        if (this.handleReallyWorldInput(mouseBindSetting -> mouseBindSetting.matches(event.getKey()), event.getAction())) {
            event.cancel();
        } else {
            if (event.getAction() == 1 && this.queueMatching(mouseBindSetting2 -> mouseBindSetting2.matches(event.getKey()))) {
                event.cancel();
            }
        }
    }

    private boolean handleReallyWorldInput(Predicate<MouseBindSetting> predicate, int var2) {
        if (!this.server.is("ReallyWorld")) {
            return false;
        } else {
            if (predicate.test(this.rwThrowBall)) {
                if (var2 == 0) {
                    this.throwBallKeyDown = false;
                } else if (var2 == 1 && 
                    !this.throwBallKeyDown && 
                    Minecraft.getInstance().player != null && 
                    Minecraft.getInstance().gui.screen() == null) {
                    Minecraft.getInstance().player.connection.sendChat("Кидай шар отпущу я тебе обещаю");
                    this.throwBallKeyDown = true;
                    return true;
                }
            }
            if (var2 != 1 || Minecraft.getInstance().player == null || Minecraft.getInstance().gui.screen() != null) {
                return false;
            } else if (predicate.test(this.rwTrap)) {
                this.pendingReallyWorldAction = ReallyWorldAction.TRAP;
                return true;
            } else if (predicate.test(this.rwAntiFlight)) {
                this.pendingReallyWorldAction = ReallyWorldAction.ANTI_FLIGHT;
                return true;
            } else {
                return false;
            }
        }
    }

    private void stopQuickUseMovement(LocalPlayer player) {
        if (player != null) {
            player.setSprinting(false);
        }
    }

    private QuickAction action(MouseBindSetting mouseBindSetting, DonItem donItem) {
        return new QuickAction(mouseBindSetting, donItem);
    }

    @Subscribe
    public void onRender2D(Render2DEvent event) {
        if (this.trapTimersEnabled()) {
            this.trapTimers.render(event);
        }
    }

    private boolean showReallyWorldSettings() {
        return this.server.is("ReallyWorld");
    }

    private boolean isThrowablePotion(DonItem donItem) {
        return donItem.category() != Category.POTION ? false : donItem != FunTime.RADIATION_POTION && donItem != FunTime.DROWSINESS_POTION;
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.trapTimers.reset();
    }

    private void tickReallyWorld(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null) {
            this.abortAntiFlight(client, false);
            this.pendingReallyWorldAction = null;
            this.fixDueAt = 0L;
        } else {
            if (this.antiFlightStep != 0) {
                this.tickAntiFlight(client, player);
            }
            if (this.fixDueAt != 0L && System.currentTimeMillis() >= this.fixDueAt) {
                this.fixDueAt = 0L;
                if (this.rwFixAfterPvp.getValue()) {
                    player.connection.sendCommand("fix all");
                }
            }
            if (this.pendingReallyWorldAction != null && 
                this.antiFlightStep == 0 && 
                client.gameMode != null && 
                client.gui.screen() == null && 
                player.containerMenu == player.inventoryMenu && 
                !InventoryActionManager.isBusy() && 
                !AutomationCoordinator.INSTANCE.isClaimed(AutomationResource.INVENTORY)) {
                ReallyWorldAction reallyWorldAction = this.pendingReallyWorldAction;
                this.pendingReallyWorldAction = null;
                if (reallyWorldAction == ReallyWorldAction.TRAP) {
                    int vanillaItem = this.findVanillaItem(player, Items.HEART_OF_THE_SEA);
                    if (vanillaItem < 0) {
                        ChatMessages.error("Ловушки нет в инвентаре!");
                    } else if (vanillaItem == 36 + player.getInventory().getSelectedSlot()) {
                        InventoryActionManager.useFromSlot(vanillaItem, false, true);
                        ChatMessages.info("Использовал ловушку!");
                    } else {
                        InventoryActionManager.useFromSlot(vanillaItem, false, true);
                        ChatMessages.info("Использовал ловушку!");
                    }
                } else {
                    this.startAntiFlight(player);
                }
            }
        }
    }

    private void startAntiFlight(LocalPlayer player) {
        int vanillaItem = this.findVanillaItem(player, Items.FIREWORK_STAR);
        if (!player.getOffhandItem().is(Items.FIREWORK_STAR) && vanillaItem < 0) {
            ChatMessages.error("Звезды фейерверка нет в инвентаре!");
        } else {
            this.antiFlightSourceSlot = player.getOffhandItem().is(Items.FIREWORK_STAR) ? -1 : vanillaItem;
            this.antiFlightOriginalOffhand = player.getOffhandItem().copy();
            this.antiFlightOriginalSource = vanillaItem < 0 ? ItemStack.EMPTY : player.inventoryMenu.getSlot(vanillaItem).getItem().copy();
            this.antiFlightSwapped = false;
            this.antiFlightStep = 1;
            this.antiFlightInput = Input.EMPTY;
            this.stopAntiFlightMovement(player);
        }
    }

    public List<QuickUseEntry> quickUseEntries(LocalPlayer player) {
        if (this.isEnabled() && player != null) {
            if (this.server.is("ReallyWorld")) {
                ArrayList<QuickUseEntry> quickUseEntries = new ArrayList();
                if (this.rwTrap.isBound()) {
                    quickUseEntries.add(this.vanillaQuickUseEntry(player, this.rwTrap, Items.HEART_OF_THE_SEA));
                }
                if (this.rwAntiFlight.isBound()) {
                    quickUseEntries.add(this.vanillaQuickUseEntry(player, this.rwAntiFlight, Items.FIREWORK_STAR));
                }
                return List.copyOf(quickUseEntries);
            } else {
                Server server = this.selectedServer().orElse(Server.FUNTIME);
                var map = this.indexQuickUseInventory(player, server);
                ArrayList<QuickUseEntry> quickUseEntries2 = new ArrayList();
                for (QuickAction quickAction : server == Server.FUNTIME ? this.funTimeActions : this.holyWorldActions) {
                    if (quickAction.bind.isBound()) {
                        quickUseEntries2.add(this.quickUseEntry(quickAction.bind, List.of(quickAction.item), map));
                    }
                }
                if (server == Server.HOLYWORLD && this.hwOpenBackpack.isBound()) {
                    quickUseEntries2.add(this.quickUseEntry(this.hwOpenBackpack, BACKPACK_PRIORITY, map));
                }
                return List.copyOf(quickUseEntries2);
            }
        } else {
            return List.of();
        }
    }

    private void restoreAntiFlightOffhand(Minecraft client, LocalPlayer player) {
        if (this.antiFlightSwapped && client.gameMode != null && player.containerMenu == player.inventoryMenu) {
            ItemStack item = player.inventoryMenu.getSlot(this.antiFlightSourceSlot).getItem();
            if (ItemStack.matches(item, this.antiFlightOriginalOffhand) && 
                ItemStack.matches(player.getOffhandItem(), this.antiFlightOriginalSource)) {
                InventoryClickCoordinator.click(
                    client.gameMode, 
                    player.inventoryMenu.containerId, 
                    this.antiFlightSourceSlot, 
                    40, 
                    ContainerInput.SWAP, 
                    player);
            } else {
                ChatMessages.error("Анти-полёт: предметы изменились, не удалось вернуть левую руку автоматически");
            }
            this.antiFlightSwapped = false;
        }
    }

    private MouseBindSetting reallyWorldBind(String name) {
        return new MouseBindSetting(name, -1).configKey("reallyworld." + name).visibleWhen(this::showReallyWorldSettings);
    }

    private FoundItem findItem(LocalPlayer player, List<DonItem> donItems) {
        int selectedSlot = player.getInventory().getSelectedSlot();
        for (DonItem donItem : donItems) {
            ItemStack mainHandItem = player.getMainHandItem();
            if (donItem.matches(mainHandItem)) {
                return new FoundItem(-1, mainHandItem.copy(), true);
            }
            for (int index = 36; index < 45; index++) {
                if (index - 36 != selectedSlot) {
                    ItemStack item = player.inventoryMenu.getSlot(index).getItem();
                    if (donItem.matches(item)) {
                        return new FoundItem(index, item.copy(), false);
                    }
                }
            }
            for (int index2 = 9; index2 < 36; index2++) {
                ItemStack item2 = player.inventoryMenu.getSlot(index2).getItem();
                if (donItem.matches(item2)) {
                    return new FoundItem(index2, item2.copy(), false);
                }
            }
        }
        for (DonItem donItem2 : donItems) {
            for (int index3 = 9; index3 < 45; index3++) {
                ItemStack item3 = player.inventoryMenu.getSlot(index3).getItem();
                if (item3.getItem() instanceof BundleItem) {
                    Match match = BundleItemSearch.find(item3, donItem2::matches);
                    if (match != null) {
                        return new FoundItem(index3, match.stack(), false, true, match.index());
                    }
                }
            }
        }
        return null;
    }

    private boolean queueMatching(Predicate<MouseBindSetting> predicate) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null && 
            client.gameMode != null && 
            client.gui.screen() == null && 
            this.pendingAction == null && 
            !InventoryActionManager.isBusy() && 
            !AutomationCoordinator.INSTANCE.isClaimed(AutomationResource.INVENTORY)) {
            var optional = this.selectedServer();
            if (optional.isEmpty()) {
                return false;
            } else {
                for (QuickAction quickAction : optional.get() == Server.FUNTIME ? this.funTimeActions : this.holyWorldActions) {
                    if (predicate.test(quickAction.bind)) {
                        this.pendingAction = new PendingAction(List.of(quickAction.item), quickAction.item.displayName(), this.isThrowablePotion(quickAction.item));
                        if (this.pendingAction.downward()) {
                            this.prepareDownward(Minecraft.getInstance());
                        }
                        return true;
                    }
                }
                if (optional.get() == Server.HOLYWORLD && predicate.test(this.hwOpenBackpack)) {
                    this.pendingAction = new PendingAction(BACKPACK_PRIORITY, "рюкзак", false);
                    return true;
                } else {
                    return false;
                }
            }
        } else {
            return false;
        }
    }

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        if (this.server.is("ReallyWorld") && event.getPhase() == klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase.PRE) {
            Minecraft client = Minecraft.getInstance();
            LocalPlayer player = client.player;
            if (player != null) {
                if (this.rwCloseMenu.getValue() && 
                    event.getPacket() instanceof ClientboundOpenScreenPacket clientboundOpenScreenPacket && 
                    player.tickCount < 100 && 
                    clientboundOpenScreenPacket.getTitle()
                    .getString()
                    .contains("Если нету 1")) {
                    player.connection.send(new ServerboundContainerClosePacket(clientboundOpenScreenPacket.getContainerId()));
                    event.cancel();
                }
                if (this.rwFixAfterPvp.getValue()) {
                    String var6 = incomingChat(event);
                    if (var6 != null) {
                        String var7 = var6.toLowerCase(Locale.ROOT);
                        if (var7.contains("pvp режим закончился.") || var7.contains("можно спокойно выходить")) {
                            this.fixDueAt = System.currentTimeMillis() + 500L;
                        }
                    }
                }
            }
        }
    }

    private void stopAntiFlightMovement(LocalPlayer player) {
        player.setSprinting(false);
    }

    private Optional<Server> selectedServer() {
        return this.server.is("ReallyWorld") ? Optional.empty() : Optional.of(this.server.is("HolyWorld") ? Server.HOLYWORLD : Server.FUNTIME);
    }

    @Subscribe
    public void onMouseInput(MouseButtonInputEvent event) {
        if (this.handleReallyWorldInput(mouseBindSetting -> mouseBindSetting.matchesMouse(event.getButton()), event.getAction())) {
            event.cancel();
        } else {
            if (event.getAction() == 1 && this.queueMatching(mouseBindSetting2 -> mouseBindSetting2.matchesMouse(event.getButton()))) {
                event.cancel();
            }
        }
    }

    @Subscribe
    public void onPacketSend(PacketSendEvent event) {
        if (this.server.is("ReallyWorld") && 
            this.rwChatFilter.getValue() && 
            event.getPhase() == klodovka.klaifmvp.event.network.PacketSendEvent.Phase.PRE) {
            String var2 = null;
            if (event.getPacket() instanceof ServerboundChatPacket serverboundChatPacket) {
                var2 = serverboundChatPacket.message();
            } else if (event.getPacket() instanceof ServerboundChatCommandPacket serverboundChatCommandPacket) {
                var2 = AuctionMessageFilter.commandMessage(serverboundChatCommandPacket.command());
            } else if (event.getPacket() instanceof ServerboundChatCommandSignedPacket serverboundChatCommandSignedPacket) {
                var2 = AuctionMessageFilter.commandMessage(serverboundChatCommandSignedPacket.command());
            }
            if (var2 != null && AuctionMessageFilter.containsBannedWord(var2)) {
                event.cancel();
                ChatMessages.error("В вашем сообщении было найдено запретное слово, отправка сообщения отменена!");
            }
        }
    }

    public void captureTrapPacket(Packet<?> packet) {
        if (this.trapTimersEnabled()) {
            this.trapTimers.receive(packet);
        }
    }

    private static String incomingChat(PacketReceiveEvent event) {
        if (event.getPacket() instanceof ClientboundSystemChatPacket clientboundSystemChatPacket) {
            return clientboundSystemChatPacket.content().getString();
        } else if (event.getPacket() instanceof ClientboundDisguisedChatPacket clientboundDisguisedChatPacket) {
            return clientboundDisguisedChatPacket.message().getString();
        } else {
            return event.getPacket() instanceof ClientboundPlayerChatPacket clientboundPlayerChatPacket ? clientboundPlayerChatPacket.unsignedContent()
                .map(Component::getString)
                .orElseGet(() -> clientboundPlayerChatPacket.body()
                .content()) : null;
        }
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        if (!this.downwardAction || this.pendingAction == null && !InventoryActionManager.isBusy()) {
            if (this.downwardAction && this.pendingAction == null && !InventoryActionManager.isBusy()) {
                this.restoreActionPitch(client);
            }
        } else {
            this.prepareDownward(client);
            this.stopQuickUseMovement(client.player);
        }
        if (this.trapTimersEnabled()) {
            this.trapTimers.tick(client);
        } else {
            this.trapTimers.reset();
        }
        if (this.server.is("ReallyWorld")) {
            this.tickReallyWorld(event.getClient());
        } else {
            this.abortAntiFlight(event.getClient(), true);
            this.pendingReallyWorldAction = null;
            this.throwBallKeyDown = false;
            this.fixDueAt = 0L;
            if (this.pendingAction != null && 
                !InventoryActionManager.isBusy() && 
                !AutomationCoordinator.INSTANCE.isClaimed(AutomationResource.INVENTORY)) {
                PendingAction pendingAction = this.pendingAction;
                this.pendingAction = null;
                Minecraft client2 = event.getClient();
                if (pendingAction.downward()) {
                    this.prepareDownward(client2);
                }
                this.stopQuickUseMovement(client2.player);
                LocalPlayer player = client2.player;
                if (player != null && client2.gameMode != null && client2.gui.screen() == null) {
                    FoundItem item = this.findItem(player, pendingAction.candidates);
                    if (item == null) {
                        ChatMessages.error(Translations.localized("Not found: ", "Не найдено: ") + Translations.setting(pendingAction.label));
                        if (pendingAction.downward()) {
                            this.downwardAction = false;
                            this.restoreActionPitch(client2);
                        }
                    } else {
                        boolean bundleWaitForUse = this.requiresHeldUse(item.stack);
                        if (item.bundle()) {
                            if (!InventoryActionManager.useFromBundle(item.containerSlot, item.bundleIndex(), bundleWaitForUse)) {
                                ChatMessages.error("Для использования предмета из мешка освободите один слот инвентаря и курсор.");
                            }
                        } else if (item.selected) {
                            InventoryActionManager.useFromSlot(36 + player.getInventory().getSelectedSlot(), bundleWaitForUse, true);
                        } else {
                            InventoryActionManager.useFromSlot(item.containerSlot, bundleWaitForUse, true);
                        }
                        if (pendingAction.downward()) {
                            this.downwardAction = InventoryActionManager.isBusy();
                            if (!this.downwardAction) {
                                this.restoreActionPitch(client2);
                            }
                        }
                    }
                } else {
                    if (pendingAction.downward()) {
                        this.restoreActionPitch(client2);
                    }
                }
            }
        }
    }

    private QuickUseEntry quickUseEntry(MouseBindSetting mouseBindSetting, List<DonItem> donItems, Map<DonItem, ItemSummary> map) {
        int count = 0;
        ItemStack stack = ItemStack.EMPTY;
        for (DonItem donItem : donItems) {
            ItemSummary itemSummary = (ItemSummary) map.get(donItem);
            if (itemSummary != null) {
                count += itemSummary.count;
                if (stack.isEmpty()) {
                    stack = itemSummary.icon;
                }
            }
        }
        if (stack.isEmpty()) {
            for (DonItem donItem2 : donItems) {
                ItemStack stack2 = this.quickUseIconCache.get(donItem2);
                if (stack2 != null && !stack2.isEmpty()) {
                    stack = stack2;
                    break;
                }
            }
        }
        if (stack.isEmpty() && !donItems.isEmpty()) {
            stack = DonorItemCatalog.displayStack((DonItem) donItems.getFirst());
        }
        return new QuickUseEntry(stack, count, mouseBindSetting.getDisplayValue());
    }

    private Map<DonItem, ItemSummary> indexQuickUseInventory(LocalPlayer player, Server server) {
        HashMap<DonItem, ItemSummary> map = new HashMap();
        for (int index = 9; index < 45; index++) {
            ItemStack item = player.inventoryMenu.getSlot(index).getItem();
            if (!item.isEmpty()) {
                ArrayList<ItemStack> stacks = new ArrayList();
                stacks.add(item);
                if (item.getItem() instanceof BundleItem) {
                    item.getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY).itemCopies().forEach(stacks::add);
                }
                for (ItemStack stack : stacks) {
                    DonorItemCatalog.find(stack, server).ifPresent(donItem -> {
                        ItemSummary itemSummary = map.computeIfAbsent(donItem, donItem2 -> new ItemSummary());
                        itemSummary.add(stack);
                        ItemStack stack2 = stack.copy();
                        stack2.setCount(1);
                        this.quickUseIconCache.put(donItem, stack2);
                    });
                }
            }
        }
        return map;
    }

    private MouseBindSetting holyWorldBind(String name) {
        return new MouseBindSetting(name, -1).configKey("holyworld." + name).visibleWhen(this::showHolyWorldSettings);
    }

    private void restoreActionPitch(Minecraft client) {
        if (client != null && client.player != null && Float.isFinite(this.savedActionPitch)) {
            client.player.setXRot(this.savedActionPitch);
        }
        this.savedActionPitch = Float.NaN;
        this.downwardAction = false;
    }

    private int findVanillaItem(LocalPlayer player, Item item) {
        for (int index = 9; index < 45; index++) {
            if (player.inventoryMenu.getSlot(index).getItem().is(item)) {
                return index;
            }
        }
        return -1;
    }

    private boolean requiresHeldUse(ItemStack stack) {
        ItemUseAnimation useAnimation = stack.getUseAnimation();
        return useAnimation == ItemUseAnimation.EAT || useAnimation == ItemUseAnimation.DRINK;
    }

    private void abortAntiFlight(Minecraft client, boolean var2) {
        if (var2 && client.player != null) {
            this.restoreAntiFlightOffhand(client, client.player);
        }
        this.antiFlightStep = 0;
        this.antiFlightInput = null;
        this.antiFlightSourceSlot = -1;
        this.antiFlightOriginalOffhand = ItemStack.EMPTY;
        this.antiFlightOriginalSource = ItemStack.EMPTY;
        this.antiFlightSwapped = false;
    }

    public static Input antiFlightInputOverride() {
        ServerHelperModule enabled = ModuleManager.INSTANCE.getEnabled(ServerHelperModule.class);
        return enabled != null && enabled.server.is("ReallyWorld") ? enabled.antiFlightInput : null;
    }

    private boolean showFunTimeSettings() {
        return this.server.is("FunTime");
    }

    private QuickUseEntry vanillaQuickUseEntry(LocalPlayer player, MouseBindSetting mouseBindSetting, Item item) {
        int count = item == Items.FIREWORK_STAR && player.getOffhandItem().is(item) ? player.getOffhandItem().getCount() : 0;
        for (int index = 9; index < 45; index++) {
            ItemStack item2 = player.inventoryMenu.getSlot(index).getItem();
            if (item2.is(item)) {
                count += item2.getCount();
            }
        }
        return new QuickUseEntry(new ItemStack(item), count, mouseBindSetting.getDisplayValue());
    }

    private void prepareDownward(Minecraft client) {
        if (client != null && client.player != null) {
            if (!Float.isFinite(this.savedActionPitch)) {
                this.savedActionPitch = client.player.getXRot();
            }
            client.player.setXRot(89.5F);
        }
    }

    public ServerHelperModule() {
        super("ServerHelper", "FunTime, HolyWorld and ReallyWorld server actions", ModuleCategory.MISC, -1);
        this.ftSheerDust = this.register(this.funTimeBind("Явная пыль"));
        this.ftGodsAura = this.register(this.funTimeBind("Божья аура"));
        this.ftFreezeSnowball = this.register(this.funTimeBind("Снежок заморозка"));
        this.ftFieryTornado = this.register(this.funTimeBind("Огненный смерч"));
        this.ftStratum = this.register(this.funTimeBind("Пласт"));
        this.ftTrap = this.register(this.funTimeBind("Трапка"));
        this.ftHolyWater = this.register(this.funTimeBind("Святая вода"));
        this.ftRagePotion = this.register(this.funTimeBind("Зелье Гнева"));
        this.ftPaladinPotion = this.register(this.funTimeBind("Зелье Палладина"));
        this.ftAssassinPotion = this.register(this.funTimeBind("Зелье Ассасина"));
        this.ftRadiationPotion = this.register(this.funTimeBind("Зелье Радиации"));
        this.ftDrowsinessPotion = this.register(this.funTimeBind("Снотворное"));
        this.hwWinnerPotion = this.register(this.holyWorldBind("Зелье победителя"));
        this.hwStun = this.register(this.holyWorldBind("Стан"));
        this.hwExplosiveTrap = this.register(this.holyWorldBind("Взрывная трапка"));
        this.hwTrap = this.register(this.holyWorldBind("Трапка"));
        this.hwC4 = this.register(this.holyWorldBind("C4"));
        this.hwBlastWave = this.register(this.holyWorldBind("Разрывная волна"));
        this.hwStealer = this.register(this.holyWorldBind("Стиллер"));
        this.hwReliableStealer = this.register(this.holyWorldBind("Надёжный стиллер"));
        this.hwOpenBackpack = this.register(this.holyWorldBind("Открыть рюкзак"));
        this.rwCloseMenu = this.register(new BooleanSetting("Закрывать меню", false).configKey("reallyworld.close_menu")
            .visibleWhen(this::showReallyWorldSettings));
        this.rwChatFilter = this.register(new BooleanSetting("Фильтр чата", false).configKey("reallyworld.chat_filter")
            .visibleWhen(this::showReallyWorldSettings));
        this.rwFixAfterPvp = this.register(new BooleanSetting("/fix all после PvP", false).configKey("reallyworld.fix_after_pvp")
            .visibleWhen(this::showReallyWorldSettings));
        this.rwTrap = this.register(this.reallyWorldBind("Кнопка ловушки"));
        this.rwThrowBall = this.register(this.reallyWorldBind("Кнопка кидай шар"));
        this.rwAntiFlight = this.register(this.reallyWorldBind("Кнопка Анти-Полёта"));
        this.funTimeActions = List.of(
            this.action(this.ftDisorientation, FunTime.DISORIENTATION), 
            this.action(this.ftSheerDust, FunTime.SHEER_DUST), 
            this.action(this.ftGodsAura, FunTime.GODS_AURA), 
            this.action(this.ftFreezeSnowball, FunTime.FREEZE_SNOWBALL), 
            this.action(this.ftFieryTornado, FunTime.FIERY_TORNADO), 
            this.action(this.ftStratum, FunTime.STRATUM), 
            this.action(this.ftTrap, FunTime.TRAP), 
            this.action(this.ftHolyWater, FunTime.HOLY_WATER), 
            this.action(this.ftRagePotion, FunTime.RAGE_POTION), 
            this.action(this.ftPaladinPotion, FunTime.PALADIN_POTION), 
            this.action(this.ftAssassinPotion, FunTime.ASSASSIN_POTION), 
            this.action(this.ftRadiationPotion, FunTime.RADIATION_POTION), 
            this.action(this.ftDrowsinessPotion, FunTime.DROWSINESS_POTION));
        this.holyWorldActions = List.of(
            this.action(this.hwWinnerPotion, HolyWorld.WINNER_POTION), 
            this.action(this.hwStun, HolyWorld.STAN), 
            this.action(this.hwExplosiveTrap, HolyWorld.EXPLOSIVE_TRAP), 
            this.action(this.hwTrap, HolyWorld.TRAP), 
            this.action(this.hwC4, HolyWorld.C4), 
            this.action(this.hwBlastWave, HolyWorld.BLAST_WAVE), 
            this.action(this.hwStealer, HolyWorld.STEALER), 
            this.action(this.hwReliableStealer, HolyWorld.RELIABLE_STEALER));
        this.quickUseIconCache = new HashMap<>();
        this.trapTimers = new TrapTimerOverlay();
        this.savedActionPitch = Float.NaN;
        this.antiFlightSourceSlot = -1;
        this.antiFlightOriginalOffhand = ItemStack.EMPTY;
        this.antiFlightOriginalSource = ItemStack.EMPTY;
    }

    private boolean trapTimersEnabled() {
        return this.isEnabled() && this.server.is("FunTime") && this.ftTrapTimers.getValue();
    }

    @Override
    public void onDisable() {
        this.trapTimers.reset();
        this.abortAntiFlight(Minecraft.getInstance(), true);
        this.pendingAction = null;
        this.pendingReallyWorldAction = null;
        this.throwBallKeyDown = false;
        this.fixDueAt = 0L;
        this.restoreActionPitch(Minecraft.getInstance());
    }

    private MouseBindSetting funTimeBind(String name) {
        return new MouseBindSetting(name, -1).configKey("funtime." + name).visibleWhen(this::showFunTimeSettings);
    }

    private void tickAntiFlight(Minecraft client, LocalPlayer player) {
        if (client.gameMode != null && player.containerMenu == player.inventoryMenu && client.gui.screen() == null) {
            switch(this.antiFlightStep) {
                case 1:
                    this.antiFlightStep = 2;
                    break;
                case 2:
                    if (this.antiFlightSourceSlot >= 0) {
                        if (!ItemStack.matches(player.getOffhandItem(), this.antiFlightOriginalOffhand) || 
                            !ItemStack.matches(player.inventoryMenu.getSlot(this.antiFlightSourceSlot)
                            .getItem(), this.antiFlightOriginalSource)) {
                            this.abortAntiFlight(client, false);
                            return;
                        }
                        InventoryClickCoordinator.click(
                            client.gameMode, 
                            player.inventoryMenu.containerId, 
                            this.antiFlightSourceSlot, 
                            40, 
                            ContainerInput.SWAP, 
                            player);
                        this.antiFlightSwapped = player.getOffhandItem()
                            .is(Items.FIREWORK_STAR) && 
                            ItemStack.matches(player.inventoryMenu.getSlot(this.antiFlightSourceSlot)
                            .getItem(), this.antiFlightOriginalOffhand);
                        if (!this.antiFlightSwapped) {
                            this.abortAntiFlight(client, false);
                            return;
                        }
                    }
                    this.antiFlightStep = 3;
                    break;
                case 3:
                    if (!player.getOffhandItem().is(Items.FIREWORK_STAR)) {
                        this.abortAntiFlight(client, true);
                        return;
                    }
                    this.antiFlightInput = new Input(false, false, false, false, false, true, false);
                    this.antiFlightStep = 4;
                    break;
                case 4:
                    this.antiFlightInput = Input.EMPTY;
                    this.antiFlightStep = 5;
                    break;
                case 5:
                    this.restoreAntiFlightOffhand(client, player);
                    this.antiFlightStep = 6;
                    break;
                case 6:
                    this.abortAntiFlight(client, false);
                    break;
                default:
                    this.abortAntiFlight(client, true);
            }
            if (this.antiFlightStep != 0) {
                this.stopAntiFlightMovement(player);
            }
        } else {
            this.abortAntiFlight(client, true);
        }
    }

    record FoundItem(int containerSlot, ItemStack stack, boolean selected, boolean bundle, int bundleIndex) {

        private FoundItem(int containerSlot, ItemStack stack, boolean selected) {
            this(containerSlot, stack, selected, false, -1);
        }
    }

    static final class ItemSummary {

        private int count;

        private ItemStack icon = ItemStack.EMPTY;

        private ItemSummary() {
        }

        private void add(ItemStack stack) {
            this.count = this.count + stack.getCount();
            if (this.icon.isEmpty()) {
                this.icon = stack.copy();
                this.icon.setCount(1);
            }
        }
    }

    record PendingAction(List<DonItem> candidates, String label, boolean downward) {

        PendingAction(List<DonItem> candidates, String label, boolean downward) {
            candidates = List.copyOf(candidates);
            this.candidates = candidates;
            this.label = label;
            this.downward = downward;
        }
    }

    record QuickAction(MouseBindSetting bind, DonItem item) {
    }

    public record QuickUseEntry(ItemStack icon, int count, String bindLabel) {

        public QuickUseEntry(ItemStack icon, int count, String bindLabel) {
            icon = icon == null ? ItemStack.EMPTY : icon.copy();
            count = Math.max(0, count);
            bindLabel = bindLabel == null ? "" : bindLabel;
            this.icon = icon;
            this.count = count;
            this.bindLabel = bindLabel;
        }

        public ItemStack icon() {
            return this.icon.copy();
        }
    }

    static enum ReallyWorldAction {

        TRAP, ANTI_FLIGHT
    }
}
