package klodovka.klaifmvp.module.impl.misc;

import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.StringSetting;

public final class NameProtectModule extends Module {

    public final BooleanSetting applyToFriends;

    public final StringSetting name = this.register(new StringSetting("Name", "DaamkyUser", 32));

    public NameProtectModule() {
        super("NameProtect", "Protects your nickname in client UI", ModuleCategory.MISC, -1);
        this.applyToFriends = this.register(new BooleanSetting("Apply to Friends", false));
    }
}
