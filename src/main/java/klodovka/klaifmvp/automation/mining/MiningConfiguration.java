package klodovka.klaifmvp.automation.mining;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import net.minecraft.core.BlockPos;

public final class MiningConfiguration {

    private static final int MAX_HORIZONTAL_COORDINATE = 30000000;

    private static final int MAX_VERTICAL_COORDINATE = 2048;

    private static final Pattern IDENTIFIER = Pattern.compile("(?:[a-z0-9_.-]+:)?[a-z0-9_./-]+");

    private static Optional<GridPoint> parsePoint(String var0) {
        if (var0 == null) {
            return Optional.empty();
        } else {
            String[] values = var0.trim().split("\\s*,\\s*");
            if (values.length != 3) {
                return Optional.empty();
            } else {
                try {
                    int x = Integer.parseInt(values[0]);
                    int y = Integer.parseInt(values[1]);
                    int z = Integer.parseInt(values[2]);
                    return Math.abs((long) x) <= 30000000L && 
                        Math.abs((long) z) <= 30000000L && 
                        Math.abs((long) y) <= 2048L ? Optional.of(new GridPoint(x, y, z)) : Optional.empty();
                } catch (NumberFormatException failure) {
                    return Optional.empty();
                }
            }
        }
    }

    private MiningConfiguration() {
    }

    public static Optional<GridPoint> point(String var0) {
        return parsePoint(var0);
    }

    public static Optional<Region> region(String var0) {
        if (var0 != null && !var0.isBlank()) {
            String[] values = var0.trim().split("\\s*(?:->|:)\\s*", 2);
            if (values.length != 2) {
                return Optional.empty();
            } else {
                var point = parsePoint(values[0]);
                var point2 = parsePoint(values[1]);
                return !point.isEmpty() && 
                    !point2.isEmpty() ? Optional.of(new Region((GridPoint) point.get(), (GridPoint) point2.get())) : Optional.empty();
            }
        } else {
            return Optional.empty();
        }
    }

    public static List<GridPoint> route(String var0) {
        if (var0 != null && !var0.isBlank()) {
            ArrayList list = new ArrayList();
            for (String var5 : var0.split("[;|]")) {
                parsePoint(var5).ifPresent(list::add);
            }
            return List.copyOf(list);
        } else {
            return List.of();
        }
    }

    public static Set<String> identifiers(String var0) {
        if (var0 != null && !var0.isBlank()) {
            LinkedHashSet set = new LinkedHashSet();
            for (String var5 : var0.split("[,;\\s]+")) {
                String var6 = var5.trim().toLowerCase(Locale.ROOT);
                if (!var6.isEmpty() && IDENTIFIER.matcher(var6).matches()) {
                    set.add(var6.contains(":") ? var6 : "minecraft:" + var6);
                }
            }
            return Set.copyOf(set);
        } else {
            return Set.of();
        }
    }

    public record GridPoint(int x, int y, int z) {

        public BlockPos toBlockPos() {
            return new BlockPos(this.x, this.y, this.z);
        }
    }

    public record Region(GridPoint first, GridPoint second) {

        public boolean contains(BlockPos pos) {
            return pos.getX() >= Math.min(this.first.x, this.second.x) && 
                pos.getX() <= Math.max(this.first.x, this.second.x) && 
                pos.getY() >= Math.min(this.first.y, this.second.y) && 
                pos.getY() <= Math.max(this.first.y, this.second.y) && 
                pos.getZ() >= Math.min(this.first.z, this.second.z) && 
                pos.getZ() <= Math.max(this.first.z, this.second.z);
        }
    }
}
