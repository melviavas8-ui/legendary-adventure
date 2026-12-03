package klodovka.klaifmvp.module.impl.visual;

import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.NumberSetting;

public final class BetterTabModule extends Module {

    public final NumberSetting maxPlayersPerColumn = this.register(new NumberSetting("Максимальное кол-во игроков", 25.0, 20.0, 50.0, 5.0));

    public final NumberSetting maxColumns = this.register(new NumberSetting("Максимальное кол-во колонок", 4.0, 3.0, 5.0, 1.0));

    public BetterTabModule() {
        super("BetterTab", "Увеличивает отображаемое кол-во игроков в табе", ModuleCategory.VISUAL, -1);
    }
}
