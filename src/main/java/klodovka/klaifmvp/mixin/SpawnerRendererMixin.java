package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import klodovka.klaifmvp.optimization.ModelSubmitCache;
import klodovka.klaifmvp.optimization.OptimizationOptions;
import klodovka.klaifmvp.optimization.RenderLightCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.SpawnerRenderer;
import net.minecraft.client.renderer.blockentity.state.SpawnerRenderState;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SpawnerRenderer.class)
public class SpawnerRendererMixin {

    @WrapOperation(method = "extractRenderState(Lnet/minecraft/world/level/block/entity/SpawnerBlockEntity;Lnet/minecraft/client/renderer/blockentity/state/SpawnerRenderState;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/blockentity/TrialSpawnerRenderer;extractSpawnerData(Lnet/minecraft/client/renderer/blockentity/state/SpawnerRenderState;FLnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;DD)V"))
    private void daamky$optimization$skipFarDisplayEntity(
        SpawnerRenderState spawnerRenderState, 
        float var2, 
        Entity entity, 
        EntityRenderDispatcher entityRenderDispatcher, 
        double var5, 
        double var7, 
        Operation<Void> operation, 
        SpawnerBlockEntity spawnerBlockEntity, 
        SpawnerRenderState spawnerRenderState2, 
        float var12, 
        Vec3 vector, 
        CrumblingOverlay crumblingOverlay) {
        double var15 = Vec3.atCenterOf(spawnerBlockEntity.getBlockPos()).distanceToSqr(vector);
        if (OptimizationOptions.spawnerCull()) {
            double var17 = OptimizationOptions.spawnerDistance();
            if (var15 > var17 * var17) {
                spawnerRenderState.displayEntity = null;
                return;
            }
        }
        if (entity != null && RenderLightCache.enabled()) {
            long gameTime = entity.level().getGameTime();
            EntityRenderState displayEntity = RenderLightCache.get(spawnerBlockEntity.getSpawner(), gameTime);
            if (displayEntity == null) {
                operation.call(new Object[] { spawnerRenderState, var2, entity, entityRenderDispatcher, var5, var7 });
                RenderLightCache.put(spawnerBlockEntity.getSpawner(), gameTime, spawnerRenderState.displayEntity);
            } else {
                spawnerRenderState.displayEntity = displayEntity;
                displayEntity.lightCoords = spawnerRenderState.lightCoords;
                spawnerRenderState.spin = (float) Mth.lerp((double) var2, var5, var7) * 10.0F;
                spawnerRenderState.scale = 0.53125F;
                float var20 = Math.max(entity.getBbWidth(), entity.getBbHeight());
                if (var20 > 1.0F) {
                    spawnerRenderState.scale /= var20;
                }
            }
        } else {
            operation.call(new Object[] { spawnerRenderState, var2, entity, entityRenderDispatcher, var5, var7 });
        }
        if (OptimizationOptions.spawnerReplay() && var15 > 36.0) {
            spawnerRenderState.spin = (float) var7 * 10.0F;
        }
    }

    @WrapOperation(method = "submit(Lnet/minecraft/client/renderer/blockentity/state/SpawnerRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/blockentity/SpawnerRenderer;submitEntityInSpawner(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;FFLnet/minecraft/client/renderer/state/level/CameraRenderState;)V"))
    private void daamky$optimization$replayFar(
        PoseStack pose, 
        SubmitNodeCollector submitNodeCollector, 
        EntityRenderState entityRenderState, 
        EntityRenderDispatcher entityRenderDispatcher, 
        float var5, 
        float var6, 
        CameraRenderState cameraRenderState, 
        Operation<Void> operation, 
        SpawnerRenderState spawnerRenderState) {
        Minecraft client = Minecraft.getInstance();
        if (OptimizationOptions.spawnerReplay() && 
            RenderLightCache.enabled() && 
            client.level != null && 
            !(Vec3.atCenterOf(spawnerRenderState.blockPos)
            .distanceToSqr(cameraRenderState.pos) <= 36.0)) {
            ModelSubmitCache.submit(
                entityRenderState, 
                client.level.getGameTime(), 
                cameraRenderState.pos, 
                submitNodeCollector, 
                submitNodeCollector2 -> operation.call(new Object[] { pose, submitNodeCollector2, entityRenderState, entityRenderDispatcher, var5, var6, cameraRenderState }));
        } else {
            operation.call(new Object[] { pose, submitNodeCollector, entityRenderState, entityRenderDispatcher, var5, var6, cameraRenderState });
        }
    }
}
