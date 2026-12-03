package klodovka.klaifmvp.combat;

public final class SprintReset {

    private boolean waitingForSprintSync;

    private int cooldown;

    private boolean suppressSprint;

    public boolean canAttack() {
        return this.cooldown == 0 && !this.waitingForSprintSync;
    }

    public void reset() {
        this.cooldown = 0;
        this.waitingForSprintSync = false;
        this.suppressSprint = false;
    }

    public boolean suppressSprint() {
        return this.suppressSprint;
    }

    public void sprintSynchronized() {
        this.waitingForSprintSync = false;
    }

    public void tick() {
        if (this.cooldown > 0) {
            this.cooldown--;
        }
        this.suppressSprint = false;
    }

    public boolean prepareSprintReset(boolean var1, boolean var2, boolean var3) {
        this.suppressSprint = var1 && var2 && this.cooldown <= 1;
        if (this.suppressSprint && var3) {
            this.waitingForSprintSync = true;
            return true;
        } else {
            return false;
        }
    }

    public void attacked() {
        this.cooldown = 10;
    }
}
