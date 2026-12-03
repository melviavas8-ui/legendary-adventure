package klodovka.klaifmvp.automation.loot;

import java.util.Locale;
import java.util.Set;

public final class LootFilter {

    private static final Set<String> MEDIUM_REJECTED = Set.of(
        "blaze_rod", 
        "enchanted_book", 
        "trident", 
        "name_tag", 
        "sculk", 
        "sculk_sensor", 
        "ender_chest", 
        "reinforced_deepslate", 
        "pufferfish", 
        "honey_bottle", 
        "fermented_spider_eye", 
        "anvil", 
        "cooked_porkchop");

    private static final Set<String> HIGH_REJECTED = Set.of(
        "chorus_fruit", 
        "disc_fragment_5", 
        "nautilus_shell", 
        "bookshelf", 
        "cooked_mutton", 
        "skeleton_spawn_egg", 
        "creeper_spawn_egg", 
        "zombie_spawn_egg", 
        "vindicator_spawn_egg", 
        "piglin_spawn_egg", 
        "vex_spawn_egg", 
        "endermite_spawn_egg", 
        "cat_spawn_egg", 
        "fire_charge", 
        "leather", 
        "shulker_shell", 
        "experience_bottle", 
        "wither_rose", 
        "emerald", 
        "sugar", 
        "ghast_tear", 
        "dragon_breath", 
        "enchanting_table", 
        "diamond_helmet", 
        "diamond_chestplate", 
        "diamond_leggings", 
        "diamond_boots");

    public static int inventoryLimit(int var0, String var1) {
        double var2 = var1.equalsIgnoreCase("Low") ? 1.5 : (var1.equalsIgnoreCase("High") ? 0.8 : 1.0);
        return Math.max(1, (int) (var0 * var2));
    }

    private LootFilter() {
    }

    static boolean accepts(String var0, String var1, boolean var2, boolean var3) {
        String var4 = var1.toLowerCase(Locale.ROOT);
        if (var4.equals("low")) {
            return true;
        } else {
            return !MEDIUM_REJECTED.contains(var0) && 
                !var0.endsWith("_shovel") && 
                !var0.endsWith("_axe") && 
                !var0.endsWith("_banner") && 
                (!var0.endsWith("_smithing_template") || 
                var0.equals("netherite_upgrade_smithing_template")) ? !var4.equals("high") || 
                !HIGH_REJECTED.contains(var0) && 
                !var2 && 
                !var3 && 
                !var0.equals("arrow") && 
                !var0.endsWith("_arrow") && 
                !var0.endsWith("_pickaxe") : false;
        }
    }
}
