package klodovka.klaifmvp.inventory;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.automation.AutomationCoordinator;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent.Phase;
import klodovka.klaifmvp.mixin.GameModeBlockAccessor;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.impl.movement.GuiMoveModule;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundSelectBundleItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.SwingAnimation;

public final class InventoryActionManager implements MinecraftAccess {

    private int bundleEmptySlot;

    private static final int OFFHAND_BUTTON = 40;

    private Module slotSwapOwner;

    private boolean waitForUseCompletion;

    private int bundleHotbarSlot;

    private boolean useAndReturn;

    private ItemStack bundleExpected;

    private ClientLevel operationLevel;

    private int bundleWait;

    private LocalPlayer slotSwapPlayer;

    private int hotbarButton;

    private boolean slotSwapSucceeded;

    private boolean directUse;

    private int slotSwapWait;

    private static final int HOTBAR_END = 45;

    private LocalPlayer bundlePlayer;

    private ItemStack slotSwapSecondStack;

    private BooleanSupplier useCondition;

    private ClientLevel bundleLevel;

    private LocalPlayer hotbarPlayer;

    private int slotSwapFirst;

    private ItemStack bundleStashed;

    private int sourceSlot;

    private int useWaitTicks;

    private ClientPacketListener hotbarConnection;

    private Consumer<Boolean> slotSwapCompletion;

    private boolean immediateReturn;

    private boolean emergencyReturnRequested;

    private int bundleIndex;

    private boolean slotSwapRestoring;

    private boolean hotbarReturnReady;

    private ClientLevel slotSwapLevel;

    private ItemStack slotSwapFirstStack;

    private boolean hotbarUse;

    public static final InventoryActionManager INSTANCE = new InventoryActionManager();

    private boolean syntheticUseHeld;

    private int slotSwapSecond;

    private int previousSelectedSlot;

    private ClientLevel hotbarLevel;

    private BundleState bundleState;

    private State state = State.IDLE;

    private int bundleSlot;

    private LocalPlayer operationPlayer;

    private boolean bundleWaitForUse;

    private static final int HOTBAR_START = 36;

    private ContainerInput clickInput;

    private static final int MAX_USE_WAIT_TICKS = 200;

    private BooleanSupplier bundleUseCondition;

    private BorrowedHotbarSlot temporaryTool;

    @Subscribe
    public void onPacketSend(PacketSendEvent event) {
        if (this.hotbarUse && event.getPhase() == Phase.POST && event.getPacket() instanceof ServerboundClientTickEndPacket) {
            this.hotbarReturnReady = true;
        }
    }

    public static boolean shouldStopMovement() {
        return INSTANCE.bundleState != BundleState.IDLE || isBusy() && !INSTANCE.hotbarUse || isToolSwapInProgress();
    }

    public static void abort() {
        if (!INSTANCE.hotbarUse || INSTANCE.state != State.RETURNING || INSTANCE.hotbarReturnReady) {
            INSTANCE.finish();
        }
    }

    public static boolean dropStack(int sourceSlot) {
        LocalPlayer player = INSTANCE.player();
        if (player != null && 
            !isBusy() && 
            !InventoryCleanup.blocksInventoryOperations() && 
            player.containerMenu == player.inventoryMenu && 
            player.inventoryMenu.isValidSlotIndex(sourceSlot) && 
            !player.inventoryMenu.getSlot(sourceSlot)
            .getItem()
            .isEmpty()) {
            INSTANCE.begin(sourceSlot, 1, false, false, false, false, ContainerInput.THROW);
            return true;
        } else {
            return false;
        }
    }

    public static void equip(int sourceSlot, Consumer<Boolean> slotSwapCompletion) {
        LocalPlayer player = INSTANCE.player();
        if (player != null && 
            mc.gameMode != null && 
            !isBusy() && 
            !InventoryCleanup.blocksInventoryOperations() && 
            player.containerMenu == player.inventoryMenu && 
            player.inventoryMenu.isValidSlotIndex(sourceSlot) && 
            !player.inventoryMenu.getSlot(sourceSlot)
            .getItem()
            .isEmpty()) {
            if (sourceSlot >= 36 && sourceSlot < 45) {
                ItemStack stack = player.inventoryMenu.getSlot(sourceSlot).getItem().copy();
                InventoryClickCoordinator.click(mc.gameMode, player.inventoryMenu.containerId, sourceSlot, 40, ContainerInput.SWAP, player);
                if (slotSwapCompletion != null) {
                    slotSwapCompletion.accept(ItemStack.matches(stack, player.getOffhandItem()));
                }
            } else {
                INSTANCE.begin(sourceSlot, 40, false, false, false, false, ContainerInput.SWAP);
                INSTANCE.slotSwapCompletion = slotSwapCompletion;
            }
        }
    }

    private void click(LocalPlayer player) {
        InventoryClickCoordinator.click(
            mc.gameMode, 
            player.inventoryMenu.containerId, 
            this.sourceSlot, 
            this.hotbarButton, 
            this.clickInput, 
            player);
    }

    static boolean swapSlots(
        Module slotSwapOwner, 
        int slotSwapFirst, 
        int slotSwapSecond, 
        boolean var3, 
        boolean slotSwapRestoring, 
        Consumer<Boolean> slotSwapCompletion) {
        LocalPlayer slotSwapPlayer = INSTANCE.player();
        if (slotSwapOwner != null && 
            mc.level != null && 
            mc.gameMode != null && 
            !isBusy() && 
            mc.gui.screen() == null && 
            !ClickGuiManager.isOpen() && 
            !InventoryCleanup.blocksInventoryOperations() && 
            !AutomationCoordinator.INSTANCE.isClaimed(AutomationResource.INVENTORY) && 
            InventorySwap.canSwap(slotSwapPlayer, slotSwapFirst, slotSwapSecond)) {
            INSTANCE.slotSwapOwner = slotSwapOwner;
            INSTANCE.slotSwapPlayer = slotSwapPlayer;
            INSTANCE.slotSwapLevel = mc.level;
            INSTANCE.slotSwapFirst = slotSwapFirst;
            INSTANCE.slotSwapSecond = slotSwapSecond;
            INSTANCE.slotSwapFirstStack = slotSwapPlayer.inventoryMenu.getSlot(slotSwapFirst).getItem().copy();
            INSTANCE.slotSwapSecondStack = slotSwapPlayer.inventoryMenu.getSlot(slotSwapSecond).getItem().copy();
            INSTANCE.slotSwapWait = 2;
            INSTANCE.slotSwapRestoring = slotSwapRestoring;
            INSTANCE.slotSwapSucceeded = false;
            INSTANCE.slotSwapCompletion = slotSwapCompletion;
            INSTANCE.state = State.SWAPPING_SLOTS;
            if (var3) {
                slotSwapPlayer.setSprinting(false);
                return true;
            } else {
                boolean var7;
                try {
                    INSTANCE.slotSwapSucceeded = InventorySwap.swap(mc, slotSwapPlayer, slotSwapFirst, slotSwapSecond);
                    var7 = INSTANCE.slotSwapSucceeded;
                } finally {
                    INSTANCE.finish();
                }
                return var7;
            }
        } else {
            return false;
        }
    }

    @Subscribe(priority = 1000)
    public void onTick(GameTickEvent event) {
        if (this.bundleState != BundleState.IDLE) {
            for (int index = 0; index < 6 && this.bundleState != BundleState.IDLE; index++) {
                BundleState bundleState = this.bundleState;
                this.tickBundle();
                if (bundleState == BundleState.USING || 
                    bundleState == BundleState.WAITING || 
                    this.bundleState == BundleState.USING || 
                    this.bundleState == bundleState) {
                    break;
                }
            }
        } else {
            if (this.temporaryTool != null) {
                this.temporaryTool.tick();
                if (this.temporaryTool.isDone()) {
                    this.temporaryTool = null;
                }
            }
            if (this.state != State.IDLE) {
                if (this.state == State.SWAPPING_SLOTS) {
                    this.tickSlotSwap();
                } else {
                    LocalPlayer player = this.player();
                    if (player == this.operationPlayer && mc.level == this.operationLevel) {
                        if (!this.hotbarUse || 
                            player == this.hotbarPlayer && 
                            mc.level == this.hotbarLevel && 
                            player != null && 
                            player.connection == this.hotbarConnection) {
                            if (player == null || 
                                mc.gameMode == null || 
                                !this.directUse && 
                                !player.inventoryMenu.isValidSlotIndex(this.sourceSlot) || 
                                player.containerMenu != player.inventoryMenu) {
                                this.finish();
                            } else if (this.hotbarUse) {
                                this.tickHotbarUse(player);
                            } else {
                                switch(this.state) {
                                    case SETTLING:
                                        this.state = State.MOVING;
                                        break;
                                    case WAITING_FOR_USE:
                                        if (!this.directUse) {
                                            if (player.inventoryMenu.getSlot(this.sourceSlot).getItem().isEmpty()) {
                                                this.finish();
                                                return;
                                            }
                                            ItemStack stack = player.inventoryMenu.getSlot(this.sourceSlot).getItem().copy();
                                            this.click(player);
                                            if (!this.useAndReturn && this.slotSwapCompletion != null) {
                                                this.slotSwapSucceeded = ItemStack.matches(stack, player.getOffhandItem());
                                            }
                                        }
                                        this.state = this.useAndReturn ? State.USING : State.SETTLING;
                                        break;
                                    case SWAPPING_SLOTS:
                                        if (this.emergencyReturnRequested) {
                                            this.state = this.directUse ? State.SETTLING : State.RETURNING;
                                            return;
                                        }
                                        if (this.useCondition != null && !this.useCondition.getAsBoolean()) {
                                            this.state = this.directUse ? State.SETTLING : State.RETURNING;
                                            return;
                                        }
                                        int selectedSlot = player.getInventory().getSelectedSlot();
                                        if (selectedSlot != this.hotbarButton) {
                                            player.getInventory().setSelectedSlot(this.hotbarButton);
                                        }
                                        mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
                                        player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                                        if (selectedSlot != this.hotbarButton) {
                                            player.getInventory().setSelectedSlot(selectedSlot);
                                        }
                                        if (this.waitForUseCompletion && player.isUsingItem()) {
                                            mc.options.keyUse.setDown(true);
                                            this.syntheticUseHeld = true;
                                            this.state = State.WAITING_FOR_USE;
                                        } else if (this.immediateReturn && !this.directUse) {
                                            this.click(player);
                                            this.state = State.SETTLING;
                                        } else {
                                            this.state = State.RETURNING;
                                        }
                                        break;
                                    case USING:
                                        if (this.emergencyReturnRequested) {
                                            if (player.isUsingItem()) {
                                                mc.gameMode.releaseUsingItem(player);
                                            }
                                            this.releaseSyntheticUse();
                                            this.state = this.directUse ? State.SETTLING : State.RETURNING;
                                            return;
                                        }
                                        this.useWaitTicks++;
                                        if (!player.isUsingItem() || this.useWaitTicks >= 200) {
                                            this.releaseSyntheticUse();
                                            this.state = State.RETURNING;
                                        }
                                        break;
                                    case PREPARING:
                                        if (!this.directUse) {
                                            this.click(player);
                                        }
                                        this.state = State.SETTLING;
                                        break;
                                    case IDLE:
                                        this.finish();
                                        break;
                                    default:
                                        this.finish();
                                }
                            }
                        } else {
                            this.finish();
                        }
                    } else {
                        this.finish();
                    }
                }
            }
        }
    }

    public static void useSelected(boolean waitForUseCompletion) {
        LocalPlayer player = INSTANCE.player();
        if (player != null && !isBusy() && !InventoryCleanup.blocksInventoryOperations() && player.containerMenu == player.inventoryMenu) {
            INSTANCE.begin(-1, player.getInventory().getSelectedSlot(), true, waitForUseCompletion, false, true, ContainerInput.SWAP);
        }
    }

    public static boolean isToolSwapInProgress() {
        return INSTANCE.temporaryTool != null && INSTANCE.temporaryTool.isTransitioning();
    }

    private InventoryActionManager() {
        this.sourceSlot = -1;
        this.hotbarButton = 40;
        this.previousSelectedSlot = -1;
        this.clickInput = ContainerInput.SWAP;
        this.bundleState = BundleState.IDLE;
        this.bundleSlot = -1;
        this.bundleEmptySlot = -1;
        this.bundleHotbarSlot = -1;
        this.bundleIndex = -1;
        this.bundleExpected = ItemStack.EMPTY;
        this.bundleStashed = ItemStack.EMPTY;
        this.slotSwapFirstStack = ItemStack.EMPTY;
        this.slotSwapSecondStack = ItemStack.EMPTY;
    }

    public static BorrowedHotbarSlot borrowTool(Module module, int sourceSlot, int hotbarSlot, BooleanSupplier booleanSupplier) {
        if (INSTANCE.temporaryTool != null && !INSTANCE.temporaryTool.isDone()) {
            return null;
        } else {
            BorrowedHotbarSlot temporaryTool = new BorrowedHotbarSlot(module, sourceSlot, hotbarSlot, booleanSupplier);
            if (!temporaryTool.begin()) {
                return null;
            } else {
                INSTANCE.temporaryTool = temporaryTool;
                return temporaryTool;
            }
        }
    }

    private void tickSlotSwap() {
        LocalPlayer player = this.player();
        if (player != null && 
            player == this.slotSwapPlayer && 
            mc.level == this.slotSwapLevel && 
            mc.gameMode != null && 
            this.slotSwapOwner != null && 
            (this.slotSwapRestoring || 
            this.slotSwapOwner.isEnabled()) && 
            mc.gui.screen() == null && 
            !ClickGuiManager.isOpen() && 
            !InventoryCleanup.blocksInventoryOperations() && 
            !AutomationCoordinator.INSTANCE.isClaimed(AutomationResource.INVENTORY) && 
            InventorySwap.canSwap(player, this.slotSwapFirst, this.slotSwapSecond) && 
            ItemStack.matches(this.slotSwapFirstStack, player.inventoryMenu.getSlot(this.slotSwapFirst)
            .getItem()) && 
            ItemStack.matches(this.slotSwapSecondStack, player.inventoryMenu.getSlot(this.slotSwapSecond)
            .getItem())) {
            player.setSprinting(false);
            if (--this.slotSwapWait <= 0) {
                try {
                    this.slotSwapSucceeded = InventorySwap.swap(mc, player, this.slotSwapFirst, this.slotSwapSecond);
                } finally {
                    this.finish();
                }
            }
        } else {
            this.finish();
        }
    }

    private void releaseSyntheticUse() {
        if (this.syntheticUseHeld) {
            mc.options.keyUse.setDown(false);
            this.syntheticUseHeld = false;
        }
    }

    private void tickBundle() {
        LocalPlayer player = this.player();
        if (player != null && 
            player == this.bundlePlayer && 
            mc.level == this.bundleLevel && 
            mc.gameMode != null && 
            player.containerMenu == player.inventoryMenu && 
            player.inventoryMenu.isValidSlotIndex(this.bundleSlot) && 
            player.inventoryMenu.isValidSlotIndex(this.bundleHotbarSlot)) {
            player.setSprinting(false);
            switch(this.bundleState) {
                case USING:
                    if (!player.inventoryMenu.getSlot(this.bundleEmptySlot)
                        .getItem()
                        .isEmpty() || 
                        !ItemStack.matches(this.bundleStashed, player.inventoryMenu.getSlot(this.bundleHotbarSlot)
                        .getItem()) || 
                        !player.inventoryMenu.getCarried()
                        .isEmpty()) {
                        this.finishBundle();
                        return;
                    }
                    InventoryClickCoordinator.click(
                        mc.gameMode, 
                        player.inventoryMenu.containerId, 
                        this.bundleEmptySlot, 
                        this.bundleHotbarSlot - 36, 
                        ContainerInput.SWAP, 
                        player);
                    this.bundleState = BundleState.SELECTING;
                    this.bundleWait = 0;
                    break;
                case TAKING_BACK:
                    ItemStack item = player.inventoryMenu.getSlot(this.bundleSlot).getItem();
                    BundleContents orDefault = item.getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY);
                    if (this.bundleIndex >= orDefault.size() || 
                        !ItemStack.matches(this.bundleExpected, orDefault.items()
                        .get(this.bundleIndex)
                        .create()) || 
                        !player.inventoryMenu.getCarried()
                        .isEmpty()) {
                        this.bundleState = BundleState.RESTORING;
                        return;
                    }
                    if (orDefault.getSelectedItemIndex() != this.bundleIndex) {
                        BundleItem.toggleSelectedItem(item, this.bundleIndex);
                        player.connection.send(new ServerboundSelectBundleItemPacket(this.bundleSlot, this.bundleIndex));
                    }
                    this.bundleState = BundleState.EXTRACTING;
                    break;
                case RESTORING:
                    InventoryClickCoordinator.pickup(
                        mc.gameMode, 
                        player.inventoryMenu.containerId, 
                        this.bundleSlot, 
                        1, 
                        ContainerInput.PICKUP, 
                        player);
                    this.bundleState = BundleState.PLACING;
                    break;
                case IDLE:
                    if (!ItemStack.matches(this.bundleExpected, player.inventoryMenu.getCarried())) {
                        this.bundleState = BundleState.INSERTING;
                        return;
                    }
                    InventoryClickCoordinator.pickup(
                        mc.gameMode, 
                        player.inventoryMenu.containerId, 
                        this.bundleHotbarSlot, 
                        0, 
                        ContainerInput.PICKUP, 
                        player);
                    this.bundleState = BundleState.USING;
                    break;
                case SELECTING:
                    if (!player.inventoryMenu.getCarried()
                        .isEmpty() || 
                        !ItemStack.matches(this.bundleExpected, player.inventoryMenu.getSlot(this.bundleHotbarSlot)
                        .getItem())) {
                        this.bundleState = BundleState.TAKING_BACK;
                        return;
                    }
                    player.getInventory().setSelectedSlot(this.bundleHotbarSlot - 36);
                    ((GameModeBlockAccessor) mc.gameMode).daamky$syncCarriedItem();
                    if (this.bundleUseCondition != null && !this.bundleUseCondition.getAsBoolean()) {
                        this.bundleState = BundleState.TAKING_BACK;
                        return;
                    }
                    mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
                    player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                    if (this.bundleWaitForUse && player.isUsingItem()) {
                        mc.options.keyUse.setDown(true);
                        this.bundleState = BundleState.WAITING;
                    } else {
                        this.bundleState = BundleState.TAKING_BACK;
                    }
                    break;
                case STASHING:
                    if (++this.bundleWait >= 200 || !player.isUsingItem()) {
                        mc.options.keyUse.setDown(false);
                        this.bundleState = BundleState.TAKING_BACK;
                    }
                    break;
                case WAITING:
                    if (player.inventoryMenu.getCarried()
                        .isEmpty() && 
                        !player.inventoryMenu.getSlot(this.bundleHotbarSlot)
                        .getItem()
                        .isEmpty()) {
                        InventoryClickCoordinator.pickup(
                            mc.gameMode, 
                            player.inventoryMenu.containerId, 
                            this.bundleHotbarSlot, 
                            0, 
                            ContainerInput.PICKUP, 
                            player);
                    }
                    this.bundleState = BundleState.INSERTING;
                    break;
                case EXTRACTING:
                    if (!player.inventoryMenu.getCarried()
                        .isEmpty() && 
                        player.inventoryMenu.getSlot(this.bundleSlot)
                        .getItem()
                        .getItem() instanceof BundleItem) {
                        InventoryClickCoordinator.pickup(
                            mc.gameMode, 
                            player.inventoryMenu.containerId, 
                            this.bundleSlot, 
                            0, 
                            ContainerInput.PICKUP, 
                            player);
                    }
                    if (!player.inventoryMenu.getCarried()
                        .isEmpty() && 
                        player.inventoryMenu.getSlot(this.bundleHotbarSlot)
                        .getItem()
                        .isEmpty()) {
                        InventoryClickCoordinator.pickup(
                            mc.gameMode, 
                            player.inventoryMenu.containerId, 
                            this.bundleHotbarSlot, 
                            0, 
                            ContainerInput.PICKUP, 
                            player);
                    }
                    this.bundleState = BundleState.RESTORING;
                    break;
                case INSERTING:
                    if (ItemStack.matches(this.bundleStashed, player.inventoryMenu.getSlot(this.bundleEmptySlot)
                        .getItem()) || 
                        this.bundleSlot == this.bundleEmptySlot && 
                        player.inventoryMenu.getSlot(this.bundleEmptySlot)
                        .getItem()
                        .getItem() instanceof BundleItem) {
                        InventoryClickCoordinator.click(
                            mc.gameMode, 
                            player.inventoryMenu.containerId, 
                            this.bundleEmptySlot, 
                            this.bundleHotbarSlot - 36, 
                            ContainerInput.SWAP, 
                            player);
                    }
                    this.finishBundle();
                    break;
                default:
                    this.finishBundle();
            }
        } else {
            this.finishBundle();
        }
    }

    public static void cancelSlotSwap(Module module) {
        if (INSTANCE.state == State.SWAPPING_SLOTS && INSTANCE.slotSwapOwner == module) {
            INSTANCE.finish();
        }
    }

    public static boolean useFromBundle(int var0, int bundleIndex, boolean bundleWaitForUse, BooleanSupplier bundleUseCondition) {
        LocalPlayer bundlePlayer = INSTANCE.player();
        if (bundlePlayer != null && 
            mc.level != null && 
            mc.gameMode != null && 
            !isBusy() && 
            !isToolSwapInProgress() && 
            !InventoryCleanup.blocksInventoryOperations() && 
            !GuiMoveModule.isClickPipelineBusy() && 
            bundlePlayer.inventoryMenu.getCarried()
            .isEmpty() && 
            bundlePlayer.containerMenu == bundlePlayer.inventoryMenu && 
            bundlePlayer.inventoryMenu.isValidSlotIndex(var0) && 
            bundlePlayer.inventoryMenu.getSlot(var0)
            .getItem()
            .getItem() instanceof BundleItem && 
            bundleIndex >= 0) {
            int bundleHotbarSlot = 36 + bundlePlayer.getInventory().getSelectedSlot();
            int bundleEmptySlot = -1;
            for (int index = 9; index < 45; index++) {
                if (index != var0 && index != bundleHotbarSlot && bundlePlayer.inventoryMenu.getSlot(index).getItem().isEmpty()) {
                    bundleEmptySlot = index;
                    break;
                }
            }
            if (bundleEmptySlot < 0) {
                return false;
            } else {
                BundleContents orDefault = bundlePlayer.inventoryMenu.getSlot(var0)
                    .getItem()
                    .getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY);
                if (bundleIndex >= orDefault.size()) {
                    return false;
                } else {
                    INSTANCE.bundleSlot = var0 == bundleHotbarSlot ? bundleEmptySlot : var0;
                    INSTANCE.bundleEmptySlot = bundleEmptySlot;
                    INSTANCE.bundleHotbarSlot = bundleHotbarSlot;
                    INSTANCE.bundleIndex = bundleIndex;
                    INSTANCE.bundlePlayer = bundlePlayer;
                    INSTANCE.bundleLevel = mc.level;
                    INSTANCE.bundleExpected = orDefault.items().get(bundleIndex).create();
                    INSTANCE.bundleStashed = bundlePlayer.inventoryMenu.getSlot(bundleHotbarSlot).getItem().copy();
                    INSTANCE.bundleWaitForUse = bundleWaitForUse;
                    INSTANCE.bundleWait = 0;
                    INSTANCE.bundleUseCondition = bundleUseCondition;
                    INSTANCE.bundleState = BundleState.STASHING;
                    bundlePlayer.setSprinting(false);
                    return true;
                }
            }
        } else {
            return false;
        }
    }

    public static void useFromSlot(int sourceSlot, boolean waitForUseCompletion, boolean immediateReturn) {
        LocalPlayer player = INSTANCE.player();
        if (player != null && !isBusy() && !InventoryCleanup.blocksInventoryOperations() && player.containerMenu == player.inventoryMenu) {
            INSTANCE.begin(
                sourceSlot, 
                player.getInventory()
                .getSelectedSlot(), 
                true, 
                waitForUseCompletion, 
                immediateReturn, 
                false, 
                ContainerInput.SWAP);
        }
    }

    public static boolean prepareEmergencyOffhandSwap(int var0) {
        if (INSTANCE.bundleState != BundleState.IDLE) {
            return false;
        } else if (INSTANCE.temporaryTool == null || 
            INSTANCE.temporaryTool.isDone() || 
            INSTANCE.temporaryTool.isHeld() && 
            !INSTANCE.temporaryTool.ownsMenuSlot(var0)) {
            switch(INSTANCE.state) {
                case RETURNING:
                    return true;
                case MOVING:
                case SETTLING:
                case WAITING_FOR_USE:
                case IDLE:
                    INSTANCE.finish();
                    return true;
                case SWAPPING_SLOTS:
                    if (INSTANCE.hotbarUse || INSTANCE.directUse) {
                        INSTANCE.finish();
                        return true;
                    }
                    INSTANCE.emergencyReturnRequested = true;
                    break;
                case USING:
                    INSTANCE.emergencyReturnRequested = true;
                case PREPARING:
            }
            return false;
        } else {
            INSTANCE.temporaryTool.release();
            return false;
        }
    }

    private void restoreHotbarSlot() {
        if (this.hotbarUse && this.previousSelectedSlot >= 0) {
            LocalPlayer player = this.player();
            if (player != null && 
                player == this.hotbarPlayer && 
                mc.level == this.hotbarLevel && 
                player.connection == this.hotbarConnection && 
                player.getInventory()
                .getSelectedSlot() == this.hotbarButton && 
                this.previousSelectedSlot != this.hotbarButton) {
                player.getInventory().setSelectedSlot(this.previousSelectedSlot);
                this.syncSelectedSlot();
            }
        }
    }

    private void begin(
        int sourceSlot, 
        int var2, 
        boolean useAndReturn, 
        boolean waitForUseCompletion, 
        boolean immediateReturn, 
        boolean directUse, 
        ContainerInput containerInput) {
        this.sourceSlot = sourceSlot;
        this.operationPlayer = this.player();
        this.operationLevel = mc.level;
        this.emergencyReturnRequested = false;
        this.useAndReturn = useAndReturn;
        this.waitForUseCompletion = waitForUseCompletion;
        this.immediateReturn = immediateReturn;
        this.directUse = directUse;
        this.clickInput = containerInput == null ? ContainerInput.SWAP : containerInput;
        this.hotbarUse = useAndReturn && !directUse && sourceSlot >= 36 && sourceSlot < 45 && this.clickInput == ContainerInput.SWAP;
        this.hotbarButton = this.hotbarUse ? sourceSlot - 36 : var2;
        this.previousSelectedSlot = this.hotbarUse ? this.player().getInventory().getSelectedSlot() : -1;
        this.hotbarPlayer = this.hotbarUse ? this.player() : null;
        this.hotbarLevel = this.hotbarUse ? mc.level : null;
        this.hotbarConnection = this.hotbarUse ? this.player().connection : null;
        this.hotbarReturnReady = false;
        this.syntheticUseHeld = false;
        this.useCondition = null;
        this.useWaitTicks = 0;
        this.state = this.hotbarUse ? State.USING : State.PREPARING;
    }

    public static void useFromSlot(int sourceSlot, BooleanSupplier useCondition) {
        LocalPlayer player = INSTANCE.player();
        if (player != null && !isBusy() && !InventoryCleanup.blocksInventoryOperations() && player.containerMenu == player.inventoryMenu) {
            INSTANCE.begin(sourceSlot, player.getInventory().getSelectedSlot(), true, false, false, false, ContainerInput.SWAP);
            INSTANCE.useCondition = useCondition;
        }
    }

    private void finish() {
        Consumer consumer = this.slotSwapCompletion;
        boolean var2 = this.slotSwapSucceeded;
        this.slotSwapCompletion = null;
        this.slotSwapSucceeded = false;
        this.slotSwapRestoring = false;
        this.releaseSyntheticUse();
        this.restoreHotbarSlot();
        if (this.hotbarUse && 
            this.hotbarPlayer == this.player() && 
            this.hotbarLevel == mc.level && 
            this.previousSelectedSlot != this.hotbarButton) {
            InventoryClickCoordinator.requestClose();
        }
        this.state = State.IDLE;
        this.sourceSlot = -1;
        this.hotbarButton = 40;
        this.useAndReturn = false;
        this.waitForUseCompletion = false;
        this.immediateReturn = false;
        this.directUse = false;
        this.hotbarUse = false;
        this.previousSelectedSlot = -1;
        this.hotbarPlayer = null;
        this.hotbarLevel = null;
        this.hotbarConnection = null;
        this.hotbarReturnReady = false;
        this.clickInput = ContainerInput.SWAP;
        this.useCondition = null;
        this.useWaitTicks = 0;
        this.emergencyReturnRequested = false;
        this.operationPlayer = null;
        this.operationLevel = null;
        this.slotSwapOwner = null;
        this.slotSwapPlayer = null;
        this.slotSwapLevel = null;
        this.slotSwapFirstStack = ItemStack.EMPTY;
        this.slotSwapSecondStack = ItemStack.EMPTY;
        this.slotSwapWait = 0;
        if (consumer != null) {
            consumer.accept(var2);
        }
    }

    public static boolean swapSlots(Module module, int slotSwapFirst, int slotSwapSecond, boolean var3) {
        return swapSlots(module, slotSwapFirst, slotSwapSecond, var3, false, null);
    }

    public static boolean equipOffhandNow(int var0) {
        LocalPlayer player = INSTANCE.player();
        if (player != null && 
            mc.gameMode != null && 
            mc.isSameThread() && 
            player.connection != null && 
            player.connection.getConnection()
            .isConnected() && 
            !isBusy() && 
            !isToolSwapInProgress() && 
            !InventoryCleanup.blocksInventoryOperations() && 
            !GuiMoveModule.isClickPipelineBusy() && 
            player.containerMenu == player.inventoryMenu && 
            player.inventoryMenu.getCarried()
            .isEmpty() && 
            var0 >= 9 && 
            var0 < 45) {
            ItemStack stack = player.inventoryMenu.getSlot(var0).getItem().copy();
            if (stack.isEmpty()) {
                return false;
            } else {
                InventoryClickCoordinator.click(mc.gameMode, player.inventoryMenu.containerId, var0, 40, ContainerInput.SWAP, player);
                return ItemStack.matches(stack, player.getOffhandItem());
            }
        } else {
            return false;
        }
    }

    private void syncSelectedSlot() {
        if (mc.gameMode != null) {
            ((GameModeBlockAccessor) mc.gameMode).daamky$syncCarriedItem();
        }
    }

    public static boolean useFromBundle(int var0, int bundleIndex, boolean bundleWaitForUse) {
        return useFromBundle(var0, bundleIndex, bundleWaitForUse, null);
    }

    public static boolean useHotbarSlot(int var0) {
        LocalPlayer player = INSTANCE.player();
        if (player != null && 
            mc.level != null && 
            mc.gameMode != null && 
            !isBusy() && 
            var0 >= 0 && 
            var0 <= 8 && 
            !InventoryCleanup.blocksInventoryOperations() && 
            player.containerMenu == player.inventoryMenu) {
            INSTANCE.begin(36 + var0, var0, true, false, false, false, ContainerInput.SWAP);
            INSTANCE.tickHotbarUse(player);
            return isBusy();
        } else {
            return false;
        }
    }

    public static void useFromSlot(int sourceSlot) {
        useFromSlot(sourceSlot, false);
    }

    public static void equip(int sourceSlot) {
        equip(sourceSlot, null);
    }

    public static boolean isBusy() {
        return INSTANCE.state != State.IDLE || INSTANCE.bundleState != BundleState.IDLE;
    }

    public static boolean swapSlots(Module module, int slotSwapFirst, int slotSwapSecond, boolean var3, Consumer<Boolean> consumer) {
        return swapSlots(module, slotSwapFirst, slotSwapSecond, var3, false, consumer);
    }

    private void finishBundle() {
        if (mc.options != null) {
            mc.options.keyUse.setDown(false);
        }
        this.bundleState = BundleState.IDLE;
        this.bundleSlot = this.bundleEmptySlot = this.bundleHotbarSlot = this.bundleIndex = -1;
        this.bundleWait = 0;
        this.bundleWaitForUse = false;
        this.bundleUseCondition = null;
        this.bundlePlayer = null;
        this.bundleLevel = null;
        this.bundleExpected = this.bundleStashed = ItemStack.EMPTY;
    }

    private void tickHotbarUse(LocalPlayer player) {
        switch(this.state) {
            case SWAPPING_SLOTS:
                if (player.inventoryMenu.getSlot(this.sourceSlot)
                    .getItem()
                    .isEmpty() || 
                    this.useCondition != null && 
                    !this.useCondition.getAsBoolean()) {
                    this.finish();
                    return;
                }
                this.previousSelectedSlot = player.getInventory().getSelectedSlot();
                player.getInventory().setSelectedSlot(this.hotbarButton);
                this.syncSelectedSlot();
                mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
                player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                if (this.waitForUseCompletion && player.isUsingItem()) {
                    mc.options.keyUse.setDown(true);
                    this.syntheticUseHeld = true;
                    this.state = State.WAITING_FOR_USE;
                } else {
                    this.state = State.RETURNING;
                }
                break;
            case USING:
                if (this.emergencyReturnRequested) {
                    if (player.isUsingItem()) {
                        mc.gameMode.releaseUsingItem(player);
                    }
                    this.finish();
                    return;
                }
                this.useWaitTicks++;
                if (!player.isUsingItem() || this.useWaitTicks >= 200) {
                    this.finish();
                }
                break;
            case PREPARING:
                if (this.hotbarReturnReady) {
                    this.finish();
                }
                break;
            default:
                this.finish();
        }
    }

    public static void useFromSlot(int sourceSlot, boolean waitForUseCompletion) {
        useFromSlot(sourceSlot, waitForUseCompletion, false);
    }

    public static void moveToHotbar(int sourceSlot, int var1) {
        if (INSTANCE.player() != null && !isBusy() && !InventoryCleanup.blocksInventoryOperations() && var1 >= 0 && var1 <= 8) {
            INSTANCE.begin(sourceSlot, var1, false, false, false, false, ContainerInput.SWAP);
        }
    }

    static enum BundleState {

        IDLE,
        STASHING,
        SELECTING,
        EXTRACTING,
        PLACING,
        USING,
        WAITING,
        TAKING_BACK,
        INSERTING,
        RESTORING
    }

    static enum State {

        IDLE,
        SWAPPING_SLOTS,
        PREPARING,
        MOVING,
        USING,
        WAITING_FOR_USE,
        RETURNING,
        SETTLING
    }
}
