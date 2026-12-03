package klodovka.klaifmvp.module.impl.combat;

import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.event.Render3DEvent;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.gizmos.Gizmo;
import net.minecraft.gizmos.GizmoPrimitives;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.Gizmos.TemporaryCollection;
import net.minecraft.gizmos.SimpleGizmoCollector;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class HitBoxesModule extends Module implements MinecraftAccess {

    public final BooleanSetting showSize;

    public final NumberSetting size = this.register(new NumberSetting("Size", 3.0, 1.0, 10.0, 0.5, ""));

    public final BooleanSetting withAura = this.register(new BooleanSetting("With Aura", false));

    private static final float LINE_WIDTH = 1.5F;

    public final BooleanSetting yModification;

    private static final double MAX_RENDER_DISTANCE_SQR = 4096.0;

    private static final int EYE_COLOR = -43691;

    private static final int HITBOX_COLOR = -16711809;

    public boolean appliesTo(Entity entity) {
        return this.isEnabled() && entity instanceof LivingEntity entity2 && entity2.isAlive();
    }

    public HitBoxesModule() {
        super("HitBoxes", "Expands the collision size of surrounding entities for easier hits", ModuleCategory.COMBAT, -1);
        this.showSize = this.register(new BooleanSetting("Show Size", false));
        this.yModification = this.register(new BooleanSetting("Y Size", false));
    }

    private AABB interpolatedBox(LivingEntity entity, float var2) {
        AABB bounds = this.expandBoundingBox(entity.getBoundingBox());
        double var4 = Mth.lerp((double) var2, entity.xOld, entity.getX());
        double var6 = Mth.lerp((double) var2, entity.yOld, entity.getY());
        double var8 = Mth.lerp((double) var2, entity.zOld, entity.getZ());
        return bounds.move(var4 - entity.getX(), var6 - entity.getY(), var8 - entity.getZ());
    }

    public static HitBoxesModule getInstance() {
        return ModuleManager.INSTANCE.getFeature(HitBoxesModule.class);
    }

    @Subscribe
    public void onRender3D(Render3DEvent event) {
        if (this.isEnabled() && 
            this.showSize.getValue() && 
            mc.player != null && 
            mc.level != null && 
            event.getClient().levelRenderer != null) {
            float gameTimeDeltaPartialTick = event.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            SimpleGizmoCollector simpleGizmoCollector = new SimpleGizmoCollector();
            try (TemporaryCollection temporaryCollection = Gizmos.withCollector(simpleGizmoCollector)) {
                for (Entity entity : mc.level.entitiesForRendering()) {
                    if (entity instanceof LivingEntity entity2 && 
                        entity2.isAlive() && 
                        entity != mc.player && 
                        !(mc.player.distanceToSqr(entity) > 4096.0)) {
                        AABB bounds = this.interpolatedBox(entity2, gameTimeDeltaPartialTick);
                        Gizmos.addGizmo(new BoundingBoxGizmo(bounds, -16711809, 1.5F)).setAlwaysOnTop();
                        double var9 = Mth.lerp((double) gameTimeDeltaPartialTick, entity2.yOld, entity2.getY()) + entity2.getEyeHeight();
                        AABB bounds2 = new AABB(bounds.minX, var9 - 0.01, bounds.minZ, bounds.maxX, var9 + 0.01, bounds.maxZ);
                        Gizmos.addGizmo(new BoundingBoxGizmo(bounds2, -43691, 1.5F)).setAlwaysOnTop();
                    }
                }
            }
            event.getClient().levelRenderer.addMainThreadGizmos(simpleGizmoCollector.drainGizmos());
        }
    }

    public static HitBoxesModule getEnabled() {
        return ModuleManager.INSTANCE.getEnabled(HitBoxesModule.class);
    }

    public AABB expandBoundingBox(AABB bounds) {
        double horizontalExpansion = this.getHorizontalExpansion();
        return bounds.inflate(horizontalExpansion, this.getVerticalExpansion(), horizontalExpansion);
    }

    public double getVerticalExpansion() {
        return this.yModification.getValue() ? this.getHorizontalExpansion() : 0.0;
    }

    public double getHorizontalExpansion() {
        return this.size.getValue() / 10.0;
    }

    public double getAuraExpansion() {
        return this.isEnabled() && this.withAura.getValue() ? this.getHorizontalExpansion() : 0.0;
    }

    record BoundingBoxGizmo(AABB box, int color, float lineWidth) implements Gizmo {

        @Override
        public void emit(GizmoPrimitives gizmoPrimitives, float var2) {
            Vec3 vector = new Vec3(this.box.minX, this.box.minY, this.box.minZ);
            Vec3 vector2 = new Vec3(this.box.minX, this.box.minY, this.box.maxZ);
            Vec3 vector3 = new Vec3(this.box.minX, this.box.maxY, this.box.minZ);
            Vec3 vector4 = new Vec3(this.box.minX, this.box.maxY, this.box.maxZ);
            Vec3 vector5 = new Vec3(this.box.maxX, this.box.minY, this.box.minZ);
            Vec3 vector6 = new Vec3(this.box.maxX, this.box.minY, this.box.maxZ);
            Vec3 vector7 = new Vec3(this.box.maxX, this.box.maxY, this.box.minZ);
            Vec3 vector8 = new Vec3(this.box.maxX, this.box.maxY, this.box.maxZ);
            gizmoPrimitives.addLine(vector, vector2, this.color, this.lineWidth);
            gizmoPrimitives.addLine(vector, vector3, this.color, this.lineWidth);
            gizmoPrimitives.addLine(vector, vector5, this.color, this.lineWidth);
            gizmoPrimitives.addLine(vector2, vector4, this.color, this.lineWidth);
            gizmoPrimitives.addLine(vector2, vector6, this.color, this.lineWidth);
            gizmoPrimitives.addLine(vector3, vector4, this.color, this.lineWidth);
            gizmoPrimitives.addLine(vector3, vector7, this.color, this.lineWidth);
            gizmoPrimitives.addLine(vector5, vector6, this.color, this.lineWidth);
            gizmoPrimitives.addLine(vector5, vector7, this.color, this.lineWidth);
            gizmoPrimitives.addLine(vector6, vector8, this.color, this.lineWidth);
            gizmoPrimitives.addLine(vector4, vector8, this.color, this.lineWidth);
            gizmoPrimitives.addLine(vector7, vector8, this.color, this.lineWidth);
        }
    }
}
