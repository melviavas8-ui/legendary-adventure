package klodovka.klaifmvp.combat;

import klodovka.klaifmvp.api.PlayerAccess;
import klodovka.klaifmvp.module.impl.combat.NoFriendDamageModule;
import klodovka.klaifmvp.render.hands.HoldMyItemsCompatibility;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.component.PiercingWeapon;
import net.minecraft.world.item.component.SwingAnimation;

public class WeaponAttack implements PlayerAccess {

    public static void attack(Entity entity) {
        if (!NoFriendDamageModule.shouldBlock(entity)) {
            if (mc.gameMode != null && mc.player != null) {
                HoldMyItemsCompatibility.beginMainHandAttack(mc.player);
                PiercingWeapon piercingWeapon = mc.player.getWeaponItem().get(DataComponents.PIERCING_WEAPON);
                if (piercingWeapon != null) {
                    mc.gameMode.piercingAttack(SwingAnimation.DEFAULT, piercingWeapon);
                } else {
                    mc.gameMode.attack(mc.player, entity);
                }
                mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                AttackInputFreeze.onAttack();
            }
        }
    }
}
