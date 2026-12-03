package klodovka.klaifmvp.util;

public final class ScriptedMovement {

    private boolean modernTickEnd;

    private boolean scriptedTick;

    private float pitch;

    private double x;

    private boolean movementSent;

    private double z;

    private double y;

    private int stableTicks;

    private boolean orderReady;

    private float yaw;

    public void markScriptedTick() {
        this.scriptedTick = true;
        this.stableTicks = 0;
    }

    public void reset(boolean modernTickEnd, double x, double y, double z, float yaw, float pitch) {
        this.modernTickEnd = modernTickEnd;
        this.scriptedTick = this.movementSent = this.orderReady = false;
        this.stableTicks = 0;
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
    }

    public boolean usesTickEnd() {
        return this.modernTickEnd;
    }

    public void movement(double x, double y, double z, float yaw, float pitch) {
        double var9 = x - this.x;
        double var11 = y - this.y;
        double var13 = z - this.z;
        if (var9 * var9 + var11 * var11 + var13 * var13 > 0.0025) {
            this.stableTicks = 0;
        } else if (!this.movementSent && !this.scriptedTick) {
            this.stableTicks = Math.min(2, this.stableTicks + 1);
        }
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
        this.movementSent = true;
        this.orderReady = !this.modernTickEnd;
    }

    public double z() {
        return this.z;
    }

    public float pitch() {
        return this.pitch;
    }

    public boolean canInteract() {
        return !this.scriptedTick && this.movementSent && this.orderReady && this.stableTicks >= 2;
    }

    public float yaw() {
        return this.yaw;
    }

    public void beginTick(boolean scriptedTick) {
        this.scriptedTick = scriptedTick;
        this.movementSent = this.orderReady = false;
    }

    public double y() {
        return this.y;
    }

    public void command() {
        this.orderReady = false;
    }

    public void scriptedMove(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.markScriptedTick();
    }

    public boolean isScriptedTick() {
        return this.scriptedTick;
    }

    public void tickEnd() {
        this.orderReady = true;
    }

    public double x() {
        return this.x;
    }
}
