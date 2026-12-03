package klodovka.klaifmvp.module.impl.misc;

import klodovka.klaifmvp.autobuy.AutoBuyConfig;
import klodovka.klaifmvp.autobuy.AutoBuyController;
import klodovka.klaifmvp.autobuy.AutoBuyScreen;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import klodovka.klaifmvp.setting.ButtonSetting;
import net.minecraft.client.Minecraft;

public final class AutoBuyModule extends Module {

    public final ButtonSetting openMenu = this.register(new ButtonSetting("Open Menu", "Открыть меню", () -> {
        Minecraft var0 = Minecraft.getInstance();
        ClickGUIModule var1 = ModuleManager.INSTANCE.getFeature(ClickGUIModule.class);
        if (var1 != null && var1.guiStyle.is("Daamky")) {
            ClickGuiManager.openAutoBuy(var0);
        } else {
            ClickGuiManager.close(var0);
            var0.setScreenAndShow(new AutoBuyScreen());
        }
    }));

    @Override
    public void onDisable() {
        AutoBuyConfig.cfg().enabled = false;
        try {
            AutoBuyController.INSTANCE.seller.stop();
            AutoBuyController.INSTANCE.relist.stop();
            AutoBuyController.INSTANCE.parser.stop();
        } catch (Throwable failure) {
        }
        AutoBuyConfig.save();
    }

    public AutoBuyModule() {
        super("AutoBuy", "Автоматическая покупка предметов на аукционе", ModuleCategory.MISC, -1);
        AutoBuyController.INSTANCE.init();
    }

    @Override
    public void onEnable() {
        AutoBuyConfig.cfg().enabled = true;
        AutoBuyConfig.save();
    }
}
