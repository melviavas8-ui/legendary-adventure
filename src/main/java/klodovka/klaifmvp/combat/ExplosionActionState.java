package klodovka.klaifmvp.combat;

public final class ExplosionActionState {

    private int sentTick;

    private Action action;

    private int alignmentTick = Integer.MIN_VALUE;

    private boolean rejected;

    private boolean waiting;

    private boolean explosionConfirmed;

    public boolean timedOut(int var1) {
        return this.waiting && var1 - this.sentTick > 30;
    }

    public boolean alignmentTimedOut(int var1) {
        return this.alignmentTick != Integer.MIN_VALUE && var1 - this.alignmentTick >= 12;
    }

    public void startAlignment(int alignmentTick) {
        if (this.alignmentTick == Integer.MIN_VALUE) {
            this.alignmentTick = alignmentTick;
        }
    }

    public boolean keepsAim(int var1) {
        return this.action != Action.DONE && !this.timedOut(var1);
    }

    public boolean rejected() {
        return this.rejected;
    }

    public boolean explosionConfirmed() {
        return this.explosionConfirmed;
    }

    public Action action() {
        return this.action;
    }

    public void sent(int sentTick) {
        this.waiting = true;
        this.sentTick = sentTick;
        this.alignmentTick = Integer.MIN_VALUE;
    }

    public ExplosionActionState(boolean var1, int var2) {
        this.action = !var1 ? Action.PLACE : (var2 == 0 ? Action.CHARGE : Action.EXPLODE);
    }

    public boolean waiting() {
        return this.waiting;
    }

    public void confirm(boolean var1, int var2) {
        if (this.action != Action.DONE) {
            Action action = this.action;
            if (!var1) {
                if (this.action == Action.EXPLODE && this.waiting) {
                    this.explosionConfirmed = true;
                }
                if (this.action == Action.PLACE && this.waiting) {
                    this.rejected = true;
                }
                if (this.action != Action.PLACE || this.waiting) {
                    this.action = Action.DONE;
                    this.waiting = false;
                }
            } else if (var2 > 0) {
                if (this.action != Action.EXPLODE) {
                    this.action = Action.EXPLODE;
                    this.waiting = false;
                }
            } else if (this.action == Action.PLACE || this.action == Action.EXPLODE) {
                this.action = Action.CHARGE;
                this.waiting = false;
            }
            if (this.action != action) {
                this.alignmentTick = Integer.MIN_VALUE;
            }
        }
    }

    public static enum Action {

        PLACE, CHARGE, EXPLODE, DONE
    }
}
