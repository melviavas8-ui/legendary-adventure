package klodovka.klaifmvp.combat;

import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.combat.AuraModule;
import klodovka.klaifmvp.module.impl.combat.CrystalAuraModule;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class CurrentCombatTarget implements MinecraftAccess {

    private static boolean valid(LivingEntity entity) {
        return entity != null && entity != mc.player && entity.isAlive() && !entity.isRemoved() && entity.level() == mc.level;
    }

    private CurrentCombatTarget() {
    }

    public static LivingEntity current() {
        if (mc.player != null && mc.level != null) {
            CrystalAuraModule feature = ModuleManager.INSTANCE.getFeature(CrystalAuraModule.class);
            Player player = feature == null ? null : feature.getCurrentTarget();
            if (valid(player)) {
                return player;
            } else {
                AuraModule enabled = AuraModule.getEnabled();
                LivingEntity entity = enabled == null ? null : enabled.getCurrentTarget();
                return valid(entity) ? entity : null;
            }
        } else {
            return null;
        }
    }
}
