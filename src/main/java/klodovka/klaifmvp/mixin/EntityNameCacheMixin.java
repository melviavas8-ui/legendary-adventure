package klodovka.klaifmvp.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Entity.class)
public class EntityNameCacheMixin {

    @Unique
    private Component daamky$optimization$name;

    @Unique
    private long daamky$optimization$nameTick = Long.MIN_VALUE;
}
