package klodovka.klaifmvp.mixin;

import java.util.function.Supplier;
import net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import org.joml.Matrix4f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LayerRenderState.class)
public interface LayerRenderStateAccessor {

    @Accessor("extents")
    Supplier<Vector3fc[]> daamky$optimization$extents();

    @Accessor("itemTransform")
    ItemTransform daamky$optimization$itemTransform();

    @Accessor("localTransform")
    Matrix4f daamky$optimization$localTransform();
}
