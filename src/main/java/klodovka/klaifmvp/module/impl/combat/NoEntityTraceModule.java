package klodovka.klaifmvp.module.impl.combat;

import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import net.minecraft.tags.ItemTags;

public final class NoEntityTraceModule extends Module implements MinecraftAccess {

    public final BooleanSetting noSword = this.register(new BooleanSetting("Выключать с мечом", true));

    public static boolean shouldIgnoreEntityTrace() {
        NoEntityTraceModule enabled = ModuleManager.INSTANCE.getEnabled(NoEntityTraceModule.class);
        return enabled != null && mc.player != null && (!enabled.noSword.getValue() || !mc.player.getMainHandItem().is(ItemTags.SWORDS));
    }

    public NoEntityTraceModule() {
        super("NoEntityTrace", "Позволяет взаимодействовать с блоками сквозь сущности", ModuleCategory.COMBAT, -1);
    }
}
