package klodovka.klaifmvp.render;

import klodovka.klaifmvp.module.impl.movement.NoWebModule;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.AABB;

public final class EntityRenderGeometry {

    public static boolean crouching(Entity entity) {
        return !hideSneak(entity) && entity.isCrouching();
    }

    public static boolean hideSneak(Entity entity) {
        return NoWebModule.shouldHideLocalSneak(entity);
    }

    public static float height(Entity entity) {
        return hideSneak(entity) ? entity.getDimensions(Pose.STANDING).height() : entity.getBbHeight();
    }

    private EntityRenderGeometry() {
    }

    public static float eyeHeight(Entity entity) {
        return hideSneak(entity) ? entity.getEyeHeight(Pose.STANDING) : entity.getEyeHeight();
    }

    public static AABB box(Entity entity) {
        return hideSneak(entity) ? entity.getDimensions(Pose.STANDING).makeBoundingBox(entity.position()) : entity.getBoundingBox();
    }
}
