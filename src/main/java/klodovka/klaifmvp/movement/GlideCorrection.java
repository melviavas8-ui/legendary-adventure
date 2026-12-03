package klodovka.klaifmvp.movement;

public final class GlideCorrection {

    private int timerFlip;

    private boolean flag;

    private int flagTicks;

    private boolean timerWasChanged;

    private float timerSpeed = 1.0F;

    public void clear() {
        this.flagTicks = this.timerFlip = 0;
        this.flag = this.timerWasChanged = false;
        this.timerSpeed = 1.0F;
    }

    public void timerSettingChanged() {
        this.timerSpeed = 1.0F;
        this.timerWasChanged = false;
    }

    public void tick(boolean var1, float var2, float var3) {
        if (this.flagTicks > 0) {
            this.flagTicks--;
        }
        if (!var1) {
            if (this.timerWasChanged) {
                this.timerSpeed = 1.0F;
                this.timerWasChanged = false;
            }
        } else {
            float var4 = this.timerFlip % 2 == 0 ? var2 : var3;
            this.timerSpeed = var4 > 0.0F ? var4 : 1.0F;
            this.timerWasChanged = true;
            this.timerFlip++;
        }
    }

    public float timerMultiplier() {
        return this.timerSpeed;
    }

    public boolean correctionLift() {
        return this.flagTicks >= 1;
    }

    public boolean replaceMovement(boolean var1) {
        boolean var2 = var1 && this.flagTicks == 0 && !this.flag;
        this.flag = false;
        return var2;
    }

    public void correction(boolean var1) {
        this.flagTicks = 2;
        this.flag = true;
        if (var1) {
            if (this.timerFlip % 2 == 1) {
                this.timerFlip++;
            }
            this.timerSpeed = 1.0F;
        }
    }
}
