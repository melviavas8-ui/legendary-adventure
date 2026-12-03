package klodovka.klaifmvp.module.impl.misc;

import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class ToggleSoundsModule extends Module {

    private static final SoundEvent TOGGLE_SOUND = SoundEvent.createVariableRangeEvent(Identifier.parse("daamky:toggle"));

    private static ToggleSoundsModule instance;

    private final NumberSetting volume = this.register(new NumberSetting("Volume", 75.0, 0.0, 100.0, 1.0, "%"));

    public ToggleSoundsModule() {
        super("ToggleSounds", "Plays sounds when modules are enabled or disabled", ModuleCategory.MISC, -1);
        instance = this;
    }

    public static void playToggle(Module module, boolean var1) {
        ToggleSoundsModule toggleSoundsModule = instance;
        if (toggleSoundsModule != null && (toggleSoundsModule.isEnabled() || module == toggleSoundsModule)) {
            Minecraft client = Minecraft.getInstance();
            if (client != null) {
                float var4 = toggleSoundsModule.volume.getValue().floatValue() / 100.0F;
                if (!(var4 <= 0.0F)) {
                    float var5 = var1 ? 1.08F : 0.94F;
                    client.getSoundManager().play(SimpleSoundInstance.forUI(TOGGLE_SOUND, var5, var4));
                }
            }
        }
    }
}
