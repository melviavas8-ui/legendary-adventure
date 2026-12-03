package klodovka.klaifmvp.module.impl.combat;

import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.combat.BlockReservations;
import klodovka.klaifmvp.combat.CrystalActionPlanner;
import klodovka.klaifmvp.combat.DamageLimits;
import klodovka.klaifmvp.combat.ExplosionActionState;
import klodovka.klaifmvp.combat.ExplosionActionState.Action;
import klodovka.klaifmvp.combat.ExplosionDamage;
import klodovka.klaifmvp.combat.ExplosionPriority;
import klodovka.klaifmvp.combat.MovementPredictor;
import klodovka.klaifmvp.combat.PlacementRotations;
import klodovka.klaifmvp.combat.PlacementRotations.MatrixPlacement;
import klodovka.klaifmvp.event.ModuleStateChangedEvent;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.friend.FriendManager;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.MultiSelectSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class AnchorAuraModule extends Module implements MinecraftAccess {

    public final NumberSetting targetRange = this.register(new NumberSetting("Радиус цели", 8.0, 4.0, 12.0, 0.5, " м"));

    public final BooleanSetting forceDetonate;

    public final BooleanSetting throughWalls;

    private Player target;

    public final NumberSetting predictTicks;

    private final Map<Player, AABB> predictions;

    public final NumberSetting placeDelay;

    private BlockPos position;

    private int lastAction;

    private ExplosionActionState sequence;

    public final NumberSetting breakRange;

    private int predictionTick;

    private Object localPlayer;

    public final NumberSetting placeRange = this.register(new NumberSetting("Дальность установки", 4.5, 3.0, 6.0, 0.1, " м"));

    public final ModeSetting sort;

    private Object level;

    public final NumberSetting tickDelay;

    public final NumberSetting maxSelfDamage;

    public final BooleanSetting renderESP;

    private final Map<BlockPos, Integer> rejected;

    public final NumberSetting minDamage;

    public final MultiSelectSetting safety;

    boolean prefersWaterCombat() {
        return this.valid(this.target) && 
            this.sequence != null ? this.target.isInWater() : mc.level.players()
            .stream()
            .filter(this::valid)
            .min(Comparator.comparingDouble(mc.player::distanceToSqr))
            .map(Entity::isInWater)
            .orElse(false);
    }

    void confirm(BlockPos pos, BlockState blockState) {
        if (this.sequence != null && pos.equals(this.position)) {
            this.sequence.confirm(blockState.is(Blocks.RESPAWN_ANCHOR), charges(blockState));
        }
    }

    void rejectCurrent() {
        if (this.position != null && mc.player != null) {
            this.rejected.put(this.position, mc.player.tickCount + 10);
        }
        this.sequence = null;
        this.position = null;
    }

    private boolean safe(BlockPos pos, Player player, float var3, float var4, boolean var5) {
        if (this.explodesHere(pos) && (var5 || !(var4 < this.minDamage.getValue()))) {
            float var6 = damage(pos, mc.player, mc.player.getBoundingBox());
            if (!(var6 > this.maxSelfDamage.getValue()) && 
                DamageLimits.survives(var6, var3, mc.player.getHealth(), mc.player.getAbsorptionAmount())) {
                AutoTotemModule enabled = ModuleManager.INSTANCE.getEnabled(AutoTotemModule.class);
                if (var6 > 0.0F && enabled != null && enabled.hasPendingTotemSwap()) {
                    return false;
                } else {
                    if (this.safety.isSelected("Друзей")) {
                        for (Player player2 : mc.level.players()) {
                            if (player2 != mc.player && 
                                FriendManager.INSTANCE.isFriend(player2.getGameProfile()
                                .name()) && 
                                damage(pos, player2, player2.getBoundingBox()) > 0.5F) {
                                return false;
                            }
                        }
                    }
                    return !this.safety.isSelected("Ресурсы") || 
                        !CrystalActionPlanner.wouldHitResources(Vec3.atCenterOf(pos), mc.level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(12.0), itemEntity -> itemEntity.isAlive() && 
                        CrystalAuraModule.isProtectedItem(itemEntity.getItem())));
                }
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private boolean valid(Player player) {
        return player != null && 
            player != mc.player && 
            player.isAlive() && 
            !player.isSpectator() && 
            !player.getAbilities().invulnerable && 
            !AntiBotModule.isBot(player) && 
            !FriendManager.INSTANCE.isFriend(player.getGameProfile()
            .name()) && 
            mc.player.distanceToSqr(player) <= this.targetRange.getValue() * this.targetRange.getValue();
    }

    boolean keepsAim() {
        return this.sequence != null && this.hasRequiredItems() && this.valid(this.target) && this.sequence.keepsAim(mc.player.tickCount);
    }

    static int charges(BlockState blockState) {
        return blockState.is(Blocks.RESPAWN_ANCHOR) ? blockState.getValue(RespawnAnchorBlock.CHARGE) : 0;
    }

    void reset() {
        this.position = null;
        this.target = null;
        this.sequence = null;
        this.level = mc.level;
        this.localPlayer = mc.player;
        this.lastAction = -100;
        this.rejected.clear();
        this.predictions.clear();
        this.predictionTick = -100;
    }

    boolean matrixMode() {
        return false;
    }

    int detonationSlot() {
        if (mc.player.getOffhandItem().is(Items.GLOWSTONE)) {
            return -1;
        } else {
            for (int index = 0; index < 9; index++) {
                if (mc.player.getInventory().getItem(index).is(Items.GLOWSTONE)) {
                    return index;
                }
            }
            return -1;
        }
    }

    void sent(Plan plan) {
        if (this.sequence != null && plan.pos().equals(this.position)) {
            this.sequence.sent(mc.player.tickCount);
            this.lastAction = mc.player.tickCount;
        }
    }

    private boolean canContinueSequence() {
        if (this.position != null && this.sequence != null) {
            boolean var1 = this.sequence.action() == Action.EXPLODE;
            if (ExplosionDamage.distanceSquaredToBlock(mc.player.getEyePosition(), this.position) > this.range(var1) * this.range(var1)) {
                return false;
            } else {
                return switch(this.sequence.action()) {
                    case PLACE ->
                        slot(Items.RESPAWN_ANCHOR) >= 0 && slot(Items.GLOWSTONE) >= 0 && this.detonationSlot() >= 0;
                    case CHARGE ->
                        slot(Items.GLOWSTONE) >= 0 && this.detonationSlot() >= 0;
                    case EXPLODE ->
                        this.detonationSlot() >= 0;
                    case DONE ->
                        false;
                };
            }
        } else {
            return false;
        }
    }

    static float damage(BlockPos pos, LivingEntity entity, AABB bounds) {
        Vec3 vector = Vec3.atCenterOf(pos);
        return ExplosionDamage.calculateDamage(
            vector, 
            entity, 
            bounds, 
            ExplosionDamage.computeExposure(vector, bounds, null, List.of(pos)), 
            10.0);
    }

    @Override
    public void onEnable() {
        ExplosionPriority.setAnchorFallbackOnly(false);
        this.reset();
        this.executor().activateCombatExecutor();
    }

    static boolean hasAnchorSupplies(Container container) {
        boolean var1 = false;
        boolean var2 = false;
        for (int index = 0; index < Math.min(9, container.getContainerSize()); index++) {
            ItemStack item = container.getItem(index);
            if (!item.isEmpty()) {
                var1 |= item.is(Items.RESPAWN_ANCHOR);
                var2 |= item.is(Items.GLOWSTONE);
            }
        }
        return var1 && var2;
    }

    boolean explodesHere(BlockPos pos) {
        return !mc.level.environmentAttributes().getValue(EnvironmentAttributes.RESPAWN_ANCHOR_WORKS, pos);
    }

    boolean safe(BlockPos pos, Player player, float var3) {
        return this.safe(pos, player, var3, damage(pos, player, this.predicted(player)));
    }

    double range(boolean var1) {
        return Math.min((var1 ? this.breakRange : this.placeRange).getValue(), mc.player.blockInteractionRange()) - 0.05;
    }

    boolean allowThroughWalls() {
        return this.matrixMode() && this.throughWalls.getValue();
    }

    static boolean canReplaceWithAnchor(BlockState blockState) {
        return blockState.is(Blocks.WATER) || blockState.canBeReplaced() && blockState.getFluidState().isEmpty();
    }

    boolean safeCurrent(float var1) {
        return this.position != null && this.valid(this.target) && this.safe(this.position, this.target, var1);
    }

    private boolean safe(BlockPos pos, Player player, float var3, float var4) {
        return this.safe(pos, player, var3, var4, false);
    }

    @Subscribe
    public void onFeatureToggle(ModuleStateChangedEvent event) {
        if (event.getFeature() instanceof CrystalAuraModule crystalAuraModule && event.isDisabled()) {
            crystalAuraModule.activateCombatExecutor();
        }
    }

    public Player getCurrentTarget() {
        return this.isEnabled() && 
            mc.player != null && 
            mc.level != null && 
            this.level == mc.level && 
            this.localPlayer == mc.player && 
            this.sequence != null && 
            this.sequence.action() != Action.DONE && 
            this.hasRequiredItems() && 
            this.valid(this.target) && 
            !this.target.isRemoved() && 
            this.target.level() == mc.level ? this.target : null;
    }

    private AABB predicted(Player player) {
        if (this.predictionTick != mc.player.tickCount) {
            this.predictions.clear();
            this.predictionTick = mc.player.tickCount;
        }
        return this.predictions.computeIfAbsent(player, this::predict);
    }

    boolean hasRequiredItems() {
        return mc.player != null && hasAnchorSupplies(mc.player.getInventory()) && this.detonationSlot() >= 0;
    }

    void alignmentFailed() {
        if (this.sequence != null && mc.player != null && this.sequence.alignmentTimedOut(mc.player.tickCount)) {
            this.rejectCurrent();
        }
    }

    Plan plan(float var1) {
        if (this.level != mc.level || this.localPlayer != mc.player) {
            this.reset();
        }
        if (mc.player == null || mc.level == null) {
            return null;
        } else if (!this.hasRequiredItems()) {
            this.reset();
            return null;
        } else {
            int alignmentTick = mc.player.tickCount;
            this.rejected.values().removeIf(var1x -> alignmentTick >= var1x);
            if (this.sequence != null && 
                (this.sequence.timedOut(alignmentTick) || 
                this.sequence.action() == Action.DONE || 
                !this.valid(this.target) || 
                !this.sequence.waiting() && 
                !this.safe(this.position, this.target, var1))) {
                boolean var3 = this.sequence.rejected() || this.sequence.action() != Action.DONE;
                if (var3) {
                    this.rejected.put(this.position, alignmentTick + 10);
                }
                this.sequence = null;
                this.position = null;
            }
            if (this.sequence == null) {
                if (mc.player.isShiftKeyDown() || this.detonationSlot() < 0) {
                    return null;
                }
                WebTrapModule enabled = ModuleManager.INSTANCE.getEnabled(WebTrapModule.class);
                Player player = enabled == null ? null : enabled.combatTarget();
                for (Player target : mc.level.players()
                    .stream()
                    .filter(this::valid)
                    .sorted(Comparator.<AbstractClientPlayer>comparingInt(player2 -> player2 == player ? 0 : 1)
                    .thenComparingDouble(mc.player::distanceToSqr))
                    .limit(3L)
                    .toList()) {
                    BlockPos position = null;
                    double var9 = -Double.MAX_VALUE;
                    BlockPos pos = target.blockPosition();
                    boolean inWater = target.isInWater();
                    for (BlockPos pos2 : BlockPos.betweenClosed(pos.offset(-2, inWater ? -1 : 0, -2), pos.offset(2, inWater ? 2 : 1, 2))) {
                        BlockPos pos3 = pos2.immutable();
                        if (!this.rejected.containsKey(pos3) && 
                            !mc.level.isOutsideBuildHeight(pos3) && 
                            mc.level.getWorldBorder()
                            .isWithinBounds(pos3) && 
                            this.explodesHere(pos3)) {
                            BlockState blockState = mc.level.getBlockState(pos3);
                            boolean var17 = blockState.is(Blocks.RESPAWN_ANCHOR);
                            if ((var17 && 
                                charges(blockState) != 0 || 
                                slot(Items.GLOWSTONE) >= 0) && 
                                !(ExplosionDamage.distanceSquaredToBlock(mc.player.getEyePosition(), pos3) > this.range(false) * this.range(false)) && 
                                !(ExplosionDamage.distanceSquaredToBlock(mc.player.getEyePosition(), pos3) > this.range(true) * this.range(true)) && 
                                (var17 || 
                                canReplaceWithAnchor(blockState) && 
                                slot(Items.RESPAWN_ANCHOR) >= 0 && 
                                ExplosionDamage.canPlaceBlockDirectly(pos3) && 
                                !BlockReservations.isReservedByOther(this.executor(), pos3))) {
                                double var18 = Vec3.atCenterOf(pos3).distanceToSqr(target.position().add(0.0, 0.5, 0.0));
                                float var20 = damage(pos3, target, this.predicted(target));
                                float var21 = damage(pos3, mc.player, mc.player.getBoundingBox());
                                double var22 = this.sort.is("Безопасность") ? -var21 - var18 * 0.25 : var20 - var18 * 2.0;
                                if (!(var22 <= var9) && 
                                    this.safe(
                                    pos3, 
                                    target, 
                                    var1, 
                                    var20, 
                                    var17 && 
                                    this.forceDetonate.getValue()) && 
                                    (var17 || 
                                    !(var20 < this.minDamage.getValue()))) {
                                    if (!var17) {
                                        MatrixPlacement placementTarget = PlacementRotations.INSTANCE.findPlacementTarget(pos3, this.range(false), this.allowThroughWalls());
                                        if (placementTarget == null || 
                                            mc.level.getBlockState(placementTarget.neighbor())
                                            .is(Blocks.RESPAWN_ANCHOR)) {
                                            continue;
                                        }
                                    } else if (!this.allowThroughWalls() && 
                                        ExplosionDamage.getVisibleSupportAimPoint(pos3, mc.player.getEyePosition(), (float) this.range(true)) == null) {
                                        continue;
                                    }
                                    position = pos3;
                                    var9 = var22;
                                }
                            }
                        }
                    }
                    if (position != null) {
                        this.position = position;
                        this.target = target;
                        BlockState blockState2 = mc.level.getBlockState(position);
                        this.sequence = new ExplosionActionState(blockState2.is(Blocks.RESPAWN_ANCHOR), charges(blockState2));
                        break;
                    }
                }
            }
            if (this.sequence != null && !this.sequence.waiting()) {
                BlockState blockState3 = mc.level.getBlockState(this.position);
                if (this.sequence.action() == Action.PLACE && 
                    !canReplaceWithAnchor(blockState3) && 
                    !blockState3.is(Blocks.RESPAWN_ANCHOR)) {
                    this.rejectCurrent();
                    return null;
                }
                this.sequence.confirm(blockState3.is(Blocks.RESPAWN_ANCHOR), charges(blockState3));
                if (this.sequence.action() == Action.DONE) {
                    this.rejectCurrent();
                    return null;
                }
            }
            if (this.sequence != null && !this.sequence.waiting() && !this.canContinueSequence()) {
                this.rejectCurrent();
                return null;
            } else if (this.sequence != null && 
                !this.sequence.waiting() && 
                !mc.player.isShiftKeyDown() && 
                alignmentTick - this.lastAction >= (this.sequence.action() == Action.PLACE ? this.placeDelay.getValue()
                .intValue() : this.tickDelay.getValue()
                .intValue())) {
                this.sequence.startAlignment(alignmentTick);
                return new Plan(this.position, this.sequence.action());
            } else {
                return null;
            }
        }
    }

    private CrystalAuraModule executor() {
        return ModuleManager.INSTANCE.getFeature(CrystalAuraModule.class);
    }

    public AnchorAuraModule() {
        super("AnchorAura", "Ставит якорь рядом с противником, заряжает один раз и взрывает", ModuleCategory.COMBAT, 0);
        this.breakRange = this.register(new NumberSetting("Дальность взрыва", 4.5, 1.0, 6.0, 0.1, " м"));
        this.minDamage = this.register(new NumberSetting("Мин. урон врагу", 3.0, 1.0, 20.0, 0.5, ""));
        this.maxSelfDamage = this.register(new NumberSetting("Макс. урон себе", 8.0, 0.0, 20.0, 0.5, ""));
        this.tickDelay = this.register(new NumberSetting("Задержка в тиках", 0.0, 0.0, 5.0, 1.0, " тиков"));
        this.placeDelay = this.register(new NumberSetting("Задержка установки", 0.0, 0.0, 5.0, 1.0, " тиков"));
        this.predictTicks = this.register(new NumberSetting("Предикт тиков", 2.0, 0.0, 4.0, 1.0, " тика"));
        this.throughWalls = this.register(new BooleanSetting("Бахать через стены", true));
        this.forceDetonate = this.register(new BooleanSetting("Подрывать всегда", false));
        this.sort = this.register(new ModeSetting("Сортировка", "Урон", "Урон", "Безопасность"));
        this.renderESP = this.register(new BooleanSetting("Визуализация", true));
        this.safety = this.register(new MultiSelectSetting("Не взрывать", List.of("Друзей"), "Друзей", "Ресурсы"));
        this.lastAction = -100;
        this.rejected = new HashMap<>();
        this.predictions = new IdentityHashMap<>();
        this.predictionTick = -100;
    }

    private AABB predict(Player player) {
        AABB boundingBox = player.getBoundingBox();
        if (BlockPos.betweenClosedStream(boundingBox).anyMatch(pos -> mc.level.getBlockState(pos).is(Blocks.COBWEB))) {
            return boundingBox;
        } else {
            MovementPredictor movementPredictor = MovementPredictor.predict(player, this.predictTicks.getValue().intValue());
            return movementPredictor.boundingBox == null ? boundingBox : movementPredictor.boundingBox;
        }
    }

    @Override
    public void onDisable() {
        try {
            this.reset();
            this.executor().releaseCombatExecutor();
        } finally {
            ExplosionPriority.setAnchorFallbackOnly(false);
        }
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.reset();
    }

    static int slot(Item item) {
        for (int index = 0; index < 9; index++) {
            if (mc.player.getInventory().getItem(index).is(item)) {
                return index;
            }
        }
        return -1;
    }

    record Plan(BlockPos pos, Action action) {
    }
}
