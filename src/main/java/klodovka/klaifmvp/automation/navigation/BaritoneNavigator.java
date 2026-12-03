package klodovka.klaifmvp.automation.navigation;

import baritone.api.BaritoneAPI;
import baritone.api.IBaritone;
import baritone.api.Settings;
import baritone.api.Settings.Setting;
import baritone.api.pathing.goals.Goal;
import baritone.api.pathing.goals.GoalBlock;
import baritone.api.pathing.goals.GoalComposite;
import baritone.api.pathing.goals.GoalNear;
import baritone.api.selection.ISelection;
import baritone.api.utils.BetterBlockPos;
import java.awt.Color;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import klodovka.klaifmvp.automation.mining.MiningInventory;
import klodovka.klaifmvp.lifecycle.ExecutorShutdown;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

final class BaritoneNavigator implements Navigator {

    private BlockPos goal;

    private final Map<String, Object> saved = new LinkedHashMap<>();

    private int aoe;

    private ISelection selection;

    private NavigationPolicy options;

    private BlockPos boundMax;

    private BlockPos boundMin;

    @Override
    public synchronized void setMineBounds(BlockPos pos, BlockPos pos2) {
        this.removeSelection();
        this.boundMin = pos == null ? null : pos.immutable();
        this.boundMax = pos2 == null ? null : pos2.immutable();
        if (pos != null && pos2 != null) {
            this.selection = baritone().getSelectionManager().addSelection(BetterBlockPos.from(pos), BetterBlockPos.from(pos2));
            BaritoneAPI.getSettings().renderSelection.value = true;
        }
    }

    @Override
    public void setMineRenderColor(int var1) {
        if (this.options != null) {
            Settings settings = BaritoneAPI.getSettings();
            Color value = new Color(var1, true);
            settings.colorSelection.value = value;
            settings.colorSelectionPos1.value = value;
            settings.colorSelectionPos2.value = value;
        }
    }

    @Override
    public synchronized void begin(NavigationPolicy options) {
        Objects.requireNonNull(options);
        Settings settings = BaritoneAPI.getSettings();
        if (this.options == null) {
            for (String var4 : List.of(
                "allowBreak", 
                "allowBreakAnyway", 
                "allowPlace", 
                "allowSprint", 
                "freeLook", 
                "allowParkour", 
                "allowParkourAscend", 
                "allowParkourPlace", 
                "assumeSafeWalk", 
                "blockFreeLook", 
                "mineScanDroppedItems", 
                "blocksToDisallowBreaking", 
                "chunkCaching", 
                "renderCachedChunks", 
                "mineGoalUpdateInterval", 
                "mineMaxOreLocationsCount", 
                "mineDropLoiterDurationMSThanksLouca", 
                "exploreForBlocks", 
                "chatControl", 
                "chatControlAnyway", 
                "renderPath", 
                "renderGoal", 
                "renderSelection", 
                "colorSelection", 
                "colorSelectionPos1", 
                "colorSelectionPos2")) {
                Setting setting2 = setting(settings, var4);
                Object var6 = setting2.value;
                this.saved.put(var4, var6 instanceof List list ? new ArrayList(list) : var6);
            }
        }
        this.options = options;
        settings.allowBreak.value = options.strictBreakWhitelist() ? false : options.allowBreak();
        settings.allowBreakAnyway.value = options.strictBreakWhitelist() ? new ArrayList<>(MiningInventory.commonTunnelBlocks()) : this.list("allowBreakAnyway");
        settings.allowPlace.value = options.allowPlace();
        settings.allowSprint.value = options.allowSprint();
        settings.freeLook.value = true;
        settings.blockFreeLook.value = true;
        settings.mineScanDroppedItems.value = options.scanDroppedItems();
        settings.blocksToDisallowBreaking.value = this.list("blocksToDisallowBreaking");
        if (options.protectClimbables()) {
            for (Block block : List.of(Blocks.LADDER, Blocks.VINE, Blocks.SCAFFOLDING)) {
                if (!((List) settings.blocksToDisallowBreaking.value).contains(block)) {
                    ((List) settings.blocksToDisallowBreaking.value).add(block);
                }
            }
        }
        settings.chunkCaching.value = false;
        settings.renderCachedChunks.value = false;
        if (options.fastMining()) {
            settings.mineGoalUpdateInterval.value = 5;
            settings.mineMaxOreLocationsCount.value = 6;
            settings.mineDropLoiterDurationMSThanksLouca.value = 0L;
            settings.exploreForBlocks.value = false;
        } else {
            for (String var11 : List.of("mineGoalUpdateInterval", "mineMaxOreLocationsCount", "mineDropLoiterDurationMSThanksLouca", "exploreForBlocks")) {
                restore(setting(settings, var11), this.saved.get(var11));
            }
        }
        settings.chatControl.value = false;
        settings.chatControlAnyway.value = false;
        settings.renderPath.value = true;
        settings.renderGoal.value = true;
    }

    private static void restore(Setting setting, Object value) {
        setting.value = value;
    }

    BaritoneNavigator() {
        BaritoneAPI.getSettings().freeLook.value = true;
        BaritoneAPI.getSettings().blockFreeLook.value = true;
    }

    // $VF: Could not verify finally blocks. A semaphore variable has been added to preserve control flow.
    // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
    public void shutdown() throws ReflectiveOperationException {
        boolean var17 = false;
        try {
            var17 = true;
            this.end();
            var17 = false;
        } finally {
            if (var17) {
                Class type = baritone().getClass();
                Method[] methods = type.getMethods();
                int var11 = methods.length;
                int index = 0;
                while (true) {
                    if (index >= var11) {
                        ;
                    } else {
                        Method method = methods[index];
                        if (Modifier.isStatic(method.getModifiers()) && 
                            method.getParameterCount() == 0 && 
                            Executor.class.isAssignableFrom(method.getReturnType()) && 
                            method.invoke(null) instanceof ExecutorService executorService) {
                            ExecutorShutdown.stop(executorService, 3000L);
                        }
                        index++;
                    }
                }
            }
        }
        Class type2 = baritone().getClass();
        for (Method method2 : type2.getMethods()) {
            if (Modifier.isStatic(method2.getModifiers()) && 
                method2.getParameterCount() == 0 && 
                Executor.class.isAssignableFrom(method2.getReturnType()) && 
                method2.invoke(null) instanceof ExecutorService executorService2) {
                ExecutorShutdown.stop(executorService2, 3000L);
            }
        }
    }

    private void removeSelection() {
        if (this.selection != null) {
            baritone().getSelectionManager().removeSelection(this.selection);
            this.selection = null;
        }
    }

    @Override
    public String diagnostics() {
        return "official=1.20.0 session=" + (this.options != null) + " pathing=" + this.isPathing() + " mining=" + this.isMining() + " goal=" + this.goal + " bounds=" + this.boundMin + ":" + this.boundMax;
    }

    @Override
    public synchronized void cancel() {
        if (this.isAvailable()) {
            baritone().getPathingBehavior().cancelEverything();
        }
        this.goal = null;
    }

    @Override
    public synchronized void pathToAny(List<BlockPos> posList) {
        this.requireSession();
        if (posList.isEmpty()) {
            throw new IllegalArgumentException("No interaction positions");
        } else {
            this.goal = ((BlockPos) posList.getFirst()).immutable();
            Goal[] goals = posList.stream().map(GoalBlock::new).toArray(Goal[]::new);
            baritone().getCustomGoalProcess().setGoalAndPath(new GoalComposite(goals));
        }
    }

    // $VF: Removed empty exception range
    @Override
    public synchronized void end() {
        try {
            this.removeSelection();
            this.cancel();
        } finally {
            Settings settings = BaritoneAPI.getSettings();
            this.saved.forEach((var1, var2) -> restore(setting(settings, var1), var2));
            this.saved.clear();
            this.options = null;
            this.boundMin = this.boundMax = null;
            this.aoe = 0;
        }
    }

    @Override
    public synchronized void beginParkour() {
        this.begin(NavigationPolicy.walking());
        Settings settings = BaritoneAPI.getSettings();
        settings.allowParkour.value = true;
        settings.allowParkourAscend.value = true;
        settings.allowParkourPlace.value = false;
        settings.assumeSafeWalk.value = false;
        settings.allowBreakAnyway.value = new ArrayList();
    }

    @Override
    public synchronized void pathTo(BlockPos pos, int var2) {
        this.requireSession();
        this.goal = pos.immutable();
        baritone().getCustomGoalProcess().setGoalAndPath(new GoalNear(this.goal, Math.max(0, var2)));
    }

    @Override
    public void setMineAoeLevel(int var1) {
        this.aoe = Math.clamp((long) var1, 0, 2);
    }

    @Override
    public boolean isMining() {
        return this.isAvailable() && baritone().getMineProcess().isActive();
    }

    @Override
    public synchronized void mine(int var1, Block... blocks) {
        this.requireSession();
        if (blocks == null || blocks.length == 0) {
            throw new IllegalArgumentException("At least one target block is required");
        } else if (this.boundMin == null && this.options.mineSearchRadius() <= 0 && this.aoe <= 0) {
            if (this.options.strictBreakWhitelist()) {
                LinkedHashSet set = new LinkedHashSet<>(MiningInventory.commonTunnelBlocks());
                set.addAll(List.of(blocks));
                set.removeAll(List.of(Blocks.LADDER, Blocks.VINE, Blocks.SCAFFOLDING));
                BaritoneAPI.getSettings().allowBreakAnyway.value = new ArrayList(set);
            }
            this.goal = null;
            baritone().getMineProcess().mine(Math.max(0, var1), blocks);
        } else {
            throw new IllegalStateException("Официальный Baritone не поддерживает старые ограничения радиуса/региона и AoE добычи");
        }
    }

    private static IBaritone baritone() {
        return BaritoneAPI.getProvider().getPrimaryBaritone();
    }

    @Override
    public List<BlockPos> miningTargets() {
        return List.of();
    }

    // $VF: Removed empty exception range
    @Override
    public boolean isAvailable() {
        try {
            return baritone() != null;
        } catch (RuntimeException | LinkageError failure) {
            return false;
        }
    }

    @Override
    public boolean isPathing() {
        return this.isAvailable() && baritone().getPathingBehavior().isPathing();
    }

    // $VF: Removed empty exception range
    private static Setting<?> setting(Settings settings, String var1) {
        try {
            return (Setting<?>) Settings.class.getField(var1).get(settings);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Unsupported official Baritone setting: " + var1, failure);
        }
    }

    private void requireSession() {
        if (this.options == null || !this.isAvailable()) {
            throw new IllegalStateException("Navigation session has not started");
        }
    }

    private List<Block> list(String var1) {
        return new ArrayList<>((List) this.saved.get(var1));
    }

    @Override
    public Optional<Double> estimatedTicksToGoal() {
        return baritone().getPathingBehavior().estimatedTicksToGoal();
    }

    @Override
    public Optional<BlockPos> currentGoal() {
        return Optional.ofNullable(this.goal);
    }
}
