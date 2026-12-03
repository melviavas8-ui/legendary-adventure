package klodovka.klaifmvp.render.world;

import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material.Baked;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class LoweredBlockModel implements BlockStateModel {

    private final Map<BlockStateModelPart, BlockStateModelPart> parts = new IdentityHashMap<>();

    private final BlockStateModel source;

    private static LoweredBlockModel cachedLowered;

    private static BlockStateModel cachedSource;

    private static Vector3fc lower(Vector3fc vector) {
        return new Vector3f(vector.x(), vector.y() * 0.9375F, vector.z());
    }

    @Override
    public Baked particleMaterial() {
        return this.source.particleMaterial();
    }

    private LoweredBlockModel(BlockStateModel source) {
        this.source = source;
    }

    private static BakedQuad lower(BakedQuad bakedQuad) {
        return new BakedQuad(
            lower(bakedQuad.position0()), 
            lower(bakedQuad.position1()), 
            lower(bakedQuad.position2()), 
            lower(bakedQuad.position3()), 
            bakedQuad.packedUV0(), 
            bakedQuad.packedUV1(), 
            bakedQuad.packedUV2(), 
            bakedQuad.packedUV3(), 
            bakedQuad.direction(), 
            bakedQuad.materialInfo());
    }

    @Override
    public int materialFlags() {
        return this.source.materialFlags();
    }

    @Override
    public synchronized void collectParts(RandomSource random, List<BlockStateModelPart> blockStateModelParts) {
        int var3 = blockStateModelParts.size();
        this.source.collectParts(random, blockStateModelParts);
        for (int index = var3; index < blockStateModelParts.size(); index++) {
            blockStateModelParts.set(index, this.parts.computeIfAbsent((BlockStateModelPart) blockStateModelParts.get(index), LoweredPart::new));
        }
    }

    // $VF: Removed empty exception range
    public static BlockStateModel forState(BlockStateModel cachedSource2, BlockState blockState) {
        if (!blockState.is(Blocks.FARMLAND) && !blockState.is(Blocks.DIRT_PATH)) {
            return cachedSource2;
        } else {
            synchronized (LoweredBlockModel.class) {
                if (cachedSource != cachedSource2) {
                    cachedSource = cachedSource2;
                    cachedLowered = new LoweredBlockModel(cachedSource2);
                }
                return cachedLowered;
            }
        }
    }

    static final class LoweredPart implements BlockStateModelPart {

        private final BlockStateModelPart source;

        private final Map<Direction, List<BakedQuad>> faces = new EnumMap<>(Direction.class);

        private final List<BakedQuad> unculled;

        LoweredPart(BlockStateModelPart source) {
            this.source = source;
            for (Direction direction : Direction.values()) {
                this.faces.put(direction, source.getQuads(direction).stream().map(LoweredBlockModel::lower).toList());
            }
            this.unculled = source.getQuads(null).stream().map(LoweredBlockModel::lower).toList();
        }

        @Override
        public boolean useAmbientOcclusion() {
            return this.source.useAmbientOcclusion();
        }

        @Override
        public Baked particleMaterial() {
            return this.source.particleMaterial();
        }

        @Override
        public int materialFlags() {
            return this.source.materialFlags();
        }

        @Override
        public List<BakedQuad> getQuads(Direction direction) {
            return direction == null ? this.unculled : this.faces.get(direction);
        }
    }
}
