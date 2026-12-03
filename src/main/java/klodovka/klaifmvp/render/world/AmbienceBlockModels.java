package klodovka.klaifmvp.render.world;

import java.util.concurrent.ConcurrentHashMap;
import klodovka.klaifmvp.module.impl.visual.AmbienceModule;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class AmbienceBlockModels {

    private static volatile boolean active;

    private static final BlockState NO_LOG_REPLACEMENT = Blocks.AIR.defaultBlockState();

    private static final boolean MODEL_SWAP_ENABLED = false;

    private static final ConcurrentHashMap<Block, BlockState> LOG_REPLACEMENTS = new ConcurrentHashMap<>();

    private static BlockState resolveLogReplacement(Block block) {
        String path = BuiltInRegistries.BLOCK.getKey(block).getPath();
        if (!block.defaultBlockState()
            .is(BlockTags.LOGS) && 
            !path.endsWith("_log") && 
            !path.endsWith("_wood") && 
            !path.endsWith("_stem") && 
            !path.endsWith("_hyphae")) {
            return NO_LOG_REPLACEMENT;
        } else {
            boolean var2 = path.startsWith("stripped_");
            boolean var3 = path.endsWith("_wood") || path.endsWith("_hyphae");
            return (var3 ? (var2 ? Blocks.STRIPPED_CHERRY_WOOD : Blocks.CHERRY_WOOD) : (var2 ? Blocks.STRIPPED_CHERRY_LOG : Blocks.CHERRY_LOG)).defaultBlockState();
        }
    }

    public static void tick(AmbienceModule ambienceModule, Minecraft client) {
        setActive(ambienceModule.sakuraSelected(), client);
    }

    private AmbienceBlockModels() {
    }

    public static void clearCache() {
        LOG_REPLACEMENTS.clear();
    }

    private static void setActive(boolean active2, Minecraft client) {
        if (active != active2) {
            active = active2;
        }
    }

    public static BlockState modelState(BlockState blockState) {
        if (!active) {
            return blockState;
        } else if (recolorsLeaves(blockState)) {
            return Blocks.CHERRY_LEAVES.defaultBlockState();
        } else if (recolorsGround(blockState)) {
            return Blocks.DYED_TERRACOTTA.pink().defaultBlockState();
        } else {
            Block block = blockState.getBlock();
            if (!(block instanceof RotatedPillarBlock) && !blockState.is(BlockTags.LOGS)) {
                return blockState;
            } else {
                BlockState blockState2 = LOG_REPLACEMENTS.computeIfAbsent(block, AmbienceBlockModels::resolveLogReplacement);
                if (blockState2 == NO_LOG_REPLACEMENT) {
                    return blockState;
                } else {
                    return blockState.hasProperty(RotatedPillarBlock.AXIS) ? blockState2.setValue(RotatedPillarBlock.AXIS, blockState.getValue(RotatedPillarBlock.AXIS)) : blockState2;
                }
            }
        }
    }

    public static boolean recolorsLeaves(BlockState blockState) {
        return active && blockState != null && (blockState.getBlock() instanceof LeavesBlock || blockState.is(BlockTags.LEAVES));
    }

    public static boolean recolorsGround(BlockState blockState) {
        return active && 
            blockState != null && 
            (blockState.is(BlockTags.DIRT) || 
            blockState.is(Blocks.DIRT) || 
            blockState.is(Blocks.COARSE_DIRT) || 
            blockState.is(Blocks.ROOTED_DIRT) || 
            blockState.is(Blocks.GRASS_BLOCK) || 
            blockState.is(Blocks.PODZOL) || 
            blockState.is(Blocks.MYCELIUM) || 
            blockState.is(Blocks.DIRT_PATH) || 
            blockState.is(Blocks.FARMLAND) || 
            blockState.is(Blocks.MUD) || 
            blockState.is(Blocks.PACKED_MUD) || 
            blockState.is(Blocks.MOSS_BLOCK) || 
            blockState.is(Blocks.PALE_MOSS_BLOCK));
    }

    public static void disable() {
        setActive(false, Minecraft.getInstance());
        clearCache();
    }
}
