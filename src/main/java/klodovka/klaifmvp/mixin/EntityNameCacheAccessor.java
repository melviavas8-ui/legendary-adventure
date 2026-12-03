package klodovka.klaifmvp.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Entity.class)
public interface EntityNameCacheAccessor {

    @Accessor("daamky$optimization$name")
    Component daamky$optimization$name();

    @Accessor("daamky$optimization$name")
    void daamky$optimization$name(Component text);

    @Accessor("daamky$optimization$nameTick")
    long daamky$optimization$nameTick();

    @Accessor("daamky$optimization$nameTick")
    void daamky$optimization$nameTick(long var1);
}
