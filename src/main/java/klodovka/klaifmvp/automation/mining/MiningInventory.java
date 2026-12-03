package klodovka.klaifmvp.automation.mining;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public final class MiningInventory {

    private static final List<Block> COMMON_TUNNEL_BLOCKS = List.of(
        Blocks.STONE, 
        Blocks.COBBLESTONE, 
        Blocks.DEEPSLATE, 
        Blocks.COBBLED_DEEPSLATE, 
        Blocks.TUFF, 
        Blocks.ANDESITE, 
        Blocks.DIORITE, 
        Blocks.GRANITE, 
        Blocks.DIRT, 
        Blocks.COARSE_DIRT, 
        Blocks.GRAVEL, 
        Blocks.NETHERRACK, 
        Blocks.BLACKSTONE, 
        Blocks.BASALT, 
        Blocks.END_STONE);

    public static boolean isSafeBreakTarget(Block block) {
        if (block != null && block != Blocks.AIR) {
            String path = BuiltInRegistries.BLOCK.getKey(block).getPath();
            return !Set.of(
                "bedrock", 
                "barrier", 
                "command_block", 
                "chain_command_block", 
                "repeating_command_block", 
                "structure_block", 
                "jigsaw", 
                "end_portal", 
                "end_portal_frame", 
                "nether_portal", 
                "moving_piston", 
                "light")
                .contains(path);
        } else {
            return false;
        }
    }

    public static double durabilityPercent(ItemStack stack) {
        return stack != null && 
            !stack.isEmpty() && 
            stack.isDamageableItem() ? remainingDurability(stack) * 100.0 / Math.max(1, stack.getMaxDamage()) : 100.0;
    }

    public static String itemId(ItemStack stack) {
        return stack != null && !stack.isEmpty() ? BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().toLowerCase(Locale.ROOT) : "";
    }

    public static int remainingDurability(ItemStack stack) {
        return stack != null && 
            !stack.isEmpty() && 
            stack.isDamageableItem() ? Math.max(0, stack.getMaxDamage() - stack.getDamageValue()) : Integer.MAX_VALUE;
    }

    public static boolean isTrash(ItemStack stack, Set<String> set) {
        if (stack == null || stack.isEmpty() || set == null || set.isEmpty()) {
            return false;
        } else {
            return !stack.isDamageableItem() && stack.getEnchantments().isEmpty() ? set.contains(itemId(stack)) : false;
        }
    }

    public static int bestPickaxeSlot(LocalPlayer player) {
        int var1 = -1;
        int var2 = -1;
        for (int index = 0; index < 36; index++) {
            ItemStack item = player.getInventory().getItem(index);
            if (isPickaxe(item)) {
                int var5 = remainingDurability(item);
                if (var5 > var2) {
                    var2 = var5;
                    var1 = index;
                }
            }
        }
        return var1;
    }

    public static boolean isPickaxe(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.is(ItemTags.PICKAXES);
    }

    public static List<Block> commonTunnelBlocks() {
        return COMMON_TUNNEL_BLOCKS;
    }

    private MiningInventory() {
    }

    public static List<Block> resolveBlocks(Set<String> set) {
        ArrayList<Block> blocks = new ArrayList();
        if (set == null) {
            return blocks;
        } else {
            for (String var3 : set) {
                try {
                    Block block = BuiltInRegistries.BLOCK.getValue(Identifier.parse(var3));
                    if (block != null && block != Blocks.AIR && !blocks.contains(block)) {
                        blocks.add(block);
                    }
                } catch (RuntimeException failure) {
                }
            }
            return List.copyOf(blocks);
        }
    }

    public static int freeSlots(LocalPlayer player) {
        int var1 = 0;
        for (int index = 0; index < 36; index++) {
            if (player.getInventory().getItem(index).isEmpty()) {
                var1++;
            }
        }
        return var1;
    }

    public static boolean isCommonTunnelBlock(Block block) {
        return COMMON_TUNNEL_BLOCKS.contains(block);
    }

    public static boolean isDepositItem(ItemStack stack, Set<String> set) {
        if (stack != null && !stack.isEmpty()) {
            String var2 = itemId(stack);
            if (set != null && set.contains(var2)) {
                return true;
            } else {
                String var3 = var2.substring(var2.indexOf(58) + 1);
                return var3.startsWith("raw_") || 
                    var3.endsWith("_ore") || 
                    var3.equals("coal") || 
                    var3.equals("diamond") || 
                    var3.equals("emerald") || 
                    var3.equals("lapis_lazuli") || 
                    var3.equals("redstone") || 
                    var3.equals("amethyst_shard") || 
                    var3.equals("nether_quartz") || 
                    var3.equals("ancient_debris") || 
                    var3.equals("gold_nugget");
            }
        } else {
            return false;
        }
    }

    public static boolean isOre(Block block) {
        if (block != null && block != Blocks.AIR) {
            String path = BuiltInRegistries.BLOCK.getKey(block).getPath();
            return path.endsWith("_ore") || path.equals("ancient_debris") || path.equals("gilded_blackstone");
        } else {
            return false;
        }
    }
}
