package klodovka.klaifmvp.module.impl.pve;

import java.util.OptionalLong;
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
import klodovka.klaifmvp.inventory.InventoryClicks;
import klodovka.klaifmvp.server.ServerAdapter;
import klodovka.klaifmvp.server.ServerAdapters;
import klodovka.klaifmvp.server.ServerProfile;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class AutoCrafterModule extends AutomationModule {

    private final NavigationTask navigator;

    private final StateMachine<State> machine;

    public final BooleanSetting takeCrafterChest;

    public static final String RECIPE_ENCHANTED_GOLDEN_APPLE = "Enchanted Golden Apple";

    private int saleHotbarSlot;

    private static final long OPEN_TIMEOUT_TICKS = 100L;

    private long lastTick;

    private final TickRateLimiter actionCooldown;

    private int originalSelectedSlot;

    private int saleCount;

    private int saleSwapMenuSlot;

    private boolean saleConfirmed;

    private ChestKind chestKind;

    private static final long MOVE_TIMEOUT_TICKS = 240L;

    public final ModeSetting craft = this.register(new ModeSetting("Craft", "Enchanted Golden Apple", "Enchanted Golden Apple"));

    private Recipe pendingRecipe;

    private int ownedContainerId;

    public final BooleanSetting autoSell = this.register(new BooleanSetting("Auto Sell", true));

    private final TickRateLimiter commandCooldown;

    private static final long AUCTION_RETRY_TICKS = 1200L;

    private BlockPos targetBlock;

    private long salePrice;

    private final CraftingGrid crafting;

    private boolean resourcesClaimed;

    private boolean saleRejected;

    private static final int SEARCH_RADIUS = 16;

    private long nextWorkTick;

    private int lootActions;

    private long auctionRetryTick;

    private void openAuctionSearch(Minecraft client, LocalPlayer player, long enteredTick) {
        if (this.commandCooldown.ready(enteredTick)) {
            ServerAdapter serverAdapter = ServerAdapters.current();
            String var6 = "зачарованное золотое яблоко";
            serverAdapter.auctionCommand().flatMap(var1x -> ServerCommands.auctionSearch(var1x, var6)).ifPresentOrElse(var6x -> {
                this.saleCount = largestStackCount(player, Items.ENCHANTED_GOLDEN_APPLE);
                if (this.saleCount <= 0) {
                    this.finishCycle(client, enteredTick, 40L);
                } else {
                    serverAdapter.sendCommand(player, var6x);
                    this.commandCooldown.tryAcquire(enteredTick, 40L);
                    this.machine.transition(State.WAIT_AUCTION_SEARCH, enteredTick);
                }
            }, () -> this.finishCycle(client, enteredTick, 100L));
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
                switch((State) this.machine.state()) {
                    case CRAFT:
                        if (lastTick >= this.nextWorkTick) {
                            this.machine.transition(State.SELECT, lastTick);
                        }
                        break;
                    case WAIT_SALE_CONFIRMATION:
                        this.selectWork(client, player, lastTick);
                        break;
                    case LIST_AUCTION:
                        this.findChest(client, player, lastTick);
                        break;
                    case MOVE_CHEST:
                        this.moveToTarget(player, State.OPEN_CHEST, lastTick);
                        break;
                    case WAIT_AUCTION_SEARCH:
                        this.openChest(client, player, lastTick);
                        break;
                    case WAIT:
                        this.lootChest(client, player, lastTick);
                        break;
                    case LOOT_CHEST:
                        this.findTable(client, player, lastTick);
                        break;
                    case MOVE_TABLE:
                        this.moveToTarget(player, State.OPEN_TABLE, lastTick);
                        break;
                    case OPEN_TABLE:
                        this.openTable(client, player, lastTick);
                        break;
                    case FIND_TABLE:
                        this.craft(client, lastTick);
                        break;
                    case OPEN_CHEST:
                        this.openAuctionSearch(client, player, lastTick);
                        break;
                    case SELECT:
                        this.waitAuctionSearch(client, lastTick);
                        break;
                    case FIND_CHEST:
                        this.listAuction(client, player, lastTick);
                        break;
                    case OPEN_AUCTION_SEARCH:
                        this.waitSaleConfirmation(client, lastTick);
                }
            } else {
                if (this.resourcesClaimed || !this.machine.is(State.WAIT) || this.ownedContainerId >= 0) {
                    this.finishCycle(client, lastTick, 20L);
                }
            }
        }
    }

    private void waitAuctionSearch(Minecraft client, long enteredTick) {
        if (this.machine.ticksInState(enteredTick) > 100L) {
            this.finishCycle(client, enteredTick, 100L);
        } else if (ContainerActions.titleContains(client, "аукцион", "auction")) {
            AbstractContainerMenu abstractContainerMenu = client.player.containerMenu;
            this.ownedContainerId = abstractContainerMenu.containerId;
            OptionalLong optionalLong = AuctionPricing.competitivePrice(abstractContainerMenu, Items.ENCHANTED_GOLDEN_APPLE, "зачарованное золотое яблоко", this.saleCount);
            if (!optionalLong.isEmpty()) {
                this.salePrice = optionalLong.getAsLong();
                this.closeOwned(client);
                this.machine.transition(State.LIST_AUCTION, enteredTick);
            }
        }
    }

    private boolean shouldLoot(ItemStack stack, int var2, int var3, int var4) {
        return switch(this.chestKind) {
            case CRAFTER ->
                var2 < 1 && stack.is(Items.APPLE);
            case APPLE ->
                var3 < 8 && (stack.is(Items.GOLD_BLOCK) || var4 < 72 && stack.is(Items.GOLD_INGOT));
            case GOLD ->
                var2 < 1 && stack.is(Items.APPLE) || var3 < 8 && (stack.is(Items.GOLD_BLOCK) || var4 < 72 && stack.is(Items.GOLD_INGOT));
        };
    }

    private void finishCycle(Minecraft client, long enteredTick, long var4) {
        this.closeOwned(client);
        this.navigator.close();
        this.restoreSaleStack(client.player);
        this.targetBlock = null;
        this.chestKind = null;
        this.pendingRecipe = null;
        this.saleCount = 0;
        this.salePrice = 0L;
        this.saleConfirmed = false;
        this.saleRejected = false;
        this.lootActions = 0;
        this.crafting.reset();
        this.machine.transition(State.WAIT, enteredTick);
        this.nextWorkTick = enteredTick + Math.max(1L, var4);
        if (this.resourcesClaimed) {
            this.resourcesClaimed = false;
            AutomationCoordinator.INSTANCE.release(this);
        }
    }

    private void craft(Minecraft client, long enteredTick) {
        if (!(client.player.containerMenu instanceof CraftingMenu craftingMenu && 
            craftingMenu.containerId == this.ownedContainerId && 
            this.pendingRecipe != null)) {
            this.finishCycle(client, enteredTick, 60L);
        } else if (this.actionCooldown.ready(enteredTick)) {
            Result result = this.crafting.tick(client, craftingMenu, this.pendingRecipe);
            this.actionCooldown.tryAcquire(enteredTick, 2L);
            if (result == Result.CRAFTED) {
                this.closeOwned(client);
                this.pendingRecipe = null;
                this.machine.transition(State.SELECT, enteredTick);
            } else if (result == Result.FAILED) {
                this.crafting.cleanup(client, craftingMenu);
                this.finishCycle(client, enteredTick, 100L);
            }
        }
    }

    private void lootChest(Minecraft client, LocalPlayer player, long enteredTick) {
        if (player.containerMenu instanceof ChestMenu chestMenu && chestMenu.containerId == this.ownedContainerId) {
            int var10 = HotbarItems.count(player, Items.APPLE);
            int var7 = HotbarItems.count(player, Items.GOLD_BLOCK);
            int var8 = HotbarItems.count(player, Items.GOLD_INGOT);
            if (var10 >= 1 && (var7 >= 8 || var8 >= 9)) {
                this.closeOwned(client);
                this.machine.transition(State.SELECT, enteredTick);
            } else if (this.actionCooldown.ready(enteredTick)) {
                int containerSlot = ContainerActions.findContainerSlot(chestMenu, stack -> this.shouldLoot(stack, var10, var7, var8));
                if (containerSlot >= 0 && this.lootActions++ < 20) {
                    if (ContainerActions.quickMove(client, chestMenu, containerSlot)) {
                        this.actionCooldown.tryAcquire(enteredTick, 3L);
                    }
                } else {
                    this.closeOwned(client);
                    this.machine.transition(State.SELECT, enteredTick);
                }
            }
        } else {
            this.finishCycle(client, enteredTick, 60L);
        }
    }

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPhase() == Phase.PRE) {
            String var2 = ServerChatText.incomingText(event.getPacket());
            if (var2 != null) {
                String var3 = ServerAmounts.normalize(var2);
                Minecraft.getInstance().execute(() -> {
                    if (this.isEnabled()) {
                        if (ServerAmounts.containsAny(
                            var3, 
                            "не удалось выставить", 
                            "хранилищ", 
                            "слот", 
                            "ah rent", 
                            "auction slots are full")) {
                            this.saleRejected = true;
                            this.auctionRetryTick = this.lastTick + 1200L;
                        } else if (ServerAmounts.containsAny(var3, "выставлен на продажу", "listed for sale")) {
                            this.saleConfirmed = true;
                            this.auctionRetryTick = 0L;
                        }
                    }
                });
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

    @Override
    protected void onPveDisable() {
        this.resetRuntime(true);
    }

    private void findChest(Minecraft client, LocalPlayer player, long enteredTick) {
        this.targetBlock = this.findSignedChest(client, player, this.chestKind);
        if (this.targetBlock == null) {
            if (this.autoSell.getValue() && 
                enteredTick >= this.auctionRetryTick && 
                HotbarItems.count(player, Items.ENCHANTED_GOLDEN_APPLE) > 0) {
                this.machine.transition(State.OPEN_AUCTION_SEARCH, enteredTick);
            } else {
                this.finishCycle(client, enteredTick, 100L);
            }
        } else {
            this.machine.transition(State.MOVE_CHEST, enteredTick);
        }
    }

    @Override
    protected void onPveEnable() {
        this.resetRuntime(false);
    }

    private BlockPos firstSignedChest(Minecraft client, LocalPlayer player, String... values) {
        for (String var7 : values) {
            BlockPos pos = WorkstationSearch.nearestSignedChest(client.level, player, 16, var7);
            if (pos != null) {
                return pos;
            }
        }
        return null;
    }

    private void interactTarget(Minecraft client, LocalPlayer player, long var3) {
        if (this.targetBlock != null && this.actionCooldown.tryAcquire(var3, 10L)) {
            client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(this.targetBlock), Direction.UP, this.targetBlock, false));
            player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
        }
    }

    private void moveToTarget(LocalPlayer player, State state, long enteredTick) {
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

    private void closeOwned(Minecraft client) {
        if (client.player == null || 
            !(client.player.containerMenu instanceof CraftingMenu craftingMenu && 
            craftingMenu.containerId == this.ownedContainerId && 
            !this.crafting.cleanup(client, craftingMenu))) {
            ContainerActions.closeOwned(client, this.ownedContainerId);
            this.ownedContainerId = -1;
        }
    }

    private void openTable(Minecraft client, LocalPlayer player, long enteredTick) {
        if (player.containerMenu instanceof CraftingMenu craftingMenu) {
            this.ownedContainerId = craftingMenu.containerId;
            this.crafting.reset();
            this.machine.transition(State.CRAFT, enteredTick);
        } else if (this.machine.ticksInState(enteredTick) > 100L) {
            this.finishCycle(client, enteredTick, 100L);
        } else {
            this.interactTarget(client, player, enteredTick);
        }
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

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        this.resetRuntime(false);
    }

    private boolean prepareSaleStack(LocalPlayer player) {
        if (this.saleCount <= 0) {
            return false;
        } else {
            ItemStack mainHandItem = player.getMainHandItem();
            if (mainHandItem.is(Items.ENCHANTED_GOLDEN_APPLE) && mainHandItem.getCount() == this.saleCount) {
                return true;
            } else {
                int saleSwapMenuSlot = InventoryClicks.findPlayerMenuSlot(player, stack -> stack.is(Items.ENCHANTED_GOLDEN_APPLE) && 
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

    private void findTable(Minecraft client, LocalPlayer player, long enteredTick) {
        this.targetBlock = WorkstationSearch.nearestCraftingTable(client.level, player, 16);
        if (this.targetBlock == null) {
            this.finishCycle(client, enteredTick, 100L);
        } else {
            this.machine.transition(State.MOVE_TABLE, enteredTick);
        }
    }

    @Override
    protected void onPvePreempted(RevocationReason revocationReason) {
        this.resetRuntime(true);
    }

    private boolean canTakeResources() {
        return SynchronizationModule.isActive() || this.takeCrafterChest.getValue();
    }

    private void selectWork(Minecraft client, LocalPlayer player, long enteredTick) {
        if (client.gui.screen() != null || player.containerMenu != player.inventoryMenu) {
            this.finishCycle(client, enteredTick, 20L);
        } else if (this.ensureCycleResources(enteredTick)) {
            int var5 = HotbarItems.count(player, Items.ENCHANTED_GOLDEN_APPLE);
            int var6 = HotbarItems.count(player, Items.APPLE);
            int var7 = HotbarItems.count(player, Items.GOLD_BLOCK);
            int var8 = HotbarItems.count(player, Items.GOLD_INGOT);
            boolean canTakeResources = this.canTakeResources();
            switch(TradeActions.crafterAction(
                var5, 
                var6, 
                var7, 
                var8, 
                this.autoSell.getValue(), 
                canTakeResources, 
                enteredTick >= this.auctionRetryTick)) {
                case SELL:
                    this.machine.transition(State.OPEN_AUCTION_SEARCH, enteredTick);
                    break;
                case CRAFT_APPLE:
                    this.pendingRecipe = Recipe.ENCHANTED_GOLDEN_APPLE;
                    this.machine.transition(State.FIND_TABLE, enteredTick);
                    break;
                case CRAFT_GOLD_BLOCK:
                    this.pendingRecipe = Recipe.GOLD_BLOCK;
                    this.machine.transition(State.FIND_TABLE, enteredTick);
                    break;
                case TAKE_APPLES:
                    this.chestKind = SynchronizationModule.isActive() ? ChestKind.APPLE : ChestKind.CRAFTER;
                    this.machine.transition(State.FIND_CHEST, enteredTick);
                    break;
                case TAKE_GOLD:
                    this.chestKind = SynchronizationModule.isActive() ? ChestKind.GOLD : ChestKind.CRAFTER;
                    this.machine.transition(State.FIND_CHEST, enteredTick);
                    break;
                case WAIT:
                    this.finishCycle(client, enteredTick, 40L);
            }
        }
    }

    public AutoCrafterModule() {
        super("AutoCrafter", "Crafts enchanted golden apples from signed resource chests", -1, AutomationPriority.FEATURE);
        this.takeCrafterChest = this.register(new BooleanSetting("Take from Crafter Chest", false).visibleWhen(() -> !SynchronizationModule.isActive()));
        this.machine = new StateMachine<>(State.WAIT);
        this.navigator = new NavigationTask(NavigationService.INSTANCE);
        this.crafting = new CraftingGrid();
        this.actionCooldown = new TickRateLimiter();
        this.commandCooldown = new TickRateLimiter();
        this.ownedContainerId = -1;
        this.originalSelectedSlot = -1;
        this.saleSwapMenuSlot = -1;
        this.saleHotbarSlot = -1;
    }

    private void openChest(Minecraft client, LocalPlayer player, long enteredTick) {
        if (player.containerMenu instanceof ChestMenu chestMenu && player.containerMenu != player.inventoryMenu) {
            this.ownedContainerId = chestMenu.containerId;
            this.lootActions = 0;
            this.machine.transition(State.LOOT_CHEST, enteredTick);
        } else if (this.machine.ticksInState(enteredTick) > 100L) {
            this.finishCycle(client, enteredTick, 100L);
        } else {
            this.interactTarget(client, player, enteredTick);
        }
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
        this.nextWorkTick = 0L;
        this.auctionRetryTick = 0L;
        this.targetBlock = null;
        this.chestKind = null;
        this.pendingRecipe = null;
        this.ownedContainerId = -1;
        if (this.resourcesClaimed) {
            this.resourcesClaimed = false;
            AutomationCoordinator.INSTANCE.release(this);
        }
        this.saleCount = 0;
        this.salePrice = 0L;
        this.originalSelectedSlot = -1;
        this.saleSwapMenuSlot = -1;
        this.saleHotbarSlot = -1;
        this.saleConfirmed = false;
        this.saleRejected = false;
        this.lootActions = 0;
        this.lastTick = 0L;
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

    private void waitSaleConfirmation(Minecraft client, long enteredTick) {
        if (this.saleConfirmed || this.saleRejected || this.machine.ticksInState(enteredTick) > 100L) {
            this.finishCycle(client, enteredTick, this.saleRejected ? 1200L : 40L);
        }
    }

    private BlockPos findSignedChest(Minecraft client, LocalPlayer player, ChestKind chestKind) {
        return switch(chestKind) {
            case CRAFTER ->
                this.firstSignedChest(client, player, "яблок", "apple");
            case APPLE ->
                this.firstSignedChest(client, player, "золот", "gold");
            case GOLD ->
                this.firstSignedChest(client, player, "крафтер", "crafter");
        };
    }

    static enum ChestKind {

        APPLE, GOLD, CRAFTER
    }

    static enum State {

        WAIT,
        SELECT,
        FIND_CHEST,
        MOVE_CHEST,
        OPEN_CHEST,
        LOOT_CHEST,
        FIND_TABLE,
        MOVE_TABLE,
        OPEN_TABLE,
        CRAFT,
        OPEN_AUCTION_SEARCH,
        WAIT_AUCTION_SEARCH,
        LIST_AUCTION,
        WAIT_SALE_CONFIRMATION
    }
}
