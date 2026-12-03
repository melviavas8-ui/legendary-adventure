package klodovka.klaifmvp.module.impl.misc;

import klodovka.klaifmvp.minigame.chicken.ChickenGunScreen;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import klodovka.klaifmvp.setting.ButtonSetting;
import net.minecraft.client.Minecraft;

public final class ChickenGunModule extends Module {

    public final ButtonSetting openMenu = this.register(new ButtonSetting("Open Menu", "Открыть меню", () -> {
        Minecraft var0 = Minecraft.getInstance();
        ClickGuiManager.close(var0);
        var0.setScreenAndShow(new ChickenGunScreen());
    }).fullWidth());

    public ChickenGunModule() {
        super("ChickenGun", "Куриная арена с автоматами, ботами и сетевой игрой", ModuleCategory.MISC, -1);
    }
}
