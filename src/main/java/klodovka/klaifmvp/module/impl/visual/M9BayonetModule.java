package klodovka.klaifmvp.module.impl.visual;

import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.input.KeyboardInputEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.render.hands.BayonetRenderer;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.MouseBindSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.Minecraft;

public final class M9BayonetModule extends Module {

    public final MouseBindSetting inspectKey;

    public final NumberSetting size;

    public final ModeSetting skin = this.register(new ModeSetting("Skin", "Original", "Original", "Fade", "Ember"));

    @Override
    public void onDisable() {
        BayonetRenderer.INSTANCE.reset();
    }

    public M9BayonetModule() {
        super("M9 Bayonet", "M9 model, draw, cuts, thrust and inspection", ModuleCategory.VISUAL, -1);
        this.size = this.register(new NumberSetting("Size", 1.0, 0.75, 1.25, 0.05, "x"));
        this.inspectKey = this.register(new MouseBindSetting("Inspect key", 10));
    }

    @Subscribe
    public void onKey(KeyboardInputEvent event) {
        Minecraft client = Minecraft.getInstance();
        if (event.getAction() == 1 && 
            this.inspectKey.matches(event.getKey()) && 
            client.gui.screen() == null && 
            client.player != null && 
            BayonetRenderer.isSword(client.player.getMainHandItem())) {
            BayonetRenderer.INSTANCE.inspect();
        }
    }

    public static boolean active() {
        return ModuleManager.INSTANCE.getEnabled(M9BayonetModule.class) != null && BayonetRenderer.isAvailable();
    }

    public int skinIndex() {
        return this.skin.indexOf(this.skin.getValue());
    }
}
