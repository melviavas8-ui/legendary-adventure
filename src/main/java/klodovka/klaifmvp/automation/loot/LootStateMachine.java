package klodovka.klaifmvp.automation.loot;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import klodovka.klaifmvp.automation.StateMachine;

public final class LootStateMachine {

    private String lastReason;

    private final StateMachine<Phase> machine = new StateMachine<>(Phase.IDLE);

    private static final Map<Phase, Set<Phase>> ALLOWED = allowedTransitions();

    private static final Map<Phase, Long> DEFAULT_TIMEOUT_TICKS = Map.ofEntries(
        Map.entry(Phase.IDLE, Long.MAX_VALUE), 
        Map.entry(Phase.ENSURE_ANARCHY, 500L), 
        Map.entry(Phase.HOME_TO_WARDEN_CITY, 500L), 
        Map.entry(Phase.SEARCH_CHEST, 600L), 
        Map.entry(Phase.PATROL_CITY, 3600L), 
        Map.entry(Phase.MOVE_TO_CHEST, 1200L), 
        Map.entry(Phase.HOME_WAIT, 12000L), 
        Map.entry(Phase.RETURN_TO_CITY, 1200L), 
        Map.entry(Phase.OPEN_AND_LOOT, 600L), 
        Map.entry(Phase.PVP_HIDE, 3600L), 
        Map.entry(Phase.GO_TO_STORAGE, 3600L), 
        Map.entry(Phase.DEPOSIT_LOOT, 1800L), 
        Map.entry(Phase.RESTOCK, 1800L), 
        Map.entry(Phase.SELL_ITEMS, 12000L));

    public boolean move(Phase phase, String var2, long enteredTick) {
        Objects.requireNonNull(phase, "next");
        Phase phase2 = this.machine.state();
        if (phase2 == phase) {
            return false;
        } else if (!ALLOWED.getOrDefault(phase2, Set.of()).contains(phase)) {
            return false;
        } else {
            this.lastReason = var2 != null && !var2.isBlank() ? var2 : phase.name();
            return this.machine.transition(phase, enteredTick);
        }
    }

    public boolean timedOut(long var1) {
        return this.timedOut(var1, -1L);
    }

    public boolean depositFinished(boolean var1, boolean var2, long enteredTick) {
        Phase phase = var1 ? Phase.RESTOCK : (var2 ? Phase.SELL_ITEMS : Phase.IDLE);
        return this.move(phase, var1 ? "Restocking supplies" : (var2 ? "Selling deposited loot" : "Cycle complete"), enteredTick);
    }

    public boolean cityReady(long enteredTick) {
        return this.move(Phase.SEARCH_CHEST, "Warden city reached", enteredTick);
    }

    public boolean storageReady(long enteredTick) {
        return this.move(Phase.DEPOSIT_LOOT, "Storage reached", enteredTick);
    }

    public String lastReason() {
        return this.lastReason;
    }

    public boolean patrolFoundChest(long enteredTick) {
        return this.move(Phase.MOVE_TO_CHEST, "Patrol discovered a chest", enteredTick);
    }

    public boolean start(boolean var1, boolean var2, long enteredTick) {
        if (!var1) {
            this.lastReason = "Waiting for valid anarchy settings";
            return false;
        } else {
            return this.move(var2 ? Phase.GO_TO_STORAGE : Phase.ENSURE_ANARCHY, var2 ? "Supplies or stored loot require home" : "Starting loot rotation", enteredTick);
        }
    }

    public boolean rotateAnarchy(long enteredTick) {
        return this.move(Phase.ENSURE_ANARCHY, "Rotating to another loot anarchy", enteredTick);
    }

    public boolean timedOut(long var1, long var3) {
        long var5 = var3 > 0L ? var3 : DEFAULT_TIMEOUT_TICKS.getOrDefault(this.phase(), 1200L);
        return var5 != Long.MAX_VALUE && this.ticksInPhase(var1) >= var5;
    }

    public boolean dangerCleared(boolean var1, long enteredTick) {
        return this.move(var1 ? Phase.GO_TO_STORAGE : Phase.SEARCH_CHEST, var1 ? "Danger ended; preserving loot" : "Danger ended", enteredTick);
    }

    public boolean noChestFound(long enteredTick) {
        return this.move(Phase.PATROL_CITY, "No suitable chest is currently known", enteredTick);
    }

    public void failSafe(String var1, long enteredTick) {
        this.lastReason = var1 != null && !var1.isBlank() ? var1 : "Stopped safely";
        this.machine.transition(Phase.IDLE, enteredTick);
    }

    public boolean returnWindowReached(long enteredTick) {
        return this.move(Phase.RETURN_TO_CITY, "Chest return window reached", enteredTick);
    }

    public boolean chestReached(long enteredTick) {
        return this.move(Phase.OPEN_AND_LOOT, "Chest is in interaction range", enteredTick);
    }

    public boolean dangerDetected(long enteredTick) {
        if (this.machine.is(Phase.PVP_HIDE)) {
            return false;
        } else {
            this.lastReason = "Avoiding nearby danger";
            return this.machine.transition(Phase.PVP_HIDE, enteredTick);
        }
    }

    public boolean returnToCityHome(long enteredTick) {
        return this.move(Phase.HOME_TO_WARDEN_CITY, "Re-entering Warden city", enteredTick);
    }

    public boolean anarchyReady(long enteredTick) {
        return this.move(Phase.HOME_TO_WARDEN_CITY, "Loot anarchy selected", enteredTick);
    }

    public long enteredTick() {
        return this.machine.enteredTick();
    }

    public boolean sellFinished(long enteredTick) {
        return this.move(Phase.IDLE, "Selling complete", enteredTick);
    }

    public long ticksInPhase(long var1) {
        return this.machine.ticksInState(var1);
    }

    public boolean continueSearching(long enteredTick) {
        return this.move(Phase.SEARCH_CHEST, "Searching for another chest", enteredTick);
    }

    public boolean requestStorage(String var1, long enteredTick) {
        return this.move(Phase.GO_TO_STORAGE, var1, enteredTick);
    }

    public long transitionCount() {
        return this.machine.transitionCount();
    }

    public Phase phase() {
        return this.machine.state();
    }

    public void reset(long enteredTick) {
        this.machine.reset(enteredTick);
        this.lastReason = "Disabled";
    }

    public boolean chestSelected(int var1, int var2, long enteredTick) {
        Phase phase = var1 > Math.max(0, var2) ? Phase.HOME_WAIT : Phase.MOVE_TO_CHEST;
        return this.move(phase, phase == Phase.HOME_WAIT ? "Waiting safely for chest timer" : "Approaching selected chest", enteredTick);
    }

    public boolean restockFinished(boolean var1, long enteredTick) {
        return this.move(var1 ? Phase.SELL_ITEMS : Phase.IDLE, var1 ? "Supplies restored; selling loot" : "Cycle complete", enteredTick);
    }

    private static Map<Phase, Set<Phase>> allowedTransitions() {
        EnumMap<Phase, EnumSet<Phase>> map = new EnumMap<>(Phase.class);
        map.put(Phase.IDLE, EnumSet.of(Phase.ENSURE_ANARCHY, Phase.HOME_TO_WARDEN_CITY, Phase.GO_TO_STORAGE));
        map.put(Phase.ENSURE_ANARCHY, EnumSet.of(Phase.HOME_TO_WARDEN_CITY, Phase.GO_TO_STORAGE, Phase.IDLE, Phase.PVP_HIDE));
        map.put(Phase.HOME_TO_WARDEN_CITY, EnumSet.of(
            Phase.SEARCH_CHEST, 
            Phase.GO_TO_STORAGE, 
            Phase.ENSURE_ANARCHY, 
            Phase.IDLE, 
            Phase.PVP_HIDE));
        map.put(Phase.SEARCH_CHEST, EnumSet.of(
            Phase.PATROL_CITY, 
            Phase.MOVE_TO_CHEST, 
            Phase.HOME_WAIT, 
            Phase.GO_TO_STORAGE, 
            Phase.HOME_TO_WARDEN_CITY, 
            Phase.ENSURE_ANARCHY, 
            Phase.PVP_HIDE, 
            Phase.IDLE));
        map.put(Phase.PATROL_CITY, EnumSet.of(
            Phase.SEARCH_CHEST, 
            Phase.MOVE_TO_CHEST, 
            Phase.HOME_WAIT, 
            Phase.GO_TO_STORAGE, 
            Phase.HOME_TO_WARDEN_CITY, 
            Phase.ENSURE_ANARCHY, 
            Phase.PVP_HIDE, 
            Phase.IDLE));
        map.put(Phase.MOVE_TO_CHEST, EnumSet.of(
            Phase.OPEN_AND_LOOT, 
            Phase.SEARCH_CHEST, 
            Phase.HOME_WAIT, 
            Phase.GO_TO_STORAGE, 
            Phase.HOME_TO_WARDEN_CITY, 
            Phase.ENSURE_ANARCHY, 
            Phase.PVP_HIDE, 
            Phase.IDLE));
        map.put(Phase.HOME_WAIT, EnumSet.of(Phase.RETURN_TO_CITY, Phase.GO_TO_STORAGE, Phase.ENSURE_ANARCHY, Phase.PVP_HIDE, Phase.IDLE));
        map.put(Phase.RETURN_TO_CITY, EnumSet.of(
            Phase.MOVE_TO_CHEST, 
            Phase.SEARCH_CHEST, 
            Phase.GO_TO_STORAGE, 
            Phase.ENSURE_ANARCHY, 
            Phase.PVP_HIDE, 
            Phase.IDLE));
        map.put(Phase.OPEN_AND_LOOT, EnumSet.of(
            Phase.MOVE_TO_CHEST, 
            Phase.SEARCH_CHEST, 
            Phase.GO_TO_STORAGE, 
            Phase.HOME_TO_WARDEN_CITY, 
            Phase.ENSURE_ANARCHY, 
            Phase.PVP_HIDE, 
            Phase.IDLE));
        map.put(Phase.PVP_HIDE, EnumSet.of(
            Phase.SEARCH_CHEST, 
            Phase.GO_TO_STORAGE, 
            Phase.HOME_TO_WARDEN_CITY, 
            Phase.ENSURE_ANARCHY, 
            Phase.IDLE));
        map.put(Phase.GO_TO_STORAGE, EnumSet.of(Phase.DEPOSIT_LOOT, Phase.ENSURE_ANARCHY, Phase.PVP_HIDE, Phase.IDLE));
        map.put(Phase.DEPOSIT_LOOT, EnumSet.of(Phase.RESTOCK, Phase.SELL_ITEMS, Phase.ENSURE_ANARCHY, Phase.IDLE, Phase.PVP_HIDE));
        map.put(Phase.RESTOCK, EnumSet.of(Phase.SELL_ITEMS, Phase.ENSURE_ANARCHY, Phase.IDLE, Phase.PVP_HIDE));
        map.put(Phase.SELL_ITEMS, EnumSet.of(Phase.ENSURE_ANARCHY, Phase.IDLE, Phase.PVP_HIDE));
        return Map.copyOf(map);
    }

    public LootStateMachine() {
        this.lastReason = "Disabled";
    }

    public boolean recoverFromDeath(boolean var1, boolean var2, long enteredTick) {
        this.lastReason = var1 ? "Respawned; restoring supplies" : "Respawned; returning to /home warden";
        this.machine.transition(Phase.IDLE, enteredTick);
        if (var1) {
            return this.start(true, true, enteredTick);
        } else {
            return var2 ? this.move(Phase.HOME_TO_WARDEN_CITY, this.lastReason, enteredTick) : this.start(true, false, enteredTick);
        }
    }

    public static enum Phase {

        IDLE,
        ENSURE_ANARCHY,
        HOME_TO_WARDEN_CITY,
        SEARCH_CHEST,
        PATROL_CITY,
        MOVE_TO_CHEST,
        HOME_WAIT,
        RETURN_TO_CITY,
        OPEN_AND_LOOT,
        PVP_HIDE,
        GO_TO_STORAGE,
        DEPOSIT_LOOT,
        RESTOCK,
        SELL_ITEMS
    }
}
