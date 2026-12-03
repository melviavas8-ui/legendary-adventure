package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.render.EntityRenderGeometry;
import net.minecraft.client.renderer.debug.EntityHitboxDebugRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EntityHitboxDebugRenderer.class)
public abstract class EntityHitboxDebugRendererMixin {

    @Redirect(method = "showHitboxes", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getBoundingBox()Lnet/minecraft/world/phys/AABB;"))
    private AABB daamky$visualBox(Entity entity) {
        return EntityRenderGeometry.box(entity);
    }

    @Redirect(method = "showHitboxes", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getEyeHeight()F"))
    private float daamky$visualEye(Entity entity) {
        return EntityRenderGeometry.eyeHeight(entity);
    }

    @Redirect(method = "emitGizmos", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getBoundingBox()Lnet/minecraft/world/phys/AABB;"))
    private AABB daamky$visualLabelBox(Entity entity) {
        return EntityRenderGeometry.box(entity);
    }
}
