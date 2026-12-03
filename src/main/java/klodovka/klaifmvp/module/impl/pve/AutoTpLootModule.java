package klodovka.klaifmvp.module.impl.pve;

import klodovka.klaifmvp.automation.AutomationCoordinator.RevocationReason;
import klodovka.klaifmvp.automation.AutomationModule;
import klodovka.klaifmvp.automation.AutomationPriority;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.automation.mining.SavedViewRotation;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

public final class AutoTpLootModule extends AutomationModule {

    private Vec3 origin;

    public final NumberSetting acceleration;

    private long stateTick;

    public final NumberSetting targetTimeout;

    public final NumberSetting returnRadius;

    private final SavedViewRotation snapshot;

    public final NumberSetting maxSpeed;

    private ItemEntity target;

    private boolean controlledVelocity;

    public final NumberSetting range = this.register(new NumberSetting("Range", 128.0, 4.0, 256.0, 4.0, " blocks"));

    private State state;

    private long tick;

    private void seek(LocalPlayer player) {
        long var2 = Math.max(1L, this.targetTimeout.getValue().longValue() * 20L);
        if (this.target != null && this.target.isAlive() && this.tick - this.stateTick < var2) {
            this.accelerate(player, this.target.position());
        } else {
            this.transition(State.RETURNING);
        }
    }

    private void acquireTarget(Minecraft client, LocalPlayer player) {
        double var3 = this.range.getValue() * this.range.getValue();
        double var5 = var3;
        this.target = null;
        for (Entity entity : client.level.entitiesForRendering()) {
            if (entity instanceof ItemEntity target && target.isAlive() && target.onGround()) {
                double var10 = target.distanceToSqr(player);
                if (var10 <= var5) {
                    var5 = var10;
                    this.target = target;
                }
            }
        }
        if (this.target != null) {
            this.origin = player.position();
            this.transition(State.SEEKING);
        }
    }

    private void returnToOrigin(LocalPlayer player) {
        if (this.origin == null) {
            this.reset(true);
        } else {
            double var2 = player.position().distanceTo(this.origin);
            if (var2 <= this.returnRadius.getValue()) {
                this.reset(true);
            } else {
                this.accelerate(player, this.origin);
            }
        }
    }

    @Subscribe
    public void onPlayerTick(PlayerTickEvent event) {
        if (event.isPre()) {
            LocalPlayer player = event.getPlayer();
            Minecraft client = Minecraft.getInstance();
            this.tick++;
            if (player != null && client.level != null && player.isAlive() && player.getAbilities().flying) {
                this.snapshot.capture(player);
                switch(this.state) {
                    case RETURNING:
                        this.acquireTarget(client, player);
                        break;
                    case SEEKING:
                        this.seek(player);
                        break;
                    case IDLE:
                        this.returnToOrigin(player);
                }
            } else {
                this.reset(true);
            }
        }
    }

    public AutoTpLootModule() {
        super("AutoTpLoot", "Accelerates flight to the nearest grounded item and returns", -1, AutomationPriority.FEATURE, AutomationResource.MOVEMENT);
        this.maxSpeed = this.register(new NumberSetting("Max Speed", 35.0, 0.5, 35.0, 0.5, " blocks/tick"));
        this.acceleration = this.register(new NumberSetting("Acceleration", 0.5, 0.05, 1.0, 0.05, "x"));
        this.returnRadius = this.register(new NumberSetting("Return Radius", 0.5, 0.1, 2.0, 0.1, " blocks"));
        this.targetTimeout = this.register(new NumberSetting("Target Timeout", 15.0, 2.0, 60.0, 1.0, "s"));
        this.snapshot = new SavedViewRotation();
        this.state = State.IDLE;
    }

    @Override
    protected void onPvePreempted(RevocationReason revocationReason) {
        this.cleanup();
    }

    private void reset(boolean var1) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (var1 && this.controlledVelocity && player != null) {
            player.setDeltaMovement(Vec3.ZERO);
        }
        this.target = null;
        this.origin = null;
        this.state = State.IDLE;
        this.stateTick = this.tick;
        this.controlledVelocity = false;
    }

    private void accelerate(LocalPlayer player, Vec3 vector) {
        Vec3 vector2 = vector.subtract(player.position());
        double var4 = vector2.length();
        if (var4 <= 1.0E-6) {
            player.setDeltaMovement(Vec3.ZERO);
            this.controlledVelocity = true;
        } else {
            double var6 = Math.min(this.maxSpeed.getValue(), var4 * this.acceleration.getValue());
            player.setDeltaMovement(vector2.normalize().scale(var6));
            this.controlledVelocity = true;
        }
    }

    private void cleanup() {
        Minecraft client = Minecraft.getInstance();
        this.reset(true);
        this.snapshot.restore(client);
    }

    public ItemEntity getTarget() {
        return this.target;
    }

    @Override
    protected void onPveDisable() {
        this.cleanup();
    }

    @Override
    protected void onPveEnable() {
        this.reset(false);
        this.snapshot.capture(Minecraft.getInstance().player);
    }

    public State getState() {
        return this.state;
    }

    private void transition(State state) {
        this.state = state;
        this.stateTick = this.tick;
        if (state == State.RETURNING) {
            this.target = null;
        }
    }

    public static enum State {

        IDLE, SEEKING, RETURNING
    }
}
