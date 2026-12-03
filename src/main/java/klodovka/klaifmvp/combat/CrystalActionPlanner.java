package klodovka.klaifmvp.combat;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.combat.CrystalActionRanking.Choice;
import klodovka.klaifmvp.combat.ExplosionDamage.VisibilityResult;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class CrystalActionPlanner implements MinecraftAccess {

    private static List<DigCandidate> entries = List.of();

    private static final TargetPlan AWAIT_PLAN = new TargetPlan(ActionType.AWAIT, null, null, null, 0.0F, 0.0F, null);

    private static final VisibilityResult VISIBLE_RESULT = new VisibilityResult(true, null);

    private static boolean isAboveTarget(Vec3 vector, LivingEntity entity, AABB bounds) {
        boolean var3 = !entity.onGround() && entity.getDeltaMovement().y > 0.08;
        return vector.y > bounds.minY + 0.5 && !var3;
    }

    private static CellOccupancy cellOccupancy(BlockPos pos) {
        BlockPos pos2 = pos.immutable();
        return ExplosionDamage.planningValue(new OccupancyKey(pos2), () -> computeCellOccupancy(pos2));
    }

    public static boolean wouldHitResources(Vec3 vector, List<ItemEntity> itemEntities) {
        for (ItemEntity itemEntity : itemEntities) {
            if (itemEntity.isAlive() && itemEntity.distanceToSqr(vector) <= 144.0) {
                return true;
            }
        }
        return false;
    }

    public static TargetPlan findExistingCrystalExplode(
        Player player, 
        AABB bounds, 
        Vec3 vector, 
        SolverParams solverParams, 
        List<Candidate> candidates) {
        return findExistingCrystalExplode(player, bounds, vector, solverParams, candidates, !solverParams.explodeThroughWalls());
    }

    public static TargetPlan solvePlacementPlan(
        Player player, 
        AABB bounds, 
        Vec3 vector, 
        SolverParams solverParams, 
        SolverContext solverContext, 
        List<Candidate> candidates) {
        return solvePlacementSearch(player, bounds, vector, solverParams, solverContext, candidates, false);
    }

    private static boolean hasCachedBlockingNonItem(BlockPos pos) {
        BlockPos pos2 = pos.immutable();
        return ExplosionDamage.planningValue(new NonItemOccupancyKey(pos2), () -> hasBlockingNonItem(pos2));
    }

    public static boolean isDamageAcceptable(float var0, float var1, SolverParams solverParams, BlockPos pos) {
        return isDamageAcceptable(var0, var1, solverParams);
    }

    private static ItemEntity blockingItemAbove(BlockPos pos) {
        return cachedBlockingItem(ExplosionDamage.getCrystalBoundingBox(pos));
    }

    private static ItemEntity findBlockingItem(AABB bounds) {
        ItemEntity itemEntity = null;
        for (Entity entity : mc.level.getEntitiesOfClass(Entity.class, bounds, ExplosionDamage::isBlockingEntity)) {
            if (!(entity instanceof ItemEntity itemEntity2)) {
                return null;
            }
            if (itemEntity2.onGround()) {
                itemEntity = itemEntity2;
            }
        }
        return itemEntity;
    }

    public static TargetPlan findBestAction(
        Player player, 
        AABB bounds, 
        Vec3 vector, 
        SolverParams solverParams, 
        SolverContext solverContext) {
        TargetPlan existingCrystalExplode = findExistingCrystalExplode(player, bounds, vector, solverParams);
        return existingCrystalExplode != null ? existingCrystalExplode : solvePlacementPlan(
            player, 
            bounds, 
            vector, 
            solverParams, 
            solverContext);
    }

    private static boolean isExcavatedCell(BlockPos pos, List<BlockPos> posList, BlockPos pos2, boolean var3) {
        return posList.contains(pos) || var3 && pos.equals(pos2);
    }

    private static ItemEntity cachedBlockingItem(AABB bounds) {
        return ExplosionDamage.planningValue(new ItemClearanceKey(bounds), () -> findBlockingItem(bounds));
    }

    public static TargetPlan solvePlacementPlanPreferImmediate(
        Player player, 
        AABB bounds, 
        Vec3 vector, 
        SolverParams solverParams, 
        SolverContext solverContext) {
        return solvePlacementSearch(player, bounds, vector, solverParams, solverContext, null, true);
    }

    public static boolean isDamageAcceptable(float var0, float var1, SolverParams solverParams) {
        return Float.isFinite(var0) && 
            var0 >= 0.0F && 
            var0 < solverParams.selfHealthLimit() && 
            (DamageLimits.withinLimit(var0, solverParams.maxSelfDamage()) || 
            var0 < var1);
    }

    private static boolean isLethal(float var0, LivingEntity entity) {
        return var0 >= entity.getHealth() + entity.getAbsorptionAmount();
    }

    public static TargetPlan solvePlacementPlan(
        Player player, 
        AABB bounds, 
        Vec3 vector, 
        SolverParams solverParams, 
        SolverContext solverContext) {
        return solvePlacementPlan(player, bounds, vector, solverParams, solverContext, null);
    }

    private static boolean hasBlockingNonItem(BlockPos pos) {
        return !mc.level.getEntitiesOfClass(Entity.class, ExplosionDamage.getCrystalBoundingBox(pos), entity -> ExplosionDamage.isBlockingEntity(entity) && 
            !(entity instanceof ItemEntity))
            .isEmpty();
    }

    private static TargetPlan findExistingCrystalExplode(
        Player player, 
        AABB bounds, 
        Vec3 vector, 
        SolverParams solverParams, 
        List<Candidate> candidates, 
        boolean var5, 
        Set<Integer> set) {
        if (mc.player != null && mc.level != null && player != null) {
            TargetPlan targetPlan = null;
            float var8 = -Float.MAX_VALUE;
            int var9 = -1;
            double var10 = solverParams.explodeRange() * solverParams.explodeRange();
            mc.player.getBoundingBox();
            for (Entity entity : ExplosionDamage.planningValue(new DetonationCandidatesKey(vector, solverParams.explodeRange()), () -> mc.level.getEntitiesOfClass(EndCrystal.class, new AABB(vector, vector).inflate(solverParams.explodeRange() + 2.0), endCrystal -> endCrystal.isAlive() && 
                !endCrystal.isRemoved()))) {
                if (entity instanceof EndCrystal endCrystal2 && 
                    endCrystal2.isAlive() && 
                    !endCrystal2.isRemoved() && 
                    !set.contains(endCrystal2.getId())) {
                    BlockPos pos = endCrystal2.blockPosition();
                    if (ExplosionDamage.distanceSquaredToBox(vector, endCrystal2.getBoundingBox()) > var10) {
                        recordExplosionCandidate(candidates, pos, Verdict.OUT_OF_REACH, 0.0F, 0.0F, 0.0F);
                    } else {
                        boolean var18 = solverParams.matrixSearch();
                        if (var18 && !PlacementRotations.INSTANCE.isWithinCrystalRange(endCrystal2.position())) {
                            recordExplosionCandidate(candidates, pos, Verdict.OUT_OF_REACH, 0.0F, 0.0F, 0.0F);
                        } else if ((var5 || 
                            var18) && 
                            ExplosionDamage.getCrystalAimPoint(endCrystal2, vector, solverParams.explodeRange(), var18) == null) {
                            recordExplosionCandidate(candidates, pos, Verdict.NOT_VISIBLE, 0.0F, 0.0F, 0.0F);
                        } else {
                            Vec3 vector2 = endCrystal2.position();
                            float enemyDamage = ExplosionDamage.calculateDamage(vector2, player, bounds);
                            float selfDamage = ExplosionDamage.calculateSelfDamage(vector2, null, null);
                            if (enemyDamage < solverParams.minEnemyDamage()) {
                                recordExplosionCandidate(
                                    candidates, 
                                    pos, 
                                    Verdict.LOW_DAMAGE, 
                                    enemyDamage, 
                                    selfDamage, 
                                    enemyDamage - selfDamage);
                            } else if (!isDamageAcceptable(selfDamage, enemyDamage, solverParams, pos.below())) {
                                recordExplosionCandidate(
                                    candidates, 
                                    pos, 
                                    Verdict.SELF_DAMAGE, 
                                    enemyDamage, 
                                    selfDamage, 
                                    enemyDamage - selfDamage);
                            } else if (ExplosionDamage.calculateDamageToEntities(vector2, solverParams.friends()) > 0.5F) {
                                recordExplosionCandidate(
                                    candidates, 
                                    pos, 
                                    Verdict.FRIEND_DAMAGE, 
                                    enemyDamage, 
                                    selfDamage, 
                                    enemyDamage - selfDamage);
                            } else if (wouldHitResources(vector2, solverParams.protectedItems())) {
                                recordExplosionCandidate(
                                    candidates, 
                                    pos, 
                                    Verdict.RESOURCE_DAMAGE, 
                                    enemyDamage, 
                                    selfDamage, 
                                    enemyDamage - selfDamage);
                            } else {
                                float score = scoreDamage(enemyDamage, selfDamage, player, bounds, vector2);
                                recordExplosionCandidate(candidates, pos, Verdict.CANDIDATE, enemyDamage, selfDamage, score);
                                if (!(score <= var8)) {
                                    var8 = score;
                                    targetPlan = new TargetPlan(ActionType.EXPLODE, pos, null, endCrystal2, enemyDamage, selfDamage, null);
                                    if (candidates != null) {
                                        var9 = candidates.size() - 1;
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (candidates != null && var9 >= 0) {
                Candidate candidate = (Candidate) candidates.get(var9);
                candidates.set(var9, new Candidate(
                    candidate.pos(), 
                    ActionType.EXPLODE, 
                    Verdict.CHOSEN, 
                    candidate.enemyDamage(), 
                    candidate.selfDamage(), 
                    candidate.score()));
            }
            return targetPlan;
        } else {
            return null;
        }
    }

    private CrystalActionPlanner() {
    }

    private static int fluidAmount(BlockPos pos) {
        return mc.level.getFluidState(pos).getAmount();
    }

    private static FloodState floodState(BlockPos pos, List<BlockPos> posList) {
        BlockPos pos2 = pos.above();
        boolean var3 = !posList.contains(pos2) && ExplosionDamage.planningBlockState(pos2).isAir();
        HashMap map = null;
        ArrayDeque queue = null;
        for (int index = 0; index < posList.size(); index++) {
            BlockPos pos3 = (BlockPos) posList.get(index);
            int var8 = fluidAmount(pos3);
            BlockPos pos4 = pos3.above();
            if (!posList.contains(pos4) && fluidAmount(pos4) > 0) {
                var8 = 8;
            }
            for (Direction direction : Plane.HORIZONTAL) {
                BlockPos pos5 = pos3.relative(direction);
                if (!posList.contains(pos5)) {
                    var8 = Math.max(var8, fluidAmount(pos5) - 1);
                }
            }
            if (var8 > 0) {
                if (map == null) {
                    map = new HashMap();
                    queue = new ArrayDeque();
                }
                queueFluidLevel(map, queue, pos3, var8);
            }
        }
        if (map == null) {
            return FloodState.DRY;
        } else {
            while (!queue.isEmpty()) {
                BlockPos pos6 = (BlockPos) queue.poll();
                int var14 = (Integer) map.get(pos6);
                BlockPos pos7 = pos6.below();
                boolean excavatedCell = isExcavatedCell(pos7, posList, pos2, var3);
                if (excavatedCell) {
                    queueFluidLevel(map, queue, pos7, 8);
                }
                if (!excavatedCell && var14 > 1) {
                    for (Direction direction2 : Plane.HORIZONTAL) {
                        BlockPos pos8 = pos6.relative(direction2);
                        if (isExcavatedCell(pos8, posList, pos2, var3)) {
                            queueFluidLevel(map, queue, pos8, var14 - 1);
                        }
                    }
                }
            }
            return map.containsKey(pos2) ? FloodState.CELL : FloodState.STREAM;
        }
    }

    public static float scoreDamage(float var0, float var1, LivingEntity entity, AABB bounds, Vec3 vector) {
        float var5 = var0 - 2.0F * var1;
        if (isAboveTarget(vector, entity, bounds)) {
            var5 -= 3.0F;
        }
        return isLethal(var0, entity) ? var5 + 1000.0F : var5;
    }

    public static List<DigCandidate> getEntries18() {
        return entries;
    }

    private static void queueFluidLevel(Map<BlockPos, Integer> map, ArrayDeque<BlockPos> posList, BlockPos pos, int var3) {
        Integer var4 = (Integer) map.get(pos);
        if (var4 == null || var4 < var3) {
            map.put(pos, var3);
            posList.add(pos);
        }
    }

    public static TargetPlan findExistingCrystalExplode(Player player, AABB bounds, Vec3 vector, SolverParams solverParams) {
        return findExistingCrystalExplode(player, bounds, vector, solverParams, null);
    }

    private static void recordExplosionCandidate(
        List<Candidate> candidates, 
        BlockPos pos, 
        Verdict verdict, 
        float enemyDamage, 
        float selfDamage, 
        float score) {
        if (candidates != null) {
            candidates.add(new Candidate(pos, ActionType.EXPLODE, verdict, enemyDamage, selfDamage, score));
        }
    }

    public static TargetPlan findExistingCrystalExplodeExcluding(
        Player player, 
        AABB bounds, 
        Vec3 vector, 
        SolverParams solverParams, 
        Set<Integer> set) {
        return findExistingCrystalExplode(player, bounds, vector, solverParams, null, !solverParams.explodeThroughWalls(), set);
    }

    private static TargetPlan solvePlacementSearch(
        Player player, 
        AABB bounds, 
        Vec3 vector, 
        SolverParams solverParams, 
        SolverContext solverContext, 
        List<Candidate> candidates, 
        boolean deferring) {
        if (mc.player != null && mc.level != null && player != null) {
            PlacementSearch placementSearch = new PlacementSearch(player, bounds, vector, solverParams, solverContext, candidates);
            placementSearch.deferred = new DeferredCombatWork(deferring);
            for (BlockPos pos : ExplosionDamage.planningValue(new PlacementCandidatesKey(vector, solverParams.placeRange()), () -> {
                ArrayList<BlockPos> posList = new ArrayList();
                double var3x = solverParams.placeRange() * solverParams.placeRange();
                for (BlockPos pos2 : ExplosionCandidates.candidates(vector, solverParams.placeRange())) {
                    if (ExplosionDamage.distanceSquaredToBlock(vector, pos2) <= var3x && 
                        !mc.level.isOutsideBuildHeight(pos2) && 
                        mc.level.getWorldBorder()
                        .isWithinBounds(pos2)) {
                        posList.add(pos2.immutable());
                    }
                }
                return posList;
            })) {
                placementSearch.evaluateBase(pos);
            }
            if (deferring) {
                TargetPlan targetPlan = placementSearch.immediatePlacement();
                placementSearch.deferred.finish(targetPlan != null);
                if (targetPlan != null) {
                    return targetPlan;
                }
            }
            return placementSearch.bestPlan();
        } else {
            return null;
        }
    }

    private static CellOccupancy computeCellOccupancy(BlockPos pos) {
        CellOccupancy cellOccupancy = CellOccupancy.FREE;
        for (Entity entity : mc.level.getEntitiesOfClass(Entity.class, ExplosionDamage.getCrystalBoundingBox(pos), ExplosionDamage::isBlockingEntity)) {
            if (!(entity instanceof ItemEntity itemEntity) || itemEntity.onGround()) {
                return CellOccupancy.BLOCKED;
            }
            cellOccupancy = CellOccupancy.FALLING_ITEM;
        }
        return cellOccupancy;
    }

    public static TargetPlan findExistingCrystalExplode(
        Player player, 
        AABB bounds, 
        Vec3 vector, 
        SolverParams solverParams, 
        List<Candidate> candidates, 
        boolean var5) {
        return findExistingCrystalExplode(player, bounds, vector, solverParams, candidates, var5, Set.of());
    }

    public static enum ActionType {

        EXPLODE, PLACE_CRYSTAL, PLACE_OBSIDIAN, DIG, AWAIT
    }

    static final class BestCandidate {

        private float awaitScore;

        private float score = -Float.MAX_VALUE;

        private TargetPlan plan;

        private void offer(TargetPlan plan, float score) {
            if (!(score <= this.score)) {
                this.score = score;
                this.plan = plan;
            }
        }

        private BestCandidate() {
            this.awaitScore = -Float.MAX_VALUE;
        }

        private float bestScore() {
            return Math.max(this.score, this.awaitScore);
        }

        private void offerAwait(float awaitScore) {
            if (awaitScore > this.awaitScore) {
                this.awaitScore = awaitScore;
            }
        }

        private TargetPlan bestPlan() {
            return this.awaitScore > this.score ? CrystalActionPlanner.AWAIT_PLAN : this.plan;
        }
    }

    public record Candidate(BlockPos pos, ActionType action, Verdict verdict, float enemyDamage, float selfDamage, float score) {
    }

    static enum CellOccupancy {

        FREE, FALLING_ITEM, BLOCKED
    }

    record DetonationCandidatesKey(Vec3 eye, float range) {
    }

    public record DigCandidate(List<BlockPos> blocks, BlockPos base, float ticks, boolean active, float enemyDamage, float selfDamage, boolean chosen) {
    }

    static final class DigPlan {

        private final float enemyDamage;

        private final boolean active;

        private final float damageScore;

        private final List<BlockPos> blocks;

        private final boolean needsObsidian;

        private final BlockPos base;

        private final float breakTicks;

        private final float selfDamage;

        private final boolean streamFlood;

        private TargetPlan toPlan() {
            return new TargetPlan(ActionType.DIG, this.blocks.get(0), this.base, null, this.enemyDamage, this.selfDamage, null);
        }

        private boolean reducesSelfDamage(TargetPlan targetPlan) {
            return this.selfDamage + 2.0F < targetPlan.selfDamage();
        }

        private boolean betterThan(DigPlan digPlan) {
            return digPlan == null || this.score() > digPlan.score();
        }

        private float score() {
            return this.damageScore - this.breakTicks * 0.25F - 3.0F * (this.blocks.size() - 1) - (this.needsObsidian ? 3.0F : 0.0F) - (this.streamFlood ? 6.0F : 0.0F) + (this.active ? 8.0F : 0.0F);
        }

        private DigCandidate toCandidate(boolean chosen) {
            return new DigCandidate(this.blocks, this.base, this.breakTicks, this.active, this.enemyDamage, this.selfDamage, chosen);
        }

        private DigPlan(
            List<BlockPos> entries, 
            BlockPos blockPos, 
            float breakTicks, 
            boolean active, 
            float enemyDamage, 
            float selfDamage, 
            float damageScore, 
            boolean needsObsidian, 
            boolean streamFlood) {
            this.streamFlood = streamFlood;
            this.blocks = entries;
            this.base = blockPos;
            this.breakTicks = breakTicks;
            this.active = active;
            this.enemyDamage = enemyDamage;
            this.selfDamage = selfDamage;
            this.damageScore = damageScore;
            this.needsObsidian = needsObsidian;
        }
    }

    static enum FloodState {

        DRY, STREAM, CELL
    }

    record ItemClearanceKey(AABB box) {
    }

    static final class ItemClearanceSearch {

        private final List<TargetPlan> plans = new ArrayList<>(9);

        private final List<Float> scores;

        private final List<Vec3> explosionPositions = new ArrayList<>(9);

        private TargetPlan findPlan(ItemEntity itemEntity, BlockPos pos, ActionType actionType) {
            AABB boundingBox = itemEntity.getBoundingBox();
            for (int index = 0; index < this.plans.size(); index++) {
                TargetPlan targetPlan = this.plans.get(index);
                if (targetPlan.action() == actionType) {
                    BlockPos pos2 = targetPlan.pos();
                    if (pos2.getX() != pos.getX() || pos2.getZ() != pos.getZ() || Math.abs(pos2.getY() - pos.getY()) > 2) {
                        AABB bounds = new AABB(
                            pos2.getX(), 
                            pos2.getY(), 
                            pos2.getZ(), 
                            pos2.getX() + 1.0, 
                            pos2.getY() + 3.0, 
                            pos2.getZ() + 1.0);
                        if (!bounds.intersects(boundingBox)) {
                            BlockPos pos3 = actionType == ActionType.PLACE_OBSIDIAN ? pos2 : null;
                            if (ExplosionDamage.calculateRawEntityDamage(this.explosionPositions.get(index), itemEntity, pos3) >= 5.0F) {
                                return targetPlan;
                            }
                        }
                    }
                }
            }
            return null;
        }

        private void offer(TargetPlan targetPlan, Vec3 vector, float var3) {
            int var4 = 0;
            while (var4 < this.scores.size() && this.scores.get(var4) >= var3) {
                var4++;
            }
            if (var4 < 8) {
                this.plans.add(var4, targetPlan);
                this.explosionPositions.add(var4, vector);
                this.scores.add(var4, var3);
                if (this.plans.size() > 8) {
                    this.plans.remove(8);
                    this.explosionPositions.remove(8);
                    this.scores.remove(8);
                }
            }
        }

        private ItemClearanceSearch() {
            this.scores = new ArrayList<>(9);
        }

        private TargetPlan findClearingPlan(ItemEntity itemEntity, BlockPos pos) {
            TargetPlan targetPlan = this.findPlan(itemEntity, pos, ActionType.PLACE_CRYSTAL);
            return targetPlan != null ? targetPlan : this.findPlan(itemEntity, pos, ActionType.PLACE_OBSIDIAN);
        }
    }

    record NonItemOccupancyKey(BlockPos pos) {
    }

    record OccupancyKey(BlockPos pos) {
    }

    record PlacementCandidatesKey(Vec3 eye, float range) {
    }

    static final class PlacementSearch {

        private final AABB targetBounds;

        private DigPlan preferredDig;

        private final SolverParams params;

        private final int targetMinY;

        private final AABB selfBounds;

        private final BestCandidate obsidianCandidates;

        private DeferredCombatWork deferred = new DeferredCombatWork(false);

        private final Player player;

        private final List<DigPlan> digPlans;

        private final BestCandidate fallbackCrystalCandidates;

        private final BestCandidate preferredCandidates;

        private final double placeRangeSquared;

        private final BestCandidate fallbackObsidianCandidates;

        private final Vec3 eye;

        private BlockPos blockedBase;

        private ItemEntity blockingItem;

        private final double explodeRangeSquared;

        private DigPlan fallbackDig;

        private final BestCandidate crystalCandidates = new BestCandidate();

        private boolean preferImmediate;

        private final SolverContext context;

        private float selectedScore;

        private float clearanceScore;

        private final ItemClearanceSearch itemClearance;

        private final List<Candidate> candidates;

        private TargetPlan immediatePlacement() {
            Choice choice = null;
            for (BestCandidate bestCandidate : new BestCandidate[] { this.crystalCandidates, this.obsidianCandidates, this.fallbackCrystalCandidates, this.fallbackObsidianCandidates, this.preferredCandidates }) {
                TargetPlan targetPlan = bestCandidate.plan;
                if (targetPlan != null) {
                    Vec3 crystalPosition = ExplosionDamage.getCrystalPosition(targetPlan.pos());
                    boolean inAttackRange = ExplosionDamage.distanceSquaredToCrystal(this.eye, crystalPosition) <= this.explodeRangeSquared && 
                        (!this.params.matrixSearch() || 
                        PlacementRotations.INSTANCE.isWithinCrystalRange(crystalPosition));
                    choice = CrystalActionRanking.best(choice, new Choice(
                        targetPlan, 
                        bestCandidate.score, 
                        inAttackRange, 
                        this.isPreferredBase(targetPlan.pos()), 
                        this.eye.distanceToSqr(crystalPosition)));
                }
            }
            return choice == null ? null : choice.plan();
        }

        private PlacementSearch(
            Player player, 
            AABB targetBounds, 
            Vec3 eye, 
            SolverParams params, 
            SolverContext context, 
            List<Candidate> entries) {
            this.obsidianCandidates = new BestCandidate();
            this.fallbackCrystalCandidates = new BestCandidate();
            this.fallbackObsidianCandidates = new BestCandidate();
            this.preferredCandidates = new BestCandidate();
            this.itemClearance = new ItemClearanceSearch();
            this.clearanceScore = -Float.MAX_VALUE;
            this.selectedScore = -Float.MAX_VALUE;
            this.player = player;
            this.targetBounds = targetBounds;
            this.selfBounds = MinecraftAccess.mc.player.getBoundingBox();
            this.eye = eye;
            this.params = params;
            this.context = context;
            this.candidates = entries;
            this.targetMinY = Mth.floor(targetBounds.minY);
            this.placeRangeSquared = params.placeRange() * params.placeRange();
            this.explodeRangeSquared = params.explodeRange() * params.explodeRange();
            this.digPlans = entries == null ? null : new ArrayList<>();
        }

        private void offerPlacement(
            ActionType actionType, 
            BlockPos pos, 
            Vec3 vector, 
            float enemyDamage, 
            float selfDamage, 
            CellOccupancy cellOccupancy, 
            boolean var7) {
            float score = CrystalActionPlanner.scoreDamage(enemyDamage, selfDamage, this.player, this.targetBounds, vector);
            TargetPlan targetPlan = new TargetPlan(actionType, pos, pos, null, enemyDamage, selfDamage, null);
            boolean var10 = var7 && cellOccupancy == CellOccupancy.FREE;
            if (!this.rejectDamage(actionType, pos, pos, vector, enemyDamage, selfDamage, score)) {
                BestCandidate bestCandidate = this.isPreferredBase(pos) ? this.preferredCandidates : this.candidateGroup(actionType, var7);
                if (cellOccupancy == CellOccupancy.FALLING_ITEM) {
                    if (this.context != null && this.context.awaitTicks() >= 2) {
                        this.recordCandidate(pos, actionType, Verdict.BLOCKED, enemyDamage, selfDamage, score);
                    } else {
                        this.recordCandidate(pos, actionType, Verdict.AWAIT, enemyDamage, selfDamage, score);
                        bestCandidate.offerAwait(score);
                    }
                } else {
                    this.recordCandidate(pos, actionType, Verdict.CANDIDATE, enemyDamage, selfDamage, score);
                    if (var10) {
                        this.itemClearance.offer(targetPlan, vector, score);
                    }
                    bestCandidate.offer(targetPlan, score);
                }
            }
        }

        private boolean isReserved(BlockPos pos) {
            return this.params.reservationOwner() != null && BlockReservations.isReservedByOther(this.params.reservationOwner(), pos);
        }

        private BestCandidate candidateGroup(ActionType actionType, boolean var2) {
            if (actionType == ActionType.PLACE_CRYSTAL) {
                return var2 ? this.crystalCandidates : this.fallbackCrystalCandidates;
            } else {
                return var2 ? this.obsidianCandidates : this.fallbackObsidianCandidates;
            }
        }

        private void evaluateObsidian(BlockPos pos, Vec3 vector, boolean var3) {
            if (this.params.canPlaceObsidian()) {
                BlockPos pos2 = pos.above();
                if (!ExplosionDamage.planningBlockState(pos2).isAir()) {
                    this.recordCandidate(pos, ActionType.PLACE_OBSIDIAN, Verdict.CELL_NOT_AIR, 0.0F, 0.0F, 0.0F);
                } else if (ExplosionDamage.isObsidianObstructed(pos)) {
                    this.recordCandidate(pos, ActionType.PLACE_OBSIDIAN, Verdict.BLOCKED, 0.0F, 0.0F, 0.0F);
                } else {
                    CellOccupancy cellOccupancy = CrystalActionPlanner.cellOccupancy(pos2);
                    if (cellOccupancy == CellOccupancy.BLOCKED) {
                        this.considerItemClearance(pos, CrystalActionPlanner.blockingItemAbove(pos2), ActionType.PLACE_OBSIDIAN, vector);
                    } else {
                        VisibilityResult visibilityResult = this.crystalVisibility(pos);
                        if (!visibilityResult.visible()) {
                            this.recordCandidate(pos, ActionType.PLACE_OBSIDIAN, Verdict.NOT_VISIBLE, 0.0F, 0.0F, 0.0F);
                            if (var3) {
                                this.considerVisibilityDig(pos, vector, true, visibilityResult);
                            }
                        } else if (ExplosionDamage.findPlacementFace(pos, this.eye, this.params.placeRange(), this.params.placeThroughWalls()) == null) {
                            this.recordCandidate(pos, ActionType.PLACE_OBSIDIAN, Verdict.NO_FACE, 0.0F, 0.0F, 0.0F);
                            if (var3) {
                                this.considerVisibilityDig(pos, vector, true, visibilityResult);
                            }
                        } else {
                            float enemyDamage = ExplosionDamage.calculateDamage(vector, this.player, this.targetBounds, pos, null);
                            this.offerPlacement(
                                ActionType.PLACE_OBSIDIAN, 
                                pos, 
                                vector, 
                                enemyDamage, 
                                ExplosionDamage.calculateSelfDamage(vector, pos, null), 
                                cellOccupancy, 
                                var3);
                        }
                    }
                }
            }
        }

        private boolean isVisibleAfterDig(BlockPos pos, List<BlockPos> posList) {
            return !this.params.matrixSearch() || ExplosionDamage.isCrystalVisible(pos, this.eye, this.params.placeRange(), posList);
        }

        private void considerItemClearance(BlockPos pos, ItemEntity itemEntity, ActionType actionType, Vec3 vector) {
            if (this.deferred.deferring()) {
                BlockPos pos2 = pos.immutable();
                this.deferred.defer(() -> this.considerItemClearance(pos2, itemEntity, actionType, vector));
            } else {
                this.recordCandidate(pos, actionType, Verdict.BLOCKED, 0.0F, 0.0F, 0.0F);
                if (itemEntity != null) {
                    float var5 = ExplosionDamage.calculateDamage(vector, this.player, this.targetBounds);
                    float var6 = ExplosionDamage.calculateSelfDamage(vector, null, null);
                    if (CrystalActionPlanner.isDamageAcceptable(var6, var5, this.params) && !(var5 < this.params.minEnemyDamage())) {
                        float clearanceScore = CrystalActionPlanner.scoreDamage(var5, var6, this.player, this.targetBounds, vector);
                        boolean preferImmediate = this.isPreferredBase(pos);
                        if ((this.blockingItem == null || 
                            !this.preferImmediate || 
                            preferImmediate) && 
                            (this.blockingItem == null || 
                            this.preferImmediate != preferImmediate || 
                            !(clearanceScore <= this.clearanceScore))) {
                            this.blockingItem = itemEntity;
                            this.blockedBase = pos;
                            this.clearanceScore = clearanceScore;
                            this.preferImmediate = preferImmediate;
                        }
                    }
                }
            }
        }

        private boolean isPreferredBase(BlockPos pos) {
            return this.context != null && pos.equals(this.context.preferredBase());
        }

        private void evaluateBase(BlockPos pos) {
            if (this.params.canPlaceCrystal() && !(ExplosionDamage.distanceSquaredToBlock(this.eye, pos) > this.placeRangeSquared)) {
                if (this.context != null && this.context.blacklist() != null && this.context.blacklist().contains(pos)) {
                    this.recordCandidate(pos, null, Verdict.STALLED, 0.0F, 0.0F, 0.0F);
                } else if (this.context == null || 
                    this.context.pendingPlacements() == null || 
                    !this.context.pendingPlacements()
                    .contains(pos) && 
                    !this.context.pendingPlacements()
                    .contains(pos.above())) {
                    if (!this.isReserved(pos) && !this.isReserved(pos.above())) {
                        Vec3 crystalPosition = ExplosionDamage.getCrystalPosition(pos);
                        float enemyDamage = ExplosionDamage.calculateDamage(crystalPosition, this.player, this.targetBounds, 1.0F);
                        if (enemyDamage < this.params.minEnemyDamage()) {
                            this.recordCandidate(pos, null, Verdict.LOW_CEILING, enemyDamage, 0.0F, 0.0F);
                        } else {
                            boolean var4 = ExplosionDamage.distanceSquaredToCrystal(this.eye, crystalPosition) <= this.explodeRangeSquared && 
                                (!this.params.matrixSearch() || 
                                PlacementRotations.INSTANCE.isWithinCrystalRange(crystalPosition));
                            boolean var5 = var4 && pos.getY() < this.targetMinY;
                            BlockState blockState = ExplosionDamage.planningBlockState(pos);
                            if (ExplosionDamage.isPlaceableSupport(blockState)) {
                                BlockPos pos2 = pos.immutable();
                                this.evaluateCrystal(pos2, crystalPosition, var4);
                                if (var5) {
                                    this.evaluateDig(pos2, blockState, crystalPosition);
                                }
                            } else if (blockState.canBeReplaced()) {
                                BlockPos pos3 = pos.immutable();
                                this.evaluateObsidian(pos3, crystalPosition, var4);
                                if (var5) {
                                    this.evaluateDig(pos3, blockState, crystalPosition);
                                }
                            } else if (!var4) {
                                this.recordCandidate(pos, null, Verdict.OUT_OF_REACH, enemyDamage, 0.0F, 0.0F);
                            } else {
                                if (!var5) {
                                    return;
                                }
                                if (this.params.canPlaceObsidian() && ExplosionDamage.isSolidBreakableBlock(blockState)) {
                                    this.evaluateDig(pos.immutable(), blockState, crystalPosition);
                                } else {
                                    this.recordCandidate(pos, null, Verdict.NO_SUPPORT, enemyDamage, 0.0F, 0.0F);
                                }
                            }
                        }
                    } else {
                        this.recordCandidate(pos, null, Verdict.RESERVED, 0.0F, 0.0F, 0.0F);
                    }
                } else {
                    this.recordCandidate(pos, null, Verdict.UNCONFIRMED, 0.0F, 0.0F, 0.0F);
                }
            }
        }

        private VisibilityResult crystalVisibility(BlockPos pos) {
            return this.params.matrixSearch() ? ExplosionDamage.getCrystalVisibility(pos, this.eye, this.params.placeRange(), List.of()) : CrystalActionPlanner.VISIBLE_RESULT;
        }

        private void considerVisibilityDig(BlockPos pos, Vec3 vector, boolean var3, VisibilityResult visibilityResult) {
            if (this.deferred.deferring()) {
                BlockPos pos2 = pos.immutable();
                this.deferred.defer(() -> this.considerVisibilityDig(pos2, vector, var3, visibilityResult));
            } else {
                if (this.params.matrixSearch() && this.context != null && this.context.allowDig()) {
                    float range = this.params.placeRange();
                    BlockPos pos3 = null;
                    if (var3) {
                        pos3 = ExplosionDamage.getPlacementOccluder(pos, this.eye, range, this.params.placeThroughWalls());
                    } else if (!this.params.placeThroughWalls()) {
                        pos3 = ExplosionDamage.getSupportOccluder(pos, this.eye, range);
                    }
                    if (pos3 == null) {
                        pos3 = (visibilityResult != null ? visibilityResult : this.crystalVisibility(pos)).occluder();
                    }
                    if (pos3 != null && !pos3.equals(pos) && !pos3.equals(pos.above())) {
                        BlockState blockState = ExplosionDamage.planningBlockState(pos3);
                        Verdict verdict = this.digVerdict(pos3, blockState, List.of());
                        if (verdict != null) {
                            this.recordCandidate(pos3, ActionType.DIG, verdict, 0.0F, 0.0F, 0.0F);
                        } else {
                            var posList = List.of(pos3);
                            FloodState floodState = CrystalActionPlanner.floodState(pos, posList);
                            if (floodState == FloodState.CELL) {
                                this.recordCandidate(pos3, ActionType.DIG, Verdict.FLOODS, 0.0F, 0.0F, 0.0F);
                            } else {
                                boolean var11 = ExplosionDamage.isCrystalVisible(pos, this.eye, range, posList) && 
                                    (var3 ? ExplosionDamage.findPlacementFace(
                                    pos, 
                                    this.eye, 
                                    range, 
                                    this.params.placeThroughWalls(), 
                                    posList) != null : this.params.placeThroughWalls() || 
                                    ExplosionDamage.isSupportVisible(pos, this.eye, range, posList));
                                if (!var11) {
                                    this.recordCandidate(
                                        pos3, 
                                        ActionType.DIG, 
                                        var3 ? Verdict.NO_FACE : Verdict.NOT_VISIBLE, 
                                        0.0F, 
                                        0.0F, 
                                        0.0F);
                                } else {
                                    this.offerDig(
                                        posList, 
                                        pos, 
                                        this.remainingBreakTicks(pos3, blockState), 
                                        pos3.equals(this.context.miningPos()), 
                                        vector, 
                                        var3 ? pos : null, 
                                        pos3, 
                                        floodState == FloodState.STREAM);
                                }
                            }
                        }
                    }
                }
            }
        }

        private void recordCandidate(
            BlockPos pos, 
            ActionType actionType, 
            Verdict verdict, 
            float enemyDamage, 
            float selfDamage, 
            float score) {
            if (this.candidates != null) {
                this.candidates.add(new Candidate(pos.immutable(), actionType, verdict, enemyDamage, selfDamage, score));
            }
        }

        private boolean rejectDamage(
            ActionType actionType, 
            BlockPos pos, 
            BlockPos pos2, 
            Vec3 vector, 
            float enemyDamage, 
            float selfDamage, 
            float score) {
            if (enemyDamage < this.params.minEnemyDamage()) {
                this.recordCandidate(pos, actionType, Verdict.LOW_DAMAGE, enemyDamage, selfDamage, score);
                return true;
            } else if (!CrystalActionPlanner.isDamageAcceptable(selfDamage, enemyDamage, this.params, pos2)) {
                this.recordCandidate(pos, actionType, Verdict.SELF_DAMAGE, enemyDamage, selfDamage, score);
                return true;
            } else if (ExplosionDamage.calculateDamageToEntities(vector, this.params.friends()) > 0.5F) {
                this.recordCandidate(pos, actionType, Verdict.FRIEND_DAMAGE, enemyDamage, selfDamage, score);
                return true;
            } else if (CrystalActionPlanner.wouldHitResources(vector, this.params.protectedItems())) {
                this.recordCandidate(pos, actionType, Verdict.RESOURCE_DAMAGE, enemyDamage, selfDamage, score);
                return true;
            } else {
                return false;
            }
        }

        private void offerDig(
            List<BlockPos> posList, 
            BlockPos pos, 
            float breakTicks, 
            boolean active, 
            Vec3 vector, 
            BlockPos pos2, 
            BlockPos pos3, 
            boolean streamFlood) {
            BlockPos pos4 = (BlockPos) posList.get(0);
            if (breakTicks * this.context.targetSpeed() > 1.0F) {
                this.recordCandidate(pos4, ActionType.DIG, Verdict.TARGET_MOVING, 0.0F, 0.0F, 0.0F);
            } else {
                float enemyDamage = ExplosionDamage.calculateDamage(vector, this.player, this.targetBounds, pos2, pos3);
                float selfDamage = ExplosionDamage.calculateSelfDamage(vector, pos2, pos3);
                float damageScore = CrystalActionPlanner.scoreDamage(enemyDamage, selfDamage, this.player, this.targetBounds, vector);
                if (!this.rejectDamage(ActionType.DIG, pos4, pos, vector, enemyDamage, selfDamage, damageScore)) {
                    DigPlan preferredDig = new DigPlan(
                        posList, 
                        pos, 
                        breakTicks, 
                        active, 
                        enemyDamage, 
                        selfDamage, 
                        damageScore, 
                        pos2 != null, 
                        streamFlood);
                    this.recordCandidate(pos4, ActionType.DIG, Verdict.CANDIDATE, enemyDamage, selfDamage, preferredDig.score());
                    if (this.digPlans != null) {
                        this.digPlans.add(preferredDig);
                    }
                    if (this.isPreferredBase(pos)) {
                        if (preferredDig.betterThan(this.preferredDig)) {
                            this.preferredDig = preferredDig;
                        }
                    } else if (preferredDig.betterThan(this.fallbackDig)) {
                        this.fallbackDig = preferredDig;
                    }
                }
            }
        }

        private float remainingBreakTicks(BlockPos pos, BlockState blockState) {
            float var3 = MiningController.estimateBreakTicks(blockState, pos);
            if (pos.equals(this.context.miningPos())) {
                var3 *= 1.0F - Mth.clamp(this.context.digProgress(), 0.0F, 1.0F);
            }
            return var3;
        }

        private TargetPlan clearingPlan() {
            TargetPlan targetPlan = this.itemClearance.findClearingPlan(this.blockingItem, this.blockedBase);
            return targetPlan == null ? null : new TargetPlan(
                targetPlan.action(), 
                targetPlan.pos(), 
                targetPlan.base(), 
                null, 
                targetPlan.enemyDamage(), 
                targetPlan.selfDamage(), 
                this.blockedBase);
        }

        private void markChosen(TargetPlan targetPlan) {
            if (targetPlan != null && targetPlan.pos() != null && this.candidates != null) {
                for (int index = 0; index < this.candidates.size(); index++) {
                    Candidate candidate = this.candidates.get(index);
                    if (!candidate.verdict()
                        .isRejected() && 
                        candidate.action() == targetPlan.action() && 
                        candidate.pos()
                        .equals(targetPlan.pos())) {
                        this.candidates.set(index, new Candidate(
                            candidate.pos(), 
                            candidate.action(), 
                            Verdict.CHOSEN, 
                            candidate.enemyDamage(), 
                            candidate.selfDamage(), 
                            candidate.score()));
                        return;
                    }
                }
            }
        }

        private TargetPlan bestPlan() {
            TargetPlan targetPlan = this.bestPlacementOrDig();
            if (targetPlan == null) {
                targetPlan = this.fallbackCrystalCandidates.bestPlan();
            }
            if (targetPlan == null) {
                targetPlan = this.fallbackObsidianCandidates.bestPlan();
            }
            if (this.shouldClearItem(targetPlan)) {
                TargetPlan targetPlan2 = this.clearingPlan();
                if (targetPlan2 != null) {
                    targetPlan = targetPlan2;
                }
            }
            this.markChosen(targetPlan);
            if (this.digPlans != null) {
                ArrayList<DigCandidate> entries = new ArrayList(this.digPlans.size());
                for (int index = 0; index < this.digPlans.size(); index++) {
                    DigPlan digPlan = this.digPlans.get(index);
                    entries.add(digPlan.toCandidate(targetPlan != null && 
                        targetPlan.action() == ActionType.DIG && 
                        digPlan.blocks.get(0)
                        .equals(targetPlan.pos()) && 
                        digPlan.base.equals(targetPlan.base())));
                }
                CrystalActionPlanner.entries = entries;
            }
            return targetPlan;
        }

        private void evaluateDig(BlockPos pos, BlockState blockState, Vec3 vector) {
            if (this.deferred.deferring()) {
                BlockPos pos2 = pos.immutable();
                this.deferred.defer(() -> this.evaluateDig(pos2, blockState, vector));
            } else {
                BlockPos pos3 = pos.above();
                BlockState blockState2 = ExplosionDamage.planningBlockState(pos3);
                boolean var6 = !ExplosionDamage.isPlaceableSupport(blockState);
                if (!var6 || this.params.canPlaceObsidian()) {
                    ArrayList<BlockPos> posList = new ArrayList(2);
                    if (!blockState2.isAir()) {
                        posList.add(pos3);
                    }
                    if (var6 && !blockState.canBeReplaced()) {
                        posList.add(pos);
                    }
                    if (!posList.isEmpty()) {
                        BlockPos pos4 = (BlockPos) posList.get(0);
                        if (CrystalActionPlanner.hasCachedBlockingNonItem(pos3)) {
                            this.recordCandidate(pos4, ActionType.DIG, Verdict.ENTITY_ABOVE, 0.0F, 0.0F, 0.0F);
                        } else {
                            float breakTicks = 0.0F;
                            boolean active = false;
                            for (int index = 0; index < posList.size(); index++) {
                                BlockPos pos5 = (BlockPos) posList.get(index);
                                BlockState blockState3 = pos5.equals(pos3) ? blockState2 : blockState;
                                Verdict verdict = this.digVerdict(pos5, blockState3, posList.subList(0, index));
                                if (verdict != null) {
                                    this.recordCandidate(pos4, ActionType.DIG, verdict, 0.0F, 0.0F, 0.0F);
                                    return;
                                }
                                breakTicks += this.remainingBreakTicks(pos5, blockState3);
                                if (pos5.equals(this.context.miningPos())) {
                                    active = true;
                                }
                            }
                            FloodState floodState = CrystalActionPlanner.floodState(pos, posList);
                            if (floodState == FloodState.CELL) {
                                this.recordCandidate(pos4, ActionType.DIG, Verdict.FLOODS, 0.0F, 0.0F, 0.0F);
                            } else if (var6 && 
                                ExplosionDamage.findPlacementFace(
                                pos, 
                                this.eye, 
                                this.params.placeRange(), 
                                this.params.placeThroughWalls(), 
                                posList) == null) {
                                this.recordCandidate(pos4, ActionType.DIG, Verdict.NO_FACE, 0.0F, 0.0F, 0.0F);
                            } else {
                                boolean var17 = !var6 && 
                                    !this.params.placeThroughWalls() && 
                                    !ExplosionDamage.isSupportVisible(pos, this.eye, this.params.placeRange(), posList);
                                if (!var17 && this.isVisibleAfterDig(pos, posList)) {
                                    BlockPos pos6 = var6 ? pos : null;
                                    BlockPos pos7 = blockState2.isAir() ? null : pos3;
                                    this.offerDig(posList, pos, breakTicks, active, vector, pos6, pos7, floodState == FloodState.STREAM);
                                } else {
                                    this.recordCandidate(pos4, ActionType.DIG, Verdict.NOT_VISIBLE, 0.0F, 0.0F, 0.0F);
                                }
                            }
                        }
                    }
                }
            }
        }

        private boolean shouldClearItem(TargetPlan targetPlan) {
            if (this.blockingItem == null) {
                return false;
            } else if (!this.preferImmediate && targetPlan != null) {
                return targetPlan.action() != ActionType.DIG && 
                    targetPlan.action() != ActionType.AWAIT ? this.clearanceScore > this.selectedScore + 5.0F : true;
            } else {
                return true;
            }
        }

        private TargetPlan bestPlacement() {
            float selectedScore = this.preferredCandidates.bestScore();
            if (selectedScore != -Float.MAX_VALUE) {
                this.selectedScore = selectedScore;
                return this.preferredCandidates.bestPlan();
            } else {
                float var2 = this.crystalCandidates.bestScore();
                float var3 = this.obsidianCandidates.bestScore();
                if (var2 == -Float.MAX_VALUE && var3 == -Float.MAX_VALUE) {
                    return null;
                } else {
                    float var4 = var3 - 3.0F;
                    this.selectedScore = Math.max(var2, var4);
                    return var2 >= var4 ? this.crystalCandidates.bestPlan() : this.obsidianCandidates.bestPlan();
                }
            }
        }

        private Verdict digVerdict(BlockPos pos, BlockState blockState, List<BlockPos> posList) {
            if (this.context != null && this.context.allowDig()) {
                if (this.context.pendingPlacements() != null && this.context.pendingPlacements().contains(pos)) {
                    return Verdict.UNCONFIRMED;
                } else if (this.isReserved(pos)) {
                    return Verdict.RESERVED;
                } else if (!ExplosionDamage.isSolidBreakableBlock(blockState)) {
                    return Verdict.CANT_DIG;
                } else if (ExplosionDamage.isFallingBlockUnstable(pos, blockState)) {
                    return Verdict.CANT_DIG;
                } else if (this.context.blacklist() != null && this.context.blacklist().contains(pos)) {
                    return Verdict.CANT_DIG;
                } else if (this.context.obsidianHistory() != null && this.context.obsidianHistory().contains(pos)) {
                    return Verdict.CANT_DIG;
                } else if (MiningController.estimateBreakTicks(blockState, pos) > 400.0F) {
                    return Verdict.CANT_DIG;
                } else if (this.params.digThroughWalls()) {
                    return ExplosionDamage.distanceSquaredToBlock(this.eye, pos) <= this.placeRangeSquared ? null : Verdict.OUT_OF_REACH;
                } else {
                    return ExplosionDamage.isSupportVisible(pos, this.eye, this.params.placeRange(), posList) ? null : Verdict.NOT_VISIBLE;
                }
            } else {
                return Verdict.CANT_DIG;
            }
        }

        private void evaluateCrystal(BlockPos pos, Vec3 vector, boolean var3) {
            BlockPos pos2 = pos.above();
            if (ExplosionDamage.planningBlockState(pos2).isAir()) {
                CellOccupancy cellOccupancy = CrystalActionPlanner.cellOccupancy(pos2);
                if (cellOccupancy == CellOccupancy.BLOCKED) {
                    this.considerItemClearance(pos, CrystalActionPlanner.blockingItemAbove(pos2), ActionType.PLACE_CRYSTAL, vector);
                } else {
                    boolean var6 = !this.params.placeThroughWalls() && 
                        !ExplosionDamage.isSupportVisible(pos, this.eye, this.params.placeRange());
                    VisibilityResult visibilityResult = var6 ? null : this.crystalVisibility(pos);
                    if (visibilityResult != null && visibilityResult.visible()) {
                        float enemyDamage = ExplosionDamage.calculateDamage(vector, this.player, this.targetBounds);
                        this.offerPlacement(
                            ActionType.PLACE_CRYSTAL, 
                            pos, 
                            vector, 
                            enemyDamage, 
                            ExplosionDamage.calculateSelfDamage(vector, null, null), 
                            cellOccupancy, 
                            var3);
                    } else {
                        this.recordCandidate(pos, ActionType.PLACE_CRYSTAL, Verdict.NOT_VISIBLE, 0.0F, 0.0F, 0.0F);
                        if (var3) {
                            this.considerVisibilityDig(pos, vector, false, visibilityResult);
                        }
                    }
                }
            }
        }

        private TargetPlan bestPlacementOrDig() {
            TargetPlan targetPlan = this.bestPlacement();
            DigPlan digPlan = this.preferredDig != null ? this.preferredDig : this.fallbackDig;
            if (digPlan == null) {
                return targetPlan;
            } else if (targetPlan != null && !digPlan.reducesSelfDamage(targetPlan)) {
                return targetPlan;
            } else {
                this.selectedScore = digPlan.score();
                return digPlan.toPlan();
            }
        }
    }

    public record SolverContext(boolean allowDig, Set<BlockPos> blacklist, Set<BlockPos> obsidianHistory, BlockPos miningPos, float digProgress, float targetSpeed, BlockPos preferredBase, Set<BlockPos> pendingPlacements, int awaitTicks) {
    }

    public record SolverParams(float placeRange, float explodeRange, float minEnemyDamage, float maxSelfDamage, float selfHealthLimit, boolean canPlaceCrystal, boolean canPlaceObsidian, boolean placeThroughWalls, boolean digThroughWalls, boolean explodeThroughWalls, List<? extends LivingEntity> friends, boolean matrixSearch, BlockPos committedBase, Object reservationOwner, List<ItemEntity> protectedItems) {
    }

    public record TargetPlan(ActionType action, BlockPos pos, BlockPos base, EndCrystal crystal, float enemyDamage, float selfDamage, BlockPos clears) {
    }

    public static enum Verdict {

        CHOSEN("выбрано"),
        CANDIDATE("кандидат"),
        AWAIT("ждём дроп"),
        OUT_OF_REACH("вне дальности взрыва"),
        LOW_CEILING("потолок урона"),
        NO_SUPPORT("нет опоры"),
        CELL_NOT_AIR("клетка занята блоком"),
        BLOCKED("сущность мешает"),
        NOT_VISIBLE("не видно"),
        NO_FACE("нет грани"),
        CANT_DIG("не выкопать"),
        STALLED("постановка не удалась"),
        UNCONFIRMED("ждём сервер"),
        TARGET_MOVING("цель убежит"),
        ENTITY_ABOVE("кто-то стоит"),
        LOW_DAMAGE("мало урона"),
        SELF_DAMAGE("много себе"),
        FRIEND_DAMAGE("заденет друга"),
        RESOURCE_DAMAGE("заденет ресурсы"),
        RESERVED("занято другим модулем"),
        FLOODS("зальёт водой");

        public final String text;

        // $VF: synthetic field
        public boolean isRejected() {
            return this != CHOSEN && this != CANDIDATE && this != AWAIT;
        }

        private Verdict(String text) {
            this.text = text;
        }
    }
}
