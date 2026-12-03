package klodovka.klaifmvp.event.player;

import lombok.Generated;
import klodovka.klaifmvp.event.CancellableEvent;

public final class PlayerMotionEvent extends CancellableEvent {

    private float pitch;

    private boolean onGround;

    private double z;

    private float yaw;

    private boolean sneaking;

    private double y;

    private boolean sprinting;

    private double x;

    @Generated
    public void setY(double y) {
        this.y = y;
    }

    @Generated
    public double getY() {
        return this.y;
    }

    @Generated
    public boolean isSneaking() {
        return this.sneaking;
    }

    @Generated
    public void setX(double x) {
        this.x = x;
    }

    @Generated
    public void setSneaking(boolean sneaking) {
        this.sneaking = sneaking;
    }

    @Generated
    public float getYaw() {
        return this.yaw;
    }

    @Generated
    public double getX() {
        return this.x;
    }

    @Generated
    public double getZ() {
        return this.z;
    }

    public PlayerMotionEvent(double x, double y, double z, float yaw, float pitch, boolean onGround, boolean sneaking, boolean sprinting) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
        this.onGround = onGround;
        this.sneaking = sneaking;
        this.sprinting = sprinting;
    }

    @Generated
    public boolean isSprinting() {
        return this.sprinting;
    }

    @Generated
    public void setYaw(float yaw) {
        this.yaw = yaw;
    }

    @Generated
    public void setSprinting(boolean sprinting) {
        this.sprinting = sprinting;
    }

    @Generated
    public void setZ(double z) {
        this.z = z;
    }

    @Generated
    public boolean isOnGround() {
        return this.onGround;
    }

    @Generated
    public float getPitch() {
        return this.pitch;
    }

    @Generated
    public void setPitch(float pitch) {
        this.pitch = pitch;
    }

    @Generated
    public void setOnGround(boolean onGround) {
        this.onGround = onGround;
    }
}
