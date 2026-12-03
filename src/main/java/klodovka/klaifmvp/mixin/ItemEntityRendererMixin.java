package klodovka.klaifmvp.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.visual.ItemPhysicsModule;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemClusterRenderState;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {

    private static final float TUMBLE_SPIN_DEGREES = 300.0F;

    private static final float FLAT_ROTATION_DEGREES = 90.0F;

    private static final float GROUND_EPSILON = 0.002F;

    @Unique
    private static final float daamky$billboardScale = 0.5F;

    @Unique
    private static final float daamky$billboardDepth = 0.01F;

    @Redirect(method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;extractItemGroupRenderState(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/client/renderer/item/ItemModelResolver;)V"))
    private void daamky$extractItemModel(ItemEntityRenderState itemEntityRenderState, Entity entity, ItemStack stack, ItemModelResolver itemModelResolver) {
        ItemPhysicsModule enabled = ModuleManager.INSTANCE.getEnabled(ItemPhysicsModule.class);
        if (enabled != null && enabled.mode.is("2D")) {
            itemModelResolver.updateForNonLiving(itemEntityRenderState.item, stack, ItemDisplayContext.GUI, entity);
            itemEntityRenderState.count = ItemClusterRenderState.getRenderedAmount(stack.getCount());
            itemEntityRenderState.seed = ItemClusterRenderState.getSeedForItemStack(stack);
        } else {
            itemEntityRenderState.extractItemGroupRenderState(entity, stack, itemModelResolver);
        }
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V", at = @At("TAIL"))
    private void captureOnGround(ItemEntity itemEntity, ItemEntityRenderState itemEntityRenderState, float var3, CallbackInfo callback) {
        ((ItemEntityGroundAccessor) itemEntityRenderState).setOnGround(itemEntity.onGround());
    }

    @Redirect(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"))
    private void skipHoverTranslate(
        PoseStack pose, 
        float var2, 
        float var3, 
        float var4, 
        ItemEntityRenderState itemEntityRenderState, 
        PoseStack pose2, 
        SubmitNodeCollector submitNodeCollector, 
        CameraRenderState cameraRenderState) {
        if (daamky$billboardApplies(itemEntityRenderState)) {
            AABB modelBoundingBox = itemEntityRenderState.item.getModelBoundingBox();
            float var10 = (float) ((modelBoundingBox.maxY - modelBoundingBox.minY) * 0.5) * 0.5F;
            pose.translate(var2, var3 + (float) modelBoundingBox.minY + var10, var4);
        } else if (!physicsApplies(itemEntityRenderState)) {
            pose.translate(var2, var3, var4);
        }
    }

    @Redirect(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;rotate(Lcom/mojang/math/Axis;F)V"))
    private void applyPhysicsTransform(
        PoseStack pose, 
        Axis axis, 
        float var3, 
        ItemEntityRenderState itemEntityRenderState, 
        PoseStack pose2, 
        SubmitNodeCollector submitNodeCollector, 
        CameraRenderState cameraRenderState) {
        if (daamky$billboardApplies(itemEntityRenderState)) {
            AABB modelBoundingBox = itemEntityRenderState.item.getModelBoundingBox();
            pose.rotate(cameraRenderState.orientation);
            pose.scale(0.5F, 0.5F, 0.01F);
            pose.translate(-(modelBoundingBox.minX + modelBoundingBox.maxX) * 0.5, -(modelBoundingBox.minY + modelBoundingBox.maxY) * 0.5, -(modelBoundingBox.minZ + modelBoundingBox.maxZ) * 0.5);
        } else if (!physicsApplies(itemEntityRenderState)) {
            pose.rotate(axis, var3);
        } else {
            AABB modelBoundingBox2 = itemEntityRenderState.item.getModelBoundingBox();
            float var9 = (itemEntityRenderState.seed % 360 + 360) % 360;
            if (((ItemEntityGroundAccessor) itemEntityRenderState).isOnGround()) {
                pose.translate(0.0F, (float) modelBoundingBox2.maxZ + 0.002F, 0.0F);
                pose.rotateDegrees(Axis.YP, var9);
                pose.rotateDegrees(Axis.XP, 90.0F);
            } else {
                float var10 = (float) ((modelBoundingBox2.minY + modelBoundingBox2.maxY) * 0.5);
                float var11 = (float) ((modelBoundingBox2.maxY - modelBoundingBox2.minY) * 0.5);
                float spin = ItemEntity.getSpin(itemEntityRenderState.ageInTicks, itemEntityRenderState.bobOffset);
                pose.translate(0.0F, var11, 0.0F);
                pose.rotateDegrees(Axis.YP, var9);
                pose.rotateDegrees(Axis.XP, spin * 300.0F);
                pose.translate(0.0F, -var10, 0.0F);
            }
        }
    }

    @Unique
    private static boolean physicsApplies(ItemEntityRenderState itemEntityRenderState) {
        ItemPhysicsModule enabled = ModuleManager.INSTANCE.getEnabled(ItemPhysicsModule.class);
        return enabled != null && enabled.mode.is("Normal") && !itemEntityRenderState.item.isEmpty();
    }

    @Unique
    private static boolean daamky$billboardApplies(ItemEntityRenderState itemEntityRenderState) {
        ItemPhysicsModule enabled = ModuleManager.INSTANCE.getEnabled(ItemPhysicsModule.class);
        return enabled != null && enabled.mode.is("2D") && !itemEntityRenderState.item.isEmpty();
    }
}
