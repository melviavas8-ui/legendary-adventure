package klodovka.klaifmvp.render.target;

import java.util.Arrays;
import java.util.IdentityHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class TargetOcclusionGrid {

    private int maxY;

    private int maxX;

    private int minZ;

    private int originY;

    private int maxZ;

    private int originZ;

    private final int[] occupancyWords = new int[1024];

    private final Vector3f scratchPosition;

    private final IdentityHashMap<BlockState, Integer> shapeMasks = new IdentityHashMap<>();

    private int minY;

    private int originX;

    public static final int WORD_COUNT = 1024;

    private int minX;

    private long lastGameTick;

    private final MutableBlockPos blockCursor = new MutableBlockPos();

    public float originY(Vec3 vector) {
        return (float) (this.originY - vector.y);
    }

    public void update(Matrix4f matrix, Vector3f[] vectors, float[] values, int pointCount, Vec3 vector) {
        double minWorldX = Double.POSITIVE_INFINITY;
        double minWorldY = minWorldX;
        double minWorldZ = minWorldX;
        double maxWorldX = Double.NEGATIVE_INFINITY;
        double maxWorldY = maxWorldX;
        double maxWorldZ = maxWorldX;
        for (int index = 0; index < pointCount; index++) {
            matrix.transformPosition(vectors[index], this.scratchPosition);
            double worldX = vector.x + this.scratchPosition.x;
            double worldY = vector.y + this.scratchPosition.y;
            double worldZ = vector.z + this.scratchPosition.z;
            float radius = values[index];
            minWorldX = Math.min(minWorldX, worldX - radius);
            maxWorldX = Math.max(maxWorldX, worldX + radius);
            minWorldY = Math.min(minWorldY, worldY - radius);
            maxWorldY = Math.max(maxWorldY, worldY + radius);
            minWorldZ = Math.min(minWorldZ, worldZ - radius);
            maxWorldZ = Math.max(maxWorldZ, worldZ + radius);
        }
        int originX = (int) Math.floor((minWorldX + maxWorldX) * 0.5) - 8;
        int originY = (int) Math.floor((minWorldY + maxWorldY) * 0.5) - 8;
        int originZ = (int) Math.floor((minWorldZ + maxWorldZ) * 0.5) - 8;
        int minX = Math.max(originX, (int) Math.floor(minWorldX));
        int maxX = Math.min(originX + 15, (int) Math.floor(maxWorldX));
        int minY = Math.max(originY, (int) Math.floor(minWorldY));
        int maxY = Math.min(originY + 15, (int) Math.floor(maxWorldY));
        int minZ = Math.max(originZ, (int) Math.floor(minWorldZ));
        int maxZ = Math.min(originZ + 15, (int) Math.floor(maxWorldZ));
        long gameTime = Minecraft.getInstance().level.getGameTime();
        if (this.lastGameTick != gameTime || 
            this.originX != originX || 
            this.originY != originY || 
            this.originZ != originZ || 
            this.minX != minX || 
            this.maxX != maxX || 
            this.minY != minY || 
            this.maxY != maxY || 
            this.minZ != minZ || 
            this.maxZ != maxZ) {
            this.originX = originX;
            this.originY = originY;
            this.originZ = originZ;
            this.minX = minX;
            this.maxX = maxX;
            this.minY = minY;
            this.maxY = maxY;
            this.minZ = minZ;
            this.maxZ = maxZ;
            this.lastGameTick = gameTime;
            Arrays.fill(this.occupancyWords, 0);
            for (int index2 = minZ; index2 <= maxZ; index2++) {
                for (int index3 = minY; index3 <= maxY; index3++) {
                    for (int index4 = minX; index4 <= maxX; index4++) {
                        BlockState blockState = Minecraft.getInstance().level.getBlockState(this.blockCursor.set(index4, index3, index2));
                        if (blockState.canOcclude()) {
                            int shapeMask = this.shapeMasks.computeIfAbsent(blockState, TargetOcclusionGrid::octantMask);
                            for (int index5 = 0; index5 < 8; index5++) {
                                if ((shapeMask & 1 << index5) != 0) {
                                    int gridX = (index4 - originX) * 2 + (index5 & 1);
                                    int gridY = (index3 - originY) * 2 + (index5 >> 1 & 1);
                                    int gridZ = (index2 - originZ) * 2 + (index5 >> 2 & 1);
                                    int bitIndex = gridX + gridY * 32 + gridZ * 1024;
                                    this.occupancyWords[bitIndex >> 5] = this.occupancyWords[bitIndex >> 5] | 1 << (bitIndex & 31);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    public void clear() {
        this.lastGameTick = Long.MIN_VALUE;
        this.shapeMasks.clear();
        Arrays.fill(this.occupancyWords, 0);
    }

    public TargetOcclusionGrid() {
        this.scratchPosition = new Vector3f();
        this.lastGameTick = Long.MIN_VALUE;
    }

    public float originZ(Vec3 vector) {
        return (float) (this.originZ - vector.z);
    }

    public int[] words() {
        return this.occupancyWords;
    }

    private static int octantMask(BlockState blockState) {
        int[] values = new int[] { 0 };
        blockState.getOcclusionShape().forAllBoxes((var1x, var3, var5, var7, var9, var11) -> {
            for (int index = 0; index < 8; index++) {
                double var14 = 0.25 + (index & 1) * 0.5;
                double var16 = 0.25 + (index >> 1 & 1) * 0.5;
                double var18 = 0.25 + (index >> 2 & 1) * 0.5;
                if (var14 >= var1x && var14 < var7 && var16 >= var3 && var16 < var9 && var18 >= var5 && var18 < var11) {
                    values[0] |= 1 << index;
                }
            }
        });
        return values[0];
    }

    public float originX(Vec3 vector) {
        return (float) (this.originX - vector.x);
    }
}
