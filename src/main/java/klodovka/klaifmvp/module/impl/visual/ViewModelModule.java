package klodovka.klaifmvp.module.impl.visual;

import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.screen.editor.HandsEditorScreen;
import klodovka.klaifmvp.setting.ButtonSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.world.entity.HumanoidArm;

public final class ViewModelModule extends Module {

    public final NumberSetting leftZ;

    public final NumberSetting rightZ;

    public final ButtonSetting resetPosition;

    public final NumberSetting rightY;

    public final NumberSetting rightX = this.register(new NumberSetting("Right X", 0.0, -1.0, 1.0, 0.01, ""));

    public final ButtonSetting customSettings;

    public final NumberSetting leftY;

    public final NumberSetting leftX;

    public float offsetY(HumanoidArm humanoidArm) {
        return HandsEditorScreen.active() ? HandsEditorScreen.offset(humanoidArm, 1) : value(humanoidArm == HumanoidArm.RIGHT ? this.rightY : this.leftY);
    }

    public ViewModelModule() {
        super("ViewModel", "Adjusts first person hand positions", ModuleCategory.VISUAL, -1);
        this.rightY = this.register(new NumberSetting("Right Y", 0.0, -1.0, 1.0, 0.01, ""));
        this.rightZ = this.register(new NumberSetting("Right Z", 0.0, -1.0, 1.0, 0.01, ""));
        this.leftX = this.register(new NumberSetting("Left X", 0.0, -1.0, 1.0, 0.01, ""));
        this.leftY = this.register(new NumberSetting("Left Y", 0.0, -1.0, 1.0, 0.01, ""));
        this.leftZ = this.register(new NumberSetting("Left Z", 0.0, -1.0, 1.0, 0.01, ""));
        this.resetPosition = this.register(new ButtonSetting("Reset Position", "Reset", this::resetPosition));
        this.customSettings = this.register(new ButtonSetting("Custom Settings", "Custom Settings", HandsEditorScreen::open).fullWidth());
    }

    public float offsetZ(HumanoidArm humanoidArm) {
        return HandsEditorScreen.active() ? HandsEditorScreen.offset(humanoidArm, 2) : value(humanoidArm == HumanoidArm.RIGHT ? this.rightZ : this.leftZ);
    }

    private void resetPosition() {
        this.rightX.reset();
        this.rightY.reset();
        this.rightZ.reset();
        this.leftX.reset();
        this.leftY.reset();
        this.leftZ.reset();
    }

    private static float value(NumberSetting numberSetting) {
        return numberSetting.getValue().floatValue();
    }

    public float offsetX(HumanoidArm humanoidArm) {
        return HandsEditorScreen.active() ? HandsEditorScreen.offset(humanoidArm, 0) : value(humanoidArm == HumanoidArm.RIGHT ? this.rightX : this.leftX);
    }
}
