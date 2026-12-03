package klodovka.klaifmvp.module.impl.pve;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.OptionalLong;
import java.util.UUID;
import klodovka.klaifmvp.automation.AuctionLore;
import klodovka.klaifmvp.automation.AuctionPricing;
import klodovka.klaifmvp.automation.AutomationCoordinator;
import klodovka.klaifmvp.automation.AutomationCoordinator.RevocationReason;
import klodovka.klaifmvp.automation.AutomationModule;
import klodovka.klaifmvp.automation.AutomationPriority;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.automation.ContainerActions;
import klodovka.klaifmvp.automation.CraftingGrid;
import klodovka.klaifmvp.automation.CraftingGrid.Recipe;
import klodovka.klaifmvp.automation.CraftingGrid.Result;
import klodovka.klaifmvp.automation.HotbarItems;
import klodovka.klaifmvp.automation.NavigationTask;
import klodovka.klaifmvp.automation.ServerAmounts;
import klodovka.klaifmvp.automation.ServerChatText;
import klodovka.klaifmvp.automation.ServerCommands;
import klodovka.klaifmvp.automation.StateMachine;
import klodovka.klaifmvp.automation.TickRateLimiter;
import klodovka.klaifmvp.automation.TradeActions;
import klodovka.klaifmvp.automation.WorkstationSearch;
import klodovka.klaifmvp.automation.navigation.NavigationService;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.DisconnectEvent;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase;
import klodovka.klaifmvp.inventory.ContainerInventory;
import klodovka.klaifmvp.inventory.InventoryClicks;
import klodovka.klaifmvp.server.ServerAdapter;
import klodovka.klaifmvp.server.ServerAdapters;
import klodovka.klaifmvp.server.ServerProfile;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.StringSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public final class AutoTradeModule extends AutomationModule {

    private boolean resourcesClaimed;

    private int saleCount;

    public final BooleanSetting depositGold;

    public final BooleanSetting craftBlocks;

    private long nextWorkTick;

    private BlockPos targetBlock;

    private final NavigationTask navigator;

    private long offerSelectedTick;

    private final CraftingGrid crafting;

    public final NumberSetting scanRadius;

    private static final long OPEN_TIMEOUT_TICKS = 100L;

    private int selectedOffer;

    public final NumberSetting chestScanRadius;

    private final Map<UUID, Long> exhaustedVillagers;

    private int shopEmeraldBefore;

    private long lastTick;

    private final StateMachine<State> machine;

    public final StringSetting auctionQuery;

    private static final long MOVE_TIMEOUT_TICKS = 240L;

    private int depositActions;

    private int tradeActions;

    public final BooleanSetting buyEmeralds = this.register(new BooleanSetting("Buy Emeralds", true));

    private int originalSelectedSlot;

    private final TickRateLimiter actionCooldown;

    private boolean moneyDry;

    private long auctionRetryTick;

    private int saleHotbarSlot;

    private int saleSwapMenuSlot;

    public final NumberSetting emeraldReserve = this.register(new NumberSetting("Emerald Reserve", 192.0, 64.0, 640.0, 64.0, ""));

    private final TickRateLimiter commandCooldown;

    public final BooleanSetting autoSellBlocks;

    public final StringSetting chestKeyword;

    private long shopRetryTick;

    private boolean saleConfirmed;

    private boolean saleRejected;

    private static final long AUCTION_RETRY_TICKS = 1200L;

    private int ownedContainerId;

    private long salePrice;

    private Villager targetVillager;

    public final NumberSetting restockCheck;

    private void listAuction(Minecraft client, LocalPlayer player, long enteredTick) {
        if (client.gui.screen() == null && this.commandCooldown.ready(enteredTick) && this.prepareSaleStack(player)) {
            ServerAdapter serverAdapter = ServerAdapters.current();
            serverAdapter.auctionCommand().flatMap(var1x -> ServerCommands.auctionSell(var1x, this.salePrice)).ifPresentOrElse(var5x -> {
                serverAdapter.sendCommand(player, var5x);
                this.commandCooldown.tryAcquire(enteredTick, 100L);
                this.saleConfirmed = false;
                this.saleRejected = false;
                this.machine.transition(State.WAIT_SALE_CONFIRMATION, enteredTick);
            }, () -> this.finishCycle(client, enteredTick, 100L));
        } else {
            if (this.machine.ticksInState(enteredTick) > 100L) {
                this.finishCycle(client, enteredTick, 100L);
            }
        }
    }

    private void openTable(Minecraft client, LocalPlayer player, long enteredTick) {
        if (player.containerMenu instanceof CraftingMenu craftingMenu) {
            this.ownedContainerId = craftingMenu.containerId;
            this.crafting.reset();
            this.machine.transition(State.CRAFT_BLOCKS, enteredTick);
        } else if (this.machine.ticksInState(enteredTick) > 100L) {
            this.finishCycle(client, enteredTick, 100L);
        } else {
            this.interactBlock(client, player, enteredTick);
        }
    }

    private void finishCycle(Minecraft client, long enteredTick, long var4) {
        this.closeOwned(client);
        this.navigator.close();
        this.restoreSaleStack(client.player);
        this.targetVillager = null;
        this.targetBlock = null;
        this.selectedOffer = -1;
        this.tradeActions = 0;
        this.depositActions = 0;
        this.saleCount = 0;
        this.salePrice = 0L;
        this.saleConfirmed = false;
        this.saleRejected = false;
        this.crafting.reset();
        this.machine.transition(State.WAIT, enteredTick);
        this.nextWorkTick = enteredTick + Math.max(1L, var4);
        if (this.resourcesClaimed) {
            this.resourcesClaimed = false;
            AutomationCoordinator.INSTANCE.release(this);
        }
    }

    private void openAuctionSearch(Minecraft client, LocalPlayer player, long enteredTick) {
        if (this.commandCooldown.ready(enteredTick)) {
            ServerAdapter serverAdapter = ServerAdapters.current();
            serverAdapter.auctionCommand()
                .flatMap(var1x -> ServerCommands.auctionSearch(var1x, this.auctionQuery.getValue()))
                .ifPresentOrElse(var6 -> {
                this.saleCount = largestStackCount(player, Items.GOLD_BLOCK);
                if (this.saleCount <= 0) {
                    this.finishCycle(client, enteredTick, 40L);
                } else {
                    serverAdapter.sendCommand(player, var6);
                    this.commandCooldown.tryAcquire(enteredTick, 40L);
                    this.machine.transition(State.WAIT_AUCTION_SEARCH, enteredTick);
                }
            }, () -> this.finishCycle(client, enteredTick, 100L));
        }
    }

    @Override
    protected void onPveEnable() {
        this.resetRuntime(false);
    }

    private boolean prepareSaleStack(LocalPlayer player) {
        if (this.saleCount < 64) {
            return false;
        } else {
            ItemStack mainHandItem = player.getMainHandItem();
            if (mainHandItem.is(Items.GOLD_BLOCK) && mainHandItem.getCount() == this.saleCount) {
                return true;
            } else {
                int saleSwapMenuSlot = InventoryClicks.findPlayerMenuSlot(player, stack -> stack.is(Items.GOLD_BLOCK) && 
                    stack.getCount() == this.saleCount);
                if (saleSwapMenuSlot >= 0 && player.containerMenu == player.inventoryMenu) {
                    if (this.originalSelectedSlot < 0) {
                        this.originalSelectedSlot = player.getInventory().getSelectedSlot();
                    }
                    if (saleSwapMenuSlot >= 36 && saleSwapMenuSlot <= 44) {
                        this.saleHotbarSlot = saleSwapMenuSlot - 36;
                        return HotbarItems.selectHotbar(player, this.saleHotbarSlot);
                    } else {
                        this.saleHotbarSlot = player.getInventory().getSelectedSlot();
                        this.saleSwapMenuSlot = saleSwapMenuSlot;
                        return InventoryClicks.swapWithHotbar(saleSwapMenuSlot, this.saleHotbarSlot);
                    }
                } else {
                    return false;
                }
            }
        }
    }

    private static boolean isGold(ItemStack stack) {
        return stack.is(Items.GOLD_BLOCK) || stack.is(Items.GOLD_INGOT) || stack.is(Items.GOLD_NUGGET);
    }

    private void restoreSaleStack(LocalPlayer player) {
        if (player != null && player.containerMenu == player.inventoryMenu) {
            if (this.saleSwapMenuSlot >= 0 && this.saleHotbarSlot >= 0) {
                InventoryClicks.swapWithHotbar(this.saleSwapMenuSlot, this.saleHotbarSlot);
            }
            if (this.originalSelectedSlot >= 0) {
                HotbarItems.selectHotbar(player, this.originalSelectedSlot);
            }
        }
        this.originalSelectedSlot = -1;
        this.saleSwapMenuSlot = -1;
        this.saleHotbarSlot = -1;
    }

    private void closeOwned(Minecraft client) {
        if (client.player == null || 
            !(client.player.containerMenu instanceof CraftingMenu craftingMenu && 
            craftingMenu.containerId == this.ownedContainerId && 
            !this.crafting.cleanup(client, craftingMenu))) {
            ContainerActions.closeOwned(client, this.ownedContainerId);
            this.ownedContainerId = -1;
        }
    }

    private void moveBlock(LocalPlayer player, State state, long enteredTick) {
        if (this.targetBlock == null) {
            this.finishCycle(Minecraft.getInstance(), enteredTick, 100L);
        } else if (NavigationTask.arrived(player, this.targetBlock, 3.7)) {
            this.navigator.cancel();
            this.machine.transition(state, enteredTick);
        } else {
            this.navigator.moveTo(player, this.targetBlock, 3);
            if (this.machine.ticksInState(enteredTick) > 240L) {
                this.finishCycle(Minecraft.getInstance(), enteredTick, 100L);
            }
        }
    }

    private void openShop(Minecraft client, LocalPlayer player, long enteredTick) {
        if (this.commandCooldown.tryAcquire(enteredTick, 40L)) {
            ServerAdapters.current().sendCommand(player, ServerCommands.shop());
            this.machine.transition(State.WAIT_SHOP_MENU, enteredTick);
        }
    }

    private static int largestStackCount(LocalPlayer player, Item item) {
        int var2 = 0;
        for (int index = 0; index < 36; index++) {
            ItemStack item2 = player.getInventory().getItem(index);
            if (item2.is(item)) {
                var2 = Math.max(var2, item2.getCount());
            }
        }
        return var2;
    }

    @Override
    protected void onPveDisable() {
        this.resetRuntime(true);
    }

    private void findDeposit(Minecraft client, LocalPlayer player, long enteredTick) {
        this.targetBlock = WorkstationSearch.nearestSignedChest(client.level, player, Math.round(this.chestScanRadius.getValue()
            .floatValue()), this.chestKeyword.getValue());
        if (this.targetBlock == null) {
            this.finishCycle(client, enteredTick, 100L);
        } else {
            this.machine.transition(State.MOVE_DEPOSIT, enteredTick);
        }
    }

    private void trade(Minecraft client, LocalPlayer player, long offerSelectedTick) {
        if (!(player.containerMenu instanceof MerchantMenu merchantMenu && merchantMenu.containerId == this.ownedContainerId)) {
            this.finishCycle(client, offerSelectedTick, 60L);
        } else if (this.tradeActions >= 128) {
            this.closeOwned(client);
            this.machine.transition(State.SELECT, offerSelectedTick);
        } else if (this.selectedOffer >= 0) {
            if (offerSelectedTick - this.offerSelectedTick >= 3L) {
                ItemStack item = merchantMenu.getSlot(2).getItem();
                if (isGold(item)) {
                    if (ContainerActions.quickMove(client, merchantMenu, 2)) {
                        this.tradeActions++;
                        this.selectedOffer = -1;
                        this.actionCooldown.defer(offerSelectedTick, 3L);
                    }
                } else if (offerSelectedTick - this.offerSelectedTick > 40L) {
                    this.markVillagerExhausted(offerSelectedTick);
                    this.closeOwned(client);
                    this.machine.transition(State.SELECT, offerSelectedTick);
                }
            }
        } else if (this.actionCooldown.ready(offerSelectedTick)) {
            int selectedOffer = bestOffer(merchantMenu, HotbarItems.count(player, Items.EMERALD));
            if (selectedOffer < 0) {
                this.markVillagerExhausted(offerSelectedTick);
                this.closeOwned(client);
                this.machine.transition(State.SELECT, offerSelectedTick);
            } else {
                merchantMenu.setSelectionHint(selectedOffer);
                merchantMenu.tryMoveItems(selectedOffer);
                player.connection.send(new ServerboundSelectTradePacket(selectedOffer));
                this.selectedOffer = selectedOffer;
                this.offerSelectedTick = offerSelectedTick;
            }
        }
    }

    private void deposit(Minecraft client, LocalPlayer player, long enteredTick) {
        if (!(player.containerMenu instanceof ChestMenu chestMenu && chestMenu.containerId == this.ownedContainerId)) {
            this.finishCycle(client, enteredTick, 60L);
        } else if (this.actionCooldown.ready(enteredTick)) {
            int var9 = ContainerInventory.containerSlotCount(chestMenu);
            int var7 = -1;
            for (int index = var9; index < chestMenu.slots.size(); index++) {
                if (chestMenu.isValidSlotIndex(index) && isGold(chestMenu.getSlot(index).getItem())) {
                    var7 = index;
                    break;
                }
            }
            if (var7 >= 0 && this.depositActions++ < 24) {
                if (ContainerActions.quickMove(client, chestMenu, var7)) {
                    this.actionCooldown.tryAcquire(enteredTick, 3L);
                }
            } else {
                this.moneyDry = false;
                this.closeOwned(client);
                this.finishCycle(client, enteredTick, 100L);
            }
        }
    }

    private void handleChat(String var1) {
        if (this.isEnabled()) {
            if (ServerAmounts.containsAny(
                var1, 
                "недостаточно денег", 
                "не хватает денег", 
                "недостаточно средств", 
                "insufficient funds", 
                "not enough money")) {
                long var2 = ServerAmounts.largestAmount(var1).orElse(100000L);
                SynchronizationModule.requestMoney((int) Math.min(2147483647L, var2));
                this.moneyDry = true;
                this.shopRetryTick = this.lastTick + 200L;
                this.closeOwned(Minecraft.getInstance());
                this.machine.transition(State.SELECT, this.lastTick);
            } else {
                if (ServerAmounts.containsAny(var1, "не удалось выставить", "хранилищ", "слот", "ah rent", "auction slots are full")) {
                    this.saleRejected = true;
                    this.auctionRetryTick = this.lastTick + 1200L;
                } else if (ServerAmounts.containsAny(var1, "выставлен на продажу", "listed for sale")) {
                    this.saleConfirmed = true;
                    this.auctionRetryTick = 0L;
                }
            }
        }
    }

    @Override
    protected void onPvePreempted(RevocationReason revocationReason) {
        this.resetRuntime(true);
    }

    private void selectWork(Minecraft client, LocalPlayer player, long enteredTick) {
        if (client.gui.screen() != null || player.containerMenu != player.inventoryMenu) {
            this.finishCycle(client, enteredTick, 20L);
        } else if (this.ensureCycleResources(enteredTick)) {
            int var5 = HotbarItems.count(player, Items.EMERALD);
            int var6 = HotbarItems.count(player, Items.GOLD_INGOT);
            int var7 = HotbarItems.count(player, Items.GOLD_BLOCK);
            switch(TradeActions.tradeAction(
                var5, 
                var6, 
                var7, 
                Math.toIntExact(Math.round(this.emeraldReserve.getValue())), 
                this.buyEmeralds.getValue(), 
                this.depositGold.getValue(), 
                this.craftBlocks.getValue(), 
                this.autoSellBlocks.getValue(), 
                this.moneyDry, 
                enteredTick >= this.shopRetryTick, 
                enteredTick >= this.auctionRetryTick, 
                largestStackCount(player, Items.GOLD_BLOCK) >= 64)) {
                case SELL_BLOCKS:
                    this.machine.transition(State.OPEN_AUCTION_SEARCH, enteredTick);
                    break;
                case CRAFT_BLOCKS:
                    this.machine.transition(State.FIND_TABLE, enteredTick);
                    break;
                case DEPOSIT_GOLD:
                    this.machine.transition(State.FIND_DEPOSIT, enteredTick);
                    break;
                case TRADE:
                    this.machine.transition(State.FIND_VILLAGER, enteredTick);
                    break;
                case BUY_EMERALDS:
                    this.machine.transition(State.OPEN_SHOP, enteredTick);
                    break;
                case WAIT:
                    this.finishCycle(client, enteredTick, 40L);
            }
        }
    }

    public AutoTradeModule() {
        super("AutoTrade", "Buys emeralds, trades with clerics, and processes the resulting gold", -1, AutomationPriority.FEATURE);
        this.scanRadius = this.register(new NumberSetting("Villager Radius", 16.0, 8.0, 28.0, 1.0, ""));
        this.depositGold = this.register(new BooleanSetting("Store Gold", true));
        this.chestScanRadius = this.register(new NumberSetting("Chest Radius", 16.0, 4.0, 32.0, 1.0, ""));
        this.chestKeyword = this.register(new StringSetting("Chest Sign", "золото", 32).visibleWhen(this.depositGold::getValue));
        this.autoSellBlocks = this.register(new BooleanSetting("Sell Blocks", true));
        this.craftBlocks = this.register(new BooleanSetting("Craft Blocks", true));
        this.auctionQuery = this.register(new StringSetting("Auction Search", "золотой блок", 40).visibleWhen(this.autoSellBlocks::getValue));
        this.restockCheck = this.register(new NumberSetting("Restock Check", 180.0, 30.0, 600.0, 10.0, " s"));
        this.machine = new StateMachine<>(State.WAIT);
        this.navigator = new NavigationTask(NavigationService.INSTANCE);
        this.crafting = new CraftingGrid();
        this.actionCooldown = new TickRateLimiter();
        this.commandCooldown = new TickRateLimiter();
        this.exhaustedVillagers = new HashMap<>();
        this.ownedContainerId = -1;
        this.selectedOffer = -1;
        this.originalSelectedSlot = -1;
        this.saleSwapMenuSlot = -1;
        this.saleHotbarSlot = -1;
    }

    private static int goldValue(ItemStack stack) {
        if (stack.is(Items.GOLD_BLOCK)) {
            return stack.getCount() * 9;
        } else if (stack.is(Items.GOLD_INGOT)) {
            return stack.getCount();
        } else {
            return stack.is(Items.GOLD_NUGGET) ? Math.max(1, stack.getCount() / 9) : 0;
        }
    }

    private void waitSaleConfirmation(Minecraft client, long enteredTick) {
        if (this.saleConfirmed || this.saleRejected || this.machine.ticksInState(enteredTick) > 100L) {
            this.finishCycle(client, enteredTick, this.saleRejected ? 1200L : 40L);
        }
    }

    private void waitShopMenu(Minecraft client, LocalPlayer player, long enteredTick) {
        if (this.machine.ticksInState(enteredTick) > 100L) {
            this.finishCycle(client, enteredTick, 100L);
        } else if (ContainerActions.titleContains(client, "магазин", "shop") && player.containerMenu != player.inventoryMenu) {
            AbstractContainerMenu abstractContainerMenu = player.containerMenu;
            int containerSlot = ContainerActions.findContainerSlot(abstractContainerMenu, stack -> stack.is(Items.EMERALD) || 
                AuctionLore.containsAny(stack, "изумруд", "emerald"));
            if (containerSlot >= 0) {
                this.ownedContainerId = abstractContainerMenu.containerId;
                this.shopEmeraldBefore = HotbarItems.count(player, Items.EMERALD);
                if (ContainerActions.click(client, abstractContainerMenu, containerSlot, 0, ContainerInput.PICKUP)) {
                    this.actionCooldown.tryAcquire(enteredTick, 8L);
                    this.machine.transition(State.BUY_SHOP, enteredTick);
                }
            }
        }
    }

    private boolean ensureCycleResources(long var1) {
        if (this.resourcesClaimed) {
            return true;
        } else if (!this.claim(
            AutomationResource.MOVEMENT, 
            AutomationResource.NAVIGATION, 
            AutomationResource.INVENTORY, 
            AutomationResource.SCREEN, 
            AutomationResource.CHAT)) {
            this.nextWorkTick = var1 + 5L;
            return false;
        } else {
            this.resourcesClaimed = true;
            return true;
        }
    }

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPhase() == Phase.PRE) {
            String var2 = ServerChatText.incomingText(event.getPacket());
            if (var2 != null) {
                String var3 = ServerAmounts.normalize(var2);
                Minecraft.getInstance().execute(() -> this.handleChat(var3));
            }
        }
    }

    private void markVillagerExhausted(long var1) {
        if (this.targetVillager != null) {
            long var3 = Math.round(this.restockCheck.getValue() * 20.0);
            this.exhaustedVillagers.put(this.targetVillager.getUUID(), var1 + Math.max(1L, var3));
        }
        this.targetVillager = null;
    }

    private void resetRuntime(boolean var1) {
        Minecraft client = Minecraft.getInstance();
        if (var1) {
            this.closeOwned(client);
            this.restoreSaleStack(client.player);
        }
        this.navigator.close();
        this.machine.reset(0L);
        this.actionCooldown.reset();
        this.commandCooldown.reset();
        this.crafting.reset();
        this.exhaustedVillagers.clear();
        this.nextWorkTick = 0L;
        this.shopRetryTick = 0L;
        this.auctionRetryTick = 0L;
        if (this.resourcesClaimed) {
            this.resourcesClaimed = false;
            AutomationCoordinator.INSTANCE.release(this);
        }
        this.moneyDry = false;
        this.targetVillager = null;
        this.targetBlock = null;
        this.ownedContainerId = -1;
        this.selectedOffer = -1;
        this.tradeActions = 0;
        this.depositActions = 0;
        this.saleCount = 0;
        this.salePrice = 0L;
        this.originalSelectedSlot = -1;
        this.saleSwapMenuSlot = -1;
        this.saleHotbarSlot = -1;
        this.saleConfirmed = false;
        this.saleRejected = false;
        this.lastTick = 0L;
    }

    private void craftBlocks(Minecraft client, long enteredTick) {
        if (!(client.player.containerMenu instanceof CraftingMenu craftingMenu && craftingMenu.containerId == this.ownedContainerId)) {
            this.finishCycle(client, enteredTick, 60L);
        } else if (this.actionCooldown.ready(enteredTick)) {
            Result result = this.crafting.tick(client, craftingMenu, Recipe.GOLD_BLOCK);
            this.actionCooldown.tryAcquire(enteredTick, 2L);
            if (result == Result.CRAFTED) {
                this.closeOwned(client);
                this.machine.transition(State.SELECT, enteredTick);
            } else if (result == Result.FAILED) {
                this.crafting.cleanup(client, craftingMenu);
                this.finishCycle(client, enteredTick, 100L);
            }
        }
    }

    private void waitAuctionSearch(Minecraft client, long enteredTick) {
        if (this.machine.ticksInState(enteredTick) > 100L) {
            this.finishCycle(client, enteredTick, 100L);
        } else if (ContainerActions.titleContains(client, "аукцион", "auction")) {
            AbstractContainerMenu abstractContainerMenu = client.player.containerMenu;
            this.ownedContainerId = abstractContainerMenu.containerId;
            OptionalLong optionalLong = AuctionPricing.competitivePrice(abstractContainerMenu, Items.GOLD_BLOCK, this.auctionQuery.getValue(), this.saleCount);
            if (!optionalLong.isEmpty()) {
                this.salePrice = optionalLong.getAsLong();
                this.closeOwned(client);
                this.machine.transition(State.LIST_AUCTION, enteredTick);
            }
        }
    }

    private void buyFromShop(Minecraft client, LocalPlayer player, long enteredTick) {
        int shopEmeraldBefore = HotbarItems.count(player, Items.EMERALD);
        if (shopEmeraldBefore >= Math.round(this.emeraldReserve.getValue())) {
            this.moneyDry = false;
            this.closeOwned(client);
            this.machine.transition(State.SELECT, enteredTick);
        } else {
            if (shopEmeraldBefore > this.shopEmeraldBefore) {
                this.shopEmeraldBefore = shopEmeraldBefore;
                this.actionCooldown.defer(enteredTick, 8L);
            }
            if (this.machine.ticksInState(enteredTick) <= 200L && player.containerMenu != player.inventoryMenu) {
                if (this.actionCooldown.ready(enteredTick) && ContainerActions.titleContains(client, "магазин", "shop")) {
                    AbstractContainerMenu abstractContainerMenu = player.containerMenu;
                    int containerSlot = ContainerActions.findContainerSlot(abstractContainerMenu, stack -> AuctionLore.containsAny(stack, "купить", "buy", "приобрести"));
                    if (containerSlot >= 0) {
                        this.ownedContainerId = abstractContainerMenu.containerId;
                        if (ContainerActions.click(client, abstractContainerMenu, containerSlot, 0, ContainerInput.PICKUP)) {
                            this.actionCooldown.tryAcquire(enteredTick, 10L);
                        }
                    }
                }
            } else {
                this.finishCycle(client, enteredTick, 100L);
            }
        }
    }

    private void findTable(Minecraft client, LocalPlayer player, long enteredTick) {
        this.targetBlock = WorkstationSearch.nearestCraftingTable(client.level, player, Math.round(this.chestScanRadius.getValue()
            .floatValue()));
        if (this.targetBlock == null) {
            this.finishCycle(client, enteredTick, 100L);
        } else {
            this.machine.transition(State.MOVE_TABLE, enteredTick);
        }
    }

    private void interactBlock(Minecraft client, LocalPlayer player, long var3) {
        if (this.targetBlock != null && this.actionCooldown.tryAcquire(var3, 10L)) {
            client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(this.targetBlock), Direction.UP, this.targetBlock, false));
            player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
        }
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        LocalPlayer player = client.player;
        if (player != null && client.level != null && client.gameMode != null) {
            long lastTick = client.level.getGameTime();
            this.lastTick = lastTick;
            if (ServerAdapters.current().profile() == ServerProfile.FUNTIME) {
                this.exhaustedVillagers.entrySet().removeIf(entry -> lastTick >= entry.getValue());
                switch((State) this.machine.state()) {
                    case TRADE:
                        if (lastTick >= this.nextWorkTick) {
                            this.machine.transition(State.SELECT, lastTick);
                        }
                        break;
                    case OPEN_TRADE:
                        this.selectWork(client, player, lastTick);
                        break;
                    case FIND_VILLAGER:
                        this.openShop(client, player, lastTick);
                        break;
                    case WAIT_AUCTION_SEARCH:
                        this.waitShopMenu(client, player, lastTick);
                        break;
                    case BUY_SHOP:
                        this.buyFromShop(client, player, lastTick);
                        break;
                    case OPEN_AUCTION_SEARCH:
                        this.findVillager(client, player, lastTick);
                        break;
                    case MOVE_DEPOSIT:
                        this.moveVillager(player, lastTick);
                        break;
                    case OPEN_TABLE:
                        this.openTrade(client, player, lastTick);
                        break;
                    case FIND_TABLE:
                        this.trade(client, player, lastTick);
                        break;
                    case LIST_AUCTION:
                        this.findTable(client, player, lastTick);
                        break;
                    case OPEN_DEPOSIT:
                        this.moveBlock(player, State.OPEN_TABLE, lastTick);
                        break;
                    case DEPOSIT:
                        this.openTable(client, player, lastTick);
                        break;
                    case WAIT:
                        this.craftBlocks(client, lastTick);
                        break;
                    case WAIT_SALE_CONFIRMATION:
                        this.findDeposit(client, player, lastTick);
                        break;
                    case MOVE_TABLE:
                        this.moveBlock(player, State.OPEN_DEPOSIT, lastTick);
                        break;
                    case WAIT_SHOP_MENU:
                        this.openDeposit(client, player, lastTick);
                        break;
                    case CRAFT_BLOCKS:
                        this.deposit(client, player, lastTick);
                        break;
                    case SELECT:
                        this.openAuctionSearch(client, player, lastTick);
                        break;
                    case FIND_DEPOSIT:
                        this.waitAuctionSearch(client, lastTick);
                        break;
                    case MOVE_VILLAGER:
                        this.listAuction(client, player, lastTick);
                        break;
                    case OPEN_SHOP:
                        this.waitSaleConfirmation(client, lastTick);
                }
            } else {
                if (this.resourcesClaimed || !this.machine.is(State.WAIT) || this.ownedContainerId >= 0) {
                    this.finishCycle(client, lastTick, 20L);
                }
            }
        }
    }

    private void findVillager(Minecraft client, LocalPlayer player, long enteredTick) {
        double var5 = this.scanRadius.getValue();
        this.targetVillager = client.level.getEntitiesOfClass(Villager.class, player.getBoundingBox()
            .inflate(var5), villager -> villager.isAlive() && 
            villager.getVillagerData()
            .profession()
            .is(VillagerProfession.CLERIC) && 
            !this.exhaustedVillagers.containsKey(villager.getUUID()))
            .stream()
            .min(Comparator.comparingDouble(player::distanceToSqr))
            .orElse(null);
        if (this.targetVillager != null) {
            this.machine.transition(State.MOVE_VILLAGER, enteredTick);
        } else {
            if (!this.depositGold.getValue() || 
                HotbarItems.count(player, Items.GOLD_INGOT) <= 0 && 
                HotbarItems.count(player, Items.GOLD_BLOCK) <= 0) {
                this.finishCycle(client, enteredTick, 100L);
            } else {
                this.machine.transition(State.FIND_DEPOSIT, enteredTick);
            }
        }
    }

    private void moveVillager(LocalPlayer player, long enteredTick) {
        if (this.targetVillager != null && this.targetVillager.isAlive()) {
            if (player.distanceToSqr(this.targetVillager) <= 10.25) {
                this.navigator.cancel();
                this.machine.transition(State.OPEN_TRADE, enteredTick);
            } else {
                this.navigator.moveTo(player, this.targetVillager.blockPosition(), 2);
                if (this.machine.ticksInState(enteredTick) > 240L) {
                    this.markVillagerExhausted(enteredTick);
                    this.machine.transition(State.FIND_VILLAGER, enteredTick);
                }
            }
        } else {
            this.machine.transition(State.FIND_VILLAGER, enteredTick);
        }
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        this.resetRuntime(false);
    }

    private static int emeraldCost(MerchantOffer merchantOffer) {
        int var1 = 0;
        if (merchantOffer.getCostA().is(Items.EMERALD)) {
            var1 += merchantOffer.getCostA().getCount();
        }
        if (merchantOffer.getCostB().is(Items.EMERALD)) {
            var1 += merchantOffer.getCostB().getCount();
        }
        return var1;
    }

    private void openDeposit(Minecraft client, LocalPlayer player, long enteredTick) {
        if (player.containerMenu instanceof ChestMenu chestMenu) {
            this.ownedContainerId = chestMenu.containerId;
            this.depositActions = 0;
            this.machine.transition(State.DEPOSIT, enteredTick);
        } else if (this.machine.ticksInState(enteredTick) > 100L) {
            this.finishCycle(client, enteredTick, 100L);
        } else {
            this.interactBlock(client, player, enteredTick);
        }
    }

    private void openTrade(Minecraft client, LocalPlayer player, long enteredTick) {
        if (player.containerMenu instanceof MerchantMenu merchantMenu) {
            this.ownedContainerId = merchantMenu.containerId;
            this.selectedOffer = -1;
            this.tradeActions = 0;
            this.machine.transition(State.TRADE, enteredTick);
        } else if (this.targetVillager == null || !this.targetVillager.isAlive() || this.machine.ticksInState(enteredTick) > 100L) {
            this.markVillagerExhausted(enteredTick);
            this.machine.transition(State.FIND_VILLAGER, enteredTick);
        } else if (this.actionCooldown.tryAcquire(enteredTick, 10L)) {
            client.gameMode.interact(player, this.targetVillager, new EntityHitResult(this.targetVillager, this.targetVillager.getBoundingBox()
                .getCenter()), InteractionHand.MAIN_HAND);
            player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
        }
    }

    private static int bestOffer(MerchantMenu merchantMenu, int var1) {
        int var2 = -1;
        double var3 = 0.0;
        for (int index = 0; index < merchantMenu.getOffers().size(); index++) {
            MerchantOffer merchantOffer = merchantMenu.getOffers().get(index);
            int var7 = emeraldCost(merchantOffer);
            int var8 = goldValue(merchantOffer.getResult());
            if (!merchantOffer.isOutOfStock() && var7 > 0 && var7 <= var1 && var8 > 0) {
                double var9 = (double) var8 / var7;
                if (var9 > var3) {
                    var3 = var9;
                    var2 = index;
                }
            }
        }
        return var2;
    }

    static enum State {

        WAIT,
        SELECT,
        OPEN_SHOP,
        WAIT_SHOP_MENU,
        BUY_SHOP,
        FIND_VILLAGER,
        MOVE_VILLAGER,
        OPEN_TRADE,
        TRADE,
        FIND_TABLE,
        MOVE_TABLE,
        OPEN_TABLE,
        CRAFT_BLOCKS,
        FIND_DEPOSIT,
        MOVE_DEPOSIT,
        OPEN_DEPOSIT,
        DEPOSIT,
        OPEN_AUCTION_SEARCH,
        WAIT_AUCTION_SEARCH,
        LIST_AUCTION,
        WAIT_SALE_CONFIRMATION
    }
}
