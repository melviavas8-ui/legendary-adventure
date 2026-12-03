package klodovka.klaifmvp.combat;

import java.util.UUID;
import klodovka.klaifmvp.combat.CrystalActionPlanner.ActionType;
import klodovka.klaifmvp.combat.ExplosionActionState.Action;
import net.minecraft.world.phys.Vec3;

public final class CrystalOpenWindow {

    private UUID target;

    private Vec3 openedAt;

    public static boolean hasCrystalOpportunity(boolean var0, ActionType actionType) {
        return var0 || actionType == ActionType.PLACE_CRYSTAL || actionType == ActionType.PLACE_OBSIDIAN;
    }

    public boolean blocksCrystals(ExplosionActionState explosionActionState, int var2) {
        return explosionActionState != null && 
            explosionActionState.action() != Action.DONE && 
            (explosionActionState.action() != Action.EXPLODE || 
            !explosionActionState.waiting()) && 
            !explosionActionState.timedOut(var2);
    }

    public boolean crystalPhase(UUID uUID, Vec3 vector) {
        return this.target != null && 
            this.target.equals(uUID) && 
            this.openedAt.distanceToSqr(new Vec3(vector.x, this.openedAt.y, vector.z)) <= 9.0 && 
            Math.abs(this.openedAt.y - vector.y) <= 6.0;
    }

    public void opened(UUID target, Vec3 openedAt) {
        this.target = target;
        this.openedAt = openedAt;
    }

    public void reset() {
        this.target = null;
        this.openedAt = null;
    }
}
