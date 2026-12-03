package klodovka.klaifmvp.module.impl.movement;

import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.chat.TaggedChatMessages;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.DisconnectEvent;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.player.PlayerMotionEvent;
import klodovka.klaifmvp.event.player.PlayerPositionSentEvent;
import klodovka.klaifmvp.inventory.InventoryActionManager;
import klodovka.klaifmvp.inventory.InventoryCleanup;
import klodovka.klaifmvp.inventory.InventoryClickCoordinator;
import klodovka.klaifmvp.mixin.GameModeBlockAccessor;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.combat.TargetPearlModule;
import klodovka.klaifmvp.module.impl.player.AutoToolModule;
import klodovka.klaifmvp.rotation.SentMovementState;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.slf4j.LoggerFactory;

public final class JesusModule extends Module implements MinecraftAccess {

    private static volatile JesusModule instance;

    private boolean pendingLilyPadUse;

    private Float previousYaw;

    private LocalPlayer player;

    private int lilyPadSlot;

    private LandingPlan pendingPlan;

    private Float previousPitch;

    private static final String INVENTORY_RESTORE_FAILURE_MESSAGE = "Jesus: обмен инвентаря не завершён, модуль остановлен.";

    private int previousSlot = -1;

    private ClientLevel world;

    private boolean attemptedThisFall;

    private static ServerboundPlayerActionPacket createSwapHandsPacket() {
        return new ServerboundPlayerActionPacket(Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN);
    }

    private LandingPlan findLandingPlan() {
        if (!this.player.isInWater() && !this.player.isEyeInFluid(FluidTags.WATER)) {
            BlockPos pos = BlockPos.containing(this.player.getX(), this.player.getY() - 0.9, this.player.getZ());
            if (!this.world.hasChunkAt(pos)) {
                return null;
            } else {
                Block block = this.world.getBlockState(pos).getBlock();
                return block != Blocks.WATER && 
                    block != Blocks.TALL_SEAGRASS && 
                    block != Blocks.KELP ? null : new LandingPlan(pos, this.player.getYRot(), 90.0F);
            }
        } else {
            return null;
        }
    }

    private void restorePitch() {
        if (this.previousPitch != null && this.player != null && this.player == mc.player && this.world == mc.level) {
            this.player.setXRot(this.previousPitch);
        }
        if (this.previousYaw != null && this.player != null && this.player == mc.player && this.world == mc.level) {
            this.player.setYRot(this.previousYaw);
        }
        this.previousPitch = null;
        this.previousYaw = null;
    }

    private void restoreSelectedSlot() {
        if (this.previousSlot >= 0 && this.player != null && this.player == mc.player && this.world == mc.level) {
            this.player.getInventory().setSelectedSlot(this.previousSlot);
            if (mc.gameMode != null) {
                ((GameModeBlockAccessor) mc.gameMode).daamky$syncCarriedItem();
            }
        }
        this.previousSlot = -1;
    }

    private boolean canOperate() {
        return mc.gui.screen() == null && this.canManageSlot();
    }

    private int findLilyPadSlot() {
        for (int index = 0; index < 9; index++) {
            if (this.player.getInventory().getItem(index).is(Items.LILY_PAD)) {
                return index;
            }
        }
        return -1;
    }

    // $VF: Could not verify finally blocks. A semaphore variable has been added to preserve control flow.
    // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
    @Subscribe
    public void onPostMovement(PlayerPositionSentEvent event) {
        this.restorePitch();
        if (event.isMovementAllowed() && 
            this.pendingLilyPadUse && 
            this.canOperate() && 
            this.pendingPlan != null && 
            this.player.getInventory()
            .getSelectedSlot() == this.lilyPadSlot && 
            this.player.getMainHandItem()
            .is(Items.LILY_PAD)) {
            LandingPlan landingPlan = this.findLandingPlan();
            if (landingPlan != null && landingPlan.water.equals(this.pendingPlan.water)) {
                SentMovementState sentMovementState = SentMovementState.forConnection(this.player.connection.getConnection());
                if (sentMovementState.rotationKnown() && 
                    !(Math.abs(sentMovementState.pitch() - this.pendingPlan.pitch) > 0.01F) && 
                    !(Math.abs(Mth.wrapDegrees(sentMovementState.yaw() - this.pendingPlan.yaw)) > 0.01F) && 
                    sentMovementState.selectedSlot() == this.lilyPadSlot) {
                    LocalPlayer player = this.player;
                    float xRot = player.getXRot();
                    float yRot = player.getYRot();
                    boolean var7 = false;
                    boolean var10 = false;
                    label109: {
                        try {
                            var10 = true;
                            if (!this.probeInventorySwapAndRestore()) {
                                var10 = false;
                                break label109;
                            }
                            player.connection.send(createSwapHandsPacket());
                            var7 = true;
                            player.setYRot(this.pendingPlan.yaw);
                            player.setXRot(this.pendingPlan.pitch);
                            this.attemptedThisFall = true;
                            mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
                            this.pendingLilyPadUse = false;
                            var10 = false;
                        } finally {
                            if (var10) {
                                player.setXRot(xRot);
                                player.setYRot(yRot);
                                if (var7 && player == mc.player && player.connection.getConnection().isConnected()) {
                                    player.connection.send(createSwapHandsPacket());
                                }
                                InventoryClickCoordinator.requestClose();
                            }
                        }
                        player.setXRot(xRot);
                        player.setYRot(yRot);
                        if (player == mc.player && player.connection.getConnection().isConnected()) {
                            player.connection.send(createSwapHandsPacket());
                        }
                        InventoryClickCoordinator.requestClose();
                        return;
                    }
                    player.setXRot(xRot);
                    player.setYRot(yRot);
                    InventoryClickCoordinator.requestClose();
                }
            }
        }
    }

    public static boolean isModuleEnabled() {
        return instance != null && instance.isEnabled();
    }

    public JesusModule() {
        super("Jesus", "Automatic lily pad use above water", ModuleCategory.MOVEMENT, -1);
        this.lilyPadSlot = -1;
        SentMovementState.initialize();
        instance = this;
    }

    private void selectLilyPad() {
        if (this.player != mc.player || this.world != mc.level) {
            this.resetState();
            this.player = mc.player;
            this.world = mc.level;
            if (this.player != null) {
                this.previousSlot = this.player.getInventory().getSelectedSlot();
            }
        }
        if (!this.canManageSlot()) {
            this.pendingLilyPadUse = false;
        } else {
            int previousSlot = this.player.getInventory().getSelectedSlot();
            if (!this.player.getMainHandItem().is(Items.LILY_PAD)) {
                int lilyPadSlot = this.findLilyPadSlot();
                if (lilyPadSlot < 0) {
                    this.lilyPadSlot = -1;
                    this.pendingLilyPadUse = false;
                    return;
                }
                if (this.previousSlot < 0) {
                    this.previousSlot = previousSlot;
                }
                this.player.getInventory().setSelectedSlot(lilyPadSlot);
            }
            this.lilyPadSlot = this.player.getInventory().getSelectedSlot();
            ((GameModeBlockAccessor) mc.gameMode).daamky$syncCarriedItem();
            SentMovementState sentMovementState = SentMovementState.forConnection(this.player.connection.getConnection());
            if (sentMovementState.selectedSlot() != this.lilyPadSlot) {
                this.player.connection.send(new ServerboundSetCarriedItemPacket(this.lilyPadSlot));
            }
        }
    }

    @Subscribe(priority = -100)
    public void onMovementPacket(PlayerMotionEvent event) {
        if (this.player != null && (this.player.onGround() || this.player.getDeltaMovement().y >= 0.0 || this.player.isInWater())) {
            this.attemptedThisFall = false;
        }
        this.pendingPlan = this.canOperate() && !this.attemptedThisFall ? this.findLandingPlan() : null;
        this.pendingLilyPadUse = this.canOperate() && 
            this.player.getMainHandItem()
            .is(Items.LILY_PAD) && 
            this.player.getInventory()
            .getSelectedSlot() == this.lilyPadSlot && 
            this.pendingPlan != null;
        if (this.pendingLilyPadUse) {
            this.previousPitch = this.player.getXRot();
            this.previousYaw = this.player.getYRot();
            event.setYaw(this.pendingPlan.yaw);
            event.setPitch(this.pendingPlan.pitch);
        }
    }

    // $VF: Removed empty exception range
    private boolean probeInventorySwapAndRestore() {
        if (!this.player.onGround()) {
            return true;
        } else {
            LocalPlayer player = this.player;
            InventoryMenu inventoryMenu = player.inventoryMenu;
            ItemStack stack = inventoryMenu.getSlot(1).getItem().copy();
            ItemStack stack2 = player.getMainHandItem().copy();
            if (stack.getCount() <= stack.getMaxStackSize() && stack2.getCount() <= stack2.getMaxStackSize()) {
                boolean var2;
                try {
                    InventoryClickCoordinator.click(
                        mc.gameMode, 
                        inventoryMenu.containerId, 
                        1, 
                        this.lilyPadSlot, 
                        ContainerInput.SWAP, 
                        player);
                    var2 = ItemStack.matches(inventoryMenu.getSlot(1)
                        .getItem(), stack2) && 
                        ItemStack.matches(player.getMainHandItem(), stack);
                } finally {
                    if (mc.player == player && 
                        player.containerMenu == inventoryMenu && 
                        player.getInventory()
                        .getSelectedSlot() == this.lilyPadSlot && 
                        ItemStack.matches(inventoryMenu.getSlot(1)
                        .getItem(), stack2) && 
                        ItemStack.matches(player.getMainHandItem(), stack)) {
                        InventoryClickCoordinator.click(
                            mc.gameMode, 
                            inventoryMenu.containerId, 
                            1, 
                            this.lilyPadSlot, 
                            ContainerInput.SWAP, 
                            player);
                    }
                }
                if (!var2) {
                    return false;
                } else {
                    boolean var1 = ItemStack.matches(inventoryMenu.getSlot(1)
                        .getItem(), stack) && 
                        ItemStack.matches(player.getMainHandItem(), stack2);
                    if (!var1) {
                        this.setEnabled(false);
                        LoggerFactory.getLogger(this.getClass()).warn("Jesus: обмен инвентаря не завершён, модуль остановлен.");
                        TaggedChatMessages.show(this.getName(), "Jesus: обмен инвентаря не завершён, модуль остановлен.");
                    }
                    return var1;
                }
            } else {
                return false;
            }
        }
    }

    @Override
    public void onDisable() {
        this.restoreSelectedSlot();
        this.resetState();
    }

    private boolean canManageSlot() {
        if (this.isEnabled() && 
            this.player != null && 
            this.player == mc.player && 
            this.world == mc.level && 
            this.world != null && 
            mc.gameMode != null && 
            this.player.isAlive() && 
            !this.player.isSpectator() && 
            !this.player.isPassenger() && 
            !this.player.isUsingItem() && 
            this.player.connection != null && 
            this.player.connection.getConnection()
            .isConnected() && 
            this.player.containerMenu == this.player.inventoryMenu && 
            this.player.containerMenu.getCarried()
            .isEmpty()) {
            AutoToolModule enabled = ModuleManager.INSTANCE.getEnabled(AutoToolModule.class);
            return (enabled == null || 
                !enabled.hasActiveSlotSwap()) && 
                !InventoryActionManager.isBusy() && 
                !GuiMoveModule.isClickPipelineBusy() && 
                !InventoryCleanup.blocksInventoryOperations() && 
                !TargetPearlModule.isRotationActive();
        } else {
            return false;
        }
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.restoreSelectedSlot();
        this.resetState();
    }

    @Subscribe
    public void onClientReset(DisconnectEvent event) {
        this.resetState();
    }

    @Subscribe
    public void updateLilyPadSelection(GameTickEvent event) {
        this.selectLilyPad();
    }

    static boolean hasPlacementWindow(double var0, double var2, double var4, double var6, boolean var8) {
        if (Double.isFinite(var0) && 
            Double.isFinite(var2) && 
            Double.isFinite(var4) && 
            Double.isFinite(var6) && 
            !(var6 < 0.0) && 
            !(var4 >= 0.0) && 
            !(var0 < var2 + 0.1)) {
            for (int index = 1; index <= 4; index++) {
                var4 = (var4 - (var8 ? 0.0 : var6)) * 0.98;
                var0 += var4;
                if (var0 <= var2 + 0.1) {
                    return index >= 4;
                }
            }
            return false;
        } else {
            return false;
        }
    }

    @Override
    public void onEnable() {
        this.resetState();
        this.selectLilyPad();
    }

    private void resetState() {
        this.restorePitch();
        this.player = null;
        this.world = null;
        this.lilyPadSlot = this.previousSlot = -1;
        this.pendingLilyPadUse = false;
        this.pendingPlan = null;
        this.attemptedThisFall = false;
    }

    record LandingPlan(BlockPos water, float yaw, float pitch) {
    }
}
