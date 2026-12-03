package klodovka.klaifmvp.rotation;

import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.EventBus;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.event.player.PlayerTickEvent.Phase;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;

public class RotationController implements MinecraftAccess {

    public static final RotationController INSTANCE = new RotationController();

    private Rotation targetRotation;

    private int idleTicks;

    private float currentYawSpeed;

    private int currentPriority;

    private RotationPhase currentTask = RotationPhase.IDLE;

    private int currentTimeout;

    private float currentPitchSpeed;

    private float currentPitchReturnSpeed;

    private float currentYawReturnSpeed;

    @Subscribe
    public void onEventTick(PlayerTickEvent event) {
        if (event.getPhase() == Phase.PRE) {
            if (this.currentTask == RotationPhase.AIM && this.idleTicks > this.currentTimeout) {
                this.currentTask = RotationPhase.RESET;
            }
            if (this.currentTask == RotationPhase.RESET) {
                this.resetRotation();
            }
            this.idleTicks++;
        }
    }

    private void resetRotation() {
        Rotation rotation = new Rotation(RotationManager.getFreeYaw(), RotationManager.getFreePitch());
        if (this.updateRotation(rotation, this.currentYawReturnSpeed, this.currentPitchReturnSpeed)) {
            this.stopRotation();
        }
    }

    public static void update(
        Rotation rotation, 
        float currentYawSpeed, 
        float currentYawReturnSpeed, 
        int currentTimeout, 
        int currentPriority) {
        update(
            rotation, 
            currentYawSpeed, 
            currentYawSpeed, 
            currentYawReturnSpeed, 
            currentYawReturnSpeed, 
            currentTimeout, 
            currentPriority, 
            false);
    }

    public static Vec2 applySensitivityPatch(Vec2 vector, Vec2 vector2) {
        if (mc.options == null) {
            return vector;
        } else {
            double var2 = mc.options.sensitivity().get();
            double var4 = Math.pow(var2 * 0.6 + 0.2, 3.0) * 8.0 * 0.15;
            double var6 = vector2.x;
            double var8 = vector2.y;
            double var10 = vector.x;
            double var12 = vector.y;
            double var14 = Math.round((var10 - var6) / var4) * var4;
            double var16 = Math.round((var12 - var8) / var4) * var4;
            return new Vec2((float) (var6 + var14), (float) (var8 + var16));
        }
    }

    public static void update(
        Rotation targetRotation, 
        float currentYawSpeed, 
        float currentPitchSpeed, 
        float currentYawReturnSpeed, 
        float currentPitchReturnSpeed, 
        int currentTimeout, 
        int currentPriority, 
        boolean var7) {
        RotationController rotationController = INSTANCE;
        if (rotationController.currentPriority <= currentPriority) {
            if (rotationController.currentTask == RotationPhase.IDLE && !var7) {
                RotationManager.setActive(true);
            }
            rotationController.currentYawSpeed = currentYawSpeed;
            rotationController.currentPitchSpeed = currentPitchSpeed;
            rotationController.currentYawReturnSpeed = currentYawReturnSpeed;
            rotationController.currentPitchReturnSpeed = currentPitchReturnSpeed;
            rotationController.currentTimeout = currentTimeout;
            rotationController.currentPriority = currentPriority;
            rotationController.currentTask = RotationPhase.AIM;
            rotationController.targetRotation = targetRotation;
            rotationController.updateRotation(targetRotation, currentYawSpeed, currentPitchSpeed);
        }
    }

    public Rotation getTargetRotation() {
        return this.targetRotation;
    }

    private boolean updateRotation(Rotation rotation, float var2, float var3) {
        LocalPlayer player = mc.player;
        if (player == null) {
            return false;
        } else {
            Rotation rotation2 = new Rotation(player.getYRot(), player.getXRot());
            float var6 = Mth.wrapDegrees(rotation.getYaw() - rotation2.getYaw());
            float var7 = rotation.getPitch() - rotation2.getPitch();
            float var8 = Math.abs(var6) + Math.abs(var7);
            float var9 = var8 == 0.0F ? 0.0F : Math.abs(var6 / var8) * var2;
            float var10 = var8 == 0.0F ? 0.0F : Math.abs(var7 / var8) * var3;
            Vec2 vector = applySensitivityPatch(new Vec2(player.getYRot() + Mth.clamp(var6, -var9, var9), Mth.clamp(player.getXRot() + Mth.clamp(var7, -var10, var10), -89.0F, 89.0F)), new Vec2(player.getYRot(), player.getXRot()));
            player.setYRot(vector.x);
            player.setXRot(vector.y);
            player.yHeadRot = vector.x;
            player.yBodyRot = vector.x;
            this.idleTicks = 0;
            Rotation rotation3 = new Rotation(player.getYRot(), player.getXRot());
            return rotation3.getDelta(rotation) < (this.currentTask == RotationPhase.RESET ? Math.hypot(this.currentYawReturnSpeed, this.currentPitchReturnSpeed) : Math.hypot(this.currentYawSpeed, this.currentPitchSpeed));
        }
    }

    public static RotationController getInstance() {
        return INSTANCE;
    }

    public static void update(
        Rotation rotation, 
        float currentYawSpeed, 
        float currentPitchSpeed, 
        float currentYawReturnSpeed, 
        int currentTimeout, 
        int currentPriority) {
        update(
            rotation, 
            currentYawSpeed, 
            currentPitchSpeed, 
            currentYawReturnSpeed, 
            currentYawReturnSpeed, 
            currentTimeout, 
            currentPriority, 
            false);
    }

    public void stopRotation() {
        this.currentTask = RotationPhase.IDLE;
        this.currentPriority = 0;
        RotationManager.clearToFreeLook();
    }

    public boolean isRotating() {
        return this.currentTask != RotationPhase.IDLE;
    }

    public RotationPhase getCurrentTask() {
        return this.currentTask;
    }

    public static void update(Rotation rotation, float currentYawSpeed, int currentTimeout, int currentPriority) {
        update(rotation, currentYawSpeed, currentYawSpeed, 360.0F, 360.0F, currentTimeout, currentPriority, false);
    }

    public RotationController() {
        this.targetRotation = new Rotation(0.0F, 0.0F);
        EventBus.subscribe(this);
    }
}
