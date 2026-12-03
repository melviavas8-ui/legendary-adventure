package klodovka.klaifmvp.combat;

import klodovka.klaifmvp.combat.CrystalActionPlanner.ActionType;
import klodovka.klaifmvp.combat.CrystalActionPlanner.TargetPlan;

public final class CrystalActionRanking {

    private CrystalActionRanking() {
    }

    public static Choice best(Choice choice, Choice choice2) {
        if (choice2 == null || choice2.plan() == null) {
            return choice;
        } else if (choice != null && choice.plan() != null) {
            int var2 = Integer.compare(priority(choice2), priority(choice));
            if (var2 != 0) {
                return var2 > 0 ? choice2 : choice;
            } else {
                float var3 = adjustedScore(choice2) - adjustedScore(choice);
                if (Math.abs(var3) > 0.001F) {
                    return var3 > 0.0F ? choice2 : choice;
                } else {
                    return choice2.distanceSquared() < choice.distanceSquared() ? choice2 : choice;
                }
            }
        } else {
            return choice2;
        }
    }

    private static int priority(Choice choice) {
        return switch(choice.plan().action()) {
            case EXPLODE ->
                5;
            case PLACE_CRYSTAL, PLACE_OBSIDIAN ->
                choice.inAttackRange() ? 4 : 3;
            case DIG ->
                2;
            case AWAIT ->
                1;
        };
    }

    private static float adjustedScore(Choice choice) {
        return choice.score() - (choice.plan().action() == ActionType.PLACE_OBSIDIAN ? 3.0F : 0.0F) + (choice.preferred() ? 1.0F : 0.0F);
    }

    public record Choice(TargetPlan plan, float score, boolean inAttackRange, boolean preferred, double distanceSquared) {
    }
}
