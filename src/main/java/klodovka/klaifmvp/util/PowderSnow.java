package klodovka.klaifmvp.util;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;

public final class PowderSnow {

    private PowderSnow() {
    }

    public static boolean isInPowderSnow(Player player) {
        return player.isInPowderSnow || player.wasInPowderSnow || player.getInBlockState().is(Blocks.POWDER_SNOW);
    }
}
