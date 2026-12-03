package klodovka.klaifmvp.combat;

import java.util.Collection;
import klodovka.klaifmvp.event.Render3DEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.Gizmo;
import net.minecraft.gizmos.GizmoPrimitives;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.Gizmos.TemporaryCollection;
import net.minecraft.gizmos.SimpleGizmoCollector;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class CombatGizmos {

    private CombatGizmos() {
    }

    static void render(Render3DEvent event, Collection<BlockPos> posList, int color) {
        if (!posList.isEmpty() && event.getClient().levelRenderer != null) {
            SimpleGizmoCollector simpleGizmoCollector = new SimpleGizmoCollector();
            try (TemporaryCollection temporaryCollection = Gizmos.withCollector(simpleGizmoCollector)) {
                for (BlockPos pos : posList) {
                    Gizmos.addGizmo(new Box(new AABB(pos).inflate(0.002), color, 1.6F)).setAlwaysOnTop();
                }
            }
            event.getClient().levelRenderer.addMainThreadGizmos(simpleGizmoCollector.drainGizmos());
        }
    }

    record Box(AABB box, int color, float width) implements Gizmo {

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
            gizmoPrimitives.addLine(vector, vector2, this.color, this.width);
            gizmoPrimitives.addLine(vector, vector3, this.color, this.width);
            gizmoPrimitives.addLine(vector, vector5, this.color, this.width);
            gizmoPrimitives.addLine(vector2, vector4, this.color, this.width);
            gizmoPrimitives.addLine(vector2, vector6, this.color, this.width);
            gizmoPrimitives.addLine(vector3, vector4, this.color, this.width);
            gizmoPrimitives.addLine(vector3, vector7, this.color, this.width);
            gizmoPrimitives.addLine(vector5, vector6, this.color, this.width);
            gizmoPrimitives.addLine(vector5, vector7, this.color, this.width);
            gizmoPrimitives.addLine(vector6, vector8, this.color, this.width);
            gizmoPrimitives.addLine(vector4, vector8, this.color, this.width);
            gizmoPrimitives.addLine(vector7, vector8, this.color, this.width);
        }
    }
}
