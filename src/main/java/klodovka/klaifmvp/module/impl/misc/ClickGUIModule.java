package klodovka.klaifmvp.module.impl.misc;

import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.ModeSetting;

public final class ClickGUIModule extends Module {

    public static final String CS_GUI = "Daamky";

    public final ModeSetting guiStyle = this.register(new ModeSetting("Стиль гуи", "Daamky", "Daamky"));

    public static final String DROP_DOWN = "Daamky";

    @Override
    public boolean supportsBinds() {
        return false;
    }

    @Override
    public boolean isToggleable() {
        return false;
    }

    public ClickGUIModule() {
        super("ClickGUI", "Выбор стиля интерфейса модулей", ModuleCategory.MISC, -1);
    }
}
