package klodovka.klaifmvp.module.impl.combat;

import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.AttackEvent;
import klodovka.klaifmvp.friend.FriendManager;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

public final class NoFriendDamageModule extends Module {

    public static boolean shouldBlock(Entity entity) {
        return entity instanceof Player player && 
            ModuleManager.INSTANCE.getEnabled(NoFriendDamageModule.class) != null && 
            FriendManager.INSTANCE.isFriend(player.getGameProfile()
            .name());
    }

    @Subscribe(priority = 100)
    public void onAttack(AttackEvent event) {
        if (event.getClient().hitResult instanceof EntityHitResult entityHitResult && shouldBlock(entityHitResult.getEntity())) {
            event.cancel();
        }
    }

    public NoFriendDamageModule() {
        super("NoFriendDamage", "Не позволяет атаковать друзей", ModuleCategory.COMBAT, -1);
    }
}
