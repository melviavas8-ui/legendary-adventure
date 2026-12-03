package klodovka.klaifmvp.module.impl.visual;

import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.input.KeyboardInputEvent;
import klodovka.klaifmvp.event.input.MouseButtonInputEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.prank.PrankController;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import klodovka.klaifmvp.setting.BindSetting;

public final class TestModule extends Module implements MinecraftAccess {

    public final BindSetting prankBind = this.register(new BindSetting("Кнопка пранка", -1));

    public TestModule() {
        super("Test", "Тёмно-зелёный дым и комичный звук по кнопке", ModuleCategory.VISUAL, -1);
    }

    private void trigger() {
        if (this.isEnabled() && 
            mc.player != null && 
            mc.level != null && 
            mc.player.isAlive() && 
            !mc.player.isSpectator() && 
            !mc.isPaused() && 
            mc.gui.screen() == null && 
            !ClickGuiManager.isOpen()) {
            PrankController.INSTANCE.playLocal();
        }
    }

    @Subscribe
    public void mouse(MouseButtonInputEvent event) {
        if (event.getAction() == 1 && this.prankBind.matchesCode(BindSetting.mouse(event.getButton()))) {
            this.trigger();
        }
    }

    @Subscribe
    public void keyboard(KeyboardInputEvent event) {
        if (event.getAction() == 1 && this.prankBind.matchesCode(BindSetting.key(event.getKey()))) {
            this.trigger();
        }
    }
}
