package klodovka.klaifmvp.combat;

import net.minecraft.client.player.LocalPlayer;

public final class AttackRange {

    private AttackRange() {
    }

    public static net.minecraft.world.item.component.AttackRange range(LocalPlayer player) {
        return player.getAttackRangeWith(player.getWeaponItem());
    }

    public static double max(LocalPlayer player) {
        return range(player).effectiveMaxRange(player);
    }

    public static double margin(LocalPlayer player) {
        return range(player).hitboxMargin();
    }

    public static double min(LocalPlayer player) {
        return range(player).effectiveMinRange(player);
    }
}
