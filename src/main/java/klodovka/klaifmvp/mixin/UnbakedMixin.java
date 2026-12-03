package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.item.ItemModel.BakingContext;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.renderer.item.SpecialModelWrapper;
import net.minecraft.client.renderer.special.PlayerHeadSpecialRenderer;
import net.minecraft.client.renderer.special.SkullSpecialRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.world.level.block.SkullBlock.Types;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(net.minecraft.client.renderer.item.SpecialModelWrapper.Unbaked.class)
public abstract class UnbakedMixin {

    @Unique
    private static final Matrix4fc DAAMKY$DEFAULT_SKULL_LOCAL_TRANSFORM = new Matrix4f().translation(0.5F, 0.0F, 0.5F)
        .rotate(new Quaternionf(1.0F, 0.0F, 0.0F, 0.0F));

    @Unique
    private static final ItemTransform DAAMKY$DEFAULT_SKULL_GUI_TRANSFORM = new ItemTransform(new Vector3f(30.0F, 45.0F, 0.0F), new Vector3f(0.0F, 0.1875F, 0.0F), new Vector3f(1.0F, 1.0F, 1.0F));

    @WrapOperation(method = "bake", at = @At(value = "NEW", target = "(Lnet/minecraft/client/renderer/special/SpecialModelRenderer;Lnet/minecraft/client/renderer/item/ModelRenderProperties;Lorg/joml/Matrix4fc;)Lnet/minecraft/client/renderer/item/SpecialModelWrapper;"))
    private <T> SpecialModelWrapper<T> daamky$fixSkullModel(
        SpecialModelRenderer<T> specialModelRenderer, 
        ModelRenderProperties modelRenderProperties, 
        Matrix4fc matrix, 
        Operation<SpecialModelWrapper<T>> operation, 
        BakingContext bakingContext, 
        Matrix4fc matrix2) {
        net.minecraft.client.renderer.item.SpecialModelWrapper.Unbaked unbaked = (net.minecraft.client.renderer.item.SpecialModelWrapper.Unbaked) (Object) (Object) this;
        boolean var8 = specialModelRenderer instanceof SkullSpecialRenderer || 
            specialModelRenderer instanceof PlayerHeadSpecialRenderer || 
            unbaked.specialModel() instanceof net.minecraft.client.renderer.special.SkullSpecialRenderer.Unbaked || 
            unbaked.specialModel() instanceof net.minecraft.client.renderer.special.PlayerHeadSpecialRenderer.Unbaked || 
            unbaked.base()
            .getPath()
            .contains("skull") || 
            unbaked.base()
            .getPath()
            .contains("head");
        if (unbaked.specialModel() instanceof net.minecraft.client.renderer.special.SkullSpecialRenderer.Unbaked unbaked2 && 
            unbaked2.kind() == Types.PLAYER) {
            PlayerHeadSpecialRenderer playerHeadSpecialRenderer = new net.minecraft.client.renderer.special.PlayerHeadSpecialRenderer.Unbaked().bake(bakingContext);
            if (playerHeadSpecialRenderer != null) {
                specialModelRenderer = (SpecialModelRenderer<T>) (SpecialModelRenderer<?>) playerHeadSpecialRenderer;
                var8 = true;
            }
        }
        if (var8) {
            if (unbaked.transformation().isEmpty()) {
                matrix = new Matrix4f((Matrix4fc) matrix).mul(DAAMKY$DEFAULT_SKULL_LOCAL_TRANSFORM);
            }
            if (modelRenderProperties.transforms().gui() == ItemTransform.NO_TRANSFORM) {
                ItemTransforms itemTransforms = modelRenderProperties.transforms();
                ItemTransforms itemTransforms2 = new ItemTransforms(
                    itemTransforms.thirdPersonLeftHand(), 
                    itemTransforms.thirdPersonRightHand(), 
                    itemTransforms.firstPersonLeftHand(), 
                    itemTransforms.firstPersonRightHand(), 
                    itemTransforms.head(), 
                    DAAMKY$DEFAULT_SKULL_GUI_TRANSFORM, 
                    itemTransforms.ground(), 
                    itemTransforms.fixed(), 
                    itemTransforms.fixedFromBottom());
                modelRenderProperties = new ModelRenderProperties(modelRenderProperties.usesBlockLight(), modelRenderProperties.particleMaterial(), itemTransforms2);
            }
        }
        return (SpecialModelWrapper<T>) operation.call(new Object[] { specialModelRenderer, modelRenderProperties, matrix });
    }
}
