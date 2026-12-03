package klodovka.klaifmvp.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Entity.class)
public abstract class EntityRotationMixin implements EntityRotationAccessor {

    @Unique
    private float daamky$resolvedYaw;

    @Unique
    private float daamky$resolvedPitch;

    @Unique
    private boolean daamky$resolved;

    @Override
    public float daamky$resolvedYaw() {
        return this.daamky$resolved ? this.daamky$resolvedYaw : ((Entity) (Object) (Object) this).getYRot();
    }

    @Override
    public float daamky$resolvedPitch() {
        return this.daamky$resolved ? this.daamky$resolvedPitch : ((Entity) (Object) (Object) this).getXRot();
    }

    @Override
    public void daamky$resolve(float daamky$resolvedYaw, float daamky$resolvedPitch) {
        this.daamky$resolved = true;
        this.daamky$resolvedYaw = daamky$resolvedYaw;
        this.daamky$resolvedPitch = daamky$resolvedPitch;
    }
}
