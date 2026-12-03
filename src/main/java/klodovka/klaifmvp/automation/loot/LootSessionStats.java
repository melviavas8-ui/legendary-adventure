package klodovka.klaifmvp.automation.loot;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import klodovka.klaifmvp.automation.loot.LootStateMachine.Phase;

public final class LootSessionStats {

    private Phase phase = Phase.IDLE;

    private int cycles;

    private int itemsStored;

    private int deaths;

    private String target;

    private int food;

    private int chestsLooted;

    private long startedAtMillis;

    private int invisibility;

    private int homeWaitSeconds;

    private int valuablesCollected;

    private String lastAction;

    private int speed;

    private int activeAnarchy = -1;

    public synchronized void chestLooted(int var1) {
        this.chestsLooted++;
        this.valuablesCollected = this.valuablesCollected + Math.max(0, var1);
    }

    public synchronized void stored(int var1) {
        this.itemsStored = this.itemsStored + Math.max(0, var1);
    }

    public synchronized void supplies(int var1, int var2, int var3) {
        this.invisibility = Math.max(0, var1);
        this.food = Math.max(0, var2);
        this.speed = Math.max(0, var3);
    }

    public synchronized void died() {
        this.deaths++;
    }

    public synchronized void activeAnarchy(int activeAnarchy) {
        this.activeAnarchy = activeAnarchy;
    }

    public synchronized void phase(Phase phase, String var2) {
        this.phase = phase;
        this.lastAction = var2 != null && !var2.isBlank() ? var2 : phase.name();
        if (phase != Phase.HOME_WAIT) {
            this.homeWaitSeconds = 0;
        }
    }

    public synchronized void cycleComplete() {
        this.cycles++;
    }

    public LootSessionStats() {
        this.target = "-";
        this.lastAction = "Disabled";
    }

    public synchronized void start(long startedAtMillis) {
        this.startedAtMillis = startedAtMillis;
        this.phase = Phase.IDLE;
        this.activeAnarchy = -1;
        this.cycles = 0;
        this.chestsLooted = 0;
        this.valuablesCollected = 0;
        this.itemsStored = 0;
        this.deaths = 0;
        this.invisibility = 0;
        this.food = 0;
        this.speed = 0;
        this.homeWaitSeconds = 0;
        this.target = "-";
        this.lastAction = "Starting";
    }

    public synchronized void target(String var1) {
        this.target = var1 != null && !var1.isBlank() ? var1 : "-";
    }

    public synchronized Snapshot snapshot(long var1) {
        long uptimeMillis = this.startedAtMillis == 0L ? 0L : Math.max(0L, var1 - this.startedAtMillis);
        return new Snapshot(
            uptimeMillis, 
            this.phase, 
            this.activeAnarchy, 
            this.cycles, 
            this.chestsLooted, 
            this.valuablesCollected, 
            this.itemsStored, 
            this.deaths, 
            this.invisibility, 
            this.food, 
            this.speed, 
            this.homeWaitSeconds, 
            this.target, 
            this.lastAction);
    }

    public synchronized void homeWaitSeconds(int var1) {
        this.homeWaitSeconds = Math.max(0, var1);
    }

    public record Snapshot(long uptimeMillis, Phase phase, int activeAnarchy, int cycles, int chestsLooted, int valuablesCollected, int itemsStored, int deaths, int invisibility, int food, int speed, int homeWaitSeconds, String target, String lastAction) {

        public String formattedUptime() {
            Duration duration = Duration.ofMillis(Math.max(0L, this.uptimeMillis));
            long var2 = duration.toHours();
            long var4 = duration.toMinutesPart();
            long var6 = duration.toSecondsPart();
            return var2 > 0L ? "%02d:%02d:%02d".formatted(var2, var4, var6) : "%02d:%02d".formatted(var4, var6);
        }

        public Map<String, String> widgetData() {
            LinkedHashMap<String, String> map = new LinkedHashMap();
            map.put("Uptime", this.formattedUptime());
            map.put("Phase", this.phase.name());
            map.put("Anarchy", this.activeAnarchy < 0 ? "-" : Integer.toString(this.activeAnarchy));
            map.put("Cycles", Integer.toString(this.cycles));
            map.put("Chests", Integer.toString(this.chestsLooted));
            map.put("Valuables", Integer.toString(this.valuablesCollected));
            map.put("Stored", Integer.toString(this.itemsStored));
            map.put("Deaths", Integer.toString(this.deaths));
            map.put("Target", this.target);
            map.put("Supplies", "invis %d / food %d / speed %d".formatted(this.invisibility, this.food, this.speed));
            if (this.homeWaitSeconds > 0) {
                map.put("Arena wait", this.homeWaitSeconds + "s");
            }
            map.put("Action", this.lastAction);
            return Map.copyOf(map);
        }
    }
}
