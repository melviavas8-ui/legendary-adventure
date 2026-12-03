package klodovka.klaifmvp.mixin;

import java.util.Map;
import net.minecraft.client.particle.SingleQuadParticle.Layer;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(QuadParticleRenderState.class)
public interface QuadParticleRenderStateAccessor {

    @Accessor("particles")
    Map<Layer, Object> daamky$optimization$particles();

    @Accessor("particleCount")
    int daamky$optimization$particleCount();

    @Accessor("particleCount")
    void daamky$optimization$setParticleCount(int var1);
}
