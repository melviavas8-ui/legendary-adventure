package klodovka.klaifmvp.module.impl.movement;

import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.DisconnectEvent;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.input.KeyboardMovementEvent;
import klodovka.klaifmvp.inventory.InventoryActionManager;
import klodovka.klaifmvp.mixin.ClientInputAccessor;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.player.FreeCamModule;
import klodovka.klaifmvp.rotation.FlightAimGeometry;
import klodovka.klaifmvp.rotation.SentMovementState;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public final class DragonFlyModule extends Module implements MinecraftAccess {

    private static final String MODULE_NAME = "DragonFly";

    private boolean wasFlying;

    private LocalPlayer player;

    private ClientLevel world;

    public static DragonFlyModule instance;

    public void updateFlight() {
        if (this.player != mc.player || this.world != mc.level) {
            this.resetState();
            this.player = mc.player;
            this.world = mc.level;
        }
        if (this.isEnabled() && this.player != null && this.world != null) {
            if (!this.player.isAlive() || this.player.isPassenger() || this.isMovementControlledElsewhere()) {
                this.wasFlying = false;
            } else if (!this.player.getAbilities().flying) {
                if (this.wasFlying) {
                    this.player.setDeltaMovement(Vec3.ZERO);
                }
                this.wasFlying = false;
            } else {
                this.wasFlying = true;
                this.suppressVanillaMovementInput();
                this.player.setSprinting(false);
                this.player.setDeltaMovement(FlightAimGeometry.flightVelocity(this.player.getYRot(), axisDirection(mc.options.keyUp.isDown(), mc.options.keyDown.isDown()), axisDirection(mc.options.keyLeft.isDown(), mc.options.keyRight.isDown()), axisDirection(mc.options.keyJump.isDown(), mc.options.keyShift.isDown())));
            }
        }
    }

    @Subscribe(priority = -200)
    public void onInputUpdate(KeyboardMovementEvent event) {
        if (this.shouldOverrideMovement()) {
            event.clearMovement(true, false);
            this.updateFlight();
        }
    }

    @Subscribe
    public void onClientReset(DisconnectEvent event) {
        this.resetState();
    }

    private boolean isMovementControlledElsewhere() {
        if (!FreeCamModule.isActive() && !InventoryActionManager.shouldStopMovement()) {
            SpearExploitModule enabled = ModuleManager.INSTANCE.getEnabled(SpearExploitModule.class);
            return enabled != null && enabled.isControllingMovement();
        } else {
            return true;
        }
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        this.updateFlight();
    }

    public DragonFlyModule() {
        super("DragonFly", "Normalized movement during ability flight", ModuleCategory.MOVEMENT, -1);
        SentMovementState.initialize();
        instance = this;
    }

    private static int axisDirection(boolean var0, boolean var1) {
        return (var0 ? 1 : 0) - (var1 ? 1 : 0);
    }

    private boolean shouldOverrideMovement() {
        return this.isEnabled() && 
            mc.player != null && 
            mc.level != null && 
            mc.player.isAlive() && 
            !mc.player.isPassenger() && 
            mc.player.getAbilities().flying && 
            !this.isMovementControlledElsewhere();
    }

    @Override
    public void onDisable() {
        if (this.wasFlying && 
            this.player == mc.player && 
            this.world == mc.level && 
            this.player != null && 
            this.player.getAbilities().flying && 
            !this.isMovementControlledElsewhere()) {
            this.player.setDeltaMovement(Vec3.ZERO);
        }
        this.resetState();
    }

    @Subscribe
    public void onContextReset(WorldLeaveEvent event) {
        this.resetState();
    }

    private void resetState() {
        this.wasFlying = false;
        this.player = null;
        this.world = null;
    }

    private void suppressVanillaMovementInput() {
        ClientInput clientInput = mc.player.input;
        clientInput.keyPresses = new Input(false, false, false, false, clientInput.keyPresses.jump(), false, false);
        ((ClientInputAccessor) clientInput).daamky$setMoveVector(Vec2.ZERO);
    }
}
