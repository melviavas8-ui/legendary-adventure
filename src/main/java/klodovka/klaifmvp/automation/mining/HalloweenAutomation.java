package klodovka.klaifmvp.automation.mining;

import baritone.api.BaritoneAPI;
import baritone.api.IBaritone;
import baritone.api.behavior.IPathingBehavior;
import baritone.api.pathing.path.IPathExecutor;
import baritone.api.utils.Rotation;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import klodovka.klaifmvp.automation.AutomationCoordinator;
import klodovka.klaifmvp.automation.AutomationCoordinator.RevocationReason;
import klodovka.klaifmvp.automation.AutomationOwner;
import klodovka.klaifmvp.automation.AutomationPriority;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.automation.navigation.NavigationPolicy;
import klodovka.klaifmvp.automation.navigation.Navigator;
import klodovka.klaifmvp.chat.ChatMessages;
import klodovka.klaifmvp.inventory.InventoryClicks;
import klodovka.klaifmvp.mixin.LocalPlayerPositionAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

public final class HalloweenAutomation implements AutomationOwner {

    private boolean paused;

    private int lootSlot;

    private int failures;

    private volatile Contents contents;

    private final int stallTicks;

    private BlockPos goal;

    private final Runnable disable;

    private ItemStack lastLoot;

    private boolean opening;

    private long openingSince;

    private long progressTick;

    private boolean descending;

    private long clickTick;

    private boolean relocating;

    private int ceiling;

    private Vec3 legStart;

    private final int distance;

    private long lastDenialTick;

    private final int height;

    private volatile BlockPos lastBreak;

    private int cooldown;

    private final Predicate<MinecartChest> handled;

    private TunnelSafety underground;

    private final boolean smartHeight;

    private long tick;

    private long openEpoch;

    private double bestGoalDistance;

    private ChestMenu ownedMenu;

    private Vec3 lastProgress;

    private BlockPos lastDeniedBlock;

    private boolean started;

    private MinecartChest target;

    private long targetSince;

    private volatile BlockPos deniedBlock;

    private int attempts;

    private final Map<UUID, Long> skipped;

    private volatile long lastBreakNanos;

    private volatile boolean denied;

    private int searchY;

    private final TunnelPlanner route = new TunnelPlanner();

    private final Navigator navigator;

    private final Consumer<MinecartChest> remember;

    private final Predicate<ItemStack> wanted;

    private boolean underground(BlockPos pos) {
        ClientLevel level = Minecraft.getInstance().level;
        return level.hasChunkAt(pos) && 
            this.underground.allows(pos.getY(), level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()));
    }

    public HalloweenAutomation(
        Navigator navigator, 
        int height, 
        int distance, 
        int stallTicks, 
        boolean smartHeight, 
        Predicate<MinecartChest> handled, 
        Consumer<MinecartChest> remember, 
        Predicate<ItemStack> wanted, 
        Runnable disable) {
        this.skipped = new HashMap<>();
        this.lootSlot = -1;
        this.lastLoot = ItemStack.EMPTY;
        this.lastDenialTick = -40L;
        this.contents = new Contents(0L, -1);
        this.navigator = navigator;
        this.height = height;
        this.distance = distance;
        this.stallTicks = stallTicks;
        this.smartHeight = smartHeight;
        this.handled = handled;
        this.remember = remember;
        this.wanted = wanted;
        this.disable = disable;
    }

    // $VF: Removed empty exception range
    public void stop() {
        try {
            if (this.started) {
                this.haltNavigation();
                this.navigator.end();
                LocalPlayer player = Minecraft.getInstance().player;
                if (player != null && player.containerMenu == this.ownedMenu) {
                    player.closeContainer();
                }
            }
        } finally {
            this.started = false;
            this.ownedMenu = null;
            this.target = null;
            AutomationCoordinator.INSTANCE.release(this);
        }
    }

    private BlockPos unsafe(IPathExecutor iPathExecutor) {
        if (iPathExecutor == null) {
            return null;
        } else {
            BlockPos pos = Minecraft.getInstance().player.blockPosition();
            var optional = TunnelSafety.firstUnsafe(iPathExecutor.getPath()
                .positions(), iPathExecutor.getPosition(), pos2 -> (this.descending || 
                this.underground(pos2)) && 
                this.route.allows(pos, pos2, this.tick));
            return optional.isPresent() ? (BlockPos) optional.get() : null;
        }
    }

    private void stopWithMessage(String var1) {
        ChatMessages.error("KeyFinder: " + var1);
        this.disable.run();
    }

    public void deny() {
        this.deniedBlock = System.nanoTime() - this.lastBreakNanos < 3000000000L ? this.lastBreak : null;
        this.denied = true;
    }

    private void relocateAfterDenial() {
        Minecraft client = Minecraft.getInstance();
        BlockPos pos = this.deniedBlock;
        this.deniedBlock = null;
        if (pos == null) {
            pos = client.hitResult instanceof BlockHitResult blockHitResult ? blockHitResult.getBlockPos() : (this.goal != null ? this.goal : client.player.blockPosition());
        }
        this.route.avoid(pos, this.tick);
        this.finish(false);
        this.relocating = true;
        if (++this.failures >= 12) {
            this.stopWithMessage("Не удалось обойти защищённую область: измените начальную точку");
        } else {
            ChatMessages.info("KeyFinder: запрет региона — меняю направление");
        }
    }

    private void scan() {
        Minecraft client = Minecraft.getInstance();
        this.skipped.entrySet().removeIf(entry -> entry.getValue() <= this.tick);
        MinecartChest target = null;
        double var3 = Double.MAX_VALUE;
        HashMap<Integer, Integer> map = new HashMap();
        for (Entity entity : client.level.entitiesForRendering()) {
            if (entity instanceof MinecartChest minecartChest && 
                minecartChest.isAlive() && 
                !this.handled.test(minecartChest) && 
                !this.skipped.containsKey(minecartChest.getUUID()) && 
                client.level.getWorldBorder()
                .isWithinBounds(minecartChest.blockPosition()) && 
                this.underground(minecartChest.blockPosition())) {
                double var9 = client.player.distanceToSqr(minecartChest);
                if (!(var9 > 36864.0)) {
                    map.merge(Math.floorDiv(minecartChest.getBlockY(), 8) * 8 + 4, 1, Integer::sum);
                    if (var9 < var3) {
                        target = minecartChest;
                        var3 = var9;
                    }
                }
            }
        }
        if (this.smartHeight && !map.isEmpty()) {
            this.searchY = (Integer) map.entrySet()
                .stream()
                .max(Comparator.<Entry<Integer, Integer>>comparingInt(Entry::getValue)
                .thenComparingInt(entry2 -> -Math.abs((Integer) entry2.getKey() - this.height)))
                .orElseThrow()
                .getKey();
        }
        this.searchY = Math.clamp((long) this.searchY, client.level.getMinY() + 8, Math.min(this.ceiling, client.level.getMinY() + client.level.getHeight() - 8));
        if (target != null) {
            this.target = target;
            this.targetSince = this.tick;
            this.opening = false;
            this.attempts = 0;
            this.path(this.target.blockPosition());
        }
    }

    public static boolean isAccessDenied(String var0) {
        String var1 = var0.toLowerCase(Locale.ROOT).replace('’', '\'');
        if (!var1.contains("нет прав") && 
            !var1.contains("нет доступа") && 
            !var1.contains("no permission") && 
            !var1.contains("access denied") && 
            !var1.contains("cannot build") && 
            !var1.contains("cannot break")) {
            boolean var2 = var1.contains("нельзя") || 
                var1.contains("запрещ") || 
                var1.contains("не можете") || 
                var1.contains("не можешь") || 
                var1.contains("not allowed") || 
                var1.contains("protected") || 
                var1.contains("защищ") || 
                var1.contains("can't") || 
                var1.contains("cannot") || 
                var1.contains("can not") || 
                var1.contains("don't have permission");
            boolean var3 = var1.contains("ломать") || 
                var1.contains("разруш") || 
                var1.contains("строить") || 
                var1.contains("откры") || 
                var1.contains("взаимод") || 
                var1.contains("использ") || 
                var1.contains("регион") || 
                var1.contains("приват") || 
                var1.contains("территор") || 
                var1.contains("region") || 
                var1.contains("area") || 
                var1.contains("break") || 
                var1.contains("interact");
            return var2 && var3;
        } else {
            return true;
        }
    }

    private boolean rejectUnsafePath() {
        IBaritone primaryBaritone = BaritoneAPI.getProvider().getPrimaryBaritone();
        IPathingBehavior pathingBehavior = primaryBaritone.getPathingBehavior();
        BlockPos pos = this.unsafe(pathingBehavior.getCurrent());
        if (pos == null) {
            pos = this.unsafe(pathingBehavior.getNext());
        }
        if (pos == null) {
            return false;
        } else {
            this.route.avoid(pos, this.tick);
            if (this.goal != null) {
                this.route.avoid(this.goal, this.tick);
            }
            this.finish(false);
            if (++this.failures >= 12) {
                this.stopWithMessage("Не найден доступный маршрут в обход ограничений: измените начальную точку");
            }
            return true;
        }
    }

    private void haltNavigation() {
        this.navigator.cancel();
        IBaritone primaryBaritone = BaritoneAPI.getProvider().getPrimaryBaritone();
        primaryBaritone.getPathingBehavior().forceCancel();
        primaryBaritone.getInputOverrideHandler().clearAllKeys();
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            player.input.keyPresses = Input.EMPTY;
        }
    }

    public void start() {
        if (!this.navigator.isAvailable()) {
            throw new IllegalStateException("Baritone недоступен");
        } else if (!AutomationCoordinator.INSTANCE.acquire(this, AutomationPriority.BOT, EnumSet.of(
            AutomationResource.MOVEMENT, 
            AutomationResource.ROTATION, 
            AutomationResource.NAVIGATION, 
            AutomationResource.INVENTORY, 
            AutomationResource.SCREEN))) {
            throw new IllegalStateException("Движение или инвентарь занят другим ПВЕ-модулем");
        } else {
            try {
                Minecraft client = Minecraft.getInstance();
                this.searchY = Math.clamp((long) this.height, client.level.getMinY() + 8, client.level.getMinY() + client.level.getHeight() - 8);
                this.ceiling = Math.max(client.player.getBlockY(), this.searchY + 4);
                this.underground = new TunnelSafety(this.ceiling);
                this.lastProgress = this.legStart = client.player.position();
                this.descending = !this.underground(client.player.blockPosition());
                this.beginNavigation(!this.descending);
                this.started = true;
                if (this.descending) {
                    ChatMessages.info("KeyFinder: спускаюсь под землю через Baritone");
                }
            } catch (Error | RuntimeException failure) {
                this.navigator.end();
                this.started = false;
                AutomationCoordinator.INSTANCE.release(this);
                throw failure;
            }
        }
    }

    private boolean passable(BlockPos pos) {
        Minecraft client = Minecraft.getInstance();
        if (pos.getY() > this.ceiling) {
            return false;
        } else if (!client.level.hasChunkAt(pos)) {
            return true;
        } else if (!this.underground(pos)) {
            return false;
        } else {
            for (int index = 0; index < 2; index++) {
                BlockState blockState = client.level.getBlockState(pos.above(index));
                if (blockState.is(Blocks.BARRIER) || 
                    blockState.is(Blocks.BEDROCK) || 
                    blockState.liquid() || 
                    blockState.getDeklaifmvpSpeed(client.level, pos.above(index)) < 0.0F) {
                    return false;
                }
            }
            return true;
        }
    }

    private void finish(boolean var1) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (this.target != null) {
            if (var1) {
                this.remember.accept(this.target);
            } else {
                this.skipped.put(this.target.getUUID(), this.tick + 6000L);
            }
        }
        if (player != null && player.containerMenu == this.ownedMenu) {
            player.closeContainer();
        }
        this.ownedMenu = null;
        this.target = null;
        this.goal = null;
        this.opening = false;
        this.lootSlot = -1;
        this.haltNavigation();
        this.cooldown = 10;
        this.progressTick = this.tick;
    }

    private void beginNavigation(boolean strictBreakWhitelist) {
        this.navigator.begin(new NavigationPolicy(true, false, true, false, 0, false, false, true, strictBreakWhitelist, false));
    }

    @Override
    public void onAutomationRevoked(RevocationReason revocationReason) {
        Minecraft client = Minecraft.getInstance();
        if (client.isSameThread()) {
            this.disable.run();
        } else {
            client.execute(this.disable);
        }
    }

    public void onBlockAction(ServerboundPlayerActionPacket serverboundPlayerActionPacket) {
        if (serverboundPlayerActionPacket.getAction() == Action.START_DEKLAIFMVP_BLOCK || 
            serverboundPlayerActionPacket.getAction() == Action.STOP_DEKLAIFMVP_BLOCK) {
            this.lastBreak = serverboundPlayerActionPacket.getPos().immutable();
            this.lastBreakNanos = System.nanoTime();
        }
    }

    private void loot() {
        Contents contents = this.contents;
        if (contents.sequence > this.openEpoch && contents.id == this.ownedMenu.containerId) {
            if (this.tick - this.clickTick >= 3L) {
                if (this.lootSlot >= 0 && 
                    ItemStack.isSameItemSameComponents(this.lastLoot, this.ownedMenu.getSlot(this.lootSlot)
                    .getItem()) && 
                    this.lastLoot.getCount() == this.ownedMenu.getSlot(this.lootSlot)
                    .getItem()
                    .getCount()) {
                    if (this.tick - this.clickTick > 60L) {
                        this.stopWithMessage("Нет места в инвентаре или сервер отклонил перенос");
                    }
                } else {
                    for (int lootSlot = 0; lootSlot < this.ownedMenu.getRowCount() * 9; lootSlot++) {
                        if (this.wanted.test(this.ownedMenu.getSlot(lootSlot).getItem())) {
                            this.lootSlot = lootSlot;
                            this.lastLoot = this.ownedMenu.getSlot(lootSlot).getItem().copy();
                            this.clickTick = this.tick;
                            InventoryClicks.quickMoveSlot(lootSlot);
                            return;
                        }
                    }
                    this.finish(true);
                }
            }
        } else {
            if (this.tick - this.clickTick > 100L) {
                this.fail();
            }
        }
    }

    private void descend() {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (this.underground(player.blockPosition())) {
            this.haltNavigation();
            this.goal = null;
            this.descending = false;
            this.beginNavigation(true);
            this.failures = 0;
            this.progressTick = this.tick;
            ChatMessages.info("KeyFinder: спуск завершён, начинаю подземный поиск");
        } else {
            if (this.goal == null) {
                int height = client.level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, player.getBlockX(), player.getBlockZ());
                int var4 = this.underground.descentY(this.searchY, height, client.level.getMinY() + 8);
                if (!this.underground.allows(var4, height)) {
                    this.stopWithMessage("Недостаточно глубины для подземного поиска в этом месте");
                    return;
                }
                this.path(new BlockPos(player.getBlockX(), var4, player.getBlockZ()));
            }
            double bestGoalDistance = player.position().distanceToSqr(Vec3.atCenterOf(this.goal));
            if (bestGoalDistance + 0.64 < this.bestGoalDistance) {
                this.bestGoalDistance = bestGoalDistance;
                this.progressTick = this.tick;
            }
            if (this.tick - this.progressTick >= this.stallTicks) {
                this.stopWithMessage("Не удалось спуститься: путь недоступен или блоки нельзя сломать. Смените начальную точку");
            }
        }
    }

    private void open() {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (!this.opening) {
            this.navigator.cancel();
            this.opening = true;
            this.openingSince = this.tick;
            this.attempts = 0;
            this.openEpoch = this.contents.sequence;
            this.clickTick = -20L;
        }
        if (this.tick - this.openingSince > 160L) {
            this.fail();
        } else if (player.containerMenu instanceof ChestMenu ownedMenu && this.attempts > 0) {
            this.ownedMenu = ownedMenu;
            this.clickTick = this.tick;
            this.lootSlot = -1;
        } else {
            Vec3 vector = this.target.getBoundingBox().getCenter().subtract(player.getEyePosition());
            float var13 = (float) Math.toDegrees(Math.atan2(-vector.x, vector.z));
            float var5 = (float) (-Math.toDegrees(Math.atan2(vector.y, Math.hypot(vector.x, vector.z))));
            BaritoneAPI.getProvider().getPrimaryBaritone().getLookBehavior().updateTarget(new Rotation(var13, var5), true);
            this.progressTick = this.tick;
            if (this.tick - this.clickTick >= 20L) {
                if (this.attempts >= 3) {
                    this.fail();
                } else {
                    LocalPlayerPositionAccessor localPlayerPositionAccessor = (LocalPlayerPositionAccessor) player;
                    Vec3 eyePosition = player.getEyePosition();
                    Vec3 vector2 = eyePosition.add(Vec3.directionFromRotation(localPlayerPositionAccessor.daamky$getLastSentPitch(), localPlayerPositionAccessor.daamky$getLastSentYaw())
                        .scale(Math.min(3.0, player.entityInteractionRange() - 0.1)));
                    var optional = this.target.getBoundingBox().clip(eyePosition, vector2);
                    if (!optional.isEmpty()) {
                        BlockHitResult blockHitResult = client.level.clip(new ClipContext(
                            eyePosition, 
                            (Vec3) optional.get(), 
                            Block.OUTLINE, 
                            Fluid.NONE, 
                            player));
                        if (blockHitResult.getType() == Type.MISS) {
                            this.attempts++;
                            this.clickTick = this.tick;
                            InteractionResult interactionResult = client.gameMode.interact(player, this.target, new EntityHitResult(this.target, (Vec3) optional.get()), InteractionHand.MAIN_HAND);
                            if (interactionResult.consumesAction()) {
                                player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                            }
                        }
                    }
                }
            }
        }
    }

    private void fail() {
        Minecraft client = Minecraft.getInstance();
        BlockPos pos = client.hitResult instanceof BlockHitResult blockHitResult ? blockHitResult.getBlockPos() : client.player.blockPosition()
            .offset((int) Math.round(client.player.getLookAngle().x * 8.0), 0, (int) Math.round(client.player.getLookAngle().z * 8.0));
        this.route.avoid(pos, this.tick);
        if (this.goal != null) {
            this.route.avoid(this.goal, this.tick);
        }
        this.finish(false);
        if (++this.failures >= 12) {
            this.stopWithMessage("Не удалось выйти из недоступной области: измените начальную точку");
        }
    }

    public void tick() {
        if (this.started) {
            Minecraft client = Minecraft.getInstance();
            LocalPlayer player = client.player;
            this.tick++;
            if (player != null && client.level != null && client.gameMode != null && player.isAlive()) {
                if (this.denied) {
                    this.denied = false;
                    if (this.tick - this.lastDenialTick >= 40L || !Objects.equals(this.lastDeniedBlock, this.deniedBlock)) {
                        this.lastDeniedBlock = this.deniedBlock;
                        this.lastDenialTick = this.tick;
                        this.relocateAfterDenial();
                        return;
                    }
                    this.deniedBlock = null;
                }
                if (!this.descending && !this.underground(player.blockPosition())) {
                    this.finish(false);
                    this.descending = true;
                    this.beginNavigation(false);
                    ChatMessages.info("KeyFinder: возвращаюсь под землю через Baritone");
                }
                if (!this.rejectUnsafePath()) {
                    if (this.ownedMenu != null && player.containerMenu != this.ownedMenu) {
                        this.finish(false);
                    } else if (client.gui.screen() == null || 
                        this.ownedMenu != null || 
                        this.opening && 
                        player.containerMenu instanceof ChestMenu) {
                        if (this.paused) {
                            this.paused = false;
                            this.progressTick = this.tick;
                        }
                        if (this.cooldown > 0) {
                            this.cooldown--;
                        } else if (this.relocating) {
                            if (this.goal == null) {
                                WorldBorder worldBorder = client.level.getWorldBorder();
                                var optional = this.route.next(
                                    player.blockPosition(), 
                                    player.getBlockY(), 
                                    32, 
                                    worldBorder.getMinX(), 
                                    worldBorder.getMaxX(), 
                                    worldBorder.getMinZ(), 
                                    worldBorder.getMaxZ(), 
                                    this.tick, 
                                    this.descending ? pos -> true : this::passable);
                                if (optional.isEmpty()) {
                                    this.stopWithMessage("Нет доступного направления для обхода региона");
                                    return;
                                }
                                this.path((BlockPos) optional.get());
                            }
                            if (player.blockPosition().distSqr(this.goal) < 9.0) {
                                this.haltNavigation();
                                this.goal = null;
                                this.relocating = false;
                            } else if (player.position().distanceToSqr(this.lastProgress) > 1.0) {
                                this.lastProgress = player.position();
                                this.progressTick = this.tick;
                            } else if (this.tick - this.progressTick >= this.stallTicks) {
                                this.relocateAfterDenial();
                            }
                        } else if (this.descending) {
                            this.descend();
                        } else if (this.ownedMenu != null) {
                            this.loot();
                        } else if (this.target == null || 
                            this.target.isAlive() && 
                            client.level.getEntity(this.target.getId()) == this.target && 
                            client.level.getWorldBorder()
                            .isWithinBounds(this.target.blockPosition()) && 
                            this.underground(this.target.blockPosition())) {
                            if (this.tick % 10L == 1L && this.target == null) {
                                this.scan();
                            }
                            if (this.target != null) {
                                if (this.tick - this.targetSince > 2400L) {
                                    this.fail();
                                    return;
                                }
                                double var3 = Math.min(3.0, player.entityInteractionRange() - 0.15);
                                Vec3 center = this.target.getBoundingBox().getCenter();
                                if (player.getEyePosition().distanceToSqr(center) <= var3 * var3 && player.hasLineOfSight(this.target)) {
                                    this.open();
                                    return;
                                }
                                if (this.opening) {
                                    this.opening = false;
                                    this.goal = null;
                                }
                                BlockPos pos2 = this.target.blockPosition();
                                if (this.goal == null || this.goal.distSqr(pos2) > 4.0) {
                                    this.path(pos2);
                                }
                            } else if (this.goal == null || player.blockPosition().distSqr(this.goal) < 9.0) {
                                WorldBorder worldBorder2 = client.level.getWorldBorder();
                                var optional2 = this.route.next(
                                    player.blockPosition(), 
                                    this.searchY, 
                                    this.failures > 0 ? Math.min(this.distance, 32) : this.distance, 
                                    worldBorder2.getMinX(), 
                                    worldBorder2.getMaxX(), 
                                    worldBorder2.getMinZ(), 
                                    worldBorder2.getMaxZ(), 
                                    this.tick, 
                                    this::passable);
                                if (optional2.isEmpty()) {
                                    this.stopWithMessage("Нет безопасного подземного направления внутри границы мира");
                                    return;
                                }
                                this.path((BlockPos) optional2.get());
                            }
                            double bestGoalDistance = this.goal == null ? Double.MAX_VALUE : player.position()
                                .distanceToSqr(Vec3.atCenterOf(this.goal));
                            if (bestGoalDistance + 0.64 < this.bestGoalDistance) {
                                this.bestGoalDistance = bestGoalDistance;
                                this.lastProgress = player.position();
                                this.progressTick = this.tick;
                                if (player.position().distanceToSqr(this.legStart) > 16.0) {
                                    this.failures = 0;
                                }
                            }
                            if (this.tick - this.progressTick >= this.stallTicks) {
                                this.fail();
                            } else {
                                if (this.goal != null && 
                                    this.tick - this.progressTick >= 40L && 
                                    !this.navigator.isPathing() && 
                                    !BaritoneAPI.getProvider()
                                    .getPrimaryBaritone()
                                    .getPathingBehavior()
                                    .getInProgress()
                                    .isPresent()) {
                                    this.fail();
                                }
                            }
                        } else {
                            this.finish(false);
                        }
                    } else {
                        if (!this.paused) {
                            this.navigator.cancel();
                            this.goal = null;
                            this.paused = true;
                        }
                        this.progressTick = this.tick;
                    }
                }
            } else {
                this.disable.run();
            }
        }
    }

    private void path(BlockPos pos) {
        this.navigator.cancel();
        this.goal = pos.immutable();
        this.lastProgress = this.legStart = Minecraft.getInstance().player.position();
        this.progressTick = this.tick;
        this.bestGoalDistance = this.lastProgress.distanceToSqr(Vec3.atCenterOf(this.goal));
        this.navigator.pathTo(this.goal, this.target == null ? 2 : 0);
    }

    public void onContents(ClientboundContainerSetContentPacket clientboundContainerSetContentPacket) {
        this.contents = new Contents(this.contents.sequence + 1L, clientboundContainerSetContentPacket.containerId());
    }

    record Contents(long sequence, int id) {
    }
}
