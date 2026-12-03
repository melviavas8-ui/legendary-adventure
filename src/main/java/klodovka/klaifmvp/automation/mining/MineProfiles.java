package klodovka.klaifmvp.automation.mining;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import klodovka.klaifmvp.server.ServerProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class MineProfiles {

    public static final String MODE_FUNTIME = "FunTime";

    public static final String MODE_NONE = "None";

    public static final String MODE_AUTO = "Auto";

    public static final Profile FUNTIME_MAIN = profile("funtime-main", ServerProfile.FUNTIME, -86, 72, -5, -66, 81, 15);

    public static final Profile HOLYWORLD_FIRST = profile("holyworld-first", ServerProfile.HOLYWORLD, 43, 73, 38, 61, 82, 56);

    public static final String MODE_HOLYWORLD = "HolyWorld";

    public static final Profile HOLYWORLD_SECOND = profile("holyworld-second", ServerProfile.HOLYWORLD, 43, 70, 74, 61, 82, 92);

    private static final List<Profile> HOLYWORLD_MINES = List.of(HOLYWORLD_FIRST, HOLYWORLD_SECOND);

    public static Optional<Profile> select(String var0, ServerProfile serverProfile, BlockPos pos) {
        String var3 = var0 == null ? "Auto".toLowerCase(Locale.ROOT) : var0.trim().toLowerCase(Locale.ROOT);
        return switch(var3) {
            case "funtime" ->
                Optional.of(FUNTIME_MAIN);
            case "holyworld" ->
                nearestHolyWorld(pos);
            case "none", "generic" ->
                Optional.empty();
            default ->
                switch(serverProfile) {
                    case FUNTIME ->
                        Optional.of(FUNTIME_MAIN);
                    case HOLYWORLD ->
                        nearestHolyWorld(pos);
                    default ->
                        Optional.empty();
                };
        };
    }

    private MineProfiles() {
    }

    private static Optional<Profile> nearestHolyWorld(BlockPos pos) {
        return pos == null ? Optional.of(HOLYWORLD_FIRST) : HOLYWORLD_MINES.stream()
            .min(Comparator.comparingDouble(profile -> profile.distanceToSqr(pos)));
    }

    private static Profile profile(String id, ServerProfile serverProfile, int var2, int var3, int var4, int var5, int var6, int var7) {
        return new Profile(id, serverProfile, new BlockPos(Math.min(var2, var5), Math.min(var3, var6), Math.min(var4, var7)), new BlockPos(Math.max(var2, var5), Math.max(var3, var6), Math.max(var4, var7)));
    }

    public static List<Profile> holyWorldMines() {
        return HOLYWORLD_MINES;
    }

    public record Profile(String id, ServerProfile server, BlockPos min, BlockPos max) {

        public int topY() {
            return this.max.getY();
        }

        public int bottomY() {
            return this.min.getY();
        }

        public AABB box() {
            return new AABB(
                this.min.getX(), 
                this.min.getY(), 
                this.min.getZ(), 
                this.max.getX() + 1.0, 
                this.max.getY() + 1.0, 
                this.max.getZ() + 1.0);
        }

        public double distanceToSqr(BlockPos pos) {
            return this.box().distanceToSqr(Vec3.atCenterOf(pos));
        }
    }
}
