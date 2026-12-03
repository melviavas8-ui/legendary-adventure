package klodovka.klaifmvp.module.impl.visual;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import klodovka.klaifmvp.config.BlockEspStore;
import klodovka.klaifmvp.event.Render3DEvent;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.render.VisibilityVolumes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gizmos.Gizmo;
import net.minecraft.gizmos.GizmoPrimitives;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.Gizmos.TemporaryCollection;
import net.minecraft.gizmos.SimpleGizmoCollector;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class BlockESPModule extends Module {

    private int minY;

    private int scanX;

    private int minZ;

    private Integer minecartColor;

    private int maxX;

    private int scanZ;

    private static final float LINE_WIDTH = 2.5F;

    private int scannedRevision;

    private static final int RANGE = 48;

    private int playerChunkZ;

    private ClientLevel scannedLevel;

    private static final int SCAN_BUDGET_PER_TICK = 32768;

    private int playerChunkY;

    private final Map<BlockPos, Integer> foundBlocks = new LinkedHashMap<>();

    private int minX;

    private final Map<Block, Integer> targetBlocks = new HashMap<>();

    private int maxZ;

    private int playerChunkX;

    private int scanY;

    private boolean scanning;

    private int maxY;

    @Subscribe
    public void onRender3D(Render3DEvent event) {
        Minecraft client = event.getClient();
        if (client != null && client.level != null && client.levelRenderer != null && client.level == this.scannedLevel) {
            if (!this.foundBlocks.isEmpty() || this.minecartColor != null) {
                SimpleGizmoCollector simpleGizmoCollector = new SimpleGizmoCollector();
                try (TemporaryCollection temporaryCollection = Gizmos.withCollector(simpleGizmoCollector)) {
                    for (java.util.Map.Entry entry : this.foundBlocks.entrySet()) {
                        BlockPos key = (BlockPos) entry.getKey();
                        if (VisibilityVolumes.visible(new AABB(key).inflate(0.05)) && 
                            client.level.hasChunk(key.getX() >> 4, key.getZ() >> 4) && 
                            ((Integer) entry.getValue()).equals(this.targetBlocks.get(client.level.getBlockState(key)
                            .getBlock()))) {
                            Gizmos.addGizmo(new Box(new AABB(key).inflate(0.002), 1711276032 | (Integer) entry.getValue(), 2.5F))
                                .setAlwaysOnTop();
                        }
                    }
                    if (this.minecartColor != null) {
                        for (Entity entity : client.level.entitiesForRendering()) {
                            if (entity instanceof AbstractMinecart abstractMinecart && 
                                abstractMinecart.isAlive() && 
                                !abstractMinecart.isRemoved() && 
                                VisibilityVolumes.visible(abstractMinecart.getBoundingBox()
                                .inflate(0.1))) {
                                Gizmos.addGizmo(new Box(abstractMinecart.getBoundingBox()
                                    .inflate(0.05), 1711276032 | this.minecartColor, 2.5F))
                                    .setAlwaysOnTop();
                            }
                        }
                    }
                }
                client.levelRenderer.addMainThreadGizmos(simpleGizmoCollector.drainGizmos());
            }
        }
    }

    @Override
    public void onEnable() {
        this.scannedRevision = -1;
    }

    public BlockESPModule() {
        super("BlockESP", "Подсветка выбранных блоков и вагонеток", ModuleCategory.VISUAL, -1);
        this.scannedRevision = -1;
        this.playerChunkX = Integer.MIN_VALUE;
        this.playerChunkY = Integer.MIN_VALUE;
        this.playerChunkZ = Integer.MIN_VALUE;
    }

    private void scanNext(ClientLevel level) {
        if (this.scanning) {
            MutableBlockPos pos = new MutableBlockPos();
            for (int index = 0; index < 32768 && this.scanning; index++) {
                if (level.hasChunk(this.scanX >> 4, this.scanZ >> 4)) {
                    pos.set(this.scanX, this.scanY, this.scanZ);
                    Integer var4 = this.targetBlocks.get(level.getBlockState(pos).getBlock());
                    if (var4 != null) {
                        this.foundBlocks.put(pos.immutable(), var4);
                    }
                }
                if (++this.scanZ > this.maxZ) {
                    this.scanZ = this.minZ;
                    if (++this.scanY > this.maxY) {
                        this.scanY = this.minY;
                        if (++this.scanX > this.maxX) {
                            this.scanning = false;
                        }
                    }
                }
            }
        }
    }

    @Subscribe
    public void onPlayerTick(PlayerTickEvent event) {
        if (event.isPre()) {
            Minecraft client = Minecraft.getInstance();
            if (client.level != null && client.player != null) {
                BlockPos pos = client.player.blockPosition();
                int playerChunkX = pos.getX() >> 4;
                int playerChunkY = pos.getY() >> 4;
                int playerChunkZ = pos.getZ() >> 4;
                BlockEspStore blockEspStore = BlockEspStore.INSTANCE;
                if (this.scannedLevel != client.level || 
                    this.scannedRevision != blockEspStore.revision() || 
                    playerChunkX != this.playerChunkX || 
                    playerChunkY != this.playerChunkY || 
                    playerChunkZ != this.playerChunkZ) {
                    this.resetScan(client.level, pos, blockEspStore, playerChunkX, playerChunkY, playerChunkZ);
                }
                this.scanNext(client.level);
            }
        }
    }

    private void resetScan(
        ClientLevel scannedLevel, 
        BlockPos pos, 
        BlockEspStore blockEspStore, 
        int playerChunkX, 
        int playerChunkY, 
        int playerChunkZ) {
        this.scannedLevel = scannedLevel;
        this.scannedRevision = blockEspStore.revision();
        this.playerChunkX = playerChunkX;
        this.playerChunkY = playerChunkY;
        this.playerChunkZ = playerChunkZ;
        this.foundBlocks.clear();
        this.targetBlocks.clear();
        this.minecartColor = null;
        for (klodovka.klaifmvp.config.BlockEspStore.Entry entry : blockEspStore.entries()) {
            if (entry.block().equals("minecraft:minecart")) {
                this.minecartColor = entry.color();
            } else {
                BuiltInRegistries.BLOCK.getOptional(Identifier.parse(entry.block()))
                    .ifPresent(block -> this.targetBlocks.put(block, entry.color()));
            }
        }
        this.minX = pos.getX() - 48;
        this.maxX = pos.getX() + 48;
        this.minY = Math.max(scannedLevel.getMinY(), pos.getY() - 48);
        this.maxY = Math.min(scannedLevel.getMaxY(), pos.getY() + 48);
        this.minZ = pos.getZ() - 48;
        this.maxZ = pos.getZ() + 48;
        this.scanX = this.minX;
        this.scanY = this.minY;
        this.scanZ = this.minZ;
        this.scanning = !this.targetBlocks.isEmpty() && this.minY <= this.maxY;
    }

    @Override
    public void onDisable() {
        this.foundBlocks.clear();
        this.targetBlocks.clear();
        this.scannedLevel = null;
        this.scanning = false;
    }

    record Box(AABB bounds, int color, float width) implements Gizmo {

        @Override
        public void emit(GizmoPrimitives gizmoPrimitives, float var2) {
            Vec3 vector = new Vec3(this.bounds.minX, this.bounds.minY, this.bounds.minZ);
            Vec3 vector2 = new Vec3(this.bounds.minX, this.bounds.minY, this.bounds.maxZ);
            Vec3 vector3 = new Vec3(this.bounds.minX, this.bounds.maxY, this.bounds.minZ);
            Vec3 vector4 = new Vec3(this.bounds.minX, this.bounds.maxY, this.bounds.maxZ);
            Vec3 vector5 = new Vec3(this.bounds.maxX, this.bounds.minY, this.bounds.minZ);
            Vec3 vector6 = new Vec3(this.bounds.maxX, this.bounds.minY, this.bounds.maxZ);
            Vec3 vector7 = new Vec3(this.bounds.maxX, this.bounds.maxY, this.bounds.minZ);
            Vec3 vector8 = new Vec3(this.bounds.maxX, this.bounds.maxY, this.bounds.maxZ);
            gizmoPrimitives.addLine(vector, vector2, this.color, this.width);
            gizmoPrimitives.addLine(vector, vector3, this.color, this.width);
            gizmoPrimitives.addLine(vector, vector5, this.color, this.width);
            gizmoPrimitives.addLine(vector2, vector4, this.color, this.width);
            gizmoPrimitives.addLine(vector2, vector6, this.color, this.width);
            gizmoPrimitives.addLine(vector3, vector4, this.color, this.width);
            gizmoPrimitives.addLine(vector3, vector7, this.color, this.width);
            gizmoPrimitives.addLine(vector5, vector6, this.color, this.width);
            gizmoPrimitives.addLine(vector5, vector7, this.color, this.width);
            gizmoPrimitives.addLine(vector6, vector8, this.color, this.width);
            gizmoPrimitives.addLine(vector4, vector8, this.color, this.width);
            gizmoPrimitives.addLine(vector7, vector8, this.color, this.width);
        }
    }
}
