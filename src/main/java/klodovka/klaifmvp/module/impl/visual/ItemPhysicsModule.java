package klodovka.klaifmvp.module.impl.visual;

import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.ModeSetting;

public final class ItemPhysicsModule extends Module {

    public final ModeSetting mode = this.register(new ModeSetting("Mode", "Normal", "Normal", "2D").configKey("render.itemPhysics.mode"));

    public static final String NORMAL = "Normal";

    public static final String BILLBOARD = "2D";

    public ItemPhysicsModule() {
        super("ItemPhysics", "Ground physics and camera-facing dropped items", ModuleCategory.VISUAL, -1);
    }
}
