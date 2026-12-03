package klodovka.klaifmvp.module.impl.player;

import lombok.Generated;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.DisconnectEvent;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.input.KeyboardMovementEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.CameraType;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec3;

public final class FreeCamModule extends Module implements MinecraftAccess {

    private float yaw;

    private final NumberSetting speedY;

    private float pitch;

    private Vec3 cameraPos;

    private Vec3 prevCameraPos;

    private final BooleanSetting freeze;

    private CameraType prevCameraType;

    private static FreeCamModule instance;

    private final NumberSetting speedXZ = this.register(new NumberSetting("Speed XZ", 1.0, 0.1, 5.0, 0.1, ""));

    private Vec3 initialPlayerPos;

    @Generated
    public float getPitch() {
        return this.pitch;
    }

    @Subscribe
    public void onGameTick(GameTickEvent event) {
        if (mc.player != null && mc.level != null) {
            this.prevCameraPos = this.cameraPos;
            if (this.screen() == null && this.cameraPos != null) {
                float var2 = 0.0F;
                float var3 = 0.0F;
                if (mc.options.keyUp.isDown()) {
                    var2++;
                }
                if (mc.options.keyDown.isDown()) {
                    var2--;
                }
                if (mc.options.keyLeft.isDown()) {
                    var3++;
                }
                if (mc.options.keyRight.isDown()) {
                    var3--;
                }
                double var4 = mc.options.keySprint.isDown() ? 1.75 : 1.0;
                double var6 = this.speedXZ.getValue() * var4;
                double var8 = this.speedY.getValue() * var4;
                double var10 = Math.toRadians(this.yaw);
                double var12 = Math.sin(var10);
                double var14 = Math.cos(var10);
                double var16 = (var2 * -var12 + var3 * var14) * var6;
                double var18 = (var2 * var14 + var3 * var12) * var6;
                double var20 = 0.0;
                if (mc.options.keyJump.isDown()) {
                    var20 += var8;
                }
                if (mc.options.keyShift.isDown()) {
                    var20 -= var8;
                }
                this.cameraPos = this.cameraPos.add(var16, var20, var18);
            }
            if (mc.player != null) {
                if (this.freeze.getValue()) {
                    mc.player.setDeltaMovement(Vec3.ZERO);
                    if (this.initialPlayerPos != null) {
                        mc.player.setPos(this.initialPlayerPos.x, this.initialPlayerPos.y, this.initialPlayerPos.z);
                    }
                } else if (mc.player.getAbilities().flying) {
                    mc.player.setDeltaMovement(Vec3.ZERO);
                }
            }
        } else {
            this.setEnabled(false);
        }
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        this.setEnabled(false);
    }

    public static boolean isActive() {
        return instance != null && instance.isEnabled();
    }

    public static void onMouseTurn(double var0, double var2) {
        if (isActive() && instance.cameraPos != null) {
            float var4 = (float) var2 * 0.15F;
            float var5 = (float) var0 * 0.15F;
            instance.pitch = Mth.clamp(instance.pitch + var4, -90.0F, 90.0F);
            instance.yaw += var5;
        }
    }

    public Vec3 getInterpolatedPos(float var1) {
        if (this.cameraPos == null) {
            return mc.player != null ? mc.player.getEyePosition() : Vec3.ZERO;
        } else {
            return this.prevCameraPos == null ? this.cameraPos : this.prevCameraPos.lerp(this.cameraPos, var1);
        }
    }

    @Override
    public void onEnable() {
        if (mc.player != null && mc.level != null) {
            this.prevCameraType = mc.options.getCameraType();
            if (this.prevCameraType.isFirstPerson()) {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            this.initialPlayerPos = mc.player.position();
            this.cameraPos = mc.player.getEyePosition();
            this.prevCameraPos = this.cameraPos;
            this.yaw = mc.player.getYRot();
            this.pitch = mc.player.getXRot();
            mc.player.setDeltaMovement(Vec3.ZERO);
            mc.player.xxa = 0.0F;
            mc.player.zza = 0.0F;
            if (mc.player.input != null) {
                mc.player.input.keyPresses = Input.EMPTY;
            }
        } else {
            this.setEnabled(false);
        }
    }

    @Override
    public void onDisable() {
        if (mc.options != null && this.prevCameraType != null) {
            mc.options.setCameraType(this.prevCameraType);
        }
        this.cameraPos = null;
        this.prevCameraPos = null;
        this.initialPlayerPos = null;
    }

    public FreeCamModule() {
        super("FreeCam", "Позволяет свободно перемещать камеру, пока игрок остаётся на месте", ModuleCategory.PLAYER, -1);
        this.speedY = this.register(new NumberSetting("Speed Y", 0.8, 0.1, 5.0, 0.1, ""));
        this.freeze = this.register(new BooleanSetting("Freeze Player", true));
        instance = this;
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.setEnabled(false);
    }

    @Generated
    public float getYaw() {
        return this.yaw;
    }

    @Subscribe(priority = 1000)
    public void onPlayerInput(KeyboardMovementEvent event) {
        event.clearMovement(false, false);
    }

    @Subscribe
    public void onPacketSend(PacketSendEvent event) {
        if (this.freeze.getValue() && event.getPacket() instanceof ServerboundMovePlayerPacket) {
            event.cancel();
        }
    }

    public static FreeCamModule getInstance() {
        return instance;
    }
}
