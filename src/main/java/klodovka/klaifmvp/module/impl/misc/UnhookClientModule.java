package klodovka.klaifmvp.module.impl.misc;

import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.StringSetting;
import klodovka.klaifmvp.util.UnhookState;

public final class UnhookClientModule extends Module {

    public final BooleanSetting changePackFolder;

    public final StringSetting returnText = this.register(new StringSetting("Текст возврата", "Вернуть", 128));

    @Override
    public void onEnable() {
        UnhookState.activate(this);
    }

    public UnhookClientModule() {
        super("Unhook Client", "Временно отключает клиент до ввода текста возврата в чат", ModuleCategory.MISC, -1);
        this.changePackFolder = this.register(new BooleanSetting("Менять папку рп", true));
    }

    @Override
    public void onDisable() {
        UnhookState.restore();
    }
}
