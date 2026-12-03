package klodovka.klaifmvp.combat;

public final class InteractionBudget {

    private boolean interaction;

    private long blockUses;

    private long attacks;

    private boolean movement;

    public void attackSent() {
        this.attacks++;
        this.interactionSent();
    }

    public void blockUseSent() {
        this.blockUses++;
        this.interactionSent();
    }

    public void tickEnded() {
        this.movement = false;
        this.interaction = false;
    }

    public void movementSent() {
        this.movement = true;
    }

    public long blockUsesSent() {
        return this.blockUses;
    }

    public long attacksSent() {
        return this.attacks;
    }

    public void interactionSent() {
        this.interaction = true;
    }

    public boolean canAct() {
        return !this.movement && !this.interaction;
    }
}
