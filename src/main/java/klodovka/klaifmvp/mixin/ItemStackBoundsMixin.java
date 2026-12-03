package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.function.Supplier;
import klodovka.klaifmvp.optimization.ItemBoundsCache;
import klodovka.klaifmvp.optimization.OptimizationOptions;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ItemStackRenderState.class)
public class ItemStackBoundsMixin {

    @Shadow
    private int activeLayerCount;

    @Shadow
    private LayerRenderState[] layers;

    @WrapMethod(method = "getModelBoundingBox")
    private AABB daamky$optimization$sharedBounds(Operation<AABB> operation) {
        if (OptimizationOptions.itemBounds() && this.activeLayerCount == 1) {
            LayerRenderStateAccessor layerRenderStateAccessor = (LayerRenderStateAccessor) this.layers[0];
            if ((layerRenderStateAccessor.daamky$optimization$localTransform().properties() & 4) == 0) {
                return (AABB) operation.call(new Object[0]);
            } else {
                Supplier supplier = layerRenderStateAccessor.daamky$optimization$extents();
                ItemTransform itemTransform = layerRenderStateAccessor.daamky$optimization$itemTransform();
                return ItemBoundsCache.get(supplier, itemTransform, () -> (AABB) operation.call(new Object[0]));
            }
        } else {
            return (AABB) operation.call(new Object[0]);
        }
    }
}
