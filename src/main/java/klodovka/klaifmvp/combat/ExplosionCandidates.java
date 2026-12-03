package klodovka.klaifmvp.combat;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class ExplosionCandidates {

    private ExplosionCandidates() {
    }

    public static Iterable<BlockPos> candidates(Vec3 vector, float var1) {
        return (Iterable<BlockPos>) (Float.isFinite(var1) && 
            !(var1 <= 0.0F) ? BlockPos.betweenClosed(new BlockPos(Mth.floor(vector.x - var1 - 1.0E-7), Mth.floor(vector.y - var1 - 1.0E-7), Mth.floor(vector.z - var1 - 1.0E-7)), new BlockPos(Mth.floor(vector.x + var1), Mth.floor(vector.y + var1), Mth.floor(vector.z + var1))) : List.of());
    }
}
