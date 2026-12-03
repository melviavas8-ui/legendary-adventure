package klodovka.klaifmvp.module.impl.movement;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.client.GameTickEvent;
import klodovka.klaifmvp.event.client.WorldLeaveEvent;
import klodovka.klaifmvp.event.input.KeyboardMovementEvent;
import klodovka.klaifmvp.event.network.PacketReceiveEvent;
import klodovka.klaifmvp.event.network.PacketSendEvent;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.rotation.RotationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundBlockChangedAckPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class AirPlacerModule extends Module {

    private static final int RETAINED_BLOCKS = 3;

    private final Map<BlockPos, BlockState> serverCorrections;

    private boolean placedThisJump;

    private volatile boolean setbackPending;

    private volatile BlockPos sendingTarget;

    private final Map<Integer, BlockPos> predictionSequences;

    private final LinkedHashMap<BlockPos, BlockState> ghostBlocks;

    private static final double PLACE_VERTICAL_SPEED = 0.16;

    private static final int CLIENT_BLOCK_FLAGS = 19;

    private static final double MIN_BLOCK_CLEARANCE = 0.08;

    private int slotChangedTick;

    private final Object ghostLock = new Object();

    private int originalSlot;

    private void recoverGhostCollision(LocalPlayer player) {
        if (!(player.getDeltaMovement().y > 0.0)) {
            ArrayList<BlockPos> posList;
            synchronized (this.ghostLock) {
                posList = new ArrayList<>(this.ghostBlocks.keySet());
            }
            BlockPos pos = null;
            for (BlockPos pos2 : posList) {
                if (pos2.getX() == (int) Math.floor(player.getX()) && pos2.getZ() == (int) Math.floor(player.getZ())) {
                    double var6 = pos2.getY() + 1.0;
                    if (player.getY() < var6 && player.getY() > pos2.getY() + 0.05 && (pos == null || pos2.getY() > pos.getY())) {
                        pos = pos2;
                    }
                }
            }
            if (pos != null) {
                Vec3 deltaMovement = player.getDeltaMovement();
                player.setPos(player.getX(), pos.getY() + 1.0, player.getZ());
                player.setDeltaMovement(deltaMovement.x, 0.0, deltaMovement.z);
                player.fallDistance = 0.0;
            }
        }
    }

    @Subscribe
    public void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPhase() == klodovka.klaifmvp.event.network.PacketReceiveEvent.Phase.PRE) {
            if (event.getPacket() instanceof ClientboundPlayerPositionPacket) {
                synchronized (this.ghostLock) {
                    this.setbackPending = !this.ghostBlocks.isEmpty();
                }
            } else if (event.getPacket() instanceof ClientboundBlockChangedAckPacket clientboundBlockChangedAckPacket) {
                synchronized (this.ghostLock) {
                    if (this.predictionSequences.containsKey(clientboundBlockChangedAckPacket.sequence())) {
                        event.cancel();
                    }
                }
            } else if (event.getPacket() instanceof ClientboundBlockUpdatePacket clientboundBlockUpdatePacket) {
                BlockPos pos = clientboundBlockUpdatePacket.getPos().immutable();
                synchronized (this.ghostLock) {
                    if (this.ghostBlocks.containsKey(pos) && clientboundBlockUpdatePacket.getBlockState().canBeReplaced()) {
                        this.serverCorrections.put(pos, clientboundBlockUpdatePacket.getBlockState());
                        event.cancel();
                    } else if (this.ghostBlocks.containsKey(pos)) {
                        this.ghostBlocks.put(pos, clientboundBlockUpdatePacket.getBlockState());
                    }
                }
            } else {
                if (event.getPacket() instanceof ClientboundSectionBlocksUpdatePacket clientboundSectionBlocksUpdatePacket) {
                    boolean[] values = new boolean[] { false };
                    clientboundSectionBlocksUpdatePacket.runUpdates((pos2, blockState) -> {
                        BlockPos pos3 = pos2.immutable();
                        synchronized (this.ghostLock) {
                            if (this.ghostBlocks.containsKey(pos3) && blockState.canBeReplaced()) {
                                this.serverCorrections.put(pos3, blockState);
                                values[0] = true;
                            } else if (this.ghostBlocks.containsKey(pos3)) {
                                this.ghostBlocks.put(pos3, blockState);
                            }
                        }
                    });
                    if (values[0]) {
                        event.cancel();
                    }
                }
            }
        }
    }

    private void reinforceGhostBlocks(Minecraft client) {
        ArrayList<Entry> entries;
        synchronized (this.ghostLock) {
            entries = new ArrayList<>(this.ghostBlocks.entrySet());
        }
        for (Entry entry : entries) {
            if (client.level.getBlockState((BlockPos) entry.getKey()).canBeReplaced()) {
                client.level.setBlock((BlockPos) entry.getKey(), (BlockState) entry.getValue(), 19);
            }
        }
    }

    private void forgetPredictionFor(BlockPos pos) {
        synchronized (this.ghostLock) {
            this.predictionSequences.entrySet().removeIf(entry -> entry.getValue().equals(pos));
        }
    }

    private void rememberGhostBlock(Minecraft client, BlockPos pos, BlockState blockState) {
        BlockPos pos2 = pos.immutable();
        client.level.setBlock(pos2, blockState, 19);
        ArrayList<Entry> entries = new ArrayList();
        ArrayList list = new ArrayList();
        synchronized (this.ghostLock) {
            this.ghostBlocks.put(pos2, blockState);
            while (this.ghostBlocks.size() > 3) {
                Entry entry = this.ghostBlocks.entrySet().iterator().next();
                entries.add(Map.entry((BlockPos) entry.getKey(), this.serverCorrections.getOrDefault(entry.getKey(), Blocks.AIR.defaultBlockState())));
                this.ghostBlocks.remove(entry.getKey());
                this.serverCorrections.remove(entry.getKey());
                this.collectPredictions((BlockPos) entry.getKey(), list);
            }
        }
        for (Entry entry2 : entries) {
            client.level.setBlock((BlockPos) entry2.getKey(), (BlockState) entry2.getValue(), 19);
        }
        finishPredictions(client, list);
    }

    @Subscribe(priority = -100)
    public void onInput(KeyboardMovementEvent event) {
        event.clearMovement(false, false);
        event.setJump(true);
        event.setSprint(false);
    }

    @Subscribe(priority = -100)
    public void onTick(GameTickEvent event) {
        Minecraft client = event.getClient();
        LocalPlayer player = client.player;
        if (player != null && 
            client.level != null && 
            client.gameMode != null && 
            !player.isSpectator() && 
            !player.getAbilities().flying && 
            !player.isFallFlying()) {
            if (this.setbackPending) {
                this.clearGhostBlocks(true);
                this.placedThisJump = false;
                this.setbackPending = false;
            }
            if (this.originalSlot < 0) {
                this.originalSlot = player.getInventory().getSelectedSlot();
            }
            this.reinforceGhostBlocks(client);
            RotationManager.setRotation(player.getYRot(), 90.0F);
            int var4 = this.selectHotbarBlock(client, player);
            if (var4 >= 0) {
                if (player.tickCount > this.slotChangedTick) {
                    if (player.onGround()) {
                        this.placedThisJump = false;
                    } else if (!this.placedThisJump && !(player.getDeltaMovement().y > 0.16)) {
                        BlockPos pos = new BlockPos((int) Math.floor(player.getX()), (int) Math.floor(player.getY()) - 1, (int) Math.floor(player.getZ()));
                        double var6 = player.getY() - (pos.getY() + 1.0);
                        if (!(var6 < 0.08) && isReplaceable(client, pos)) {
                            BlockPos pos2 = pos.below();
                            if (isSolidSupport(client, pos2)) {
                                ItemStack item = player.getInventory().getItem(var4);
                                if (item.getItem() instanceof BlockItem blockItem) {
                                    this.placedThisJump = true;
                                    Vec3 vector = Vec3.atCenterOf(pos2).add(0.0, 0.5, 0.0);
                                    this.sendingTarget = pos.immutable();
                                    InteractionResult interactionResult;
                                    try {
                                        interactionResult = client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, new BlockHitResult(vector, Direction.UP, pos2, false));
                                    } finally {
                                        this.sendingTarget = null;
                                    }
                                    if (interactionResult.consumesAction()) {
                                        player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                                        this.rememberGhostBlock(client, pos, blockItem.getBlock().defaultBlockState());
                                    } else {
                                        this.forgetPredictionFor(pos);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Override
    public void onDisable() {
        LocalPlayer player = Minecraft.getInstance().player;
        this.clearGhostBlocks(true);
        if (player != null && this.originalSlot >= 0 && this.originalSlot < 9) {
            player.getInventory().setSelectedSlot(this.originalSlot);
        }
        this.originalSlot = -1;
        this.slotChangedTick = Integer.MIN_VALUE;
        this.placedThisJump = false;
        this.setbackPending = false;
        RotationManager.disengage();
    }

    public AirPlacerModule() {
        super("AirPlacer", "Automatically jumps and towers with hotbar blocks", ModuleCategory.MOVEMENT, -1);
        this.ghostBlocks = new LinkedHashMap<>();
        this.serverCorrections = new HashMap<>();
        this.predictionSequences = new HashMap<>();
        this.originalSlot = -1;
        this.slotChangedTick = Integer.MIN_VALUE;
    }

    private static boolean isTowerBlock(Minecraft client, ItemStack stack, BlockPos pos) {
        if (!stack.isEmpty() && stack.getItem() instanceof BlockItem blockItem) {
            BlockState blockState = blockItem.getBlock().defaultBlockState();
            return blockState.isCollisionShapeFullBlock(client.level, pos);
        } else {
            return false;
        }
    }

    @Subscribe
    public void onPacketSend(PacketSendEvent event) {
        BlockPos pos = this.sendingTarget;
        if (event.getPhase() == klodovka.klaifmvp.event.network.PacketSendEvent.Phase.PRE && 
            pos != null && 
            event.getPacket() instanceof ServerboundUseItemOnPacket serverboundUseItemOnPacket) {
            synchronized (this.ghostLock) {
                this.predictionSequences.put(serverboundUseItemOnPacket.sequence(), pos);
            }
        }
    }

    @Subscribe
    public void onWorldLeave(WorldLeaveEvent event) {
        this.clearGhostBlocks(false);
        this.originalSlot = -1;
        this.slotChangedTick = Integer.MIN_VALUE;
        this.placedThisJump = false;
        this.setbackPending = false;
    }

    private static boolean isReplaceable(Minecraft client, BlockPos pos) {
        BlockState blockState = client.level.getBlockState(pos);
        return blockState.canBeReplaced() && blockState.getFluidState().isEmpty();
    }

    private void collectPredictions(BlockPos pos, List<Integer> list) {
        this.predictionSequences.entrySet().removeIf(entry -> {
            if (!entry.getValue().equals(pos)) {
                return false;
            } else {
                list.add(entry.getKey());
                return true;
            }
        });
    }

    private void clearGhostBlocks(boolean var1) {
        Minecraft client = Minecraft.getInstance();
        ArrayList<Entry> entries = new ArrayList();
        ArrayList list = new ArrayList();
        synchronized (this.ghostLock) {
            if (var1 && client.level != null) {
                for (BlockPos pos : this.ghostBlocks.keySet()) {
                    entries.add(Map.entry(pos, this.serverCorrections.getOrDefault(pos, Blocks.AIR.defaultBlockState())));
                }
            }
            this.ghostBlocks.clear();
            this.serverCorrections.clear();
            if (var1) {
                list.addAll(this.predictionSequences.keySet());
            }
            this.predictionSequences.clear();
            this.sendingTarget = null;
        }
        if (client.level != null) {
            for (Entry entry : entries) {
                client.level.setBlock((BlockPos) entry.getKey(), (BlockState) entry.getValue(), 19);
            }
            finishPredictions(client, list);
        }
    }

    @Override
    public void onEnable() {
        LocalPlayer player = Minecraft.getInstance().player;
        this.originalSlot = player == null ? -1 : player.getInventory().getSelectedSlot();
        this.slotChangedTick = Integer.MIN_VALUE;
        this.placedThisJump = false;
        this.setbackPending = false;
        this.clearGhostBlocks(false);
    }

    @Subscribe(priority = 100)
    public void onPlayerTick(PlayerTickEvent event) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = event.getPlayer();
        if (client.level != null && player != null) {
            this.reinforceGhostBlocks(client);
            if (event.isPost()) {
                this.recoverGhostCollision(player);
            }
        }
    }

    private static boolean isSolidSupport(Minecraft client, BlockPos pos) {
        BlockState blockState = client.level.getBlockState(pos);
        return !blockState.canBeReplaced() && blockState.isFaceSturdy(client.level, pos, Direction.UP);
    }

    private static void finishPredictions(Minecraft client, List<Integer> list) {
        if (client.level != null && !list.isEmpty()) {
            int var2 = list.stream().mapToInt(Integer::intValue).max().orElse(Integer.MIN_VALUE);
            if (var2 != Integer.MIN_VALUE) {
                client.level.handleBlockChangedAck(var2);
            }
        }
    }

    private int selectHotbarBlock(Minecraft client, LocalPlayer player) {
        int selectedSlot = player.getInventory().getSelectedSlot();
        if (isTowerBlock(client, player.getInventory().getItem(selectedSlot), player.blockPosition())) {
            return selectedSlot;
        } else {
            for (int index = 0; index < 9; index++) {
                if (isTowerBlock(client, player.getInventory().getItem(index), player.blockPosition())) {
                    player.getInventory().setSelectedSlot(index);
                    this.slotChangedTick = player.tickCount;
                    return index;
                }
            }
            return -1;
        }
    }
}
