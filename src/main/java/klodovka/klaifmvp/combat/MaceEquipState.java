package klodovka.klaifmvp.combat;

public final class MaceEquipState {

    private long equippedAt;

    static final int EQUIP_TICKS = 10;

    private int equipTick;

    private int previousSlot;

    private int maceSlot = -1;

    private boolean usedThisFall;

    static final long EQUIP_NANOS = 500000000L;

    public int maceSlot() {
        return this.maceSlot;
    }

    public void restartCooldown(int equipTick, long equippedAt) {
        if (this.active()) {
            this.equipTick = equipTick;
            this.equippedAt = equippedAt;
        }
    }

    public void reset() {
        this.maceSlot = this.previousSlot = -1;
        this.usedThisFall = false;
    }

    public int finish(int var1) {
        int var2 = this.active() && var1 == this.maceSlot ? this.previousSlot : -1;
        this.maceSlot = this.previousSlot = -1;
        return var2;
    }

    public boolean ready(int var1, int var2, long var3) {
        return this.active() && var1 == this.maceSlot && var2 - this.equipTick >= 10 && var3 - this.equippedAt >= 500000000L;
    }

    public void begin(int maceSlot, int previousSlot, int equipTick, long equippedAt) {
        if (this.active() || this.usedThisFall) {
            throw new IllegalStateException("Mace already prepared for this fall");
        } else if (maceSlot >= 0 && maceSlot <= 8 && previousSlot >= 0 && previousSlot <= 8) {
            this.maceSlot = maceSlot;
            this.previousSlot = previousSlot;
            this.equipTick = equipTick;
            this.equippedAt = equippedAt;
            this.usedThisFall = true;
        } else {
            throw new IllegalArgumentException("Invalid hotbar slot");
        }
    }

    public MaceEquipState() {
        this.previousSlot = -1;
    }

    public boolean active() {
        return this.maceSlot >= 0;
    }

    public void observeFlight(boolean var1, double var2) {
        if (!this.active() && (var1 || var2 > 0.2)) {
            this.usedThisFall = false;
        }
    }

    public boolean canPrepare(double var1) {
        return !this.active() && !this.usedThisFall && Double.isFinite(var1) && var1 <= 0.12;
    }
}
