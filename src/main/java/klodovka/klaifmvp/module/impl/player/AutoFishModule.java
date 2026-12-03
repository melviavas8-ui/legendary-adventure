package klodovka.klaifmvp.module.impl.player;

import java.util.concurrent.atomic.AtomicReference;
import klodovka.klaifmvp.automation.AutomationCoordinator;
import klodovka.klaifmvp.automation.AutomationModule;
import klodovka.klaifmvp.automation.AutomationPriority;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldJoinEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase;
import klodovka.klaifmvp.inventory.InventoryActions;
import klodovka.klaifmvp.inventory.InventoryClickCoordinator;
import klodovka.klaifmvp.mixin.FishingHookBitingAccessor;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.BooleanSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.enchantment.Enchantments;

public final class AutoFishModule extends AutomationModule {

    private int managedHotbarSlot;

    private static final long RECAST_DELAY_TICKS = 8L;

    private int observedHookId;

    private static final long HOOK_APPEAR_TIMEOUT_TICKS = 40L;

    private static final int HOTBAR_SIZE = 9;

    private static final double SPLASH_DISTANCE_SQUARED = 9.0;

    public final BooleanSetting saveRod = this.register(new BooleanSetting("Save Rod", false));

    private static final int SAVE_DURABILITY = 10;

    private int managedInventorySlot;

    private static final int INVENTORY_SIZE = 36;

    private final AtomicReference<SplashSignal> splashSignal = new AtomicReference<>();

    private long biteLatchedAtTick;

    private int restoreSelectedSlot;

    private boolean biteLatched;

    private boolean wasBiting;

    private long tick;

    private FishingState state = FishingState.READY_TO_CAST;

    private static final long BITE_LATCH_TIMEOUT_TICKS = 40L;

    private static final long SPLASH_MAX_AGE_NANOS = 2000000000L;

    private long stateSinceTick;

    private InteractionHand activeHand;

    private int swapSettleTicks;

    private ItemStack displacedStack;

    private static boolean isUsableReplacement(ItemStack stack) {
        return isRod(stack) && isUsableRodDurability(remainingDurability(stack));
    }

    private void clearObservedHook() {
        this.observedHookId = -1;
        this.wasBiting = false;
        this.biteLatched = false;
    }

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPhase() == Phase.PRE) {
            if (event.getPacket() instanceof ClientboundSoundPacket clientboundSoundPacket && 
                isBobberSplash(clientboundSoundPacket.getSound())) {
                this.splashSignal.set(new SplashSignal(
                    clientboundSoundPacket.getX(), 
                    clientboundSoundPacket.getY(), 
                    clientboundSoundPacket.getZ(), 
                    -1, 
                    System.nanoTime()));
            } else {
                if (event.getPacket() instanceof ClientboundSoundEntityPacket clientboundSoundEntityPacket && 
                    isBobberSplash(clientboundSoundEntityPacket.getSound())) {
                    this.splashSignal.set(new SplashSignal(0.0, 0.0, 0.0, clientboundSoundEntityPacket.getId(), System.nanoTime()));
                }
            }
        }
    }

    private void handleHookPresent(Minecraft client, LocalPlayer player, FishingHook fishingHook) {
        if (fishingHook.getId() != this.observedHookId) {
            this.observedHookId = fishingHook.getId();
            this.wasBiting = false;
            this.biteLatched = false;
            this.transition(FishingState.WAITING_FOR_BITE);
        } else if (this.state != FishingState.REEL_SENT && this.state != FishingState.WAITING_FOR_BITE) {
            this.transition(FishingState.WAITING_FOR_BITE);
        }
        boolean wasBiting = ((FishingHookBitingAccessor) fishingHook).daamky$isBiting();
        if (wasBiting && !this.wasBiting) {
            this.latchBite();
        }
        if (this.consumeSplashNear(fishingHook)) {
            this.latchBite();
        }
        this.wasBiting = wasBiting;
        if (this.state != FishingState.REEL_SENT && this.biteLatched) {
            if (this.tick - this.biteLatchedAtTick > 40L) {
                this.biteLatched = false;
            } else {
                InteractionHand activeHand = this.prepareRod(player);
                if (activeHand != null) {
                    this.useRod(client, player, activeHand);
                    this.activeHand = activeHand;
                    this.biteLatched = false;
                    this.transition(FishingState.REEL_SENT);
                }
            }
        }
    }

    private boolean hasManagedRod() {
        return this.managedHotbarSlot >= 0;
    }

    // $VF: Removed empty exception range
    private InteractionHand activateInventoryRod(LocalPlayer player, int managedInventorySlot) {
        int managedHotbarSlot = player.getInventory().getSelectedSlot();
        if (managedInventorySlot == managedHotbarSlot) {
            return InteractionHand.MAIN_HAND;
        } else if (!this.claim(AutomationResource.INVENTORY)) {
            return null;
        } else {
            InteractionHand interactionHand;
            try {
                if (!isUsableReplacement(player.getInventory().getItem(managedInventorySlot))) {
                    return null;
                }
                if (managedInventorySlot >= 9) {
                    if (player.containerMenu == player.inventoryMenu && player.inventoryMenu.getCarried().isEmpty()) {
                        this.displacedStack = player.getInventory().getItem(managedHotbarSlot).copy();
                        InventoryClickCoordinator.click(
                            Minecraft.getInstance().gameMode, 
                            player.inventoryMenu.containerId, 
                            managedInventorySlot, 
                            managedHotbarSlot, 
                            ContainerInput.SWAP, 
                            player);
                        this.managedInventorySlot = managedInventorySlot;
                        this.managedHotbarSlot = managedHotbarSlot;
                        this.swapSettleTicks = 1;
                        return null;
                    }
                    return null;
                }
                this.restoreSelectedSlot = managedHotbarSlot;
                this.managedHotbarSlot = managedInventorySlot;
                InventoryActions.switchToHotbarSlot(managedInventorySlot);
                interactionHand = InteractionHand.MAIN_HAND;
            } finally {
                AutomationCoordinator.INSTANCE.release(this);
            }
            return interactionHand;
        }
    }

    private void resetRuntime() {
        this.tick = 0L;
        this.state = FishingState.READY_TO_CAST;
        this.stateSinceTick = 0L;
        this.activeHand = null;
        this.swapSettleTicks = 0;
        this.splashSignal.set(null);
        this.clearObservedHook();
        this.clearManagedRod();
    }

    private void handleHookAbsent(Minecraft client, LocalPlayer player) {
        this.clearObservedHook();
        if (this.state == FishingState.REEL_SENT || this.state == FishingState.WAITING_FOR_BITE) {
            this.transition(FishingState.RECAST_COOLDOWN);
        } else if (this.state == FishingState.WAITING_FOR_HOOK) {
            if (this.ticksInState() >= 40L) {
                this.transition(FishingState.READY_TO_CAST);
            }
        } else if (this.state == FishingState.RECAST_COOLDOWN) {
            if (this.ticksInState() >= 8L) {
                this.transition(FishingState.READY_TO_CAST);
            }
        } else {
            InteractionHand activeHand = this.prepareRod(player);
            if (activeHand != null) {
                this.splashSignal.set(null);
                this.useRod(client, player, activeHand);
                this.activeHand = activeHand;
                this.transition(FishingState.WAITING_FOR_HOOK);
            }
        }
    }

    private static int remainingDurability(ItemStack stack) {
        return Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
    }

    private boolean consumeSplashNear(FishingHook fishingHook) {
        SplashSignal andSet = this.splashSignal.getAndSet(null);
        if (andSet == null || System.nanoTime() - andSet.receivedAtNanos() > 2000000000L) {
            return false;
        } else {
            return andSet.entityId() >= 0 ? andSet.entityId() == fishingHook.getId() : fishingHook.distanceToSqr(andSet.x(), andSet.y(), andSet.z()) <= 9.0;
        }
    }

    private long ticksInState() {
        return Math.max(0L, this.tick - this.stateSinceTick);
    }

    static boolean isUsableRodDurability(int var0) {
        return var0 > 10;
    }

    static int compareRodQuality(int var0, int var1, int var2, int var3) {
        int var4 = Integer.compare(var0, var2);
        return var4 != 0 ? var4 : Integer.compare(var1, var3);
    }

    @Subscribe
    public void onWorldJoin(WorldJoinEvent event) {
        this.resetRuntime();
    }

    public AutoFishModule() {
        super("AutoFish", "Casts and reels a fishing rod automatically", ModuleCategory.PLAYER, -1, AutomationPriority.FEATURE);
        this.observedHookId = -1;
        this.managedHotbarSlot = -1;
        this.managedInventorySlot = -1;
        this.restoreSelectedSlot = -1;
        this.displacedStack = ItemStack.EMPTY;
    }

    private static boolean isBobberSplash(Holder<SoundEvent> holder) {
        return holder != null && holder.value() == SoundEvents.FISHING_BOBBER_SPLASH;
    }

    private void resetForMissingWorld() {
        this.splashSignal.set(null);
        this.state = FishingState.READY_TO_CAST;
        this.stateSinceTick = this.tick;
        this.activeHand = null;
        this.swapSettleTicks = 0;
        this.clearObservedHook();
        this.clearManagedRod();
    }

    @Override
    protected void onPveDisable() {
        this.restoreManagedRod();
        this.resetRuntime();
    }

    private InteractionHand prepareRod(LocalPlayer player) {
        if (this.swapSettleTicks > 0) {
            this.swapSettleTicks--;
            return null;
        } else {
            InteractionHand heldRodHand = this.findHeldRodHand(player);
            if (heldRodHand == null) {
                return null;
            } else {
                ItemStack itemInHand = player.getItemInHand(heldRodHand);
                if (!this.saveRod.getValue() || remainingDurability(itemInHand) > 10) {
                    return heldRodHand;
                } else if (this.hasManagedRod()) {
                    if (this.restoreManagedRod()) {
                        this.swapSettleTicks = Math.max(this.swapSettleTicks, 1);
                    }
                    return null;
                } else {
                    RodCandidate bestUsableRod = this.findBestUsableRod(player);
                    if (bestUsableRod == null) {
                        return null;
                    } else {
                        return bestUsableRod.offhand() ? InteractionHand.OFF_HAND : this.activateInventoryRod(player, bestUsableRod.inventoryIndex());
                    }
                }
            }
        }
    }

    private InteractionHand findHeldRodHand(LocalPlayer player) {
        if (this.managedHotbarSlot >= 0 && 
            player.getInventory()
            .getSelectedSlot() == this.managedHotbarSlot && 
            isRod(player.getMainHandItem())) {
            return InteractionHand.MAIN_HAND;
        } else if (this.activeHand != null && isRod(player.getItemInHand(this.activeHand))) {
            return this.activeHand;
        } else if (isRod(player.getMainHandItem())) {
            return InteractionHand.MAIN_HAND;
        } else {
            return isRod(player.getOffhandItem()) ? InteractionHand.OFF_HAND : null;
        }
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        this.tick++;
        Minecraft client = event.getClient();
        LocalPlayer player = client.player;
        if (player != null && client.level != null && client.gameMode != null) {
            if (client.gui.screen() == null) {
                FishingHook fishingHook = player.fishing;
                if (fishingHook != null && fishingHook.getPlayerOwner() == player && !fishingHook.isRemoved()) {
                    this.handleHookPresent(client, player, fishingHook);
                } else {
                    this.handleHookAbsent(client, player);
                }
            }
        } else {
            if (player != null && this.hasManagedRod()) {
                this.restoreManagedRod();
            }
            this.resetForMissingWorld();
        }
    }

    private void latchBite() {
        this.biteLatched = true;
        this.biteLatchedAtTick = this.tick;
    }

    @Override
    protected void onPveEnable() {
        this.resetRuntime();
    }

    private static boolean isRod(ItemStack stack) {
        return stack != null && stack.is(Items.FISHING_ROD);
    }

    private static boolean isBetter(RodCandidate rodCandidate, RodCandidate rodCandidate2) {
        if (rodCandidate2 == null) {
            return true;
        } else {
            int var2 = compareRodQuality(rodCandidate.remainingDurability(), rodCandidate.unbreakingLevel(), rodCandidate2.remainingDurability(), rodCandidate2.unbreakingLevel());
            if (var2 != 0) {
                return var2 > 0;
            } else {
                return rodCandidate.accessibility() != rodCandidate2.accessibility() ? rodCandidate.accessibility() > rodCandidate2.accessibility() : rodCandidate.inventoryIndex() < rodCandidate2.inventoryIndex();
            }
        }
    }

    private void useRod(Minecraft client, LocalPlayer player, InteractionHand interactionHand) {
        if (isRod(player.getItemInHand(interactionHand))) {
            InteractionResult interactionResult = client.gameMode.useItem(player, interactionHand);
            if (interactionResult.consumesAction()) {
                player.swing(interactionHand, SwingAnimation.DEFAULT, false);
            }
        }
    }

    private static int unbreakingLevel(ItemStack stack) {
        for (Holder holder : stack.getEnchantments().keySet()) {
            if (holder.is(Enchantments.UNBREAKING)) {
                return stack.getEnchantments().getLevel(holder);
            }
        }
        return 0;
    }

    private void clearManagedRod() {
        this.managedHotbarSlot = -1;
        this.managedInventorySlot = -1;
        this.restoreSelectedSlot = -1;
        this.displacedStack = ItemStack.EMPTY;
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.restoreManagedRod();
        this.resetRuntime();
    }

    private void transition(FishingState state) {
        if (this.state != state) {
            this.state = state;
            this.stateSinceTick = this.tick;
        }
    }

    private RodCandidate findBestUsableRod(LocalPlayer player) {
        RodCandidate rodCandidate = null;
        int selectedSlot = player.getInventory().getSelectedSlot();
        for (int index = 0; index < 36; index++) {
            ItemStack item = player.getInventory().getItem(index);
            if (isUsableReplacement(item)) {
                int accessibility = index == selectedSlot ? 3 : (index < 9 ? 2 : 1);
                RodCandidate rodCandidate2 = new RodCandidate(
                    index, 
                    false, 
                    remainingDurability(item), 
                    unbreakingLevel(item), 
                    accessibility);
                if (isBetter(rodCandidate2, rodCandidate)) {
                    rodCandidate = rodCandidate2;
                }
            }
        }
        ItemStack offhandItem = player.getOffhandItem();
        if (isUsableReplacement(offhandItem)) {
            RodCandidate rodCandidate3 = new RodCandidate(-1, true, remainingDurability(offhandItem), unbreakingLevel(offhandItem), 3);
            if (isBetter(rodCandidate3, rodCandidate)) {
                rodCandidate = rodCandidate3;
            }
        }
        return rodCandidate;
    }

    // $VF: Removed empty exception range
    private boolean restoreManagedRod() {
        if (!this.hasManagedRod()) {
            return true;
        } else {
            Minecraft client = Minecraft.getInstance();
            LocalPlayer player = client.player;
            if (player != null && client.gameMode != null && this.claim(AutomationResource.INVENTORY)) {
                boolean var8;
                try {
                    if (this.managedInventorySlot >= 0) {
                        if (player.containerMenu != player.inventoryMenu || !player.inventoryMenu.getCarried().isEmpty()) {
                            return false;
                        }
                        ItemStack item = player.getInventory().getItem(this.managedInventorySlot);
                        ItemStack item2 = player.getInventory().getItem(this.managedHotbarSlot);
                        if (ItemStack.matches(item, this.displacedStack) && isRod(item2)) {
                            InventoryClickCoordinator.click(
                                client.gameMode, 
                                player.inventoryMenu.containerId, 
                                this.managedInventorySlot, 
                                this.managedHotbarSlot, 
                                ContainerInput.SWAP, 
                                player);
                            this.swapSettleTicks = 1;
                        }
                    }
                    if (this.restoreSelectedSlot >= 0 && player.getInventory().getSelectedSlot() == this.managedHotbarSlot) {
                        InventoryActions.switchToHotbarSlot(this.restoreSelectedSlot);
                    }
                    this.clearManagedRod();
                    var8 = true;
                } finally {
                    AutomationCoordinator.INSTANCE.release(this);
                }
                return var8;
            } else {
                return false;
            }
        }
    }

    static enum FishingState {

        READY_TO_CAST, WAITING_FOR_HOOK, WAITING_FOR_BITE, REEL_SENT, RECAST_COOLDOWN
    }

    record RodCandidate(int inventoryIndex, boolean offhand, int remainingDurability, int unbreakingLevel, int accessibility) {
    }

    record SplashSignal(double x, double y, double z, int entityId, long receivedAtNanos) {
    }
}
