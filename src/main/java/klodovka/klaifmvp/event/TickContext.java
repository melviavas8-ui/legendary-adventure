package klodovka.klaifmvp.event;

import lombok.Generated;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;

public final class TickContext {

    private ClientLevel level;

    private Entity closestAttackableTarget;

    private LocalPlayer player;

    private boolean worldReady;

    private boolean closestAttackableResolved;

    private Minecraft client;

    private double closestAttackableDistance = Double.POSITIVE_INFINITY;

    @Generated
    public boolean isClosestAttackableResolved() {
        return this.closestAttackableResolved;
    }

    @Generated
    public double getClosestAttackableDistance() {
        return this.closestAttackableDistance;
    }

    public TickContext begin(Minecraft client) {
        this.client = client;
        this.player = client.player;
        this.level = client.level;
        this.worldReady = this.player != null && this.level != null;
        this.closestAttackableResolved = false;
        this.closestAttackableTarget = null;
        this.closestAttackableDistance = Double.POSITIVE_INFINITY;
        return this;
    }

    @Generated
    public boolean isWorldReady() {
        return this.worldReady;
    }

    @Generated
    public ClientLevel getLevel() {
        return this.level;
    }

    @Generated
    public Minecraft getClient() {
        return this.client;
    }

    @Generated
    public Entity getClosestAttackableTarget() {
        return this.closestAttackableTarget;
    }

    @Generated
    public LocalPlayer getPlayer() {
        return this.player;
    }
}
