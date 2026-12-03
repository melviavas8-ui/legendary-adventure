package klodovka.klaifmvp.combat;

import klodovka.klaifmvp.combat.CrystalActionPlanner.ActionType;

public final class CrystalPlacement {

    private CrystalPlacement() {
    }

    public static boolean canPlace(ActionType actionType, boolean var1, boolean var2) {
        if (actionType == null) {
            return false;
        } else {
            return switch(actionType) {
                case PLACE_CRYSTAL ->
                    var1;
                case PLACE_OBSIDIAN ->
                    var2;
                default ->
                    false;
            };
        }
    }
}
