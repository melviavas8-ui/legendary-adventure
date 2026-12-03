package klodovka.klaifmvp.module.impl.visual;

import lombok.Generated;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.DisconnectEvent;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.input.KeyboardInputEvent;
import klodovka.klaifmvp.event.input.MouseButtonInputEvent;
import klodovka.klaifmvp.input.InputState;
import klodovka.klaifmvp.mixin.KeyMappingAccessor;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.BindSetting;
import klodovka.klaifmvp.setting.MouseBindSetting;
import net.minecraft.client.CameraType;
import net.minecraft.util.Mth;

public final class FreeLookModule extends Module implements MinecraftAccess {

    private float pitch;

    private static FreeLookModule instance;

    private boolean looking;

    private float yaw;

    public final MouseBindSetting key = this.register(new MouseBindSetting("Кнопка", -1));

    private CameraType prevCameraType;

    @Generated
    public boolean isLooking() {
        return this.looking;
    }

    @Override
    public void onDisable() {
        this.stopLooking();
    }

    @Override
    public void onEnable() {
        if (this.key.isBound() && this.isBindKeyDown()) {
            this.startLooking();
        }
    }

    @Generated
    public float getYaw() {
        return this.yaw;
    }

    private void startLooking() {
        if (!this.looking && mc.player != null && mc.options != null) {
            this.prevCameraType = mc.options.getCameraType();
            if (this.prevCameraType.isFirstPerson()) {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            this.yaw = mc.player.getYRot();
            this.pitch = mc.player.getXRot();
            this.looking = true;
        }
    }

    private void stopLooking() {
        if (this.looking) {
            this.looking = false;
            if (mc.options != null && this.prevCameraType != null) {
                mc.options.setCameraType(this.prevCameraType);
            }
            this.prevCameraType = null;
        }
    }

    @Subscribe
    public void onMouseInput(MouseButtonInputEvent event) {
        if (this.key.isBound() && mc.player != null && mc.level != null) {
            if (mc.gui.screen() != null) {
                if (this.looking) {
                    this.stopLooking();
                }
            } else {
                if (this.key.matchesMouse(event.getButton())) {
                    if (event.getAction() == 1) {
                        this.startLooking();
                    } else if (event.getAction() == 0) {
                        this.stopLooking();
                    }
                }
            }
        }
    }

    public static void onMouseTurn(double var0, double var2) {
        if (isActive() && instance != null) {
            float var4 = (float) var2 * 0.15F;
            float var5 = (float) var0 * 0.15F;
            instance.pitch = Mth.clamp(instance.pitch + var4, -90.0F, 90.0F);
            instance.yaw += var5;
        }
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.stopLooking();
    }

    @Subscribe
    public void onKeyboardInput(KeyboardInputEvent event) {
        if (mc.player != null && mc.level != null) {
            if (this.looking && 
                mc.options != null && 
                event.getKey() == ((KeyMappingAccessor) mc.options.keyTogglePerspective).getKey()
                .getValue()) {
                event.cancel();
            } else if (this.key.isBound()) {
                if (mc.gui.screen() != null) {
                    if (this.looking) {
                        this.stopLooking();
                    }
                } else {
                    if (this.key.matches(event.getKey())) {
                        if (event.getAction() == 1) {
                            this.startLooking();
                        } else if (event.getAction() == 0) {
                            this.stopLooking();
                        }
                    }
                }
            }
        }
    }

    @Generated
    public float getPitch() {
        return this.pitch;
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        this.stopLooking();
    }

    public static boolean isActive() {
        return instance != null && instance.isEnabled() && instance.looking;
    }

    @Subscribe
    public void onTick(GameTickEvent event) {
        if (mc.player != null && mc.level != null) {
            if (this.looking && (mc.gui.screen() != null || this.key.isBound() && !this.isBindKeyDown())) {
                this.stopLooking();
            }
        } else {
            if (this.looking) {
                this.stopLooking();
            }
        }
    }

    public FreeLookModule() {
        super("FreeLook", "Позволяет свободно осматриваться вокруг игрока без поворота взгляда на сервере", ModuleCategory.VISUAL, -1);
        instance = this;
    }

    private boolean isBindKeyDown() {
        if (!this.key.isBound()) {
            return false;
        } else {
            int var1 = this.key.getValue();
            if (BindSetting.isMouse(var1)) {
                int var2 = BindSetting.rawButton(var1);
                return InputState.isMouseButtonDown(var2);
            } else {
                return InputState.isKeyDown(var1);
            }
        }
    }

    public static FreeLookModule getInstance() {
        return instance;
    }
}
