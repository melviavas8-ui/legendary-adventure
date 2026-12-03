package klodovka.klaifmvp.combat;

public final class AttackBudget {

    private long receipts;

    private boolean attacked;

    private Object owner;

    public boolean canAttack(Object var1) {
        return this.owner != var1 || !this.attacked;
    }

    public void beginTick() {
        this.attacked = false;
    }

    public void sent(Object owner) {
        this.owner = owner;
        this.attacked = true;
        this.receipts++;
    }

    public long receipts() {
        return this.receipts;
    }

    public void reset() {
        this.owner = null;
        this.attacked = false;
    }
}
