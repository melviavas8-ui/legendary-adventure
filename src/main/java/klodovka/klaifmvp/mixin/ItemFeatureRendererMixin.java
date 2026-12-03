package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import klodovka.klaifmvp.optimization.FlatItemGeometry;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer.Submit;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemFeatureRenderer.class)
public class ItemFeatureRendererMixin {

    @WrapOperation(method = { "prepareMainSubmit", "prepareOutlineSubmit", "prepareFoilSubmit" }, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/feature/ItemFeatureRenderer$Submit;quads()Ljava/util/List;"))
    private List<BakedQuad> daamky$optimization$lod(Submit submit, Operation<List<BakedQuad>> operation) {
        List<BakedQuad> bakedQuads = (List) operation.call(new Object[] { submit });
        ItemDisplayContext itemDisplayContext = submit.displayContext();
        if (!itemDisplayContext.firstPerson() && itemDisplayContext != ItemDisplayContext.GUI && FlatItemGeometry.enabled()) {
            Matrix4f matrix = submit.pose().pose();
            float var6 = matrix.m30() * matrix.m30() + matrix.m31() * matrix.m31() + matrix.m32() * matrix.m32();
            return var6 > FlatItemGeometry.distanceSq() ? FlatItemGeometry.flat(bakedQuads) : bakedQuads;
        } else {
            return bakedQuads;
        }
    }
}
