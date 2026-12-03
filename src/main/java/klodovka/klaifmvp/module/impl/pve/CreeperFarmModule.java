package klodovka.klaifmvp.module.impl.pve;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.OptionalDouble;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.inventory.ContainerInventory;
import klodovka.klaifmvp.inventory.InventoryClicks;
import klodovka.klaifmvp.server.ServerAdapters;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.StringSetting;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class CreeperFarmModule extends AutomationModule implements MinecraftAccess {

    private int kills;

    private long tick;

    public final StringSetting clanUnloadCommand;

    public final StringSetting regionMax;

    private BlockPos farmMin;

    private static final Pattern MONEY_NUMBER = Pattern.compile("(?iu)(?:\\$|₽)\\s*([0-9][0-9\\s.,]*)([kкmм]?)|([0-9][0-9\\s.,]*)([kкmм]?)\\s*(?:\\$|₽|coins?|монет(?:а|ы|у)?|валют(?:а|ы)?)");

    private BlockPos farmCenter;

    private boolean storageOpenRequested;

    public final NumberSetting moneyPerGunpowder;

    private float savedPitch;

    private int recoveries;

    private int targetAttacks;

    public final NumberSetting regionHeight;

    private int patrolWaypointIndex;

    private final List<BlockPos> patrolWaypoints;

    private int gunpowderUnloaded;

    private BlockPos storage;

    private static final int ATTACK_TIMEOUT_TICKS = 1200;

    public final StringSetting regionMin;

    private boolean unloadCommandSent;

    private float savedYaw;

    public final ModeSetting unloadTarget;

    private boolean rotationSaved;

    private static final int ACTION_INTERVAL_TICKS = 4;

    private int previousGunpowder;

    private long lastProgressTick;

    private long lastActionTick;

    private boolean openedContainer;

    public final NumberSetting chunkStep;

    private long lastNavigationTick;

    public final NumberSetting unloadAtStacks;

    public final StringSetting storagePosition;

    private BlockPos farmMax;

    public final NumberSetting chunkLoadTimeout;

    public final NumberSetting attackRange;

    private final StateMachine<klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase> state;

    private static final int UNLOAD_RETRY_TICKS = 1200;

    private AABB farmBounds;

    private int chunkWaypointIndex;

    public final BooleanSetting unloadGunpowder = this.register(new BooleanSetting("Unload Gunpowder", false));

    private final List<BlockPos> chunkWaypoints;

    private double moneyEarned;

    private Creeper target;

    private boolean navigationActive;

    private final NavigationService navigator;

    public final StringSetting farmPosition;

    private int gunpowderCollected;

    private UnloadStep unloadStep;

    private long unloadBackoffUntil;

    public final NumberSetting regionRadius;

    private boolean targetWasSwelling;

    private boolean targetAttacked;

    private ItemEntity nearestGunpowderEntity(ClientLevel level, LocalPlayer player) {
        if (this.farmBounds == null) {
            return null;
        } else {
            ItemEntity itemEntity = null;
            double var4 = Double.POSITIVE_INFINITY;
            for (Entity entity : level.entitiesForRendering()) {
                if (entity instanceof ItemEntity itemEntity2 && 
                    itemEntity2.isAlive() && 
                    itemEntity2.getItem()
                    .is(Items.GUNPOWDER) && 
                    this.farmBounds.contains(itemEntity2.position())) {
                    double var9 = itemEntity2.distanceToSqr(player);
                    if (var9 < var4) {
                        var4 = var9;
                        itemEntity = itemEntity2;
                    }
                }
            }
            return itemEntity;
        }
    }

    private void recoverFromStall(LocalPlayer player) {
        this.cancelNavigation();
        this.closeFeatureContainer(player);
        this.clearTarget();
        this.recoveries++;
        this.lastProgressTick = this.tick;
        this.chunkWaypointIndex = 0;
        this.patrolWaypointIndex = 0;
        this.unloadStep = UnloadStep.FIND;
        this.unloadCommandSent = false;
        this.storage = null;
        if (this.state.state() == klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.APPROACH) {
            this.state.reset(this.tick);
        } else {
            this.transition(klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.APPROACH);
        }
    }

    public int getGunpowderUnloaded() {
        return this.gunpowderUnloaded;
    }

    @Override
    protected void onPveEnable() {
        this.tick = 0L;
        this.lastActionTick = -4611686018427387904L;
        this.lastNavigationTick = -4611686018427387904L;
        this.lastProgressTick = 0L;
        this.unloadBackoffUntil = 0L;
        this.farmCenter = null;
        this.farmMin = null;
        this.farmMax = null;
        this.storage = null;
        this.farmBounds = null;
        this.chunkWaypointIndex = 0;
        this.patrolWaypointIndex = 0;
        this.previousGunpowder = mc.player == null ? 0 : countGunpowder(mc.player);
        this.gunpowderCollected = 0;
        this.gunpowderUnloaded = 0;
        this.kills = 0;
        this.recoveries = 0;
        this.moneyEarned = 0.0;
        this.target = null;
        this.targetAttacked = false;
        this.targetWasSwelling = false;
        this.targetAttacks = 0;
        this.navigationActive = false;
        this.openedContainer = false;
        this.storageOpenRequested = false;
        this.unloadCommandSent = false;
        this.unloadStep = UnloadStep.FIND;
        this.rotationSaved = false;
        this.chunkWaypoints.clear();
        this.patrolWaypoints.clear();
        this.state.reset(0L);
        this.beginNavigation();
    }

    private void openStorage(LocalPlayer player, BlockPos pos) {
        this.lookAt(player, Vec3.atCenterOf(pos));
        BlockHitResult blockHitResult = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, blockHitResult);
        player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
        this.storageOpenRequested = true;
        this.lastActionTick = this.tick;
    }

    private void transition(klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase phase) {
        if (this.state.transition(phase, this.tick)) {
            this.cancelNavigation();
            this.markProgress();
            if (phase == klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.LOADING_CHUNKS) {
                this.chunkWaypointIndex = 0;
            }
            if (phase == klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.UNLOADING) {
                this.unloadStep = UnloadStep.FIND;
                this.unloadCommandSent = false;
                this.storage = null;
            }
            if (phase != klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.UNLOADING) {
                this.closeFeatureContainer(mc.player);
            }
            if (phase != klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.LOOTING) {
                this.clearTarget();
            }
        }
    }

    private void lootCreeper(LocalPlayer player) {
        if (this.target != null) {
            double var2 = this.target.distanceToSqr(player);
            if (!this.target.isIgnited() && this.target.getSwellDir() <= 0) {
                double var6 = this.attackRange.getValue();
                if (var2 > var6 * var6) {
                    this.navigateTo(this.target.blockPosition(), Math.max(1, (int) Math.floor(var6 - 1.0)));
                } else {
                    this.cancelNavigation();
                    if (player.hasLineOfSight(this.target) && !(player.getAttackStrengthScale(0.0F) < 0.95F) && this.actionReady()) {
                        this.lookAt(player, this.target.getEyePosition());
                        mc.gameMode.attack(player, this.target);
                        player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                        this.targetAttacked = true;
                        this.targetAttacks++;
                        this.lastActionTick = this.tick;
                        this.markProgress();
                        if (this.targetAttacks >= 20) {
                            this.clearTarget();
                        }
                    }
                }
            } else {
                this.targetWasSwelling = true;
                BlockPos pos = this.farthestPatrolPoint(player.position());
                if (pos != null) {
                    this.navigateTo(pos, 2);
                }
            }
        }
    }

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPhase() == klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase.PRE && 
            event.getPacket() instanceof ClientboundSystemChatPacket clientboundSystemChatPacket) {
            OptionalDouble moneyDelta = parseMoneyDelta(clientboundSystemChatPacket.content().getString());
            if (moneyDelta.isPresent()) {
                this.moneyEarned = this.moneyEarned + moneyDelta.getAsDouble();
            }
        }
    }

    private void resolveRegion(LocalPlayer player) {
        BlockPos farmCenter = BlockPositionParser.parse(this.farmPosition.getValue())
            .orElseGet(() -> this.farmCenter == null ? player.blockPosition()
            .immutable() : this.farmCenter);
        var optional = BlockPositionParser.parse(this.regionMin.getValue());
        var optional2 = BlockPositionParser.parse(this.regionMax.getValue());
        this.farmCenter = farmCenter;
        if (optional.isPresent() && optional2.isPresent()) {
            BlockPos pos = (BlockPos) optional.get();
            BlockPos pos2 = (BlockPos) optional2.get();
            this.farmMin = new BlockPos(Math.min(pos.getX(), pos2.getX()), Math.min(pos.getY(), pos2.getY()), Math.min(pos.getZ(), pos2.getZ()));
            this.farmMax = new BlockPos(Math.max(pos.getX(), pos2.getX()), Math.max(pos.getY(), pos2.getY()), Math.max(pos.getZ(), pos2.getZ()));
            this.farmCenter = new BlockPos((this.farmMin.getX() + this.farmMax.getX()) / 2, (this.farmMin.getY() + this.farmMax.getY()) / 2, (this.farmMin.getZ() + this.farmMax.getZ()) / 2);
        } else {
            int var5 = intValue(this.regionRadius);
            int var6 = intValue(this.regionHeight);
            this.farmMin = this.farmCenter.offset(-var5, -var6, -var5);
            this.farmMax = this.farmCenter.offset(var5, var6, var5);
        }
        this.farmBounds = new AABB(
            this.farmMin.getX(), 
            this.farmMin.getY(), 
            this.farmMin.getZ(), 
            this.farmMax.getX() + 1.0, 
            this.farmMax.getY() + 1.0, 
            this.farmMax.getZ() + 1.0);
        if (this.chunkWaypoints.isEmpty()) {
            this.buildWaypoints();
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

    private static BlockPos storageNear(ClientLevel level, BlockPos pos, int var2, boolean var3) {
        BlockPos pos2 = null;
        double var5 = Double.POSITIVE_INFINITY;
        for (BlockPos pos3 : BlockPos.betweenClosed(pos.offset(-var2, -var2, -var2), pos.offset(var2, var2, var2))) {
            if (isStorage(level.getBlockState(pos3), var3)) {
                double var9 = pos3.distSqr(pos);
                if (var9 < var5) {
                    var5 = var9;
                    pos2 = pos3.immutable();
                }
            }
        }
        return pos2;
    }

    private void restoreRotation(LocalPlayer player) {
        if (this.rotationSaved && player != null) {
            player.setYRot(this.savedYaw);
            player.setXRot(this.savedPitch);
            this.rotationSaved = false;
        }
    }

    private boolean actionReady() {
        return this.tick - this.lastActionTick >= 4L;
    }

    public BlockPos getRegionMax() {
        return this.farmMax;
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

    private static int intValue(NumberSetting numberSetting) {
        return (int) Math.round(numberSetting.getValue());
    }

    private static boolean isStorage(BlockState blockState, boolean var1) {
        return var1 ? blockState.is(Blocks.ENDER_CHEST) : blockState.is(Blocks.CHEST) || blockState.is(Blocks.TRAPPED_CHEST);
    }

    static klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase nextPhase(klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase phase, FarmSignals farmSignals) {
        return switch(phase) {
            case UNLOADING ->
                farmSignals.insideRegion() ? klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.LOADING_CHUNKS : klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.APPROACH;
            case LOADING_CHUNKS ->
                !farmSignals.chunksLoaded() && 
                    !farmSignals.timedOut() ? klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.LOADING_CHUNKS : klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.LOOTING;
            case APPROACH ->
                farmSignals.shouldUnload() ? klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.UNLOADING : klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.LOOTING;
            case LOOTING ->
                farmSignals.unloadComplete() ? klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.LOOTING : (farmSignals.timedOut() ? klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.APPROACH : klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.UNLOADING);
        };
    }

    private static OptionalDouble parseLocalizedNumber(String var0, String var1) {
        String var2 = var0.replace(" ", "");
        if (var2.isEmpty()) {
            return OptionalDouble.empty();
        } else {
            int var3 = var2.lastIndexOf(44);
            int var4 = var2.lastIndexOf(46);
            int var5 = Math.max(var3, var4);
            String var6;
            if (var5 >= 0 && var2.length() - var5 - 1 <= 2) {
                String var7 = var2.substring(0, var5).replace(",", "").replace(".", "");
                String var8 = var2.substring(var5 + 1);
                var6 = var7 + "." + var8;
            } else {
                var6 = var2.replace(",", "").replace(".", "");
            }
            try {
                double var10 = Double.parseDouble(var6);
                if (var1 == null || !var1.equalsIgnoreCase("k") && !var1.equalsIgnoreCase("к")) {
                    if (var1 != null && (var1.equalsIgnoreCase("m") || var1.equalsIgnoreCase("м"))) {
                        var10 *= 1000000.0;
                    }
                } else {
                    var10 *= 1000.0;
                }
                return var10 > 0.0 ? OptionalDouble.of(var10) : OptionalDouble.empty();
            } catch (NumberFormatException failure) {
                return OptionalDouble.empty();
            }
        }
    }

    private void updateInventoryStats(LocalPlayer player) {
        int previousGunpowder = countGunpowder(player);
        int var3 = Math.max(0, previousGunpowder - this.previousGunpowder);
        int var4 = Math.max(0, this.previousGunpowder - previousGunpowder);
        if (var3 > 0 && this.state.state() != klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.UNLOADING) {
            this.gunpowderCollected += var3;
            this.moneyEarned = this.moneyEarned + var3 * this.moneyPerGunpowder.getValue();
            this.markProgress();
        }
        if (var4 > 0 && this.state.state() == klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.UNLOADING) {
            this.gunpowderUnloaded += var4;
            this.markProgress();
        }
        this.previousGunpowder = previousGunpowder;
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

    public BlockPos getRegionMin() {
        return this.farmMin;
    }

    public List<Creeper> creepersSortedByDistance(ClientLevel level, LocalPlayer player) {
        if (level != null && player != null && this.farmBounds != null) {
            ArrayList<Creeper> creepers = new ArrayList();
            for (Entity entity : level.entitiesForRendering()) {
                if (entity instanceof Creeper creeper && this.validTarget(creeper) && this.farmBounds.contains(creeper.position())) {
                    creepers.add(creeper);
                }
            }
            creepers.sort(Comparator.comparingDouble(creeper2 -> creeper2.distanceToSqr(player)));
            return List.copyOf(creepers);
        } else {
            return List.of();
        }
    }

    private Creeper nearestCreeper(ClientLevel level, LocalPlayer player) {
        return this.creepersSortedByDistance(level, player).stream().findFirst().orElse(null);
    }

    private void saveRotation(LocalPlayer player) {
        if (!this.rotationSaved && player != null) {
            this.savedYaw = player.getYRot();
            this.savedPitch = player.getXRot();
            this.rotationSaved = true;
        }
    }

    private void tickClanUnload(LocalPlayer player) {
        String var2 = this.clanUnloadCommand.getValue().trim();
        if (var2.isEmpty()) {
            this.unloadBackoffUntil = this.tick + 1200L;
            this.transition(klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.LOOTING);
        } else {
            if (!this.unloadCommandSent) {
                ServerAdapters.current().sendCommand(player, var2);
                this.unloadCommandSent = true;
                this.storageOpenRequested = true;
                this.lastActionTick = this.tick;
            }
            AbstractContainerMenu abstractContainerMenu = this.currentStorageMenu(player);
            if (abstractContainerMenu != null) {
                this.depositGunpowder(player, abstractContainerMenu);
            } else {
                if (this.state.ticksInState(this.tick) > 240L) {
                    this.unloadBackoffUntil = this.tick + 1200L;
                    this.closeFeatureContainer(player);
                    this.transition(klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.LOOTING);
                }
            }
        }
    }

    static OptionalDouble parseMoneyDelta(String var0) {
        if (var0 == null) {
            return OptionalDouble.empty();
        } else {
            String var1 = var0.replaceAll("§.", "").trim().toLowerCase(Locale.ROOT);
            boolean var2 = var1.contains("+") || 
                var1.contains("earned") || 
                var1.contains("received") || 
                var1.contains("sold") || 
                var1.contains("заработ") || 
                var1.contains("получ") || 
                var1.contains("продан");
            boolean var3 = var1.contains("$") || 
                var1.contains("₽") || 
                var1.contains("coin") || 
                var1.contains("монет") || 
                var1.contains("валют");
            if (var2 && var3) {
                Matcher matcher = MONEY_NUMBER.matcher(var1);
                double var5 = -1.0;
                while (matcher.find()) {
                    String var7 = matcher.group(1) != null ? matcher.group(1) : matcher.group(3);
                    String var8 = matcher.group(1) != null ? matcher.group(2) : matcher.group(4);
                    OptionalDouble localizedNumber = parseLocalizedNumber(var7, var8);
                    if (localizedNumber.isPresent()) {
                        var5 = Math.max(var5, localizedNumber.getAsDouble());
                    }
                }
                return var5 > 0.0 ? OptionalDouble.of(var5) : OptionalDouble.empty();
            } else {
                return OptionalDouble.empty();
            }
        }
    }

    private void lookAt(LocalPlayer player, Vec3 vector) {
        if (PveManagerModule.INSTANCE.rotate.getValue()) {
            this.saveRotation(player);
            Vec3 vector2 = vector.subtract(player.getEyePosition());
            double var4 = Math.sqrt(vector2.x * vector2.x + vector2.z * vector2.z);
            player.setYRot((float) Math.toDegrees(Math.atan2(vector2.z, vector2.x)) - 90.0F);
            player.setXRot((float) (-Math.toDegrees(Math.atan2(vector2.y, var4))));
        }
    }

    private void navigateTo(BlockPos pos, int var2) {
        if (pos != null && this.beginNavigation()) {
            var optional = this.navigator.currentGoal();
            boolean var4 = optional.isPresent() && ((BlockPos) optional.get()).equals(pos);
            if (!var4 || !this.navigator.isPathing() && this.tick - this.lastNavigationTick >= 40L) {
                try {
                    this.navigator.pathTo(pos, var2);
                    this.lastNavigationTick = this.tick;
                } catch (LinkageError | RuntimeException failure) {
                    this.lastNavigationTick = this.tick;
                }
            }
        }
    }

    private void tickLoadingChunks(LocalPlayer player) {
        if (this.chunkWaypoints.isEmpty()) {
            this.buildWaypoints();
        }
        long var2 = Math.max(1L, Math.round(this.chunkLoadTimeout.getValue() * 20.0));
        boolean timedOut = this.state.ticksInState(this.tick) >= var2;
        boolean chunksLoaded = this.chunkWaypointIndex >= this.chunkWaypoints.size();
        klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase phase = nextPhase(klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.LOADING_CHUNKS, new FarmSignals(
            true, 
            chunksLoaded, 
            false, 
            false, 
            timedOut));
        if (phase != klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.LOADING_CHUNKS) {
            this.transition(phase);
        } else {
            BlockPos pos = this.chunkWaypoints.get(this.chunkWaypointIndex);
            if (at(player, pos, 4.0)) {
                this.chunkWaypointIndex++;
                this.markProgress();
                this.cancelNavigation();
            } else {
                this.navigateTo(pos, 3);
            }
        }
    }

    private void depositGunpowder(LocalPlayer player, AbstractContainerMenu abstractContainerMenu) {
        int playerContainerSlot = findPlayerContainerSlot(abstractContainerMenu, stack -> stack.is(Items.GUNPOWDER));
        if (playerContainerSlot >= 0 && this.actionReady()) {
            InventoryClicks.quickMoveSlot(playerContainerSlot);
            this.lastActionTick = this.tick;
        } else if (playerContainerSlot < 0) {
            this.closeFeatureContainer(player);
            this.transition(klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.LOOTING);
        }
    }

    private BlockPos resolveStorage(LocalPlayer player, ClientLevel level) {
        var optional = BlockPositionParser.parse(this.storagePosition.getValue());
        if (optional.isPresent()) {
            return (BlockPos) optional.get();
        } else {
            BlockPos pos = this.farmCenter == null ? player.blockPosition() : this.farmCenter;
            boolean var5 = this.unloadTarget.is("Ender Chest");
            BlockPos signedStorage = this.findSignedStorage(level, pos, var5);
            return signedStorage != null ? signedStorage : this.findNearestStorage(level, player, pos, var5);
        }
    }

    static boolean matchesGunpowderLabel(Iterable<String> iterable) {
        for (String var2 : iterable) {
            String var3 = var2 == null ? "" : var2.replaceAll("§.", "").toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
            if (var3.contains("gunpowder") || var3.contains("порох")) {
                return true;
            }
        }
        return false;
    }

    private BlockPos findSignedStorage(ClientLevel level, BlockPos pos, boolean var3) {
        int var4 = Math.min(20, intValue(this.regionRadius));
        int var5 = Math.min(8, intValue(this.regionHeight));
        for (BlockPos pos2 : BlockPos.betweenClosed(pos.offset(-var4, -var5, -var4), pos.offset(var4, var5, var4))) {
            if (level.getBlockEntity(pos2) instanceof SignBlockEntity signBlockEntity) {
                ArrayList<String> list = new ArrayList(8);
                for (int index = 0; index < 4; index++) {
                    list.add(signBlockEntity.getText(SignTextSlot.FRONT).getMessages(false).get(index).getString());
                    list.add(signBlockEntity.getText(SignTextSlot.BACK).getMessages(false).get(index).getString());
                }
                if (matchesGunpowderLabel(list)) {
                    BlockPos pos3 = storageNear(level, pos2, 2, var3);
                    if (pos3 != null) {
                        return pos3;
                    }
                }
            }
        }
        return null;
    }

    private void tickBlockStorageUnload(LocalPlayer player, ClientLevel level) {
        switch(this.unloadStep) {
            case MOVE:
                this.storage = this.resolveStorage(player, level);
                if (this.storage != null) {
                    this.unloadStep = UnloadStep.MOVE;
                    this.markProgress();
                } else if (this.state.ticksInState(this.tick) > 200L) {
                    this.unloadBackoffUntil = this.tick + 1200L;
                    this.transition(klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.LOOTING);
                }
                break;
            case OPEN:
                if (this.storage == null) {
                    this.unloadStep = UnloadStep.FIND;
                    return;
                }
                if (at(player, this.storage, 4.0)) {
                    this.cancelNavigation();
                    this.unloadStep = UnloadStep.OPEN;
                    this.markProgress();
                } else {
                    this.navigateTo(this.storage, 2);
                }
                break;
            case FIND:
                AbstractContainerMenu abstractContainerMenu = this.currentStorageMenu(player);
                if (abstractContainerMenu != null) {
                    this.depositGunpowder(player, abstractContainerMenu);
                    return;
                }
                if (this.storage == null || !at(player, this.storage, 4.0)) {
                    this.unloadStep = UnloadStep.MOVE;
                    return;
                }
                if (this.actionReady()) {
                    this.openStorage(player, this.storage);
                }
        }
    }

    private void markProgress() {
        this.lastProgressTick = this.tick;
    }

    @Override
    protected void onPveDisable() {
        LocalPlayer player = mc.player;
        this.closeFeatureContainer(player);
        this.restoreRotation(player);
        this.endNavigation();
        this.clearTarget();
        this.chunkWaypoints.clear();
        this.patrolWaypoints.clear();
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

    private void clearTarget() {
        this.target = null;
        this.targetAttacked = false;
        this.targetWasSwelling = false;
        this.targetAttacks = 0;
    }

    private void updateTargetStats() {
        if (this.target != null && (!this.target.isAlive() || this.target.isRemoved())) {
            if (this.targetAttacked && !this.targetWasSwelling) {
                this.kills++;
            }
            this.clearTarget();
        }
    }

    private static int countGunpowder(LocalPlayer player) {
        int var1 = 0;
        for (int index = 9; index < 45; index++) {
            ItemStack item = player.inventoryMenu.getSlot(index).getItem();
            if (item.is(Items.GUNPOWDER)) {
                var1 += item.getCount();
            }
        }
        if (player.getOffhandItem().is(Items.GUNPOWDER)) {
            var1 += player.getOffhandItem().getCount();
        }
        return var1;
    }

    private boolean validTarget(Creeper creeper) {
        return creeper != null && 
            creeper.isAlive() && 
            !creeper.isRemoved() && 
            this.farmBounds != null && 
            this.farmBounds.contains(creeper.position());
    }

    private void tickApproach(LocalPlayer player) {
        this.resolveRegion(player);
        if (this.farmBounds != null && this.farmCenter != null) {
            boolean insideRegion = this.farmBounds.contains(player.position());
            boolean timedOut = this.tick - this.lastProgressTick > 1200L;
            klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase phase = nextPhase(klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.APPROACH, new FarmSignals(
                insideRegion, 
                false, 
                false, 
                false, 
                timedOut));
            if (phase == klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.LOADING_CHUNKS) {
                this.transition(phase);
            } else if (timedOut) {
                this.recoverFromStall(player);
            } else {
                this.navigateTo(this.farmCenter, 3);
            }
        } else {
            this.recoverFromStall(player);
        }
    }

    public klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase getPhase() {
        return this.state.state();
    }

    @Override
    protected void onPvePreempted(RevocationReason revocationReason) {
        this.cancelNavigation();
    }

    private void buildWaypoints() {
        this.chunkWaypoints.clear();
        this.patrolWaypoints.clear();
        if (this.farmMin != null && this.farmMax != null && this.farmCenter != null) {
            int var1 = Math.max(16, intValue(this.chunkStep) * 16);
            int y = this.farmCenter.getY();
            for (int index = this.farmMin.getX(); index <= this.farmMax.getX(); index += var1) {
                for (int index2 = this.farmMin.getZ(); index2 <= this.farmMax.getZ(); index2 += var1) {
                    this.chunkWaypoints.add(new BlockPos(index, y, index2));
                    if (this.chunkWaypoints.size() >= 81) {
                        break;
                    }
                }
                if (this.chunkWaypoints.size() >= 81) {
                    break;
                }
            }
            if (this.chunkWaypoints.stream().noneMatch(this.farmCenter::equals)) {
                this.chunkWaypoints.add(this.farmCenter);
            }
            this.patrolWaypoints.add(new BlockPos(this.farmMin.getX(), y, this.farmMin.getZ()));
            this.patrolWaypoints.add(new BlockPos(this.farmMax.getX(), y, this.farmMin.getZ()));
            this.patrolWaypoints.add(new BlockPos(this.farmMax.getX(), y, this.farmMax.getZ()));
            this.patrolWaypoints.add(new BlockPos(this.farmMin.getX(), y, this.farmMax.getZ()));
            this.patrolWaypoints.add(this.farmCenter);
        }
    }

    private void closeFeatureContainer(LocalPlayer player) {
        if (this.openedContainer && player != null && player.containerMenu != player.inventoryMenu) {
            player.closeContainer();
        }
        this.openedContainer = false;
        this.storageOpenRequested = false;
    }

    private boolean shouldUnload(LocalPlayer player) {
        if (this.unloadGunpowder.getValue() && !this.unloadTarget.is("None") && this.tick >= this.unloadBackoffUntil) {
            int var2 = countGunpowder(player);
            int var3 = intValue(this.unloadAtStacks) * 64;
            return var2 >= var3 || var2 > 0 && freeSlots(player) <= 1;
        } else {
            return false;
        }
    }

    private BlockPos farthestPatrolPoint(Vec3 vector) {
        BlockPos pos = null;
        double var3 = Double.NEGATIVE_INFINITY;
        for (BlockPos pos2 : this.patrolWaypoints) {
            double var7 = vector.distanceToSqr(Vec3.atCenterOf(pos2));
            if (var7 > var3) {
                var3 = var7;
                pos = pos2;
            }
        }
        return pos;
    }

    private void tickLooting(LocalPlayer player, ClientLevel level) {
        if (this.shouldUnload(player)) {
            this.transition(klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.UNLOADING);
        } else if (this.tick - this.lastProgressTick > 1200L) {
            this.recoverFromStall(player);
        } else {
            ItemEntity itemEntity = this.nearestGunpowderEntity(level, player);
            if (itemEntity != null) {
                this.clearTarget();
                if (itemEntity.distanceToSqr(player) > 2.25) {
                    this.navigateTo(itemEntity.blockPosition(), 1);
                } else {
                    this.cancelNavigation();
                }
            } else {
                if (!this.validTarget(this.target)) {
                    this.target = this.nearestCreeper(level, player);
                    this.targetAttacked = false;
                    this.targetWasSwelling = false;
                    this.targetAttacks = 0;
                }
                if (this.target != null) {
                    this.lootCreeper(player);
                } else {
                    this.patrol(player);
                }
            }
        }
    }

    private BlockPos findNearestStorage(ClientLevel level, LocalPlayer player, BlockPos pos, boolean var4) {
        int var5 = Math.min(20, intValue(this.regionRadius));
        int var6 = Math.min(8, intValue(this.regionHeight));
        BlockPos pos2 = null;
        double var8 = Double.POSITIVE_INFINITY;
        for (BlockPos pos3 : BlockPos.betweenClosed(pos.offset(-var5, -var6, -var5), pos.offset(var5, var6, var5))) {
            if (isStorage(level.getBlockState(pos3), var4)) {
                double var12 = player.position().distanceToSqr(Vec3.atCenterOf(pos3));
                if (var12 < var8) {
                    var8 = var12;
                    pos2 = pos3.immutable();
                }
            }
        }
        return pos2;
    }

    private void patrol(LocalPlayer player) {
        if (this.patrolWaypoints.isEmpty()) {
            this.buildWaypoints();
        }
        if (this.patrolWaypoints.isEmpty()) {
            this.recoverFromStall(player);
        } else {
            this.patrolWaypointIndex = this.patrolWaypointIndex % this.patrolWaypoints.size();
            BlockPos pos = this.patrolWaypoints.get(this.patrolWaypointIndex);
            if (at(player, pos, 4.0)) {
                this.patrolWaypointIndex = (this.patrolWaypointIndex + 1) % this.patrolWaypoints.size();
                this.markProgress();
                this.cancelNavigation();
            } else {
                this.navigateTo(pos, 3);
            }
        }
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        LocalPlayer player = event.getClient().player;
        ClientLevel level = event.getClient().level;
        if (player != null && level != null && event.getClient().gameMode != null && player.isAlive()) {
            this.tick++;
            this.updateInventoryStats(player);
            this.updateTargetStats();
            switch((klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase) this.state.state()) {
                case UNLOADING:
                    this.tickApproach(player);
                    break;
                case LOADING_CHUNKS:
                    this.tickLoadingChunks(player);
                    break;
                case APPROACH:
                    this.tickLooting(player, level);
                    break;
                case LOOTING:
                    this.tickUnloading(player, level);
            }
        }
    }

    private AbstractContainerMenu currentStorageMenu(LocalPlayer player) {
        if ((this.storageOpenRequested || this.openedContainer) && InventoryClicks.isContainerScreenOpen()) {
            AbstractContainerMenu openMenu = InventoryClicks.getOpenMenu();
            if (openMenu != null && openMenu != player.inventoryMenu) {
                this.openedContainer = true;
                return openMenu;
            } else {
                return null;
            }
        } else {
            return null;
        }
    }

    public CreeperFarmModule() {
        super("CreeperFarm", "Loads a creeper farm, collects drops and unloads gunpowder", -1, AutomationPriority.BOT, AutomationResource.MOVEMENT, AutomationResource.ROTATION, AutomationResource.INVENTORY, AutomationResource.SCREEN, AutomationResource.CHAT, AutomationResource.NAVIGATION, AutomationResource.COMBAT);
        this.unloadTarget = this.register(new ModeSetting("Unload Target", "Chest", "Clan", "Ender Chest", "Chest", "None"));
        this.farmPosition = this.register(new StringSetting("Farm Position", "auto"));
        this.regionMin = this.register(new StringSetting("Region Min", "auto"));
        this.regionMax = this.register(new StringSetting("Region Max", "auto"));
        this.storagePosition = this.register(new StringSetting("Storage Position", "auto"));
        this.clanUnloadCommand = this.register(new StringSetting("Clan Unload Command", ""));
        this.regionRadius = this.register(new NumberSetting("Region Radius", 32.0, 8.0, 128.0, 4.0, " blocks"));
        this.regionHeight = this.register(new NumberSetting("Region Height", 16.0, 4.0, 64.0, 2.0, " blocks"));
        this.chunkStep = this.register(new NumberSetting("Chunk Step", 1.0, 1.0, 4.0, 1.0, " chunks"));
        this.chunkLoadTimeout = this.register(new NumberSetting("Chunk Load Timeout", 60.0, 10.0, 180.0, 5.0, "s"));
        this.unloadAtStacks = this.register(new NumberSetting("Unload At", 16.0, 1.0, 36.0, 1.0, " stacks"));
        this.attackRange = this.register(new NumberSetting("Attack Range", 3.0, 2.0, 4.0, 0.1, " blocks"));
        this.moneyPerGunpowder = this.register(new NumberSetting("Money Per Gunpowder", 0.0, 0.0, 10000.0, 0.1, ""));
        this.state = new StateMachine<>(klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.APPROACH);
        this.navigator = NavigationService.INSTANCE;
        this.chunkWaypoints = new ArrayList<>();
        this.patrolWaypoints = new ArrayList<>();
        this.unloadStep = UnloadStep.FIND;
    }

    public FarmStats getStats() {
        double var1 = this.tick / 72000.0;
        double incomePerHour = var1 <= 0.0 ? 0.0 : this.moneyEarned / var1;
        return new FarmStats(
            this.tick, 
            this.moneyEarned, 
            this.gunpowderCollected, 
            this.kills, 
            incomePerHour, 
            this.state.state(), 
            this.recoveries);
    }

    private boolean beginNavigation() {
        if (!this.navigator.isAvailable()) {
            return false;
        } else {
            try {
                this.navigator.begin(PveManagerModule.INSTANCE.configureNavigation(NavigationPolicy.walking()));
                this.navigationActive = true;
                return true;
            } catch (LinkageError | RuntimeException failure) {
                this.navigationActive = false;
                return false;
            }
        }
    }

    private void tickUnloading(LocalPlayer player, ClientLevel level) {
        int var3 = countGunpowder(player);
        if (var3 <= 0) {
            this.closeFeatureContainer(player);
            this.transition(klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.LOOTING);
        } else if (!this.unloadTarget.is("None") && this.unloadGunpowder.getValue()) {
            if (this.tick - this.lastProgressTick > 800L) {
                this.unloadBackoffUntil = this.tick + 1200L;
                this.recoverFromStall(player);
            } else if (this.unloadTarget.is("Clan")) {
                this.tickClanUnload(player);
            } else {
                this.tickBlockStorageUnload(player, level);
            }
        } else {
            this.unloadBackoffUntil = this.tick + 1200L;
            this.transition(klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase.LOOTING);
        }
    }

    private static boolean at(LocalPlayer player, BlockPos pos, double var2) {
        return pos != null && player.position().distanceToSqr(Vec3.atCenterOf(pos)) <= var2 * var2;
    }

    record FarmSignals(boolean insideRegion, boolean chunksLoaded, boolean shouldUnload, boolean unloadComplete, boolean timedOut) {
    }

    public record FarmStats(long uptimeTicks, double money, int gunpowder, int kills, double incomePerHour, klodovka.klaifmvp.module.impl.pve.CreeperFarmModule.Phase phase, int recoveries) {
    }

    public static enum Phase {

        APPROACH, LOADING_CHUNKS, LOOTING, UNLOADING
    }

    static enum UnloadStep {

        FIND, MOVE, OPEN
    }
}
