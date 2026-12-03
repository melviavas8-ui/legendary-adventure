package klodovka.klaifmvp.automation.food;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import klodovka.klaifmvp.automation.food.FoodSelection.Candidate;
import klodovka.klaifmvp.automation.food.FoodSelection.Kind;
import klodovka.klaifmvp.automation.food.FoodSelection.Location;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

public final class FoodProfiles {

    private FoodProfiles() {
    }

    private static void add(
        List<Candidate<ItemStack>> candidates, 
        ItemStack stack, 
        Location location, 
        int containerSlot, 
        Function<ItemStack, Profile> function) {
        if (!stack.isEmpty()) {
            Profile profile = (Profile) function.apply(stack);
            if (profile != null) {
                candidates.add(new Candidate<>(
                    stack.copy(), 
                    profile.kind(), 
                    location, 
                    containerSlot, 
                    profile.nutrition(), 
                    profile.saturation(), 
                    profile.safe()));
            }
        }
    }

    public static List<Candidate<ItemStack>> collect(LocalPlayer player, Function<ItemStack, Profile> function) {
        ArrayList list = new ArrayList();
        int selectedSlot = player.getInventory().getSelectedSlot();
        int containerSlot = 36 + selectedSlot;
        add(list, player.getOffhandItem(), Location.OFF_HAND, 45, function);
        add(list, player.getMainHandItem(), Location.MAIN_HAND, containerSlot, function);
        for (int index = 36; index < 45; index++) {
            if (index != containerSlot) {
                add(list, player.inventoryMenu.getSlot(index).getItem(), Location.HOTBAR, index, function);
            }
        }
        for (int index2 = 9; index2 < 36; index2++) {
            add(list, player.inventoryMenu.getSlot(index2).getItem(), Location.INVENTORY, index2, function);
        }
        return List.copyOf(list);
    }

    public record Profile(Kind kind, int nutrition, float saturation, boolean safe) {
    }
}
