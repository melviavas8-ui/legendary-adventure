package klodovka.klaifmvp.automation;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

public enum BrewingRecipe {

    FIRE("Огнестойкость", Supply.MAGMA, Supply.REDSTONE, Potions.FIRE_RESISTANCE, Potions.LONG_FIRE_RESISTANCE), STRENGTH("Сила 2", Supply.BLAZE, Supply.GLOWSTONE, Potions.STRENGTH, Potions.STRONG_STRENGTH), SPEED("Скорость 2", Supply.SUGAR, Supply.GLOWSTONE, Potions.SWIFTNESS, Potions.STRONG_SWIFTNESS);

    private final List<Holder<Potion>> stages;

    // $VF: synthetic field
    private final List<Supply> ingredients;

    public final String label;

    private BrewingRecipe(String label, Supply supply, Supply supply2, Holder<Potion> holder, Holder<Potion> holder2) {
        this.label = label;
        this.ingredients = List.of(Supply.WART, supply, supply2);
        this.stages = List.of(Potions.WATER, Potions.AWKWARD, holder, holder2);
    }

    public boolean finished(ItemStack stack) {
        return this.stage(stack) == 3;
    }

    public int stage(ItemStack stack) {
        if (!stack.is(Items.POTION)) {
            return -1;
        } else {
            PotionContents potionContents = stack.get(DataComponents.POTION_CONTENTS);
            if (potionContents != null && potionContents.isPotionWithoutCustomEffects()) {
                for (int index = 0; index < this.stages.size(); index++) {
                    if (potionContents.is(this.stages.get(index))) {
                        return index;
                    }
                }
                return -1;
            } else {
                return -1;
            }
        }
    }

    public Supply ingredient(int var1) {
        return this.ingredients.get(var1 - 1);
    }

    public int minimumStage(List<ItemStack> stacks) {
        int var2 = 3;
        for (ItemStack stack : stacks) {
            if (stack.isEmpty()) {
                var2 = 0;
            } else {
                int var5 = this.stage(stack);
                if (var5 < 0) {
                    return -1;
                }
                var2 = Math.min(var2, var5);
            }
        }
        return var2;
    }

    public Holder<Potion> potion(int var1) {
        return this.stages.get(var1);
    }

    public static enum Supply {

        WART(Items.NETHER_WART, "незерский нарост"),
        BLAZE(Items.BLAZE_POWDER, "огненный порошок"),
        MAGMA(Items.MAGMA_CREAM, "сгусток магмы"),
        REDSTONE(Items.REDSTONE, "редстоун"),
        GLOWSTONE(Items.GLOWSTONE_DUST, "светопыль"),
        SUGAR(Items.SUGAR, "сахар"),
        WATER(Items.POTION, "бутылочки воды");

        public final Item item;

        public final String label;

        public boolean matches(ItemStack stack) {
            if (!stack.is(this.item)) {
                return false;
            } else if (this != WATER) {
                return true;
            } else {
                PotionContents potionContents = stack.get(DataComponents.POTION_CONTENTS);
                return potionContents != null && potionContents.isPotionWithoutCustomEffects() && potionContents.is(Potions.WATER);
            }
        }

        private Supply(Item item, String label) {
            this.item = item;
            this.label = label;
        }
    }
}
