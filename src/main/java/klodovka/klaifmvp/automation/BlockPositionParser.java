package klodovka.klaifmvp.automation;

import java.util.Locale;
import java.util.Optional;
import net.minecraft.core.BlockPos;

public final class BlockPositionParser {

    // $VF: Removed empty exception range
    public static Optional<BlockPos> parse(String var0) {
        if (var0 == null) {
            return Optional.empty();
        } else {
            String var1 = var0.trim().toLowerCase(Locale.ROOT);
            if (!var1.isEmpty() && !var1.equals("auto")) {
                var1 = var1.replace("(", "").replace(")", "").replace("[", "").replace("]", "");
                String[] values = var1.split("[,;\\s]+");
                if (values.length != 3) {
                    return Optional.empty();
                } else {
                    try {
                        return Optional.of(new BlockPos(Integer.parseInt(values[0]), Integer.parseInt(values[1]), Integer.parseInt(values[2])));
                    } catch (NumberFormatException failure) {
                        return Optional.empty();
                    }
                }
            } else {
                return Optional.empty();
            }
        }
    }

    private BlockPositionParser() {
    }
}
