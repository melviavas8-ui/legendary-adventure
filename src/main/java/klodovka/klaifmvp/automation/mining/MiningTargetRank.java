package klodovka.klaifmvp.automation.mining;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class MiningTargetRank {

    public static <T> Optional<Candidate<T>> easierNeighbor(Candidate<T> candidate, List<Candidate<T>> candidates, boolean var2) {
        return candidate != null && 
            candidates != null && 
            !candidates.isEmpty() ? candidates.stream()
            .filter(Candidate::safe)
            .filter(Candidate::inWorkArea)
            .filter(candidate2 -> var2 || 
            candidate2.visible())
            .filter(candidate3 -> candidate3.hardness() >= 0.0F)
            .filter(candidate4 -> candidate4.hardness() < candidate.hardness())
            .min(Comparator.<Candidate<T>>comparingDouble(Candidate::hardness)
            .thenComparingDouble(Candidate::distanceSquared)) : Optional.empty();
    }

    public static <T> Optional<Candidate<T>> select(List<Candidate<T>> candidates, DiggingMode diggingMode, boolean var2) {
        if (candidates != null && !candidates.isEmpty()) {
            DiggingMode diggingMode2 = diggingMode == null ? DiggingMode.EVERYONE : diggingMode;
            return candidates.stream()
                .filter(Candidate::safe)
                .filter(Candidate::inWorkArea)
                .filter(candidate -> var2 || 
                candidate.visible())
                .filter(candidate2 -> diggingMode2 != DiggingMode.ONLY_ORE || 
                candidate2.ore())
                .min(comparator(diggingMode2));
        } else {
            return Optional.empty();
        }
    }

    private static int verticalRank(int var0) {
        if (var0 == 0) {
            return 0;
        } else {
            return var0 > 0 ? 1 : 2;
        }
    }

    private static <T> Comparator<Candidate<T>> comparator(DiggingMode diggingMode) {
        return Comparator.<Candidate<T>>comparingInt(candidate -> diggingMode == DiggingMode.ORE_PRIORITY && 
            candidate.ore() ? 0 : 1)
            .thenComparingInt(candidate2 -> verticalRank(candidate2.verticalOffset()))
            .thenComparingDouble(Candidate::distanceSquared);
    }

    private MiningTargetRank() {
    }

    public record Candidate<T>(T value, boolean safe, boolean ore, boolean visible, boolean inWorkArea, int verticalOffset, double distanceSquared, float hardness) {
    }

    public static enum DiggingMode {

        EVERYONE, ORE_PRIORITY, ONLY_ORE
    }
}
