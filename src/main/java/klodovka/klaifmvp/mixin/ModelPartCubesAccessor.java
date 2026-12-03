package klodovka.klaifmvp.mixin;

import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.ModelPart.Cube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ModelPart.class)
public interface ModelPartCubesAccessor {

    @Accessor("cubes")
    List<Cube> daamky$getCubes();

    @Accessor("children")
    Map<String, ModelPart> daamky$getChildren();

    @Mutable
    @Accessor("cubes")
    void daamky$setCubes(List<Cube> cubes);
}
