package klodovka.klaifmvp.module.impl.pve;

import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.util.ArrayList;
import java.util.Locale;
import java.util.function.Predicate;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.automation.AutomationCoordinator.RevocationReason;
import klodovka.klaifmvp.automation.AutomationModule;
import klodovka.klaifmvp.automation.AutomationPriority;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.automation.BlockPositionParser;
import klodovka.klaifmvp.automation.StateMachine;
import klodovka.klaifmvp.automation.navigation.NavigationPolicy;
import klodovka.klaifmvp.automation.navigation.NavigationService;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.inventory.ContainerInventory;
import klodovka.klaifmvp.inventory.InventoryActions;
import klodovka.klaifmvp.inventory.InventoryClickCoordinator;
import klodovka.klaifmvp.inventory.InventoryClicks;
import klodovka.klaifmvp.server.ServerAdapter;
import klodovka.klaifmvp.server.ServerAdapters;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.StringSetting;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class AppleFarmerModule extends AutomationModule implements MinecraftAccess {

    private final StateMachine<Phase> state;

    public final BooleanSetting dropJunk;

    private boolean navigationActive;

    public final StringSetting appleStorage;

    public final BooleanSetting buyXpBottles;

    private final NavigationService navigator;

    private static final int HOME_SETTLE_TICKS = 60;

    private static final double INTERACT_DISTANCE_SQUARED = 20.25;

    private long skipBoneStorageUntil;

    private int repairToolSourceSlot;

    public final NumberSetting repairBelow;

    private long lastActionTick;

    private boolean openedContainer;

    public final NumberSetting verticalScan;

    private static final int OFFHAND_SWAP_BUTTON = 40;

    private long lastNavigationTick;

    public final NumberSetting depositAppleStacks;

    private int blocksBrokenThisCycle;

    private static final int ACTION_INTERVAL_TICKS = 4;

    public final NumberSetting farmRadius;

    private BlockPos appleChest;

    private static final int CRAFT_RESULT_SLOT = 0;

    private BlockPos farmCenter;

    private long craftStepTick;

    private long tick;

    public final BooleanSetting useHomeCommand;

    private boolean buyCommandSent;

    private boolean homeCommandSent;

    public final NumberSetting saplingReserve;

    private boolean miningIssued;

    private int plantedThisCycle;

    private float savedPitch;

    public final NumberSetting boneMealReserve;

    public final StringSetting boneStorage;

    public final NumberSetting treesPerCycle;

    public final StringSetting farmPosition;

    private int craftSourceSlot;

    private static final int CRAFT_INPUT_SLOT = 1;

    private static final int STORAGE_RETRY_TICKS = 1200;

    private int completedCycles;

    public final NumberSetting maxBlocksPerCycle;

    private long skipAppleStorageUntil;

    public final BooleanSetting takeBones = this.register(new BooleanSetting("Take Bones", false));

    private int craftStep;

    public final NumberSetting boneMealPerCycle;

    private float savedYaw;

    public final StringSetting xpBottleBuyCommand;

    private BlockPos boneChest;

    private int boneMealUsedThisCycle;

    private boolean rotationSaved;

    private BlockPos activeWorkPos;

    public final NumberSetting repairTo;

    private boolean storageOpenRequested;

    private static int countItem(LocalPlayer player, Item item) {
        int var2 = 0;
        for (int index = 9; index < 45; index++) {
            ItemStack item2 = player.inventoryMenu.getSlot(index).getItem();
            if (item2.is(item)) {
                var2 += item2.getCount();
            }
        }
        if (player.getOffhandItem().is(item)) {
            var2 += player.getOffhandItem().getCount();
        }
        return var2;
    }

    private void restoreRepairTool(LocalPlayer player) {
        if (this.repairToolSourceSlot >= 0) {
            if (player != null && 
                player.containerMenu == player.inventoryMenu && 
                player.inventoryMenu.isValidSlotIndex(this.repairToolSourceSlot)) {
                this.swapWithOffhand(player, this.repairToolSourceSlot);
            }
            this.repairToolSourceSlot = -1;
        }
    }

    private int findJunkSlot(LocalPlayer player) {
        int var2 = countItem(player, Items.OAK_SAPLING);
        int var3 = intValue(this.saplingReserve);
        for (int index = 9; index < 45; index++) {
            ItemStack item = player.inventoryMenu.getSlot(index).getItem();
            if (!item.isEmpty()) {
                if (item.is(Items.OAK_SAPLING) && var2 > var3) {
                    return index;
                }
                if (item.is(Items.STICK) || 
                    item.is(Items.OAK_LEAVES) || 
                    item.is(Items.WHEAT_SEEDS) || 
                    item.is(Items.BEETROOT_SEEDS) || 
                    item.is(Items.MELON_SEEDS) || 
                    item.is(Items.PUMPKIN_SEEDS)) {
                    return index;
                }
            }
        }
        return -1;
    }

    @Override
    protected void onPvePreempted(RevocationReason revocationReason) {
        this.cancelNavigation();
    }

    private void tickDepositApples(LocalPlayer player) {
        AbstractContainerMenu abstractContainerMenu = this.openStorageMenu(player, this.appleChest);
        if (abstractContainerMenu == null) {
            if (this.state.ticksInState(this.tick) > 200L) {
                this.skipAppleStorageUntil = this.tick + 1200L;
                this.transition(nextPhase(Phase.DEPOSIT_APPLES_OPEN, this.maintenanceSignals(player, true, false, true)));
            }
        } else if (this.state.ticksInState(this.tick) > 400L) {
            this.skipAppleStorageUntil = this.tick + 1200L;
            this.closeFeatureContainer(player);
            this.transition(nextPhase(Phase.DEPOSIT_APPLES_OPEN, this.maintenanceSignals(player, true, false, true)));
        } else {
            int playerContainerSlot = findPlayerContainerSlot(abstractContainerMenu, stack -> stack.is(Items.APPLE));
            if (playerContainerSlot >= 0 && this.actionReady()) {
                InventoryClicks.quickMoveSlot(playerContainerSlot);
                this.lastActionTick = this.tick;
            } else if (playerContainerSlot < 0) {
                this.closeFeatureContainer(player);
                this.transition(nextPhase(Phase.DEPOSIT_APPLES_OPEN, this.maintenanceSignals(player, true, false, false)));
            }
        }
    }

    private void tickCraftBoneMeal(LocalPlayer player) {
        if (this.state.ticksInState(this.tick) > 400L) {
            this.restoreCraftingInventory(player);
            this.skipBoneStorageUntil = this.tick + 1200L;
            this.transition(Phase.PLANT);
        } else {
            int var2 = intValue(this.boneMealReserve);
            if (countItem(player, Items.BONE_MEAL) >= var2 || countItem(player, Items.BONE) <= 0) {
                this.restoreCraftingInventory(player);
                this.transition(nextPhase(Phase.CRAFT_BONE_MEAL, this.maintenanceSignals(player, false, false, false)));
            } else if (player.containerMenu == player.inventoryMenu && !this.openedContainer) {
                switch(this.craftStep) {
                    case 0:
                        if (!player.inventoryMenu.getCarried().isEmpty()) {
                            this.restoreCraftingInventory(player);
                            return;
                        }
                        this.craftSourceSlot = findPlayerSlot(player, Items.BONE);
                        if (this.craftSourceSlot < 0) {
                            this.transition(nextPhase(Phase.CRAFT_BONE_MEAL, this.maintenanceSignals(player, false, true, false)));
                            return;
                        }
                        this.clickPlayerMenu(player, this.craftSourceSlot, 0, ContainerInput.PICKUP);
                        this.clickPlayerMenu(player, 1, 0, ContainerInput.PICKUP);
                        this.craftStep = 1;
                        this.craftStepTick = this.tick;
                        break;
                    case 1:
                        ItemStack item = player.inventoryMenu.getSlot(0).getItem();
                        if (item.is(Items.BONE_MEAL)) {
                            this.clickPlayerMenu(player, 0, 0, ContainerInput.QUICK_MOVE);
                            this.craftStep = 2;
                            this.craftStepTick = this.tick;
                        } else if (this.tick - this.craftStepTick > 20L) {
                            this.craftStep = 2;
                            this.craftStepTick = this.tick;
                        }
                        break;
                    case 2:
                        if (this.tick - this.craftStepTick < 2L) {
                            return;
                        }
                        this.restoreCraftingInventory(player);
                        this.craftStep = 0;
                        this.craftSourceSlot = -1;
                        break;
                    default:
                        this.restoreCraftingInventory(player);
                        this.craftStep = 0;
                }
            } else {
                this.closeFeatureContainer(player);
            }
        }
    }

    private static int findPlayerSlot(LocalPlayer player, Item item) {
        for (int index = 36; index < 45; index++) {
            if (player.inventoryMenu.getSlot(index).getItem().is(item)) {
                return index;
            }
        }
        for (int index2 = 9; index2 < 36; index2++) {
            if (player.inventoryMenu.getSlot(index2).getItem().is(item)) {
                return index2;
            }
        }
        return -1;
    }

    private AbstractContainerMenu openStorageMenu(LocalPlayer player, BlockPos pos) {
        if ((this.storageOpenRequested || this.openedContainer) && InventoryClicks.isContainerScreenOpen()) {
            AbstractContainerMenu openMenu = InventoryClicks.getOpenMenu();
            if (openMenu != null && openMenu != player.inventoryMenu) {
                this.openedContainer = true;
                return openMenu;
            }
        }
        if (pos != null && at(player, pos, 4.0) && this.actionReady()) {
            this.cancelNavigation();
            this.lookAt(player, Vec3.atCenterOf(pos));
            BlockHitResult blockHitResult = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
            mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, blockHitResult);
            player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
            this.storageOpenRequested = true;
            this.lastActionTick = this.tick;
            return null;
        } else {
            return null;
        }
    }

    private static int freeSlots(LocalPlayer player) {
        int var1 = 0;
        for (int index = 9; index < 45; index++) {
            if (player.inventoryMenu.getSlot(index).getItem().isEmpty()) {
                var1++;
            }
        }
        return var1;
    }

    private void closeFeatureContainer(LocalPlayer player) {
        if (this.openedContainer && player != null && player.containerMenu != player.inventoryMenu) {
            player.closeContainer();
        }
        this.openedContainer = false;
        this.storageOpenRequested = false;
    }

    private void tickDropJunk(LocalPlayer player) {
        int var2 = this.dropJunk.getValue() ? this.findJunkSlot(player) : -1;
        boolean timedOut = this.state.ticksInState(this.tick) > 400L;
        if (var2 >= 0 && !timedOut) {
            if (this.actionReady()) {
                ItemStack item = player.inventoryMenu.getSlot(var2).getItem();
                boolean var5 = item.is(Items.OAK_SAPLING);
                this.clickPlayerMenu(player, var2, var5 ? 0 : 1, ContainerInput.THROW);
                this.lastActionTick = this.tick;
            }
        } else {
            this.transition(nextPhase(Phase.DROP_JUNK, this.maintenanceSignals(player, false, false, timedOut)));
        }
    }

    private static int findRepairToolSlot(LocalPlayer player, double var1) {
        int var3 = -1;
        double var4 = Double.POSITIVE_INFINITY;
        for (int index = 9; index < 45; index++) {
            ItemStack item = player.inventoryMenu.getSlot(index).getItem();
            if (needsRepair(item, var1) && enchantmentLevel(item, "mending") > 0) {
                double var8 = remainingDurability(item);
                if (var8 < var4) {
                    var4 = var8;
                    var3 = index;
                }
            }
        }
        return var3;
    }

    private boolean actionReady() {
        return this.tick - this.lastActionTick >= 4L;
    }

    // $VF: Removed empty exception range
    private void useFromPlayerSlot(LocalPlayer player, int var2) {
        int selectedSlot = player.getInventory().getSelectedSlot();
        if (var2 >= 36 && var2 < 45) {
            int var4 = var2 - 36;
            InventoryActions.switchToHotbarSlot(var4);
            try {
                mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
                player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
            } finally {
                InventoryActions.switchToHotbarSlot(selectedSlot);
            }
        } else {
            this.clickPlayerMenu(player, var2, selectedSlot, ContainerInput.SWAP);
            mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
            player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
            this.clickPlayerMenu(player, var2, selectedSlot, ContainerInput.SWAP);
        }
    }

    private static boolean validEmptySlot(LocalPlayer player, int var1) {
        return var1 >= 0 && player.inventoryMenu.isValidSlotIndex(var1) && player.inventoryMenu.getSlot(var1).getItem().isEmpty();
    }

    private static int intValue(NumberSetting numberSetting) {
        return (int) Math.round(numberSetting.getValue());
    }

    private void tickRepair(LocalPlayer player) {
        if (this.repairToolSourceSlot < 0) {
            int repairToolSourceSlot = findRepairToolSlot(player, this.repairBelow.getValue());
            if (repairToolSourceSlot < 0) {
                this.transition(Phase.PLANT);
            } else {
                this.saveRotation(player);
                this.swapWithOffhand(player, repairToolSourceSlot);
                this.repairToolSourceSlot = repairToolSourceSlot;
                this.lastActionTick = this.tick;
            }
        } else {
            ItemStack offhandItem = player.getOffhandItem();
            boolean var3 = !needsRepair(offhandItem, this.repairTo.getValue());
            int playerSlot = findPlayerSlot(player, Items.EXPERIENCE_BOTTLE);
            boolean var5 = this.state.ticksInState(this.tick) > 800L;
            if (var3 || playerSlot < 0 || var5) {
                this.restoreRepairTool(player);
                this.transition(Phase.PLANT);
            } else if (this.actionReady()) {
                this.lookAt(player, player.position().add(0.0, -1.0, 0.0));
                this.useFromPlayerSlot(player, playerSlot);
                this.lastActionTick = this.tick;
            }
        }
    }

    private void tickMoveToStorage(LocalPlayer player, BlockPos pos, Phase phase) {
        Phase phase2 = phase == Phase.DEPOSIT_APPLES_OPEN ? Phase.DEPOSIT_APPLES_MOVE : Phase.BONES_MOVE;
        if (pos == null) {
            this.transition(phase == Phase.DEPOSIT_APPLES_OPEN ? Phase.DEPOSIT_APPLES_FIND : Phase.BONES_FIND);
        } else {
            boolean var5 = at(player, pos, 4.0);
            boolean var6 = this.state.ticksInState(this.tick) > 800L;
            if (!var5 && !var6) {
                this.navigateTo(pos, 2, NavigationPolicy.walking());
            } else if (var6) {
                if (phase2 == Phase.DEPOSIT_APPLES_MOVE) {
                    this.skipAppleStorageUntil = this.tick + 1200L;
                    this.transition(nextPhase(phase2, this.maintenanceSignals(player, true, false, true)));
                } else {
                    this.skipBoneStorageUntil = this.tick + 1200L;
                    this.transition(nextPhase(phase2, this.maintenanceSignals(player, false, true, true)));
                }
            } else {
                this.transition(phase);
            }
        }
    }

    public AppleFarmerModule() {
        super("AppleFarmer", "Plants, grows and harvests apple trees with storage and repair cycles", -1, AutomationPriority.BOT, AutomationResource.MOVEMENT, AutomationResource.ROTATION, AutomationResource.INVENTORY, AutomationResource.SCREEN, AutomationResource.CHAT, AutomationResource.NAVIGATION);
        this.dropJunk = this.register(new BooleanSetting("Drop Junk", false));
        this.farmPosition = this.register(new StringSetting("Farm Position", "auto"));
        this.appleStorage = this.register(new StringSetting("Apple Storage", "auto"));
        this.boneStorage = this.register(new StringSetting("Bone Storage", "auto"));
        this.useHomeCommand = this.register(new BooleanSetting("Use Home Command", false));
        this.farmRadius = this.register(new NumberSetting("Farm Radius", 8.0, 3.0, 24.0, 1.0, " blocks"));
        this.verticalScan = this.register(new NumberSetting("Vertical Scan", 10.0, 3.0, 24.0, 1.0, " blocks"));
        this.treesPerCycle = this.register(new NumberSetting("Trees Per Cycle", 4.0, 1.0, 32.0, 1.0, ""));
        this.maxBlocksPerCycle = this.register(new NumberSetting("Max Blocks Per Cycle", 192.0, 16.0, 1024.0, 16.0, ""));
        this.boneMealPerCycle = this.register(new NumberSetting("Bone Meal Per Cycle", 48.0, 1.0, 256.0, 1.0, ""));
        this.boneMealReserve = this.register(new NumberSetting("Bone Meal Reserve", 16.0, 0.0, 256.0, 1.0, ""));
        this.saplingReserve = this.register(new NumberSetting("Sapling Reserve", 16.0, 1.0, 128.0, 1.0, ""));
        this.depositAppleStacks = this.register(new NumberSetting("Deposit Apple Stacks", 4.0, 1.0, 27.0, 1.0, " stacks"));
        this.repairBelow = this.register(new NumberSetting("Repair Below", 20.0, 1.0, 95.0, 1.0, "%"));
        this.repairTo = this.register(new NumberSetting("Repair To", 90.0, 5.0, 100.0, 1.0, "%"));
        this.buyXpBottles = this.register(new BooleanSetting("Buy XP Bottles", false));
        this.xpBottleBuyCommand = this.register(new StringSetting("XP Bottle Buy Command", ""));
        this.state = new StateMachine<>(Phase.RETURN_HOME);
        this.navigator = NavigationService.INSTANCE;
        this.craftSourceSlot = -1;
        this.repairToolSourceSlot = -1;
    }

    static Phase nextPhase(Phase phase, FarmerSignals farmerSignals) {
        return switch(phase) {
            case BONES_OPEN ->
                !farmerSignals.atFarm() && !farmerSignals.timedOut() ? Phase.RETURN_HOME : Phase.FIND_FARM;
            case BREAK_LEAVES ->
                farmerSignals.atFarm() ? Phase.PLANT : Phase.APPROACH_FARM;
            case GROW ->
                farmerSignals.atFarm() ? Phase.PLANT : (farmerSignals.timedOut() ? Phase.RETURN_HOME : Phase.APPROACH_FARM);
            case FIND_FARM ->
                farmerSignals.workRemaining() && farmerSignals.hasResource() && !farmerSignals.timedOut() ? Phase.PLANT : Phase.GROW;
            case DEPOSIT_APPLES_FIND ->
                farmerSignals.workRemaining() && farmerSignals.hasResource() && !farmerSignals.timedOut() ? Phase.GROW : Phase.BREAK_LEAVES;
            case DEPOSIT_APPLES_OPEN ->
                farmerSignals.workRemaining() && !farmerSignals.timedOut() ? Phase.BREAK_LEAVES : Phase.BREAK_LOGS;
            case BONES_FIND ->
                farmerSignals.workRemaining() && !farmerSignals.timedOut() ? Phase.BREAK_LOGS : Phase.DROP_JUNK;
            case BREAK_LOGS ->
                farmerSignals.hasJunk() && !farmerSignals.timedOut() ? Phase.DROP_JUNK : maintenancePhase(farmerSignals);
            case CRAFT_BONE_MEAL ->
                farmerSignals.destinationKnown() ? Phase.DEPOSIT_APPLES_MOVE : (farmerSignals.timedOut() ? maintenanceAfterApples(farmerSignals) : Phase.DEPOSIT_APPLES_FIND);
            case BUY_BOTTLES ->
                farmerSignals.atDestination() ? Phase.DEPOSIT_APPLES_OPEN : (farmerSignals.timedOut() ? maintenanceAfterApples(farmerSignals) : Phase.DEPOSIT_APPLES_MOVE);
            case BONES_MOVE ->
                farmerSignals.inventoryWorkRemaining() && 
                    !farmerSignals.timedOut() ? Phase.DEPOSIT_APPLES_OPEN : maintenanceAfterApples(farmerSignals);
            case RETURN_HOME ->
                farmerSignals.destinationKnown() ? Phase.BONES_MOVE : (farmerSignals.timedOut() ? maintenanceAfterBones(farmerSignals) : Phase.BONES_FIND);
            case DROP_JUNK ->
                farmerSignals.atDestination() ? Phase.BONES_OPEN : (farmerSignals.timedOut() ? maintenanceAfterBones(farmerSignals) : Phase.BONES_MOVE);
            case APPROACH_FARM ->
                farmerSignals.inventoryWorkRemaining() && !farmerSignals.timedOut() ? Phase.BONES_OPEN : Phase.CRAFT_BONE_MEAL;
            case REPAIR ->
                farmerSignals.hasBones() && 
                    farmerSignals.workRemaining() && 
                    !farmerSignals.timedOut() ? Phase.CRAFT_BONE_MEAL : repairPhase(farmerSignals);
            case DEPOSIT_APPLES_MOVE ->
                farmerSignals.hasBottles() ? Phase.REPAIR : (!farmerSignals.timedOut() && 
                    farmerSignals.canBuyBottles() ? Phase.BUY_BOTTLES : Phase.PLANT);
            case PLANT ->
                farmerSignals.needsRepair() && farmerSignals.hasBottles() && !farmerSignals.timedOut() ? Phase.REPAIR : Phase.PLANT;
        };
    }

    private static ItemStack findRepairTool(LocalPlayer player, double var1) {
        int repairToolSlot = findRepairToolSlot(player, var1);
        return repairToolSlot < 0 ? ItemStack.EMPTY : player.inventoryMenu.getSlot(repairToolSlot).getItem();
    }

    private void restoreRotation(LocalPlayer player) {
        if (this.rotationSaved && player != null) {
            player.setYRot(this.savedYaw);
            player.setXRot(this.savedPitch);
            this.rotationSaved = false;
        }
    }

    private void tickPlant(LocalPlayer player, ClientLevel level) {
        if (this.farmCenter == null) {
            this.transition(Phase.FIND_FARM);
        } else {
            int var3 = intValue(this.treesPerCycle);
            if (this.plantedThisCycle >= var3) {
                this.transition(Phase.GROW);
            } else {
                BlockPos plantingTarget = this.findPlantingTarget(level);
                boolean hasResource = countItem(player, Items.OAK_SAPLING) > 0;
                boolean timedOut = this.state.ticksInState(this.tick) > 600L;
                Phase phase = nextPhase(Phase.PLANT, signals(
                    true, 
                    plantingTarget != null, 
                    hasResource, 
                    false, 
                    false, 
                    false, 
                    false, 
                    false, 
                    false, 
                    false, 
                    false, 
                    false, 
                    false, 
                    timedOut));
                if (phase != Phase.PLANT) {
                    this.transition(phase);
                } else if (!at(player, plantingTarget, 4.0)) {
                    this.navigateTo(plantingTarget, 2, NavigationPolicy.walking());
                } else if (this.actionReady() && this.selectHotbarItem(player, Items.OAK_SAPLING)) {
                    this.cancelNavigation();
                    this.lookAt(player, Vec3.atCenterOf(plantingTarget.above()));
                    BlockHitResult blockHitResult = new BlockHitResult(Vec3.atCenterOf(plantingTarget)
                        .add(0.0, 0.5, 0.0), Direction.UP, plantingTarget, false);
                    mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, blockHitResult);
                    player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                    this.lastActionTick = this.tick;
                    this.plantedThisCycle++;
                }
            }
        }
    }

    @Override
    protected void onPveDisable() {
        LocalPlayer player = mc.player;
        this.restoreCraftingInventory(player);
        this.restoreRepairTool(player);
        this.closeFeatureContainer(player);
        this.restoreRotation(player);
        this.endNavigation();
        this.activeWorkPos = null;
        this.miningIssued = false;
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        LocalPlayer player = event.getClient().player;
        ClientLevel level = event.getClient().level;
        if (player != null && level != null && event.getClient().gameMode != null && player.isAlive()) {
            this.tick++;
            switch((Phase) this.state.state()) {
                case BONES_OPEN:
                    this.tickReturnHome(player);
                    break;
                case BREAK_LEAVES:
                    this.tickFindFarm(player);
                    break;
                case GROW:
                    this.tickApproachFarm(player);
                    break;
                case FIND_FARM:
                    this.tickPlant(player, level);
                    break;
                case DEPOSIT_APPLES_FIND:
                    this.tickGrow(player, level);
                    break;
                case DEPOSIT_APPLES_OPEN:
                    this.tickBreakBlocks(player, level, true);
                    break;
                case BONES_FIND:
                    this.tickBreakBlocks(player, level, false);
                    break;
                case BREAK_LOGS:
                    this.tickDropJunk(player);
                    break;
                case CRAFT_BONE_MEAL:
                    this.tickFindStorage(player, level, StorageKind.APPLES);
                    break;
                case BUY_BOTTLES:
                    this.tickMoveToStorage(player, this.appleChest, Phase.DEPOSIT_APPLES_OPEN);
                    break;
                case BONES_MOVE:
                    this.tickDepositApples(player);
                    break;
                case RETURN_HOME:
                    this.tickFindStorage(player, level, StorageKind.BONES);
                    break;
                case DROP_JUNK:
                    this.tickMoveToStorage(player, this.boneChest, Phase.BONES_OPEN);
                    break;
                case APPROACH_FARM:
                    this.tickTakeBones(player);
                    break;
                case REPAIR:
                    this.tickCraftBoneMeal(player);
                    break;
                case DEPOSIT_APPLES_MOVE:
                    this.tickBuyBottles(player);
                    break;
                case PLANT:
                    this.tickRepair(player);
            }
        }
    }

    private void cancelNavigation() {
        if (this.navigationActive) {
            try {
                this.navigator.cancel();
            } catch (LinkageError | RuntimeException failure) {
                this.navigationActive = false;
            }
        }
    }

    private static Phase maintenanceAfterApples(FarmerSignals farmerSignals) {
        if (farmerSignals.hasBones()) {
            return Phase.CRAFT_BONE_MEAL;
        } else {
            return farmerSignals.shouldFetchBones() ? Phase.BONES_FIND : repairPhase(farmerSignals);
        }
    }

    private static boolean treeNearby(ClientLevel level, BlockPos pos, int var2) {
        for (BlockPos pos2 : BlockPos.betweenClosed(pos.offset(-var2, -1, -var2), pos.offset(var2, 3, var2))) {
            BlockState blockState = level.getBlockState(pos2);
            if (blockState.is(Blocks.OAK_SAPLING) || blockState.is(Blocks.OAK_LOG) || blockState.is(Blocks.OAK_WOOD)) {
                return true;
            }
        }
        return false;
    }

    // $VF: Removed empty exception range
    private boolean beginNavigation(NavigationPolicy navigationPolicy) {
        if (!this.navigator.isAvailable()) {
            return false;
        } else {
            try {
                this.navigator.begin(PveManagerModule.INSTANCE.configureNavigation(navigationPolicy));
                this.navigationActive = true;
                return true;
            } catch (LinkageError | RuntimeException failure) {
                this.navigationActive = false;
                return false;
            }
        }
    }

    private BlockPos findPlantingTarget(ClientLevel level) {
        int var2 = intValue(this.farmRadius);
        int var3 = Math.min(3, intValue(this.verticalScan));
        for (BlockPos pos : BlockPos.betweenClosed(this.farmCenter.offset(-var2, -var3, -var2), this.farmCenter.offset(var2, var3, var2))) {
            BlockState blockState = level.getBlockState(pos);
            if ((blockState.is(Blocks.DIRT) || 
                blockState.is(Blocks.GRASS_BLOCK) || 
                blockState.is(Blocks.COARSE_DIRT) || 
                blockState.is(Blocks.PODZOL)) && 
                level.isEmptyBlock(pos.above()) && 
                !treeNearby(level, pos.above(), 2)) {
                return pos.immutable();
            }
        }
        return null;
    }

    private FarmerSignals maintenanceSignals(LocalPlayer player, boolean var2, boolean var3, boolean timedOut) {
        int var5 = countItem(player, Items.APPLE);
        boolean shouldDepositApples = !var2 && 
            this.tick >= this.skipAppleStorageUntil && 
            var5 > 0 && 
            (var5 >= intValue(this.depositAppleStacks) * 64 || 
            freeSlots(player) <= 2);
        boolean shouldFetchBones = !var3 && 
            this.takeBones.getValue() && 
            this.tick >= this.skipBoneStorageUntil && 
            countItem(player, Items.BONE_MEAL) < intValue(this.boneMealReserve);
        ItemStack repairTool = findRepairTool(player, this.repairBelow.getValue());
        return signals(
            true, 
            false, 
            false, 
            this.dropJunk.getValue() && 
            this.findJunkSlot(player) >= 0, 
            shouldDepositApples, 
            false, 
            false, 
            false, 
            shouldFetchBones, 
            countItem(player, Items.BONE) > 0, 
            !repairTool.isEmpty(), 
            countItem(player, Items.EXPERIENCE_BOTTLE) > 0, 
            this.buyXpBottles.getValue() && 
            !this.xpBottleBuyCommand.getValue()
            .isBlank(), 
            timedOut);
    }

    private static Phase maintenancePhase(FarmerSignals farmerSignals) {
        if (farmerSignals.shouldDepositApples()) {
            return Phase.DEPOSIT_APPLES_FIND;
        } else if (farmerSignals.hasBones()) {
            return Phase.CRAFT_BONE_MEAL;
        } else {
            return farmerSignals.shouldFetchBones() ? Phase.BONES_FIND : repairPhase(farmerSignals);
        }
    }

    private void saveRotation(LocalPlayer player) {
        if (!this.rotationSaved && player != null) {
            this.savedYaw = player.getYRot();
            this.savedPitch = player.getXRot();
            this.rotationSaved = true;
        }
    }

    private void tickBuyBottles(LocalPlayer player) {
        if (countItem(player, Items.EXPERIENCE_BOTTLE) > 0) {
            this.transition(Phase.REPAIR);
        } else {
            String var2 = this.xpBottleBuyCommand.getValue().trim();
            if (this.buyXpBottles.getValue() && !var2.isEmpty()) {
                if (!this.buyCommandSent) {
                    ServerAdapters.current().sendCommand(player, var2);
                    this.buyCommandSent = true;
                    this.lastActionTick = this.tick;
                }
                if (player.containerMenu != player.inventoryMenu) {
                    this.openedContainer = true;
                }
                if (this.state.ticksInState(this.tick) > 160L) {
                    this.closeFeatureContainer(player);
                    this.transition(countItem(player, Items.EXPERIENCE_BOTTLE) > 0 ? Phase.REPAIR : Phase.PLANT);
                }
            } else {
                this.transition(Phase.PLANT);
            }
        }
    }

    private void tickGrow(LocalPlayer player, ClientLevel level) {
        if (this.farmCenter == null) {
            this.transition(Phase.FIND_FARM);
        } else {
            BlockPos nearestBlock = this.findNearestBlock(level, player, true, Blocks.OAK_SAPLING);
            boolean hasResource = countItem(player, Items.BONE_MEAL) > 0;
            boolean var5 = this.boneMealUsedThisCycle < intValue(this.boneMealPerCycle);
            boolean timedOut = this.state.ticksInState(this.tick) > 900L;
            Phase phase = nextPhase(Phase.GROW, signals(
                true, 
                nearestBlock != null && 
                var5, 
                hasResource, 
                false, 
                false, 
                false, 
                false, 
                false, 
                false, 
                false, 
                false, 
                false, 
                false, 
                timedOut));
            if (phase != Phase.GROW) {
                this.transition(phase);
            } else if (!at(player, nearestBlock, 4.0)) {
                this.navigateTo(nearestBlock, 2, NavigationPolicy.walking());
            } else if (this.actionReady() && this.selectHotbarItem(player, Items.BONE_MEAL)) {
                this.cancelNavigation();
                this.lookAt(player, Vec3.atCenterOf(nearestBlock));
                BlockHitResult blockHitResult = new BlockHitResult(Vec3.atCenterOf(nearestBlock), Direction.UP, nearestBlock, false);
                mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, blockHitResult);
                player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                this.lastActionTick = this.tick;
                this.boneMealUsedThisCycle++;
            }
        }
    }

    private BlockPos resolveStorage(LocalPlayer player, ClientLevel level, StorageKind storageKind) {
        String var4 = storageKind == StorageKind.APPLES ? this.appleStorage.getValue() : this.boneStorage.getValue();
        var optional = BlockPositionParser.parse(var4);
        if (optional.isPresent()) {
            return (BlockPos) optional.get();
        } else {
            BlockPos pos = this.farmCenter == null ? player.blockPosition() : this.farmCenter;
            BlockPos signedChest = this.findSignedChest(level, pos, storageKind);
            return signedChest != null ? signedChest : this.findNearestChest(level, player, pos);
        }
    }

    private void restoreCraftingInventory(LocalPlayer player) {
        if (player != null && mc.gameMode != null && player.containerMenu == player.inventoryMenu) {
            if (!player.inventoryMenu.getCarried().isEmpty()) {
                int var2 = validEmptySlot(player, this.craftSourceSlot) ? this.craftSourceSlot : findEmptyPlayerSlot(player);
                if (var2 >= 0) {
                    this.clickPlayerMenu(player, var2, 0, ContainerInput.PICKUP);
                }
            }
            ItemStack item = player.inventoryMenu.getSlot(1).getItem();
            if (!item.isEmpty() && player.inventoryMenu.getCarried().isEmpty()) {
                int var3 = validEmptySlot(player, this.craftSourceSlot) ? this.craftSourceSlot : findEmptyPlayerSlot(player);
                if (var3 >= 0) {
                    this.clickPlayerMenu(player, 1, 0, ContainerInput.PICKUP);
                    this.clickPlayerMenu(player, var3, 0, ContainerInput.PICKUP);
                }
            }
        }
    }

    private static int findEmptyPlayerSlot(LocalPlayer player) {
        for (int index = 9; index < 45; index++) {
            if (player.inventoryMenu.getSlot(index).getItem().isEmpty()) {
                return index;
            }
        }
        return -1;
    }

    private void lookAt(LocalPlayer player, Vec3 vector) {
        if (PveManagerModule.INSTANCE.rotate.getValue()) {
            this.saveRotation(player);
            Vec3 vector2 = vector.subtract(player.getEyePosition());
            double var4 = Math.sqrt(vector2.x * vector2.x + vector2.z * vector2.z);
            float var6 = (float) Math.toDegrees(Math.atan2(vector2.z, vector2.x)) - 90.0F;
            float var7 = (float) (-Math.toDegrees(Math.atan2(vector2.y, var4)));
            player.setYRot(var6);
            player.setXRot(var7);
        }
    }

    private BlockPos findNearestBlock(ClientLevel level, LocalPlayer player, boolean var3, Block... blocks) {
        if (this.farmCenter == null) {
            return null;
        } else {
            int var5 = intValue(this.farmRadius);
            int var6 = intValue(this.verticalScan);
            BlockPos pos = null;
            double var8 = Double.POSITIVE_INFINITY;
            for (BlockPos pos2 : BlockPos.betweenClosed(this.farmCenter.offset(-var5, -var6, -var5), this.farmCenter.offset(var5, var6, var5))) {
                BlockState blockState = level.getBlockState(pos2);
                if (matchesAny(blockState, blocks) && (!var3 || blockState.is(Blocks.OAK_SAPLING))) {
                    double var13 = player.position().distanceToSqr(Vec3.atCenterOf(pos2));
                    if (var13 < var8) {
                        var8 = var13;
                        pos = pos2.immutable();
                    }
                }
            }
            return pos;
        }
    }

    static boolean matchesStorageLabel(Iterable<String> iterable, StorageKind storageKind) {
        for (String var3 : iterable) {
            String var4 = normalizeLabel(var3);
            if (storageKind != StorageKind.APPLES || !var4.contains("apple") && !var4.contains("яблок")) {
                if (storageKind != StorageKind.BONES || !var4.contains("bone") && !var4.contains("кост")) {
                    continue;
                }
                return true;
            }
            return true;
        }
        return false;
    }

    private static FarmerSignals signals(
        boolean atFarm, 
        boolean workRemaining, 
        boolean hasResource, 
        boolean hasJunk, 
        boolean shouldDepositApples, 
        boolean destinationKnown, 
        boolean atDestination, 
        boolean inventoryWorkRemaining, 
        boolean shouldFetchBones, 
        boolean hasBones, 
        boolean needsRepair, 
        boolean hasBottles, 
        boolean canBuyBottles, 
        boolean timedOut) {
        return new FarmerSignals(
            atFarm, 
            workRemaining, 
            hasResource, 
            hasJunk, 
            shouldDepositApples, 
            destinationKnown, 
            atDestination, 
            inventoryWorkRemaining, 
            shouldFetchBones, 
            hasBones, 
            needsRepair, 
            hasBottles, 
            canBuyBottles, 
            timedOut);
    }

    private BlockPos findNearestChest(ClientLevel level, LocalPlayer player, BlockPos pos) {
        int var4 = Math.min(16, intValue(this.farmRadius) + 4);
        int var5 = Math.min(8, intValue(this.verticalScan));
        BlockPos pos2 = null;
        double var7 = Double.POSITIVE_INFINITY;
        for (BlockPos pos3 : BlockPos.betweenClosed(pos.offset(-var4, -var5, -var4), pos.offset(var4, var5, var4))) {
            if (isNormalChest(level.getBlockState(pos3))) {
                double var11 = player.position().distanceToSqr(Vec3.atCenterOf(pos3));
                if (var11 < var7) {
                    var7 = var11;
                    pos2 = pos3.immutable();
                }
            }
        }
        return pos2;
    }

    public Phase getPhase() {
        return this.state.state();
    }

    private void clickPlayerMenu(LocalPlayer player, int var2, int var3, ContainerInput containerInput) {
        if (mc.gameMode != null && player.inventoryMenu.isValidSlotIndex(var2)) {
            InventoryClickCoordinator.click(mc.gameMode, player.inventoryMenu.containerId, var2, var3, containerInput, player);
        }
    }

    private static int findPlayerContainerSlot(AbstractContainerMenu abstractContainerMenu, Predicate<ItemStack> predicate) {
        int var2 = ContainerInventory.containerSlotCount(abstractContainerMenu);
        for (int index = var2; index < abstractContainerMenu.slots.size(); index++) {
            ItemStack item = abstractContainerMenu.getSlot(index).getItem();
            if (!item.isEmpty() && predicate.test(item)) {
                return index;
            }
        }
        return -1;
    }

    private boolean selectHotbarItem(LocalPlayer player, Item item) {
        int playerSlot = findPlayerSlot(player, item);
        if (playerSlot < 0) {
            return false;
        } else {
            int selectedSlot = player.getInventory().getSelectedSlot();
            if (playerSlot >= 36 && playerSlot < 45) {
                player.getInventory().setSelectedSlot(playerSlot - 36);
                return true;
            } else {
                this.clickPlayerMenu(player, playerSlot, selectedSlot, ContainerInput.SWAP);
                return player.getMainHandItem().is(item);
            }
        }
    }

    private static Phase repairPhase(FarmerSignals farmerSignals) {
        if (!farmerSignals.needsRepair()) {
            return Phase.PLANT;
        } else if (farmerSignals.hasBottles()) {
            return Phase.REPAIR;
        } else {
            return farmerSignals.canBuyBottles() ? Phase.BUY_BOTTLES : Phase.PLANT;
        }
    }

    private static double remainingDurability(ItemStack stack) {
        return !stack.isDamageableItem() ? 100.0 : (stack.getMaxDamage() - stack.getDamageValue()) * 100.0 / Math.max(1, stack.getMaxDamage());
    }

    private void tickReturnHome(LocalPlayer player) {
        if (!this.useHomeCommand.getValue()) {
            this.transition(Phase.FIND_FARM);
        } else {
            if (!this.homeCommandSent) {
                ServerAdapter serverAdapter = ServerAdapters.current();
                var optional = serverAdapter.homeCommand(PveManagerModule.INSTANCE.resolvedHomeName());
                if (optional.isEmpty()) {
                    this.transition(Phase.FIND_FARM);
                    return;
                }
                serverAdapter.sendCommand(player, (String) optional.get());
                this.homeCommandSent = true;
                this.lastActionTick = this.tick;
            }
            if (this.state.ticksInState(this.tick) >= 60L) {
                if (BlockPositionParser.parse(this.farmPosition.getValue()).isEmpty()) {
                    this.farmCenter = player.blockPosition().immutable();
                }
                this.transition(Phase.FIND_FARM);
            }
        }
    }

    private void tickTakeBones(LocalPlayer player) {
        AbstractContainerMenu abstractContainerMenu = this.openStorageMenu(player, this.boneChest);
        if (abstractContainerMenu == null) {
            if (this.state.ticksInState(this.tick) > 200L) {
                this.skipBoneStorageUntil = this.tick + 1200L;
                this.transition(Phase.CRAFT_BONE_MEAL);
            }
        } else if (this.state.ticksInState(this.tick) > 400L) {
            this.skipBoneStorageUntil = this.tick + 1200L;
            this.closeFeatureContainer(player);
            this.transition(Phase.CRAFT_BONE_MEAL);
        } else {
            int var3 = Math.max(1, intValue(this.boneMealReserve) / 3);
            int var4 = countItem(player, Items.BONE);
            int first = ContainerInventory.findFirst(abstractContainerMenu, stack -> stack.is(Items.BONE));
            if (first >= 0 && var4 < var3 && this.actionReady()) {
                ContainerInventory.quickMoveFirst(abstractContainerMenu, stack2 -> stack2.is(Items.BONE));
                this.lastActionTick = this.tick;
            } else {
                if (first < 0 && var4 < var3) {
                    this.skipBoneStorageUntil = this.tick + 1200L;
                }
                this.closeFeatureContainer(player);
                this.transition(Phase.CRAFT_BONE_MEAL);
            }
        }
    }

    private void endNavigation() {
        if (this.navigationActive) {
            try {
                this.navigator.end();
            } catch (LinkageError | RuntimeException failure) {
                this.navigator.cancel();
            } finally {
                this.navigationActive = false;
            }
        }
    }

    private static boolean matchesAny(BlockState blockState, Block... blocks) {
        for (Block block : blocks) {
            if (blockState.is(block)) {
                return true;
            }
        }
        return false;
    }

    private static BlockPos findChestNear(ClientLevel level, BlockPos pos, int var2) {
        BlockPos pos2 = null;
        double var4 = Double.POSITIVE_INFINITY;
        for (BlockPos pos3 : BlockPos.betweenClosed(pos.offset(-var2, -var2, -var2), pos.offset(var2, var2, var2))) {
            if (isNormalChest(level.getBlockState(pos3))) {
                double var8 = pos3.distSqr(pos);
                if (var8 < var4) {
                    var4 = var8;
                    pos2 = pos3.immutable();
                }
            }
        }
        return pos2;
    }

    private void swapWithOffhand(LocalPlayer player, int var2) {
        this.clickPlayerMenu(player, var2, 40, ContainerInput.SWAP);
    }

    static String normalizeLabel(String var0) {
        return var0 == null ? "" : var0.replaceAll("§.", "").toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }

    private BlockPos findSignedChest(ClientLevel level, BlockPos pos, StorageKind storageKind) {
        int var4 = Math.min(16, intValue(this.farmRadius) + 4);
        int var5 = Math.min(8, intValue(this.verticalScan));
        for (BlockPos pos2 : BlockPos.betweenClosed(pos.offset(-var4, -var5, -var4), pos.offset(var4, var5, var4))) {
            if (level.getBlockEntity(pos2) instanceof SignBlockEntity signBlockEntity) {
                ArrayList<String> list = new ArrayList(4);
                for (int index = 0; index < 4; index++) {
                    list.add(signBlockEntity.getText(SignTextSlot.FRONT).getMessages(false).get(index).getString());
                    list.add(signBlockEntity.getText(SignTextSlot.BACK).getMessages(false).get(index).getString());
                }
                if (matchesStorageLabel(list, storageKind)) {
                    BlockPos chestNear = findChestNear(level, pos2, 2);
                    if (chestNear != null) {
                        return chestNear;
                    }
                }
            }
        }
        return null;
    }

    private void tickFindFarm(LocalPlayer player) {
        this.farmCenter = BlockPositionParser.parse(this.farmPosition.getValue())
            .orElseGet(() -> this.farmCenter == null ? player.blockPosition()
            .immutable() : this.farmCenter);
        FarmerSignals farmerSignals = signals(
            at(player, this.farmCenter, 3.0), 
            false, 
            false, 
            false, 
            false, 
            false, 
            false, 
            false, 
            false, 
            false, 
            false, 
            false, 
            false, 
            false);
        this.transition(nextPhase(Phase.FIND_FARM, farmerSignals));
    }

    private static boolean isNormalChest(BlockState blockState) {
        return blockState.is(Blocks.CHEST) || blockState.is(Blocks.TRAPPED_CHEST);
    }

    private static Phase maintenanceAfterBones(FarmerSignals farmerSignals) {
        return farmerSignals.hasBones() ? Phase.CRAFT_BONE_MEAL : repairPhase(farmerSignals);
    }

    private static boolean at(LocalPlayer player, BlockPos pos, double var2) {
        return pos != null && player.position().distanceToSqr(Vec3.atCenterOf(pos)) <= var2 * var2;
    }

    private static int enchantmentLevel(ItemStack stack, String var1) {
        if (stack.isEmpty()) {
            return 0;
        } else {
            for (Entry entry : stack.getEnchantments().entrySet()) {
                var optional = ((Holder<?>) entry.getKey()).unwrapKey();
                if (optional.isPresent() && ((ResourceKey) optional.get()).identifier().getPath().equals(var1)) {
                    return entry.getIntValue();
                }
            }
            return 0;
        }
    }

    private static boolean needsRepair(ItemStack stack, double var1) {
        return !stack.isEmpty() && stack.isDamageableItem() && enchantmentLevel(stack, "mending") > 0 && remainingDurability(stack) < var1;
    }

    public int getCompletedCycles() {
        return this.completedCycles;
    }

    private void tickApproachFarm(LocalPlayer player) {
        if (this.farmCenter == null) {
            this.transition(Phase.FIND_FARM);
        } else {
            boolean atFarm = at(player, this.farmCenter, 3.0);
            boolean timedOut = this.state.ticksInState(this.tick) > 1200L;
            if (!atFarm && !timedOut) {
                this.navigateTo(this.farmCenter, 2, NavigationPolicy.walking());
            }
            this.transition(nextPhase(Phase.APPROACH_FARM, signals(
                atFarm, 
                false, 
                false, 
                false, 
                false, 
                false, 
                false, 
                false, 
                false, 
                false, 
                false, 
                false, 
                false, 
                timedOut)));
        }
    }

    private void transition(Phase phase) {
        Phase phase2 = this.state.state();
        if (this.state.transition(phase, this.tick)) {
            this.cancelNavigation();
            this.activeWorkPos = null;
            this.miningIssued = false;
            this.lastNavigationTick = -4611686018427387904L;
            this.homeCommandSent = false;
            this.buyCommandSent = false;
            if (phase2 == Phase.REPAIR && phase != Phase.REPAIR) {
                this.restoreRepairTool(mc.player);
                this.restoreRotation(mc.player);
            }
            if (phase == Phase.PLANT && phase2 != Phase.FIND_FARM && phase2 != Phase.APPROACH_FARM) {
                this.completedCycles++;
                this.plantedThisCycle = 0;
                this.boneMealUsedThisCycle = 0;
                this.blocksBrokenThisCycle = 0;
            }
            if (phase != Phase.CRAFT_BONE_MEAL) {
                this.craftStep = 0;
                this.craftSourceSlot = -1;
            }
        }
    }

    @Override
    protected void onPveEnable() {
        this.tick = 0L;
        this.lastActionTick = -4611686018427387904L;
        this.lastNavigationTick = -4611686018427387904L;
        this.skipAppleStorageUntil = 0L;
        this.skipBoneStorageUntil = 0L;
        this.farmCenter = null;
        this.appleChest = null;
        this.boneChest = null;
        this.activeWorkPos = null;
        this.navigationActive = false;
        this.miningIssued = false;
        this.homeCommandSent = false;
        this.buyCommandSent = false;
        this.openedContainer = false;
        this.storageOpenRequested = false;
        this.plantedThisCycle = 0;
        this.boneMealUsedThisCycle = 0;
        this.blocksBrokenThisCycle = 0;
        this.completedCycles = 0;
        this.craftStep = 0;
        this.craftSourceSlot = -1;
        this.repairToolSourceSlot = -1;
        this.rotationSaved = false;
        this.state.reset(0L);
        this.beginNavigation(NavigationPolicy.walking());
    }

    private void navigateTo(BlockPos pos, int var2, NavigationPolicy navigationPolicy) {
        if (pos != null && this.beginNavigation(navigationPolicy)) {
            var optional = this.navigator.currentGoal();
            boolean var5 = optional.isPresent() && ((BlockPos) optional.get()).equals(pos);
            if (!var5 || !this.navigator.isPathing() && this.tick - this.lastNavigationTick >= 40L) {
                try {
                    this.navigator.pathTo(pos, var2);
                    this.lastNavigationTick = this.tick;
                } catch (LinkageError | RuntimeException failure) {
                    this.lastNavigationTick = this.tick;
                }
            }
        }
    }

    private void tickBreakBlocks(LocalPlayer player, ClientLevel level, boolean var3) {
        Block[] blocks = var3 ? new Block[] { Blocks.OAK_LEAVES } : new Block[] { Blocks.OAK_LOG, Blocks.OAK_WOOD };
        if (this.blocksBrokenThisCycle >= intValue(this.maxBlocksPerCycle)) {
            this.transition(var3 ? Phase.BREAK_LOGS : Phase.DROP_JUNK);
        } else {
            if (this.activeWorkPos != null && !matchesAny(level.getBlockState(this.activeWorkPos), blocks)) {
                this.blocksBrokenThisCycle++;
                this.activeWorkPos = null;
                this.miningIssued = false;
                this.lastActionTick = this.tick;
            }
            if (this.activeWorkPos == null) {
                this.activeWorkPos = this.findNearestBlock(level, player, false, blocks);
            }
            boolean timedOut = this.state.ticksInState(this.tick) > 1800L;
            Phase phase = var3 ? Phase.BREAK_LEAVES : Phase.BREAK_LOGS;
            Phase phase2 = nextPhase(phase, signals(
                true, 
                this.activeWorkPos != null, 
                true, 
                false, 
                false, 
                false, 
                false, 
                false, 
                false, 
                false, 
                false, 
                false, 
                false, 
                timedOut));
            if (phase2 != phase) {
                this.transition(phase2);
            } else {
                if (!this.miningIssued || !this.navigator.isPathing() && this.tick - this.lastNavigationTick >= 40L) {
                    if (!this.beginNavigation(NavigationPolicy.mining())) {
                        this.transition(var3 ? Phase.BREAK_LOGS : Phase.DROP_JUNK);
                        return;
                    }
                    try {
                        this.navigator.mine(0, level.getBlockState(this.activeWorkPos).getBlock());
                        this.miningIssued = true;
                        this.lastNavigationTick = this.tick;
                    } catch (LinkageError | RuntimeException failure) {
                        this.miningIssued = false;
                    }
                }
            }
        }
    }

    private void tickFindStorage(LocalPlayer player, ClientLevel level, StorageKind storageKind) {
        BlockPos appleChest = this.resolveStorage(player, level, storageKind);
        if (storageKind == StorageKind.APPLES) {
            this.appleChest = appleChest;
        } else {
            this.boneChest = appleChest;
        }
        boolean var5 = this.state.ticksInState(this.tick) > 200L;
        Phase phase = storageKind == StorageKind.APPLES ? Phase.DEPOSIT_APPLES_FIND : Phase.BONES_FIND;
        if (appleChest != null) {
            this.transition(storageKind == StorageKind.APPLES ? Phase.DEPOSIT_APPLES_MOVE : Phase.BONES_MOVE);
        } else if (var5) {
            if (storageKind == StorageKind.APPLES) {
                this.skipAppleStorageUntil = this.tick + 1200L;
                this.transition(nextPhase(phase, this.maintenanceSignals(player, true, false, true)));
            } else {
                this.skipBoneStorageUntil = this.tick + 1200L;
                this.transition(nextPhase(phase, this.maintenanceSignals(player, false, true, true)));
            }
        }
    }

    record FarmerSignals(boolean atFarm, boolean workRemaining, boolean hasResource, boolean hasJunk, boolean shouldDepositApples, boolean destinationKnown, boolean atDestination, boolean inventoryWorkRemaining, boolean shouldFetchBones, boolean hasBones, boolean needsRepair, boolean hasBottles, boolean canBuyBottles, boolean timedOut) {
    }

    public static enum Phase {

        RETURN_HOME,
        FIND_FARM,
        APPROACH_FARM,
        PLANT,
        GROW,
        BREAK_LEAVES,
        BREAK_LOGS,
        DROP_JUNK,
        DEPOSIT_APPLES_FIND,
        DEPOSIT_APPLES_MOVE,
        DEPOSIT_APPLES_OPEN,
        BONES_FIND,
        BONES_MOVE,
        BONES_OPEN,
        CRAFT_BONE_MEAL,
        BUY_BOTTLES,
        REPAIR
    }

    static enum StorageKind {

        APPLES, BONES
    }
}
