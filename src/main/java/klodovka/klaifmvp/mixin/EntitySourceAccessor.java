package klodovka.klaifmvp.mixin;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(EntityRenderState.class)
public interface EntitySourceAccessor {

    @Invoker("daamky$optimization$entity")
    Entity daamky$optimization$entity();

    @Invoker("daamky$optimization$entity")
    void daamky$optimization$entity(Entity entity);
}
