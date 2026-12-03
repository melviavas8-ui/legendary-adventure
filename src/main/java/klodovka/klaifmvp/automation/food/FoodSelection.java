package klodovka.klaifmvp.automation.food;

import java.util.Collection;
import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;

public final class FoodSelection {

    public static <T> Optional<Candidate<T>> selectApple(Collection<Candidate<T>> candidates, boolean var1, boolean var2) {
        return candidates.stream()
            .filter(candidate -> candidate.kind() == Kind.GOLDEN_APPLE && 
            var1 || 
            candidate.kind() == Kind.ENCHANTED_GOLDEN_APPLE && 
            var2)
            .min(Comparator.<Candidate<T>>comparingInt(candidate2 -> candidate2.kind() == Kind.ENCHANTED_GOLDEN_APPLE ? 0 : 1)
            .thenComparingInt(candidate3 -> locationRank(candidate3.location()))
            .thenComparingInt(Candidate::containerSlot));
    }

    private static boolean isAllowedFood(Candidate<?> candidate, boolean var1, boolean var2) {
        return switch(candidate.kind()) {
            case GOLDEN_APPLE ->
                true;
            case FOOD ->
                !var1;
            case INVISIBILITY_POTION ->
                !var2;
            default ->
                false;
        };
    }

    public static <T> Optional<Candidate<T>> selectFood(Collection<Candidate<T>> candidates, boolean var1, boolean var2) {
        var optional = candidates.stream()
            .filter(candidate -> isAllowedFood((Candidate<?>) candidate, var1, var2))
            .filter(candidate2 -> candidate2.location() == Location.OFF_HAND || 
            candidate2.location() == Location.MAIN_HAND)
            .min(Comparator.comparingInt(candidate3 -> candidate3.location() == Location.OFF_HAND ? 0 : 1));
        return optional.isPresent() ? optional : candidates.stream()
            .filter(candidate4 -> isAllowedFood((Candidate<?>) candidate4, var1, var2))
            .filter(candidate5 -> candidate5.location() == Location.HOTBAR || 
            candidate5.location() == Location.INVENTORY)
            .min(foodComparator());
    }

    private static int foodRank(Candidate<?> candidate) {
        if (candidate.kind() == Kind.FOOD) {
            return candidate.safe() ? 0 : 2;
        } else {
            return 1;
        }
    }

    private static <T> Comparator<Candidate<T>> foodComparator() {
        return Comparator.<Candidate<T>>comparingInt(candidate -> foodRank((Candidate<?>) candidate))
            .thenComparing(Comparator.<Candidate<T>>comparingDouble(candidate2 -> candidate2.foodValue())
            .reversed())
            .thenComparingInt(candidate3 -> locationRank(candidate3.location()))
            .thenComparingInt(Candidate::containerSlot);
    }

    private FoodSelection() {
    }

    private static int locationRank(Location location) {
        return switch(location) {
            case MAIN_HAND ->
                0;
            case INVENTORY ->
                1;
            case OFF_HAND ->
                2;
            case HOTBAR ->
                3;
        };
    }

    public record Candidate<T>(T value, Kind kind, Location location, int containerSlot, int nutrition, float saturation, boolean safe) {

        double foodValue() {
            return (double) this.nutrition * this.saturation;
        }

        public Candidate(T value, Kind kind, Location location, int containerSlot, int nutrition, float saturation, boolean safe) {
            Objects.requireNonNull(value, "value");
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(location, "location");
            this.value = (T) value;
            this.kind = kind;
            this.location = location;
            this.containerSlot = containerSlot;
            this.nutrition = nutrition;
            this.saturation = saturation;
            this.safe = safe;
        }
    }

    public static enum Kind {

        FOOD, GOLDEN_APPLE, ENCHANTED_GOLDEN_APPLE, INVISIBILITY_POTION
    }

    public static enum Location {

        OFF_HAND, MAIN_HAND, HOTBAR, INVENTORY
    }
}
