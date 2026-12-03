package klodovka.klaifmvp.mixin;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(EntityRenderState.class)
public class EntitySourceMixin implements EntitySourceAccessor {

    @Unique
    private Entity daamky$optimization$entity;

    @Override
    public Entity daamky$optimization$entity() {
        return this.daamky$optimization$entity;
    }

    @Override
    public void daamky$optimization$entity(Entity daamky$optimization$entity) {
        this.daamky$optimization$entity = daamky$optimization$entity;
    }
}
