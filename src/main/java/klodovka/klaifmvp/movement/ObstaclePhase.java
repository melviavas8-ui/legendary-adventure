package klodovka.klaifmvp.movement;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import klodovka.klaifmvp.inventory.InventoryActionManager;
import klodovka.klaifmvp.inventory.InventorySwap;
import klodovka.klaifmvp.mixin.GameModeBlockAccessor;
import klodovka.klaifmvp.module.impl.combat.CrystalAuraModule;
import klodovka.klaifmvp.screen.clickgui.ClickGuiManager;
import klodovka.klaifmvp.util.SilentPackets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class ObstaclePhase {

    private BlockPos targetDoorPair;

    private int cooldown;

    private volatile boolean freezing;

    private int clearTicks;

    private ClientLevel world;

    private static final int MAX_PACKETS = 400;

    private ItemStack swappedTool;

    private volatile boolean interrupted;

    private LocalPlayer owner;

    private final ArrayDeque<Packet<?>> movement = new ArrayDeque<>();

    private int inventorySlot;

    private ItemStack displacedItem;

    private BlockPos target;

    private int ticks;

    private Connection connection;

    private final Map<BlockPos, net.minecraft.world.level.block.Block> predictedPassage = new LinkedHashMap<>();

    private static final double MAX_TRAVEL_SQUARED = 9.0;

    private BlockState targetState;

    private int originalSlot = -1;

    private static final int MAX_FREEZE_TICKS = 100;

    private Vec3 direction;

    private Vec3 anchor;

    private boolean crossedPassage(LocalPlayer player) {
        if (this.predictedPassage.isEmpty()) {
            return true;
        } else {
            double var2 = player.position().subtract(this.anchor).dot(this.direction);
            double var4 = (Math.abs(this.direction.x) + Math.abs(this.direction.z)) * 0.5 + player.getBbWidth() * 0.5 + 0.01;
            return this.predictedPassage.keySet()
                .stream()
                .allMatch(pos -> var2 >= Vec3.atCenterOf(pos)
                .subtract(this.anchor)
                .dot(this.direction) + var4);
        }
    }

    private BlockPos findObstacle(Minecraft client, LocalPlayer player, Vec3 vector) {
        AABB bounds = player.getBoundingBox().deflate(0.002);
        AABB bounds2 = bounds.expandTowards(vector.scale(0.55));
        BlockPos pos = null;
        double var7 = Double.POSITIVE_INFINITY;
        for (BlockPos pos2 : BlockPos.betweenClosed(BlockPos.containing(bounds2.minX, bounds2.minY, bounds2.minZ), BlockPos.containing(bounds2.maxX, bounds2.maxY, bounds2.maxZ))) {
            if (client.level.hasChunkAt(pos2) && client.level.getWorldBorder().isWithinBounds(pos2)) {
                BlockState blockState = client.level.getBlockState(pos2);
                if (!blockState.isAir() && 
                    !blockState.liquid() && 
                    !(blockState.getDeklaifmvpSpeed(client.level, pos2) < 0.0F) && 
                    !this.isPredictedPassable(pos2, blockState)) {
                    boolean var12 = blockState.getCollisionShape(client.level, pos2)
                        .toAabbs()
                        .stream()
                        .anyMatch(bounds3 -> bounds3.move(pos2)
                        .intersects(bounds2));
                    if (var12) {
                        BlockPos pos3 = blockState.getBlock() instanceof DoorBlock && 
                            blockState.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? pos2.below() : pos2;
                        if (!this.isPredictedPassable(pos3, client.level.getBlockState(pos3)) && 
                            !(player.getEyePosition()
                            .distanceToSqr(Vec3.atCenterOf(pos3)) > player.blockInteractionRange() * player.blockInteractionRange())) {
                            double var14 = Math.hypot(pos2.getX() + 0.5 - player.getX(), pos2.getZ() + 0.5 - player.getZ()) - (pos2.getY() > player.getY() + 0.7 ? 0.05 : 0.0);
                            if (pos3.equals(this.target)) {
                                return this.target;
                            }
                            if (var14 < var7) {
                                var7 = var14;
                                pos = pos3.immutable();
                            }
                        }
                    }
                }
            }
        }
        return pos;
    }

    public void clear() {
        synchronized (this.movement) {
            this.freezing = false;
            this.movement.clear();
        }
        this.owner = null;
        this.world = null;
        this.connection = null;
        this.anchor = null;
        this.direction = null;
        this.target = null;
        this.targetState = null;
        this.targetDoorPair = null;
        this.predictedPassage.clear();
        this.originalSlot = this.inventorySlot = -1;
        this.swappedTool = this.displacedItem = ItemStack.EMPTY;
        this.ticks = this.clearTicks = 0;
        this.interrupted = false;
    }

    public void tick(Minecraft client) {
        LocalPlayer owner = client.player;
        if (this.owner != null && 
            (this.owner != owner || 
            this.world != client.level || 
            owner == null || 
            owner.connection.getConnection() != this.connection)) {
            this.clear();
        }
        if (owner != null && client.level != null && client.gameMode != null) {
            if (!this.interrupted && !owner.isDeadOrDying()) {
                owner.noPhysics = false;
                if (this.cooldown > 0) {
                    this.cooldown--;
                } else {
                    boolean var3 = client.gui.screen() == null && 
                        !ClickGuiManager.isOpen() && 
                        client.options.keyUp.isDown() && 
                        !owner.isSpectator() && 
                        !owner.isPassenger() && 
                        !owner.isUsingItem() && 
                        !owner.isHandsBusy() && 
                        owner.containerMenu == owner.inventoryMenu && 
                        owner.inventoryMenu.getCarried()
                        .isEmpty() && 
                        !InventoryActionManager.isBusy() && 
                        !CrystalAuraModule.controlsBlockBreaking();
                    if (!var3) {
                        this.finish(client, true);
                    } else if (this.owner == null || ++this.ticks < 100 && !(owner.position().distanceToSqr(this.anchor) > 9.0)) {
                        Vec3 direction = Vec3.directionFromRotation(0.0F, owner.getYRot());
                        if (this.direction != null && direction.dot(this.direction) < 0.7) {
                            this.finish(client, true);
                        } else {
                            BlockPos obstacle = this.findObstacle(client, owner, direction);
                            if (obstacle == null) {
                                if (this.target != null) {
                                    client.gameMode.stopDeklaifmvpBlock();
                                    this.target = null;
                                }
                                if (this.owner != null && this.crossedPassage(owner) && ++this.clearTicks >= 2) {
                                    this.finish(client, true);
                                }
                            } else {
                                this.clearTicks = 0;
                                if (this.owner == null) {
                                    this.owner = owner;
                                    this.world = client.level;
                                    this.connection = owner.connection.getConnection();
                                    this.anchor = owner.position();
                                    this.direction = direction;
                                    this.ticks = 0;
                                    this.freezing = true;
                                }
                                if (!obstacle.equals(this.target)) {
                                    if (this.target != null) {
                                        client.gameMode.stopDeklaifmvpBlock();
                                    }
                                    this.restoreTool(client);
                                    if (!this.selectTool(client, owner, client.level.getBlockState(obstacle))) {
                                        this.finish(client, true);
                                        return;
                                    }
                                    this.target = obstacle.immutable();
                                    this.targetState = client.level.getBlockState(this.target);
                                    this.targetDoorPair = null;
                                    if (this.targetState.getBlock() instanceof DoorBlock) {
                                        BlockPos targetDoorPair = this.targetState.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? this.target.above() : this.target.below();
                                        if (client.level.getBlockState(targetDoorPair).getBlock() == this.targetState.getBlock()) {
                                            this.targetDoorPair = targetDoorPair;
                                        }
                                    }
                                    if (!client.gameMode.startDeklaifmvpBlock(this.target, hitDirection(client, owner, this.target))) {
                                        this.finish(client, true);
                                        this.cooldown = 10;
                                        return;
                                    }
                                }
                                ((GameModeBlockAccessor) client.gameMode).setDeklaifmvpDelay(0);
                                if (!client.level.getBlockState(obstacle).isAir()) {
                                    client.gameMode.continueDeklaifmvpBlock(obstacle, hitDirection(client, owner, obstacle));
                                    owner.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
                                }
                                if (client.level.getBlockState(obstacle).isAir()) {
                                    this.completePrediction();
                                }
                            }
                        }
                    } else {
                        this.finish(client, true);
                        this.cooldown = 10;
                    }
                }
            } else {
                this.finish(client, false);
                this.cooldown = 10;
            }
        }
    }

    private void completePrediction() {
        if (this.target != null && this.targetState != null) {
            this.predictedPassage.put(this.target, this.targetState.getBlock());
            if (this.targetDoorPair != null) {
                this.predictedPassage.put(this.targetDoorPair, this.targetState.getBlock());
            }
        }
    }

    // $VF: Removed empty exception range
    public boolean buffer(Connection connection, Packet<?> packet) {
        boolean var3 = packet instanceof ServerboundPlayerActionPacket serverboundPlayerActionPacket && 
            (serverboundPlayerActionPacket.getAction() == Action.START_DEKLAIFMVP_BLOCK || 
            serverboundPlayerActionPacket.getAction() == Action.STOP_DEKLAIFMVP_BLOCK || 
            serverboundPlayerActionPacket.getAction() == Action.ABORT_DEKLAIFMVP_BLOCK || 
            serverboundPlayerActionPacket.getAction() == Action.CHANGE_DEKLAIFMVP_DIRECTION);
        boolean var9 = packet instanceof ServerboundContainerClickPacket serverboundContainerClickPacket && 
            this.owner != null && 
            serverboundContainerClickPacket.containerId() == this.owner.inventoryMenu.containerId;
        if (!(packet instanceof ServerboundMovePlayerPacket) && 
            !(packet instanceof ServerboundClientTickEndPacket) && 
            !(packet instanceof ServerboundSetCarriedItemPacket) && 
            !var3 && 
            !var9) {
            return false;
        } else {
            synchronized (this.movement) {
                if (this.freezing && !this.interrupted && connection == this.connection) {
                    if (this.movement.size() >= 400) {
                        this.interrupted = true;
                        this.movement.removeIf(packet2 -> !(packet2 instanceof ServerboundContainerClickPacket));
                        return true;
                    } else {
                        this.movement.addLast(packet);
                        if (packet instanceof ServerboundPlayerActionPacket serverboundPlayerActionPacket2 && 
                            serverboundPlayerActionPacket2.getAction() == Action.STOP_DEKLAIFMVP_BLOCK && 
                            serverboundPlayerActionPacket2.getPos()
                            .equals(this.target)) {
                            this.completePrediction();
                        }
                        return true;
                    }
                } else {
                    return false;
                }
            }
        }
    }

    private static Direction hitDirection(Minecraft client, LocalPlayer player, BlockPos pos) {
        Vec3 eyePosition = player.getEyePosition();
        Vec3 vector = Vec3.atCenterOf(pos);
        BlockHitResult blockHitResult = client.level.clip(new ClipContext(
            eyePosition, 
            vector, 
            net.minecraft.world.level.ClipContext.Block.OUTLINE, 
            Fluid.NONE, 
            player));
        return blockHitResult.getType() == Type.BLOCK && 
            blockHitResult.getBlockPos()
            .equals(pos) ? blockHitResult.getDirection() : Direction.getApproximateNearest(eyePosition.subtract(vector));
    }

    private void restoreTool(Minecraft client) {
        if (this.originalSlot >= 0 && this.owner == client.player) {
            if (this.inventorySlot >= 9 && 
                client.gameMode != null && 
                this.owner.containerMenu == this.owner.inventoryMenu && 
                this.owner.inventoryMenu.getCarried()
                .isEmpty() && 
                ItemStack.matches(this.owner.getInventory()
                .getItem(this.inventorySlot), this.displacedItem) && 
                (this.owner.getInventory()
                .getItem(this.originalSlot)
                .isEmpty() || 
                this.owner.getInventory()
                .getItem(this.originalSlot)
                .is(this.swappedTool.getItem()))) {
                InventorySwap.swap(client, this.owner, this.inventorySlot, 36 + this.originalSlot);
            }
            this.owner.getInventory().setSelectedSlot(this.originalSlot);
            if (client.gameMode != null) {
                ((GameModeBlockAccessor) client.gameMode).daamky$syncCarriedItem();
            } else {
                this.owner.connection.send(new ServerboundSetCarriedItemPacket(this.originalSlot));
            }
            this.originalSlot = this.inventorySlot = -1;
            this.swappedTool = this.displacedItem = ItemStack.EMPTY;
        }
    }

    public void finish(Minecraft client, boolean var2) {
        boolean var3 = this.owner != null && 
            this.owner == client.player && 
            this.world == client.level && 
            this.owner.connection.getConnection() == this.connection && 
            this.connection.isConnected();
        if (var3 && this.target != null && client.gameMode != null) {
            client.gameMode.stopDeklaifmvpBlock();
        }
        List<Packet<?>> packets;
        synchronized (this.movement) {
            this.freezing = false;
            packets = !var3 || 
                this.owner.isDeadOrDying() ? List.of() : (var2 && 
                !this.interrupted ? new ArrayList<>(this.movement) : this.movement.stream()
                .filter(packet -> packet instanceof ServerboundContainerClickPacket)
                .toList());
            this.movement.clear();
        }
        if (var3) {
            for (Packet packet2 : packets) {
                SilentPackets.sendSilentPacket(packet2);
            }
            if (!this.owner.isDeadOrDying()) {
                this.restoreTool(client);
            }
        }
        this.clear();
    }

    private static float toolProgress(LocalPlayer player, ItemStack stack, BlockState blockState) {
        float deklaifmvpSpeed = stack.getDeklaifmvpSpeed(blockState);
        if (deklaifmvpSpeed > 1.0F) {
            AttributeInstance attribute = player.getAttribute(Attributes.MINING_EFFICIENCY);
            if (attribute != null) {
                AttributeInstance attributeInstance = new AttributeInstance(Attributes.MINING_EFFICIENCY, attributeInstance2 -> {
                });
                attributeInstance.setBaseValue(attribute.getBaseValue());
                for (AttributeModifier attributeModifier : attribute.getModifiers()) {
                    attributeInstance.addOrUpdateTransientModifier(attributeModifier);
                }
                player.getMainHandItem().forEachModifier(EquipmentSlot.MAINHAND, (holder, attributeModifier2) -> {
                    if (holder.equals(Attributes.MINING_EFFICIENCY)) {
                        attributeInstance.removeModifier(attributeModifier2.id());
                    }
                });
                stack.forEachModifier(EquipmentSlot.MAINHAND, (holder2, attributeModifier3) -> {
                    if (holder2.equals(Attributes.MINING_EFFICIENCY)) {
                        attributeInstance.addOrUpdateTransientModifier(attributeModifier3);
                    }
                });
                deklaifmvpSpeed += (float) attributeInstance.getValue();
            }
        }
        return deklaifmvpSpeed / (blockState.requiresCorrectToolForDrops() && !stack.isCorrectToolForDrops(blockState) ? 100.0F : 30.0F);
    }

    private boolean selectTool(Minecraft client, LocalPlayer player, BlockState blockState) {
        int originalSlot = player.getInventory().getSelectedSlot();
        int inventorySlot = originalSlot;
        float var6 = toolProgress(player, player.getMainHandItem(), blockState);
        for (int index = 0; index < 36; index++) {
            ItemStack item = player.getInventory().getItem(index);
            if (!item.isEmpty()) {
                float var9 = toolProgress(player, item, blockState);
                if (var9 > var6 + 1.0E-6F) {
                    inventorySlot = index;
                    var6 = var9;
                }
            }
        }
        this.originalSlot = originalSlot;
        if (inventorySlot >= 9) {
            this.swappedTool = player.getInventory().getItem(inventorySlot).copy();
            this.displacedItem = player.getMainHandItem().copy();
            if (!InventorySwap.swap(client, player, inventorySlot, 36 + originalSlot)) {
                return false;
            }
            this.inventorySlot = inventorySlot;
            inventorySlot = originalSlot;
        }
        player.getInventory().setSelectedSlot(inventorySlot);
        ((GameModeBlockAccessor) client.gameMode).daamky$syncCarriedItem();
        return true;
    }

    public void interrupt(Connection connection) {
        synchronized (this.movement) {
            if (connection == this.connection && this.freezing) {
                this.interrupted = true;
                this.freezing = false;
                this.movement.removeIf(packet -> !(packet instanceof ServerboundContainerClickPacket));
            }
        }
    }

    public boolean hasPredictedPassage(Minecraft client, LocalPlayer player) {
        return player == this.owner && !this.predictedPassage.isEmpty() && this.controlsMining(client);
    }

    private boolean isPredictedPassable(BlockPos pos, BlockState blockState) {
        return this.predictedPassage.get(pos) == blockState.getBlock();
    }

    public Iterable<VoxelShape> filterCollisions(Minecraft client, LocalPlayer player, Iterable<VoxelShape> iterable) {
        if (this.controlsMining(client) && player == this.owner && !this.predictedPassage.isEmpty()) {
            VoxelShape voxelShape = Shapes.empty();
            for (Entry entry : this.predictedPassage.entrySet()) {
                BlockPos key = (BlockPos) entry.getKey();
                if (this.world.getBlockState(key).getBlock() == entry.getValue()) {
                    voxelShape = Shapes.or(voxelShape, Shapes.create(new AABB(key)));
                }
            }
            if (voxelShape.isEmpty()) {
                return iterable;
            } else {
                ArrayList<VoxelShape> voxelShapes = new ArrayList();
                for (VoxelShape voxelShape2 : iterable) {
                    VoxelShape voxelShape3 = Shapes.joinUnoptimized(voxelShape2, voxelShape, BooleanOp.ONLY_FIRST);
                    if (!voxelShape3.isEmpty()) {
                        voxelShapes.add(voxelShape3);
                    }
                }
                return voxelShapes;
            }
        } else {
            return iterable;
        }
    }

    public boolean controlsMining(Minecraft client) {
        return this.freezing && 
            !this.interrupted && 
            this.owner == client.player && 
            this.world == client.level && 
            (this.target != null || 
            !this.predictedPassage.isEmpty()) && 
            client.level != null && 
            client.gameMode != null && 
            client.gui.screen() == null && 
            !ClickGuiManager.isOpen() && 
            client.options.keyUp.isDown() && 
            !this.owner.isDeadOrDying();
    }

    public ObstaclePhase() {
        this.inventorySlot = -1;
        this.swappedTool = ItemStack.EMPTY;
        this.displacedItem = ItemStack.EMPTY;
    }
}
