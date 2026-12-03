package klodovka.klaifmvp.module.impl.pve;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import klodovka.klaifmvp.automation.AnimalFeedProgress;
import klodovka.klaifmvp.automation.AnimalFeedProgress.Progress;
import klodovka.klaifmvp.automation.AutomationModule;
import klodovka.klaifmvp.automation.AutomationPriority;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.automation.BrewingActions;
import klodovka.klaifmvp.automation.BrewingActions.Action;
import klodovka.klaifmvp.automation.BrewingRecipe;
import klodovka.klaifmvp.automation.BrewingRecipe.Supply;
import klodovka.klaifmvp.automation.CraftingDelivery;
import klodovka.klaifmvp.automation.DepositLedger;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.combat.RotationTelemetry;
import klodovka.klaifmvp.combat.ServerTickClock;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.inventory.InventoryActionManager;
import klodovka.klaifmvp.inventory.InventoryClickCoordinator;
import klodovka.klaifmvp.mixin.LocalPlayerPositionAccessor;
import klodovka.klaifmvp.module.ModuleEnableException;
import klodovka.klaifmvp.module.impl.movement.GuiMoveModule;
import klodovka.klaifmvp.rotation.RotationManager;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import klodovka.klaifmvp.setting.MultiSelectSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BrewingStandBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

public final class AutoBrewModule extends AutomationModule {

    private boolean optionalRestock;

    private klodovka.klaifmvp.module.impl.pve.AutoBrewModule.Phase depositResume;

    private final List<BlockPos> chests;

    private BlockPos openTarget;

    private klodovka.klaifmvp.module.impl.pve.AutoBrewModule.Phase refillResume;

    private int step;

    private final List<Supply> stock;

    private BrewingRecipe recipe;

    private klodovka.klaifmvp.module.impl.pve.AutoBrewModule.Phase phase;

    private long lastOpenAt;

    private List<BlockPos> refillOrder;

    private long stageSince;

    private Transfer transfer;

    private final RotationTelemetry rotation;

    private long openEpoch;

    private int goal;

    private long tick;

    private AbstractContainerMenu ownedMenu;

    private int recipeIndex;

    private ItemStack depositingOne;

    private int openAttempts;

    private final Map<BlockPos, List<ItemStack>> storage;

    private final List<Stand> stands;

    public final MultiSelectSetting recipes = this.register(new MultiSelectSetting(
        "Что варить", 
        List.of("Огнестойкость", "Сила 2", "Скорость 2"), 
        "Огнестойкость", 
        "Сила 2", 
        "Скорость 2"));

    private final Set<BlockPos> unavailable;

    private volatile Contents contents;

    private Supply missing;

    private List<BrewingRecipe> selected;

    private int chestIndex;

    private int index;

    private long settleUntil;

    private int stockIndex;

    private boolean rotationOwned;

    private final DepositLedger outputs;

    private long openSince;

    private int skippedBatches;

    private List<Progress> progress() {
        return this.stands.stream().map(stand -> stand.progress).toList();
    }

    private BlockHitResult findHit(BlockPos pos) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null && client.level != null && client.level.hasChunkAt(pos)) {
            double var3 = client.player.blockInteractionRange() - 0.05;
            Vec3 eyePosition = client.player.getEyePosition();
            for (AABB bounds : client.level.getBlockState(pos).getShape(client.level, pos).toAabbs()) {
                AABB bounds2 = bounds.move(pos);
                Vec3 center = bounds2.getCenter();
                for (Direction direction : Direction.values()) {
                    Vec3 vector = center.add(direction.getStepX() * bounds2.getXsize() * 0.45, direction.getStepY() * bounds2.getYsize() * 0.45, direction.getStepZ() * bounds2.getZsize() * 0.45);
                    BlockHitResult blockHitResult = client.level.clip(new ClipContext(
                        eyePosition, 
                        vector, 
                        Block.OUTLINE, 
                        Fluid.NONE, 
                        client.player));
                    if (blockHitResult.getType() == Type.BLOCK && 
                        blockHitResult.getBlockPos()
                        .equals(pos) && 
                        eyePosition.distanceToSqr(blockHitResult.getLocation()) <= var3 * var3) {
                        return blockHitResult;
                    }
                }
            }
            return null;
        } else {
            return null;
        }
    }

    private int inventorySlot(AbstractContainerMenu abstractContainerMenu, Predicate<ItemStack> predicate) {
        Inventory inventory = Minecraft.getInstance().player.getInventory();
        for (int index = 0; index < abstractContainerMenu.slots.size(); index++) {
            Slot slot = abstractContainerMenu.getSlot(index);
            if (slot.container == inventory && slot.getContainerSlot() < 36 && predicate.test(slot.getItem())) {
                return index;
            }
        }
        return -1;
    }

    private long stageTimeout() {
        float var1 = ServerTickClock.INSTANCE.effectiveTps();
        return (long) (Math.max(60.0F, 1200.0F / Math.max(1.0F, var1)) * 1.0E9F);
    }

    private void advanceTransfer() {
        Transfer transfer = this.transfer;
        Minecraft client = Minecraft.getInstance();
        if (client.player.containerMenu != transfer.menu) {
            this.stop("Контейнер изменился во время переноса");
        } else {
            ItemStack carried = transfer.menu.getCarried();
            if (transfer.step == 0) {
                if (!carried.isEmpty() || 
                    !ItemStack.isSameItemSameComponents(transfer.menu.getSlot(transfer.source)
                    .getItem(), transfer.item)) {
                    this.stop("Ингредиент изменился");
                    return;
                }
                this.click(transfer.menu, transfer.source, 0, ContainerInput.PICKUP);
                this.transfer = transfer.next();
            } else if (transfer.step == 1) {
                if (carried.isEmpty() || !ItemStack.isSameItemSameComponents(carried, transfer.item)) {
                    this.stop("Сервер отменил перенос ингредиента");
                    return;
                }
                this.click(transfer.menu, transfer.destination, 1, ContainerInput.PICKUP);
                this.transfer = transfer.next();
            } else if (transfer.step == 2) {
                if (!carried.isEmpty()) {
                    if (!ItemStack.isSameItemSameComponents(carried, transfer.item)) {
                        this.stop("Предмет на курсоре изменился");
                        return;
                    }
                    this.click(transfer.menu, transfer.source, 0, ContainerInput.PICKUP);
                }
                this.transfer = transfer.next();
            } else {
                ItemStack item = transfer.menu.getSlot(transfer.destination).getItem();
                int var5 = transfer.menu instanceof BrewingStandMenu brewingStandMenu ? brewingStandMenu.getFuel() : 0;
                if (!CraftingDelivery.delivered(
                    this.recipe, 
                    transfer.destination, 
                    transfer.item, 
                    transfer.originalCount, 
                    transfer.oldFuel, 
                    var5, 
                    item, 
                    transfer.menu.getCarried())) {
                    this.stop("Перенос ингредиента отменён или изменён");
                    return;
                }
                if (!this.depositingOne.isEmpty()) {
                    this.outputs.deposited(this.depositingOne, 1);
                    this.depositingOne = ItemStack.EMPTY;
                }
                this.transfer = null;
            }
        }
    }

    // $VF: Removed empty exception range
    @Override
    protected void onPveDisable() {
        try {
            this.closeOwned();
        } finally {
            this.releaseRotation();
            this.reset();
        }
    }

    private void tryOpenContainer() {
        if (this.rotationOwned && this.openTarget != null && this.ownedMenu == null && this.openAttempts < 2) {
            Minecraft client = Minecraft.getInstance();
            if (client.player != null && 
                client.gameMode != null && 
                client.player.containerMenu == client.player.inventoryMenu && 
                client.gui.screen() == null && 
                !client.player.isShiftKeyDown()) {
                long lastOpenAt = System.nanoTime();
                if (this.lastOpenAt == 0L || lastOpenAt - this.lastOpenAt >= 1500000000L) {
                    LocalPlayerPositionAccessor localPlayerPositionAccessor = (LocalPlayerPositionAccessor) client.player;
                    float var5 = localPlayerPositionAccessor.daamky$getLastSentYaw();
                    float var6 = localPlayerPositionAccessor.daamky$getLastSentPitch();
                    if (Float.isFinite(var5) && Float.isFinite(var6)) {
                        BlockHitResult blockHitResult = this.ray(client.player.getYRot(), client.player.getXRot());
                        BlockHitResult blockHitResult2 = this.ray(var5, var6);
                        if (this.openTarget.equals(blockHitResult.getBlockPos()) && 
                            blockHitResult.getType() == Type.BLOCK && 
                            this.openTarget.equals(blockHitResult2.getBlockPos()) && 
                            blockHitResult2.getType() == Type.BLOCK) {
                            if (this.findHit(this.openTarget) != null) {
                                this.lastOpenAt = lastOpenAt;
                                this.openAttempts++;
                                InteractionResult interactionResult = client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, blockHitResult2);
                                if (interactionResult.consumesAction()) {
                                    client.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private void releaseRotation() {
        if (this.rotationOwned) {
            this.rotationOwned = false;
            if (this.rotation.ownsAppliedRotation(RotationManager.getServerYaw(), RotationManager.getServerPitch())) {
                RotationManager.clearToFreeLook();
            }
            this.rotation.reset();
        }
    }

    private void stockInventory() {
        if (this.stockIndex >= this.stock.size()) {
            this.beginBatch();
        } else {
            Supply supply = this.stock.get(this.stockIndex++);
            if (this.count(supply::matches) <= 0 || supply == Supply.WATER && this.count(supply::matches) < 3) {
                this.request(supply, supply == Supply.WATER ? this.waterGoal() : Math.min(64, Math.max(1, this.stands.size())), klodovka.klaifmvp.module.impl.pve.AutoBrewModule.Phase.STOCK);
                this.optionalRestock = true;
            }
        }
    }

    private AbstractContainerMenu open(BlockPos openTarget, boolean var2) {
        Minecraft client = Minecraft.getInstance();
        if (this.unavailable.contains(openTarget)) {
            return null;
        } else if (this.ownedMenu != null) {
            if (!openTarget.equals(this.openTarget)) {
                this.closeOwned();
                return null;
            } else {
                Contents contents = this.contents;
                if (contents.sequence > this.openEpoch && contents.id == this.ownedMenu.containerId) {
                    return this.ownedMenu;
                } else {
                    if (System.nanoTime() - this.openSince > 4000000000L) {
                        this.stop("Сервер не прислал содержимое контейнера");
                    }
                    return null;
                }
            }
        } else {
            if (this.openTarget == null) {
                if (client.player.containerMenu != client.player.inventoryMenu || !client.player.inventoryMenu.getCarried().isEmpty()) {
                    return null;
                }
                this.openTarget = openTarget;
                this.openSince = System.nanoTime();
                this.openEpoch = this.contents.sequence;
                this.openAttempts = 0;
                this.lastOpenAt = 0L;
            }
            if (!openTarget.equals(this.openTarget)) {
                return null;
            } else {
                AbstractContainerMenu ownedMenu = client.player.containerMenu;
                if (ownedMenu != client.player.inventoryMenu && 
                    (var2 && 
                    ownedMenu instanceof BrewingStandMenu || 
                    !var2 && 
                    ownedMenu instanceof ChestMenu)) {
                    this.ownedMenu = ownedMenu;
                    this.settleUntil = this.tick + 1L;
                    return null;
                } else if (System.nanoTime() - this.openSince <= 4000000000L && this.findHit(openTarget) != null) {
                    BlockHitResult hit = this.findHit(openTarget);
                    Vec3 vector = hit.getLocation().subtract(client.player.getEyePosition());
                    float var7 = (float) Math.toDegrees(Math.atan2(-vector.x, vector.z));
                    float var8 = (float) (-Math.toDegrees(Math.atan2(vector.y, Math.hypot(vector.x, vector.z))));
                    if (this.rotation.rotateTo(var7, var8, true)) {
                        this.rotationOwned = true;
                    }
                    this.tryOpenContainer();
                    return null;
                } else {
                    this.unavailable.add(openTarget);
                    this.openTarget = null;
                    if (var2 && this.phase != klodovka.klaifmvp.module.impl.pve.AutoBrewModule.Phase.PREPARE) {
                        this.stop("Зельеварка стала недоступна");
                    }
                    return null;
                }
            }
        }
    }

    private boolean fuel(BrewingStandMenu brewingStandMenu, klodovka.klaifmvp.module.impl.pve.AutoBrewModule.Phase phase) {
        if (brewingStandMenu.getFuel() <= 0 && !brewingStandMenu.getSlot(4).hasItem()) {
            int source = this.inventorySlot(brewingStandMenu, Supply.BLAZE::matches);
            if (source < 0) {
                this.closeOwned();
                this.request(Supply.BLAZE, Math.min(64, this.stands.size() + 1), phase);
                return false;
            } else {
                this.putOne(brewingStandMenu, source, 4);
                return false;
            }
        } else {
            return true;
        }
    }

    private void discover() {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        int var3 = (int) Math.ceil(player.blockInteractionRange()) + 1;
        HashSet<BlockPos> posList = new HashSet();
        for (BlockPos pos : BlockPos.betweenClosed(player.blockPosition()
            .offset(-var3, -var3, -var3), player.blockPosition()
            .offset(var3, var3, var3))) {
            BlockPos pos2 = pos.immutable();
            if (client.level.hasChunkAt(pos2)) {
                BlockState blockState = client.level.getBlockState(pos2);
                boolean var9 = blockState.getBlock() instanceof ChestBlock || blockState.getBlock() instanceof BarrelBlock;
                if ((var9 || blockState.getBlock() instanceof BrewingStandBlock) && this.findHit(pos2) != null) {
                    if (var9) {
                        BlockPos pos3 = pos2;
                        if (blockState.getBlock() instanceof ChestBlock && blockState.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                            BlockPos pos4 = pos2.relative(ChestBlock.getConnectedDirection(blockState));
                            if (pos4.asLong() < pos2.asLong()) {
                                pos3 = pos4;
                            }
                        }
                        if (posList.add(pos3)) {
                            this.chests.add(pos2);
                        }
                    } else {
                        this.stands.add(new Stand(pos2));
                    }
                }
            }
        }
        Comparator<BlockPos> comparator = Comparator.comparingDouble(pos5 -> Vec3.atCenterOf(pos5).distanceToSqr(player.getEyePosition()));
        this.chests.sort(comparator);
        this.stands.sort(Comparator.comparing(stand -> stand.pos, comparator));
        if (!this.chests.isEmpty() && !this.stands.isEmpty()) {
            ChatMessages.info("AutoBrew: найдено сундуков " + this.chests.size() + ", зельеварок " + this.stands.size());
            this.phase = klodovka.klaifmvp.module.impl.pve.AutoBrewModule.Phase.SCAN;
            this.index = 0;
        } else {
            this.stop("Нужны доступные сундуки и зельеварки в пределах досягаемости");
        }
    }

    private boolean hasInventorySpace(ItemStack stack) {
        Inventory inventory = Minecraft.getInstance().player.getInventory();
        for (int index = 0; index < 36; index++) {
            ItemStack item = inventory.getItem(index);
            if (item.isEmpty() || ItemStack.isSameItemSameComponents(item, stack) && item.getCount() < item.getMaxStackSize()) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void onPveEnable() {
        this.reset();
        this.selected = Arrays.stream(BrewingRecipe.values())
            .filter(brewingRecipe -> this.recipes.isSelected(brewingRecipe.label))
            .toList();
        this.recipe = this.selected.getFirst();
        LinkedHashSet<Supply> supplies = new LinkedHashSet<>(List.of(Supply.WART, Supply.BLAZE));
        for (BrewingRecipe brewingRecipe2 : this.selected) {
            supplies.add(brewingRecipe2.ingredient(2));
            supplies.add(brewingRecipe2.ingredient(3));
        }
        supplies.add(Supply.WATER);
        this.stock.addAll(supplies);
        this.phase = klodovka.klaifmvp.module.impl.pve.AutoBrewModule.Phase.DISCOVER;
    }

    private long nextCheck(int var1) {
        long var2 = ServerTickClock.INSTANCE.tickNanos();
        if (var2 == Long.MAX_VALUE) {
            var2 = 50000000L;
        }
        return System.nanoTime() + Math.max(250000000L, (long) (Math.max(1, var1) * var2 * 0.9));
    }

    private void deposit() {
        if (this.outputs.isEmpty()) {
            this.closeOwned();
            if (this.depositResume == null) {
                this.nextRecipe();
            } else {
                this.phase = this.depositResume;
                if (this.phase == klodovka.klaifmvp.module.impl.pve.AutoBrewModule.Phase.REFILL) {
                    this.chestIndex = 0;
                }
            }
        } else if (this.chestIndex >= this.chests.size()) {
            this.stop("В доступных сундуках нет места для готовых зелий");
        } else {
            BlockPos pos = this.chests.get(this.chestIndex);
            if (this.unavailable.contains(pos)) {
                this.chestIndex++;
            } else if (this.open(pos, false) instanceof ChestMenu chestMenu) {
                int var4 = chestMenu.getRowCount() * 9;
                int source = this.inventorySlot(chestMenu, this.outputs::matches);
                if (source < 0) {
                    this.stop("Готовые зелья пропали из инвентаря");
                } else {
                    ItemStack stack = chestMenu.getSlot(source).getItem().copy();
                    int destination = -1;
                    for (int index = 0; index < var4; index++) {
                        if (room(chestMenu.getSlot(index), stack)) {
                            destination = index;
                            break;
                        }
                    }
                    if (destination < 0) {
                        this.snapshot(pos, chestMenu);
                        this.closeOwned();
                        this.chestIndex++;
                    } else if (stack.getCount() > this.outputs.remaining(stack)) {
                        this.putOne(chestMenu, source, destination);
                        if (this.transfer != null) {
                            this.depositingOne = stack.copyWithCount(1);
                        }
                    } else {
                        int var10 = this.count(stack2 -> ItemStack.isSameItemSameComponents(stack2, stack));
                        this.quickMove(chestMenu, source);
                        int var9 = var10 - this.count(stack3 -> ItemStack.isSameItemSameComponents(stack3, stack));
                        if (var9 <= 0) {
                            this.closeOwned();
                            this.chestIndex++;
                        } else {
                            this.outputs.deposited(stack, var9);
                        }
                    }
                }
            }
        }
    }

    private void scanStorage() {
        if (this.index >= this.chests.size()) {
            this.phase = klodovka.klaifmvp.module.impl.pve.AutoBrewModule.Phase.STOCK;
            this.index = 0;
        } else {
            BlockPos pos = this.chests.get(this.index);
            if (this.unavailable.contains(pos)) {
                this.index++;
            } else if (this.open(pos, false) instanceof ChestMenu chestMenu) {
                this.snapshot(pos, chestMenu);
                this.closeOwned();
                this.index++;
            }
        }
    }

    private int waterGoal() {
        return Math.max(3, Math.min(this.stands.size() * 3, this.emptyInventorySlots() - 3));
    }

    private void reset() {
        this.chests.clear();
        this.stands.clear();
        this.storage.clear();
        this.unavailable.clear();
        this.outputs.clear();
        this.stock.clear();
        this.selected = List.of();
        this.recipe = null;
        this.phase = null;
        this.ownedMenu = null;
        this.openTarget = null;
        this.transfer = null;
        this.tick = this.settleUntil = this.openSince = this.stageSince = this.lastOpenAt = 0L;
        this.index = this.chestIndex = this.stockIndex = this.recipeIndex = this.step = this.skippedBatches = 0;
        this.rotationOwned = false;
        this.rotation.reset();
        this.depositingOne = ItemStack.EMPTY;
        this.optionalRestock = false;
        this.refillOrder = List.of();
        this.missing = null;
        this.goal = 0;
        this.refillResume = this.depositResume = null;
    }

    private List<ItemStack> bottles(BrewingStandMenu brewingStandMenu) {
        return List.of(brewingStandMenu.getSlot(0).getItem(), brewingStandMenu.getSlot(1).getItem(), brewingStandMenu.getSlot(2).getItem());
    }

    private void checkBrewing() {
        if (AnimalFeedProgress.allConfirmed(this.progress(), this.step)) {
            this.index = 0;
            if (this.step == 3) {
                this.phase = klodovka.klaifmvp.module.impl.pve.AutoBrewModule.Phase.COLLECT;
            } else {
                this.step++;
                this.phase = klodovka.klaifmvp.module.impl.pve.AutoBrewModule.Phase.FEED;
                this.stageSince = System.nanoTime();
            }
        } else if (this.index >= this.stands.size()) {
            this.index = 0;
        } else {
            Stand stand = this.stands.get(this.index);
            Progress progress = stand.progress;
            if (!progress.active || progress.confirmed >= this.step || System.nanoTime() < progress.checkAfter) {
                this.index++;
            } else if (this.requireStand(stand)) {
                if (this.open(stand.pos, true) instanceof BrewingStandMenu brewingStandMenu) {
                    if (AnimalFeedProgress.observe(
                        progress, 
                        this.recipe, 
                        this.bottles(brewingStandMenu), 
                        brewingStandMenu.getBrewingTicks(), 
                        this.step)) {
                        this.closeOwned();
                        this.index++;
                    } else if (brewingStandMenu.getBrewingTicks() > 0) {
                        progress.checkAfter = this.nextCheck(brewingStandMenu.getBrewingTicks());
                        this.closeOwned();
                        this.index++;
                    } else {
                        this.closeOwned();
                        if (++progress.retries > 3) {
                            this.stop("Сервер не начал варку: проверьте зельеварку и ингредиент");
                        } else {
                            progress.fed = this.step - 1;
                            progress.checkAfter = 0L;
                            this.phase = klodovka.klaifmvp.module.impl.pve.AutoBrewModule.Phase.FEED;
                        }
                    }
                }
            }
        }
    }

    private static boolean room(Slot slot, ItemStack stack) {
        return slot.mayPlace(stack) && 
            (slot.getItem()
            .isEmpty() || 
            ItemStack.isSameItemSameComponents(slot.getItem(), stack) && 
            slot.getItem()
            .getCount() < slot.getMaxStackSize(stack));
    }

    private void prepare() {
        if (this.index >= this.stands.size()) {
            if (this.stands.stream().noneMatch(stand -> stand.progress.active)) {
                if (++this.skippedBatches >= this.selected.size()) {
                    this.stop("Нет зельеварок со свободными слотами или совместимыми зельями");
                } else {
                    this.nextRecipe();
                }
            } else {
                this.skippedBatches = 0;
                this.step = 1;
                this.index = 0;
                this.phase = klodovka.klaifmvp.module.impl.pve.AutoBrewModule.Phase.FEED;
                this.stageSince = System.nanoTime();
            }
        } else {
            Stand stand2 = this.stands.get(this.index);
            if (this.unavailable.contains(stand2.pos)) {
                this.index++;
            } else if (this.open(stand2.pos, true) instanceof BrewingStandMenu brewingStandMenu) {
                Action action = BrewingActions.next(
                    this.recipe, 
                    this.bottles(brewingStandMenu), 
                    brewingStandMenu.getBrewingTicks(), 
                    brewingStandMenu.getSlot(3)
                    .getItem(), 
                    brewingStandMenu.getFuel(), 
                    brewingStandMenu.getSlot(4)
                    .getItem());
                switch(action) {
                    case SKIP:
                        this.closeOwned();
                        this.index++;
                        break;
                    case CLEAR_REAGENT:
                        if (!this.hasInventorySpace(brewingStandMenu.getSlot(3).getItem())) {
                            this.stop("Освободите место в инвентаре для ингредиентов");
                            return;
                        }
                        this.quickMove(brewingStandMenu, 3);
                        break;
                    case FUEL:
                        this.fuel(brewingStandMenu, klodovka.klaifmvp.module.impl.pve.AutoBrewModule.Phase.PREPARE);
                        break;
                    case WATER:
                        int source = this.inventorySlot(brewingStandMenu, Supply.WATER::matches);
                        if (source < 0) {
                            this.closeOwned();
                            this.request(Supply.WATER, this.waterGoal(), klodovka.klaifmvp.module.impl.pve.AutoBrewModule.Phase.PREPARE);
                            return;
                        }
                        for (int index = 0; index < 3; index++) {
                            if (!brewingStandMenu.getSlot(index).hasItem()) {
                                this.putOne(brewingStandMenu, source, index);
                                return;
                            }
                        }
                        break;
                    case READY:
                        stand2.progress.active = true;
                        stand2.progress.confirmed = this.recipe.minimumStage(this.bottles(brewingStandMenu));
                        this.closeOwned();
                        this.index++;
                }
            }
        }
    }

    private void collect() {
        if (this.index >= this.stands.size()) {
            if (this.outputs.isEmpty()) {
                this.nextRecipe();
            } else {
                this.beginDeposit(null);
            }
        } else {
            Stand stand = this.stands.get(this.index);
            if (!stand.progress.active) {
                this.index++;
            } else if (this.requireStand(stand)) {
                if (this.open(stand.pos, true) instanceof BrewingStandMenu brewingStandMenu) {
                    if (brewingStandMenu.getBrewingTicks() != 0) {
                        this.stop("Зельеварка снова запущена другим источником");
                    } else {
                        for (int index = 0; index < 3; index++) {
                            if (brewingStandMenu.getSlot(index).hasItem()) {
                                if (!this.recipe.finished(brewingStandMenu.getSlot(index).getItem())) {
                                    this.stop("Получено неожиданное зелье");
                                    return;
                                }
                                if (!this.hasInventorySpace(brewingStandMenu.getSlot(index).getItem())) {
                                    this.closeOwned();
                                    if (this.outputs.isEmpty()) {
                                        this.stop("Освободите место для готовых зелий");
                                        return;
                                    }
                                    this.beginDeposit(klodovka.klaifmvp.module.impl.pve.AutoBrewModule.Phase.COLLECT);
                                    return;
                                }
                                ItemStack stack = brewingStandMenu.getSlot(index).getItem().copy();
                                int var6 = this.count(stack2 -> ItemStack.isSameItemSameComponents(stack2, stack));
                                this.quickMove(brewingStandMenu, index);
                                int count = this.count(stack3 -> ItemStack.isSameItemSameComponents(stack3, stack)) - var6;
                                if (count <= 0) {
                                    this.stop("Не удалось забрать готовое зелье");
                                    return;
                                }
                                this.outputs.add(stack, count);
                                return;
                            }
                        }
                        this.closeOwned();
                        this.index++;
                    }
                }
            }
        }
    }

    private void putOne(AbstractContainerMenu abstractContainerMenu, int source, int destination) {
        ItemStack item = abstractContainerMenu.getSlot(source).getItem();
        if (!item.isEmpty() && 
            abstractContainerMenu.getCarried()
            .isEmpty() && 
            abstractContainerMenu.getSlot(destination)
            .mayPlace(item) && 
            room(abstractContainerMenu.getSlot(destination), item)) {
            this.transfer = new Transfer(
                abstractContainerMenu, 
                source, 
                destination, 
                item.copy(), 
                abstractContainerMenu.getSlot(destination)
                .getItem()
                .getCount(), 
                abstractContainerMenu instanceof BrewingStandMenu brewingStandMenu ? brewingStandMenu.getFuel() : 0, 
                0);
        } else {
            this.stop("Не удалось подготовить перенос ингредиента");
        }
    }

    private void holdRotation() {
        if (this.rotationOwned && this.isEnabled()) {
            if (RotationManager.isActive() && 
                this.rotation.ownsAppliedRotation(RotationManager.getServerYaw(), RotationManager.getServerPitch())) {
                LocalPlayer player = Minecraft.getInstance().player;
                if (player != null && !this.rotation.ownsTick(player.tickCount)) {
                    this.rotation.rotateTo(RotationManager.getServerYaw(), RotationManager.getServerPitch(), true);
                }
            } else {
                this.rotationOwned = false;
                this.rotation.reset();
            }
        }
    }

    private int count(Predicate<ItemStack> predicate) {
        Inventory inventory = Minecraft.getInstance().player.getInventory();
        int var3 = 0;
        for (int index = 0; index < 36; index++) {
            ItemStack item = inventory.getItem(index);
            if (predicate.test(item)) {
                var3 += item.getCount();
            }
        }
        return var3;
    }

    private static boolean fitsWhole(Slot slot, ItemStack stack) {
        return room(slot, stack) && slot.getItem().getCount() + stack.getCount() <= slot.getMaxStackSize(stack);
    }

    @Override
    protected void validatePveEnable() {
        if (Minecraft.getInstance().player == null || Minecraft.getInstance().level == null) {
            throw new ModuleEnableException("Сначала зайдите в мир");
        } else if (this.recipes.getValue().isEmpty()) {
            throw new ModuleEnableException("Выберите, что варить");
        }
    }

    private void stop(String var1) {
        ChatMessages.info("AutoBrew: " + var1);
        this.setEnabled(false);
    }

    private BlockHitResult ray(float var1, float var2) {
        Minecraft client = Minecraft.getInstance();
        Vec3 eyePosition = client.player.getEyePosition();
        double var5 = Math.toRadians(var1);
        double var7 = Math.toRadians(var2);
        Vec3 vector = new Vec3(-Math.sin(var5) * Math.cos(var7), -Math.sin(var7), Math.cos(var5) * Math.cos(var7));
        return client.level.clip(new ClipContext(
            eyePosition, 
            eyePosition.add(vector.scale(client.player.blockInteractionRange() - 0.05)), 
            Block.OUTLINE, 
            Fluid.NONE, 
            client.player));
    }

    private void beginDeposit(klodovka.klaifmvp.module.impl.pve.AutoBrewModule.Phase depositResume) {
        this.closeOwned();
        this.depositResume = depositResume;
        this.chestIndex = 0;
        this.phase = klodovka.klaifmvp.module.impl.pve.AutoBrewModule.Phase.DEPOSIT;
    }

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPhase() == klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase.PRE && 
            event.getPacket() instanceof ClientboundContainerSetContentPacket clientboundContainerSetContentPacket) {
            Contents contents = this.contents;
            this.contents = new Contents(contents.sequence + 1L, clientboundContainerSetContentPacket.containerId());
        }
    }

    private boolean requireStand(Stand stand) {
        if (!this.unavailable.contains(stand.pos) && this.findHit(stand.pos) != null) {
            return true;
        } else {
            this.stop("Зельеварка вне досягаемости или закрыта блоком");
            return false;
        }
    }

    private void beginBatch() {
        this.index = 0;
        this.step = 0;
        this.phase = klodovka.klaifmvp.module.impl.pve.AutoBrewModule.Phase.PREPARE;
        for (Stand stand : this.stands) {
            Progress progress = stand.progress;
            progress.active = false;
            progress.fed = progress.confirmed = progress.retries = 0;
            progress.checkAfter = 0L;
        }
    }

    private void request(Supply missing, int var2, klodovka.klaifmvp.module.impl.pve.AutoBrewModule.Phase refillResume) {
        this.optionalRestock = false;
        this.missing = missing;
        this.goal = Math.max(1, var2);
        this.refillResume = refillResume;
        this.chestIndex = 0;
        this.phase = klodovka.klaifmvp.module.impl.pve.AutoBrewModule.Phase.REFILL;
        this.refillOrder = new ArrayList<>(this.chests);
        this.refillOrder.sort(Comparator.comparingInt(pos -> this.storage.getOrDefault(pos, List.of())
            .stream()
            .anyMatch(missing::matches) ? 0 : 1));
    }

    private void feed() {
        if (this.index >= this.stands.size()) {
            this.index = 0;
            if (AnimalFeedProgress.allFed(this.progress(), this.step)) {
                this.phase = klodovka.klaifmvp.module.impl.pve.AutoBrewModule.Phase.WAIT;
            }
        } else {
            Stand stand = this.stands.get(this.index);
            Progress progress = stand.progress;
            if (!progress.active || progress.fed >= this.step || System.nanoTime() < progress.checkAfter) {
                this.index++;
            } else if (this.requireStand(stand)) {
                if (this.open(stand.pos, true) instanceof BrewingStandMenu brewingStandMenu) {
                    if (AnimalFeedProgress.observe(
                        progress, 
                        this.recipe, 
                        this.bottles(brewingStandMenu), 
                        brewingStandMenu.getBrewingTicks(), 
                        this.step)) {
                        progress.fed = this.step;
                        this.closeOwned();
                        this.index++;
                    } else if (this.recipe.minimumStage(this.bottles(brewingStandMenu)) < 0) {
                        this.stop("Содержимое зельеварки изменилось");
                    } else if (this.fuel(brewingStandMenu, klodovka.klaifmvp.module.impl.pve.AutoBrewModule.Phase.FEED)) {
                        ItemStack item = brewingStandMenu.getSlot(3).getItem();
                        if (brewingStandMenu.getBrewingTicks() > 0) {
                            progress.checkAfter = this.nextCheck(brewingStandMenu.getBrewingTicks());
                            if (this.recipe.ingredient(this.step).matches(item)) {
                                progress.fed = this.step;
                            }
                            this.closeOwned();
                            this.index++;
                        } else if (item.isEmpty()) {
                            Supply supply = this.recipe.ingredient(this.step);
                            int source = this.inventorySlot(brewingStandMenu, supply::matches);
                            if (source < 0) {
                                this.closeOwned();
                                this.request(supply, Math.min(64, this.stands.size()), klodovka.klaifmvp.module.impl.pve.AutoBrewModule.Phase.FEED);
                            } else {
                                this.putOne(brewingStandMenu, source, 3);
                            }
                        } else if (this.recipe.ingredient(this.step).matches(item)) {
                            progress.fed = this.step;
                            progress.checkAfter = this.nextCheck(brewingStandMenu.getTotalBrewingTicks() > 0 ? brewingStandMenu.getTotalBrewingTicks() : 400);
                            this.closeOwned();
                            this.index++;
                        } else if (!this.hasInventorySpace(item)) {
                            this.stop("Нет места для возврата ингредиента");
                        } else {
                            this.quickMove(brewingStandMenu, 3);
                        }
                    }
                }
            }
        }
    }

    private void nextRecipe() {
        this.recipeIndex = (this.recipeIndex + 1) % this.selected.size();
        this.recipe = this.selected.get(this.recipeIndex);
        this.beginBatch();
    }

    private void snapshot(BlockPos pos, ChestMenu chestMenu) {
        this.storage.put(pos, chestMenu.slots.subList(0, chestMenu.getRowCount() * 9).stream().map(slot -> slot.getItem().copy()).toList());
    }

    private int emptyInventorySlots() {
        Inventory inventory = Minecraft.getInstance().player.getInventory();
        int var2 = 0;
        for (int index = 0; index < 36; index++) {
            if (inventory.getItem(index).isEmpty()) {
                var2++;
            }
        }
        return var2;
    }

    private void quickMove(AbstractContainerMenu abstractContainerMenu, int var2) {
        this.click(abstractContainerMenu, var2, 0, ContainerInput.QUICK_MOVE);
    }

    public AutoBrewModule() {
        super("AutoBrew", "Варит выбранные зелья в доступных зельеварках и пополняет ингредиенты из сундуков", -1, AutomationPriority.FEATURE, AutomationResource.INVENTORY, AutomationResource.SCREEN, AutomationResource.ROTATION);
        this.chests = new ArrayList<>();
        this.refillOrder = List.of();
        this.stands = new ArrayList<>();
        this.storage = new HashMap<>();
        this.unavailable = new HashSet<>();
        this.outputs = new DepositLedger();
        this.rotation = new RotationTelemetry();
        this.depositingOne = ItemStack.EMPTY;
        this.stock = new ArrayList<>();
        this.selected = List.of();
        this.contents = new Contents(0L, -1);
    }

    private void tickAutomation() {
        if (this.tick >= this.settleUntil) {
            if (this.transfer != null) {
                this.advanceTransfer();
            } else if ((this.phase == klodovka.klaifmvp.module.impl.pve.AutoBrewModule.Phase.FEED || 
                this.phase == klodovka.klaifmvp.module.impl.pve.AutoBrewModule.Phase.WAIT) && 
                System.nanoTime() - this.stageSince > this.stageTimeout()) {
                this.stop("Зельеварки не завершили этап: проверьте топливо и доступ к ним");
            } else {
                switch(this.phase) {
                    case DISCOVER:
                        this.discover();
                        break;
                    case STOCK:
                        this.scanStorage();
                        break;
                    case REFILL:
                        this.stockInventory();
                        break;
                    case FEED:
                        this.prepare();
                        break;
                    case DEPOSIT:
                        this.feed();
                        break;
                    case WAIT:
                        this.checkBrewing();
                        break;
                    case COLLECT:
                        this.collect();
                        break;
                    case SCAN:
                        this.deposit();
                        break;
                    case PREPARE:
                        this.refill();
                }
            }
        }
    }

    private void click(AbstractContainerMenu abstractContainerMenu, int var2, int var3, ContainerInput containerInput) {
        Minecraft client = Minecraft.getInstance();
        InventoryClickCoordinator.pickup(client.gameMode, abstractContainerMenu.containerId, var2, var3, containerInput, client.player);
        this.settleUntil = this.tick + 1L;
    }

    private void refill() {
        int var1 = this.count(this.missing::matches);
        if (var1 < this.goal && (var1 <= 0 || this.emptyInventorySlots() != 0)) {
            if (this.chestIndex >= this.refillOrder.size()) {
                this.closeOwned();
                if (var1 <= 0 && !this.optionalRestock) {
                    this.stop("Закончились ингредиенты: " + this.missing.label);
                } else {
                    this.phase = this.refillResume;
                }
            } else if (this.emptyInventorySlots() != 0 || this.hasInventorySpace(new ItemStack(this.missing.item))) {
                BlockPos pos = this.refillOrder.get(this.chestIndex);
                if (this.unavailable.contains(pos)) {
                    this.chestIndex++;
                } else if (this.open(pos, false) instanceof ChestMenu chestMenu) {
                    int var5 = chestMenu.getRowCount() * 9;
                    for (int index = 0; index < var5; index++) {
                        if (this.missing.matches(chestMenu.getSlot(index).getItem())) {
                            int var7 = this.count(this.missing::matches);
                            this.quickMove(chestMenu, index);
                            if (this.count(this.missing::matches) == var7) {
                                this.stop("Не удалось пополнить инвентарь");
                                return;
                            }
                            return;
                        }
                    }
                    this.snapshot(pos, chestMenu);
                    this.closeOwned();
                    this.chestIndex++;
                }
            } else if (!this.outputs.isEmpty()) {
                this.beginDeposit(klodovka.klaifmvp.module.impl.pve.AutoBrewModule.Phase.REFILL);
            } else if (this.optionalRestock) {
                this.closeOwned();
                this.phase = this.refillResume;
            } else {
                this.stop("Нет места в инвентаре для: " + this.missing.label);
            }
        } else {
            this.closeOwned();
            this.phase = this.refillResume;
        }
    }

    @Subscribe(priority = -200)
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        this.tick++;
        if (client.player == null || client.level == null || client.gameMode == null) {
            this.setEnabled(false);
        } else if (!client.player.isAlive()) {
            this.stop("Персонаж погиб");
        } else if (this.ownedMenu != null && client.player.containerMenu != this.ownedMenu) {
            this.stop("Контейнер закрыт вручную или сервером");
        } else if (!ClickGuiManager.isOpen() && 
            (this.ownedMenu != null || 
            client.gui.screen() == null || 
            client.player.containerMenu != client.player.inventoryMenu)) {
            if (client.player.isShiftKeyDown()) {
                this.releaseRotation();
            } else if (!InventoryActionManager.isBusy() && !GuiMoveModule.isClickPipelineBusy()) {
                try {
                    this.tickAutomation();
                } finally {
                    this.holdRotation();
                }
            } else {
                this.holdRotation();
            }
        } else {
            this.releaseRotation();
        }
    }

    private void closeOwned() {
        Minecraft client = Minecraft.getInstance();
        if (this.ownedMenu != null && client.player != null && client.gameMode != null && client.player.containerMenu == this.ownedMenu) {
            if (!this.ownedMenu.getCarried().isEmpty()) {
                int var2 = this.transfer == null ? -1 : this.transfer.source;
                if (var2 >= 0 && fitsWhole(this.ownedMenu.getSlot(var2), this.ownedMenu.getCarried())) {
                    InventoryClickCoordinator.pickup(
                        client.gameMode, 
                        this.ownedMenu.containerId, 
                        var2, 
                        0, 
                        ContainerInput.PICKUP, 
                        client.player);
                }
                if (!this.ownedMenu.getCarried().isEmpty()) {
                    for (Slot slot : this.ownedMenu.slots) {
                        if (slot.container == client.player.getInventory() && fitsWhole(slot, this.ownedMenu.getCarried())) {
                            InventoryClickCoordinator.pickup(
                                client.gameMode, 
                                this.ownedMenu.containerId, 
                                slot.index, 
                                0, 
                                ContainerInput.PICKUP, 
                                client.player);
                            break;
                        }
                    }
                }
            }
            if (this.ownedMenu instanceof ChestMenu chestMenu && this.openTarget != null) {
                this.snapshot(this.openTarget, chestMenu);
            }
            if (this.ownedMenu.getCarried().isEmpty()) {
                client.player.closeContainer();
            } else {
                ChatMessages.info("AutoBrew: предмет остался на курсоре — положите его вручную, окно сохранено");
            }
        }
        this.transfer = null;
        this.depositingOne = ItemStack.EMPTY;
        this.ownedMenu = null;
        this.openTarget = null;
        this.settleUntil = this.tick + 1L;
    }

    record Contents(long sequence, int id) {
    }

    static enum Phase {

        DISCOVER,
        SCAN,
        STOCK,
        PREPARE,
        FEED,
        WAIT,
        COLLECT,
        DEPOSIT,
        REFILL
    }

    static final class Stand {

        final Progress progress = new Progress();

        final BlockPos pos;

        Stand(BlockPos pos) {
            this.pos = pos;
        }
    }

    record Transfer(AbstractContainerMenu menu, int source, int destination, ItemStack item, int originalCount, int oldFuel, int step) {

        Transfer next() {
            return new Transfer(this.menu, this.source, this.destination, this.item, this.originalCount, this.oldFuel, this.step + 1);
        }
    }
}
