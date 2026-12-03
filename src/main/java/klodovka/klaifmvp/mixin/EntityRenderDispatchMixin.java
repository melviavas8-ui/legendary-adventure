package klodovka.klaifmvp.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import klodovka.klaifmvp.module.impl.misc.OptimizationModule;
import klodovka.klaifmvp.module.impl.visual.RemovalsModule;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatchMixin implements EntityGlowInvoker {

    @Shadow
    public abstract <S extends EntityRenderState> EntityRenderer<?, ? super S> getRenderer(S var1);

    @Inject(method = "submit", at = @At("HEAD"), cancellable = true)
    private <S extends EntityRenderState> void daamky$cullInvisibleEntities(
        S entityRenderState, 
        CameraRenderState cameraRenderState, 
        double var3, 
        double var5, 
        double var7, 
        PoseStack pose, 
        SubmitNodeCollector submitNodeCollector, 
        CallbackInfo callback) {
        if (OptimizationModule.shouldCullInvisibleEntity(entityRenderState) || RemovalsModule.shouldRemoveArmorStand(entityRenderState)) {
            callback.cancel();
        }
    }

    @Unique
    @Override
    public <S extends EntityRenderState> void submitForGlow(
        S var1, 
        CameraRenderState cameraRenderState, 
        double var3, 
        double var5, 
        double var7, 
        PoseStack pose, 
        SubmitNodeCollector submitNodeCollector) {
        EntityRenderer renderer = this.getRenderer(var1);
        Vec3 renderOffset = renderer.getRenderOffset(var1);
        pose.pushPose();
        pose.translate(var3 + renderOffset.x(), var5 + renderOffset.y(), var7 + renderOffset.z());
        Component nameTag = var1.nameTag;
        Component scoreText = var1.scoreText;
        var1.nameTag = null;
        var1.scoreText = null;
        try {
            renderer.submit(var1, pose, submitNodeCollector, cameraRenderState);
        } finally {
            var1.nameTag = nameTag;
            var1.scoreText = scoreText;
            pose.popPose();
        }
    }
}
