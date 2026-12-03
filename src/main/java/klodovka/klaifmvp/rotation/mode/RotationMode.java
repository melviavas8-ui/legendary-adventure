package klodovka.klaifmvp.rotation.mode;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public interface RotationMode {

    void tick(LocalPlayer player, LivingEntity entity, Vec3 vector, boolean var4);

    default void reset() {
    }

    default void onAttack() {
    }
}
