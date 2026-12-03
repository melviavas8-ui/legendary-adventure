package klodovka.klaifmvp.module.impl.combat;

import klodovka.klaifmvp.automation.AutomationCoordinator;
import klodovka.klaifmvp.automation.AutomationCoordinator.RevocationReason;
import klodovka.klaifmvp.automation.AutomationOwner;
import klodovka.klaifmvp.automation.AutomationPriority;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.combat.MaceEquipState;
import klodovka.klaifmvp.combat.MaceSmash;
import klodovka.klaifmvp.combat.WindChargeLift;
import klodovka.klaifmvp.event.ModuleStateChangedEvent;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.input.KeyboardInputEvent;
import klodovka.klaifmvp.event.input.KeyboardMovementEvent;
import klodovka.klaifmvp.event.input.MouseButtonInputEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent.Phase;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.inventory.InventoryActionManager;
import klodovka.klaifmvp.inventory.InventoryClicks;
import klodovka.klaifmvp.mixin.GameModeBlockAccessor;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.MouseBindSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

public final class MaceHelperModule extends Module implements AutomationOwner {

    public final MouseBindSetting windChargeKey;

    private LocalPlayer maceOwner;

    private float cameraPitch;

    private int pitchRestoreTicks;

    private boolean wasGrounded;

    public final BooleanSetting optimalJump;

    private boolean windChargeQueued;

    private final WindChargeLift windLaunch;

    private boolean jumpPending;

    public final NumberSetting minimumFall = this.register(new NumberSetting("Minimum Fall", 1.5, 1.5, 10.0, 0.1, " blocks"));

    private volatile int heldSlotRevision;

    private LocalPlayer launchOwner;

    private boolean windChargeReturning;

    private final MaceEquipState smash;

    private int preparedSlotRevision;

    public MaceHelperModule() {
        super("MaceHelper", "Equips a mace near the jump apex, waits for cooldown and returns to a sword.", ModuleCategory.COMBAT, -1);
        this.windChargeKey = this.register(new MouseBindSetting("Wind Charge Key", -1));
        this.optimalJump = this.register(new BooleanSetting("Optimal Jump", true));
        this.cameraPitch = Float.NaN;
        this.smash = new MaceEquipState();
        this.windLaunch = new WindChargeLift();
    }

    public float windChargeCameraPitch(LocalPlayer player) {
        if (this.pitchRestoreTicks > 0 && Float.isFinite(this.cameraPitch)) {
            Minecraft client = Minecraft.getInstance();
            return player != client.player ? Float.NaN : this.cameraPitch;
        } else {
            return Float.NaN;
        }
    }

    private void resetWindLaunch() {
        this.windLaunch.reset();
        this.launchOwner = null;
    }

    private void resetWindCharge() {
        if (this.pitchRestoreTicks > 0) {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null && Float.isFinite(this.cameraPitch)) {
                player.setXRot(this.cameraPitch);
            }
            this.pitchRestoreTicks = 0;
        }
        this.cameraPitch = Float.NaN;
        this.windChargeQueued = false;
        this.windChargeReturning = false;
        this.jumpPending = false;
        AutomationCoordinator.INSTANCE.release(this);
    }

    private boolean canUseWindCharge(Minecraft client) {
        LocalPlayer player = client.player;
        return player != null && 
            client.level != null && 
            client.gameMode != null && 
            client.gui.screen() == null && 
            player.isAlive() && 
            !player.isSpectator() && 
            !player.isUsingItem() && 
            player.containerMenu == player.inventoryMenu && 
            !InventoryActionManager.isBusy();
    }

    public boolean hasPreparedMace() {
        return this.smash.active();
    }

    public boolean isUsingWindCharge() {
        return this.windChargeQueued || this.windChargeReturning || this.pitchRestoreTicks > 0 || this.jumpPending;
    }

    private boolean isReadyWindCharge(LocalPlayer player, ItemStack stack) {
        return stack.is(Items.WIND_CHARGE) && !player.getCooldowns().isOnCooldown(stack);
    }

    // $VF: Removed empty exception range
    public boolean performAuraAttack(LocalPlayer player, LivingEntity entity, Runnable runnable) {
        if (!this.canSwapForAttack(player, entity)) {
            return false;
        } else {
            boolean var4 = false;
            try {
                runnable.run();
                var4 = true;
            } finally {
                this.finishMace(var4);
            }
            return true;
        }
    }

    private void selectSlot(Minecraft client, LocalPlayer player, int var3) {
        if (player.getInventory().getSelectedSlot() != var3) {
            player.getInventory().setSelectedSlot(var3);
        }
        ((GameModeBlockAccessor) client.gameMode).daamky$syncCarriedItem();
    }

    private void finishMace(boolean var1) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = this.maceOwner;
        this.maceOwner = null;
        if (player != null && player == client.player && client.gameMode != null) {
            int selectedSlot = player.getInventory().getSelectedSlot();
            int var5 = this.smash.finish(player.getMainHandItem().is(Items.MACE) ? selectedSlot : -1);
            if (var5 >= 0) {
                int var6 = var5;
                if (var1 && !player.getInventory().getItem(var5).is(ItemTags.SWORDS)) {
                    for (int index = 0; index < 9; index++) {
                        if (player.getInventory().getItem(index).is(ItemTags.SWORDS)) {
                            var6 = index;
                            break;
                        }
                    }
                }
                this.selectSlot(client, player, var6);
            }
        } else {
            this.smash.finish(-1);
        }
    }

    @Subscribe
    public void onPacketSend(PacketSendEvent event) {
        if (event.getPhase() == Phase.POST && event.getPacket() instanceof ServerboundSetCarriedItemPacket) {
            this.heldSlotRevision++;
        }
    }

    public boolean shouldWaitForSmash(LocalPlayer player, LivingEntity entity) {
        return this.windLaunch.blocksAttacks() || this.smash.active() && !this.canSwapForAttack(player, entity);
    }

    public boolean canSwapForAttack(LocalPlayer player, LivingEntity entity) {
        return this.smash.active() && 
            player == this.maceOwner && 
            this.canPrepareInWorld(Minecraft.getInstance(), player) && 
            entity != null && 
            entity.isAlive() && 
            !entity.isBlocking() && 
            player.getMainHandItem()
            .is(Items.MACE) && 
            this.preparedSlotRevision == this.heldSlotRevision && 
            this.smash.ready(player.getInventory()
            .getSelectedSlot(), player.tickCount, System.nanoTime()) && 
            MaceSmash.canSmash(
            player.fallDistance, 
            this.minimumFall.getValue(), 
            player.getDeltaMovement().y, 
            player.onGround(), 
            player.isFallFlying());
    }

    public void prepareForTick(Minecraft client) {
        LocalPlayer maceOwner = client.player;
        if (this.launchOwner != null) {
            if (this.launchOwner == maceOwner && 
                maceOwner != null && 
                maceOwner.isAlive() && 
                !maceOwner.isSpectator() && 
                !maceOwner.isInWater() && 
                !maceOwner.isInLava() && 
                !maceOwner.isFallFlying() && 
                !maceOwner.getAbilities().flying && 
                !maceOwner.onClimbable() && 
                !maceOwner.isPassenger() && 
                ModuleManager.INSTANCE.getEnabled(AuraModule.class) != null) {
                this.windLaunch.observe(maceOwner.tickCount, maceOwner.onGround(), maceOwner.getDeltaMovement().y);
                if (!this.windLaunch.blocksAttacks()) {
                    this.launchOwner = null;
                }
            } else {
                this.resetWindLaunch();
            }
        }
        if (this.maceOwner != null && this.maceOwner != maceOwner) {
            this.smash.reset();
            this.maceOwner = null;
        }
        if (!this.canPrepareInWorld(client, maceOwner)) {
            this.finishMace(false);
            if (maceOwner == null || maceOwner.onGround()) {
                this.smash.reset();
            }
        } else if (!this.smash.active()) {
            double var3 = maceOwner.getDeltaMovement().y;
            this.smash.observeFlight(false, var3);
            if (!this.windLaunch.waitingForImpulse()) {
                if (this.smash.canPrepare(var3)) {
                    double var5 = Math.max(0.05, this.minimumFall.getValue() - maceOwner.fallDistance + 0.05);
                    if (Double.isFinite(var5)) {
                        Vec3 vector = maceOwner.position();
                        if (maceOwner.level()
                            .clip(new ClipContext(
                            vector, 
                            vector.add(0.0, -var5, 0.0), 
                            Block.COLLIDER, 
                            Fluid.ANY, 
                            maceOwner))
                            .getType() == Type.MISS) {
                            int maceSlot = this.findMaceSlot(maceOwner);
                            if (maceSlot >= 0) {
                                int selectedSlot = maceOwner.getInventory().getSelectedSlot();
                                this.smash.begin(maceSlot, selectedSlot, maceOwner.tickCount, System.nanoTime());
                                this.maceOwner = maceOwner;
                                try {
                                    this.selectSlot(client, maceOwner, maceSlot);
                                    this.smash.restartCooldown(maceOwner.tickCount, System.nanoTime());
                                    this.preparedSlotRevision = this.heldSlotRevision;
                                    this.resetWindLaunch();
                                } catch (RuntimeException failure) {
                                    this.finishMace(false);
                                    throw failure;
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (maceOwner.getInventory().getSelectedSlot() != this.smash.maceSlot() || !maceOwner.getMainHandItem().is(Items.MACE)) {
                this.smash.finish(-1);
                this.maceOwner = null;
            } else if (this.preparedSlotRevision != this.heldSlotRevision) {
                this.smash.restartCooldown(maceOwner.tickCount, System.nanoTime());
                this.preparedSlotRevision = this.heldSlotRevision;
            }
        }
    }

    @Override
    public void onDisable() {
        this.resetWindLaunch();
        this.finishMace(false);
        this.smash.reset();
        this.resetWindCharge();
    }

    private boolean queueWindCharge() {
        Minecraft client = Minecraft.getInstance();
        if (this.isEnabled() && !this.isUsingWindCharge() && this.canUseWindCharge(client)) {
            LocalPlayer player = client.player;
            if (!this.isReadyWindCharge(player, player.getOffhandItem()) && 
                InventoryClicks.findPlayerMenuSlot(player, stack -> this.isReadyWindCharge(player, stack)) < 0) {
                return false;
            } else if (!AutomationCoordinator.INSTANCE.acquire(this, AutomationPriority.EMERGENCY, AutomationResource.INVENTORY, AutomationResource.ROTATION)) {
                return false;
            } else {
                this.finishMace(false);
                this.windChargeQueued = true;
                this.wasGrounded = this.isNearGround(player);
                if (this.optimalJump.getValue()) {
                    this.cameraPitch = player.getXRot();
                    this.pitchRestoreTicks = 2;
                    player.setXRot(89.5F);
                    if (player.isShiftKeyDown() || player.isCrouching()) {
                        player.setShiftKeyDown(false);
                        if (client.options.keyShift.isDown()) {
                            client.options.keyShift.setDown(false);
                        }
                    }
                }
                return true;
            }
        } else {
            return false;
        }
    }

    private boolean canPrepareInWorld(Minecraft client, LocalPlayer player) {
        return this.isEnabled() && 
            ModuleManager.INSTANCE.getEnabled(AuraModule.class) != null && 
            !this.windChargeQueued && 
            !this.windChargeReturning && 
            !InventoryActionManager.isBusy() && 
            player != null && 
            player.isAlive() && 
            !player.isSpectator() && 
            !player.isUsingItem() && 
            !player.onGround() && 
            !player.isFallFlying() && 
            !player.getAbilities().flying && 
            !player.isInWater() && 
            !player.isInLava() && 
            !player.onClimbable() && 
            !player.isPassenger() && 
            player.containerMenu == player.inventoryMenu ? client.player == player && 
            client.level != null && 
            client.gameMode != null && 
            client.gui.screen() == null : false;
    }

    public boolean isWindLaunching() {
        return this.windLaunch.blocksAttacks();
    }

    private boolean isNearGround(LocalPlayer player) {
        if (player == null) {
            return false;
        } else if (player.onGround()) {
            return true;
        } else {
            AABB bounds = player.getBoundingBox().expandTowards(0.0, -0.5, 0.0);
            return !player.level().noCollision(player, bounds);
        }
    }

    public boolean turnWindChargeCamera(LocalPlayer player, double var2, double var4) {
        if (this.pitchRestoreTicks > 0 && Float.isFinite(this.cameraPitch)) {
            Minecraft client = Minecraft.getInstance();
            if (player != client.player) {
                return false;
            } else {
                this.cameraPitch = Mth.clamp(this.cameraPitch + (float) (var4 * 0.15), -90.0F, 90.0F);
                player.turn(var2, 0.0);
                return true;
            }
        } else {
            return false;
        }
    }

    @Subscribe
    public void onKeyboardInput(KeyboardInputEvent event) {
        if (event.getAction() == 1 && this.windChargeKey.matches(event.getKey())) {
            this.queueWindCharge();
        }
    }

    private void useWindCharge(Minecraft client, LocalPlayer player, InteractionHand interactionHand) {
        client.gameMode.useItem(player, interactionHand);
    }

    public void onWindChargeUsed(LocalPlayer launchOwner) {
        if (this.isEnabled() && launchOwner == Minecraft.getInstance().player) {
            this.finishMace(false);
            this.windLaunch.start(launchOwner.tickCount);
            this.launchOwner = launchOwner;
            if (this.optimalJump.getValue() && this.wasGrounded) {
                this.jumpPending = true;
            }
        }
    }

    private int findMaceSlot(LocalPlayer player) {
        int selectedSlot = player.getInventory().getSelectedSlot();
        if (player.getInventory().getItem(selectedSlot).is(Items.MACE)) {
            return selectedSlot;
        } else {
            for (int index = 0; index < 9; index++) {
                if (player.getInventory().getItem(index).is(Items.MACE)) {
                    return index;
                }
            }
            return -1;
        }
    }

    @Subscribe
    public void onPlayerInput(KeyboardMovementEvent event) {
        if (this.isEnabled()) {
            if (this.jumpPending) {
                event.setJump(true);
                this.jumpPending = false;
                event.setShift(false);
            } else if (this.isWindLaunching()) {
                event.setShift(false);
            }
        }
    }

    @Subscribe
    public void onPlayerTick(PlayerTickEvent event) {
        if (event.isPre()) {
            if (this.windChargeQueued) {
                this.windChargeQueued = false;
                Minecraft client = Minecraft.getInstance();
                LocalPlayer player = event.getPlayer();
                if (player != null && 
                    this.canUseWindCharge(client) && 
                    AutomationCoordinator.INSTANCE.owns(this, AutomationResource.INVENTORY)) {
                    if (this.optimalJump.getValue()) {
                        player.setXRot(89.5F);
                        if (player.isShiftKeyDown() || player.isCrouching()) {
                            player.setShiftKeyDown(false);
                        }
                    }
                    try {
                        if (this.isReadyWindCharge(player, player.getMainHandItem())) {
                            this.useWindCharge(client, player, InteractionHand.MAIN_HAND);
                        } else if (this.isReadyWindCharge(player, player.getOffhandItem())) {
                            this.useWindCharge(client, player, InteractionHand.OFF_HAND);
                        } else {
                            for (int index = 0; index < 9; index++) {
                                if (this.isReadyWindCharge(player, player.getInventory().getItem(index))) {
                                    MaceSmash.perform(index, true, player.getInventory()::getSelectedSlot, var2x -> {
                                        player.getInventory().setSelectedSlot(var2x);
                                        ((GameModeBlockAccessor) client.gameMode).daamky$syncCarriedItem();
                                    }, () -> this.useWindCharge(client, player, InteractionHand.MAIN_HAND));
                                    return;
                                }
                            }
                            int inventorySlot = InventoryClicks.findInventorySlot(player, stack -> this.isReadyWindCharge(player, stack));
                            if (inventorySlot >= 0) {
                                InventoryActionManager.useFromSlot(inventorySlot);
                                this.windChargeReturning = InventoryActionManager.isBusy();
                            }
                        }
                    } finally {
                        if (!this.windChargeReturning && this.pitchRestoreTicks <= 0) {
                            AutomationCoordinator.INSTANCE.release(this);
                        }
                    }
                } else {
                    this.resetWindCharge();
                }
            }
        }
    }

    @Subscribe
    public void onFeatureToggle(ModuleStateChangedEvent event) {
        if (event.getFeature() instanceof AuraModule && !event.isEnabled()) {
            this.resetWindLaunch();
            this.finishMace(false);
        }
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.resetWindLaunch();
        this.smash.reset();
        this.maceOwner = null;
        this.resetWindCharge();
    }

    @Override
    public void onAutomationRevoked(RevocationReason revocationReason) {
        this.resetWindLaunch();
        if (revocationReason == RevocationReason.PREEMPTED) {
            this.finishMace(false);
        } else {
            this.smash.reset();
            this.maceOwner = null;
        }
        this.resetWindCharge();
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        this.prepareForTick(event.getClient());
        if (this.windChargeReturning && !InventoryActionManager.isBusy()) {
            this.resetWindCharge();
        }
        if (this.pitchRestoreTicks > 0) {
            this.pitchRestoreTicks--;
            if (this.pitchRestoreTicks == 0) {
                LocalPlayer player = event.getClient().player;
                if (player != null && Float.isFinite(this.cameraPitch)) {
                    player.setXRot(this.cameraPitch);
                }
                this.cameraPitch = Float.NaN;
                if (!this.windChargeQueued && !this.windChargeReturning) {
                    AutomationCoordinator.INSTANCE.release(this);
                }
            }
        }
    }

    @Subscribe
    public void onMouseInput(MouseButtonInputEvent event) {
        if (event.getAction() == 1 && this.windChargeKey.matchesMouse(event.getButton()) && this.queueWindCharge()) {
            event.cancel();
        }
    }

    public boolean onMouseTurn(LocalPlayer player, double var2, double var4) {
        return this.turnWindChargeCamera(player, var2, var4);
    }
}
