package klodovka.klaifmvp.mixin;

import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Particle.class)
public interface ParticlePositionAccessor {

    @Accessor("x")
    double daamky$optimization$x();

    @Accessor("y")
    double daamky$optimization$y();

    @Accessor("z")
    double daamky$optimization$z();
}
