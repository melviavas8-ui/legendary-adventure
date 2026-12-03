package klodovka.klaifmvp.automation;

import java.util.Collection;
import java.util.List;
import net.minecraft.world.item.ItemStack;

public final class AnimalFeedProgress {

    public static boolean observe(Progress progress, BrewingRecipe brewingRecipe, List<ItemStack> stacks, int var3, int var4) {
        int var5 = brewingRecipe.minimumStage(stacks);
        if (var3 == 0 && var5 >= var4 && !stacks.stream().anyMatch(ItemStack::isEmpty)) {
            progress.confirmed = Math.max(progress.confirmed, var5);
            progress.retries = 0;
            return true;
        } else {
            return false;
        }
    }

    public static boolean allConfirmed(Collection<Progress> progressList, int var1) {
        return progressList.stream()
            .anyMatch(progress -> progress.active) && 
            progressList.stream()
            .filter(progress2 -> progress2.active)
            .allMatch(progress3 -> progress3.confirmed >= var1);
    }

    public static boolean allFed(Collection<Progress> progressList, int var1) {
        return progressList.stream()
            .anyMatch(progress -> progress.active) && 
            progressList.stream()
            .filter(progress2 -> progress2.active)
            .allMatch(progress3 -> progress3.fed >= var1);
    }

    private AnimalFeedProgress() {
    }

    public static final class Progress {

        public int fed;

        public long checkAfter;

        public int confirmed;

        public boolean active;

        public int retries;
    }
}
