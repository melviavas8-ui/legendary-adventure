package klodovka.klaifmvp.combat;

import java.util.HashMap;
import java.util.Map;
import klodovka.klaifmvp.api.MinecraftAccess;
import klodovka.klaifmvp.mixin.GameModeBlockAccessor;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.effects.EnchantmentAttributeEffect;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

public enum MiningController implements MinecraftAccess {

    INSTANCE;

    private boolean ignoreRaycast;

    private BlockPos miningPos;

    private Object miningLevel;

    private int originalSlot;

    private State currentState;

    private int lastProgressTick;

    private boolean throughWalls;

    private Action lastAction;

    private int actionStartTick;

    private boolean selectOptimalTool;

    private int requestedTick;

    private static final Map<BlockState, Float> BREAK_TICKS = new HashMap<>();

    private Vec3 miningAim;

    private Object miningPlayer;

    private BlockPos lastActionPos;

    private int lastMiningTick;

    private int startTick = -100;

    private Object currentOwner;

    private static int breakCacheTick = Integer.MIN_VALUE;

    private static Object breakCacheLevel;

    private float breakProgress;

    public void updateMiningTick() {
        if (mc.player == null || mc.level == null || mc.gameMode == null) {
            this.stopMining(this.currentOwner);
        } else if (this.miningPos != null) {
            if (this.miningPlayer == mc.player && 
                this.miningLevel == mc.level && 
                !mc.options.keyAttack.isDown() && 
                mc.player.tickCount - this.requestedTick <= 1 && 
                mc.player.tickCount >= this.requestedTick) {
                BlockState blockState = mc.level.getBlockState(this.miningPos);
                if (!blockState.isAir() && !(blockState.getBlock() instanceof LiquidBlock)) {
                    GameModeBlockAccessor gameModeBlockAccessor = (GameModeBlockAccessor) mc.gameMode;
                    float breakProgress = this.miningPos.equals(gameModeBlockAccessor.getDeklaifmvpBlockPos()) ? Mth.clamp(gameModeBlockAccessor.daamky$getDeklaifmvpProgress(), 0.0F, 1.0F) : 0.0F;
                    if (breakProgress > this.breakProgress + 1.0E-6F) {
                        this.lastProgressTick = mc.player.tickCount;
                    }
                    this.breakProgress = breakProgress;
                    boolean var4 = this.actionStartTick >= 0 && this.currentState == State.AIMING;
                    boolean var5 = !var4 && mc.player.tickCount - this.lastProgressTick > 20;
                    this.currentState = var5 ? State.STUCK : State.AIMING;
                } else {
                    this.currentState = State.BROKEN;
                }
            } else {
                this.stopMining(this.currentOwner);
            }
        }
    }

    public int getActionStartTick() {
        return this.actionStartTick;
    }

    public boolean isMiningAny() {
        return this.miningPos != null;
    }

    public float getBreakProgress() {
        return this.breakProgress;
    }

    public static int findOptimalTool(BlockState blockState) {
        if (mc.player == null) {
            return -1;
        } else {
            int selectedSlot = mc.player.getInventory().getSelectedSlot();
            float var2 = -1.0F;
            for (int index = 0; index < 9; index++) {
                float var4 = toolSpeed(mc.player.getInventory().getItem(index), blockState);
                if (var4 > var2) {
                    var2 = var4;
                    selectedSlot = index;
                }
            }
            return selectedSlot;
        }
    }

    public void continueMiningBeforeMovement(Object var1, Vec3 vector, float var3, float var4) {
        this.continueMiningBeforeMovement(var1, vector, var3, var4, false);
    }

    public BlockPos getMiningPos() {
        return this.miningPos;
    }

    public boolean startMining(
        Object currentOwner, 
        BlockPos pos, 
        Vec3 vector, 
        boolean var4, 
        boolean throughWalls, 
        boolean selectOptimalTool) {
        return this.startMining(currentOwner, pos, vector, var4, throughWalls, selectOptimalTool, false);
    }

    public void reset() {
        this.stopMining(this.currentOwner);
    }

    public boolean startMining(
        Object currentOwner, 
        BlockPos pos, 
        Vec3 vector, 
        boolean var4, 
        boolean throughWalls, 
        boolean selectOptimalTool, 
        boolean ignoreRaycast) {
        if (mc.player != null && mc.level != null && pos != null && mc.gameMode != null) {
            if (this.miningPos != null && (this.miningPlayer != mc.player || this.miningLevel != mc.level)) {
                this.stopMining(this.currentOwner);
            }
            if (this.currentOwner != null && this.currentOwner != currentOwner) {
                return false;
            } else if (mc.options.keyAttack.isDown()) {
                return false;
            } else {
                if (!pos.equals(this.miningPos)) {
                    this.miningPos = pos.immutable();
                    this.breakProgress = 0.0F;
                    this.startTick = mc.player.tickCount;
                    this.lastProgressTick = mc.player.tickCount;
                    this.currentState = State.IDLE;
                }
                this.currentOwner = currentOwner;
                this.miningPlayer = mc.player;
                this.miningLevel = mc.level;
                this.requestedTick = mc.player.tickCount;
                this.throughWalls = throughWalls;
                this.selectOptimalTool = selectOptimalTool;
                this.ignoreRaycast = ignoreRaycast;
                if (selectOptimalTool) {
                    if (this.originalSlot == -1) {
                        this.originalSlot = mc.player.getInventory().getSelectedSlot();
                    }
                    mc.player.getInventory().setSelectedSlot(findOptimalTool(mc.level.getBlockState(pos)));
                }
                Vec3 miningAim = vector != null ? vector : Vec3.atCenterOf(this.miningPos);
                this.miningAim = miningAim;
                Vector2f vector2 = PlacementRotations.calculateRotationToPoint(mc.player.getEyePosition(), miningAim);
                RotationTelemetry.INSTANCE.rotateTo(vector2.x, vector2.y, var4);
                return true;
            }
        } else {
            return false;
        }
    }

    public void stopMining(Object var1) {
        if (this.currentOwner == null || this.currentOwner == var1) {
            if (this.miningPos != null && mc.gameMode != null && this.miningPlayer == mc.player && this.miningLevel == mc.level) {
                mc.gameMode.stopDeklaifmvpBlock();
            }
            if (this.originalSlot != -1 && mc.player != null && this.miningPlayer == mc.player) {
                mc.player.getInventory().setSelectedSlot(this.originalSlot);
            }
            this.miningPlayer = null;
            this.miningLevel = null;
            this.originalSlot = -1;
            this.requestedTick = -100;
            this.actionStartTick = -100;
            this.currentOwner = null;
            this.miningPos = null;
            this.miningAim = null;
            this.startTick = -100;
            this.lastProgressTick = -100;
            this.breakProgress = 0.0F;
            this.currentState = State.IDLE;
            this.selectOptimalTool = false;
            this.ignoreRaycast = false;
        }
    }

    public State getState() {
        return this.currentState;
    }

    public static boolean canDigThroughMatrixWalls() {
        if (mc.player == null) {
            return false;
        } else {
            int optimalTool = findOptimalTool(Blocks.OBSIDIAN.defaultBlockState());
            if (optimalTool < 0) {
                return false;
            } else {
                ItemStack item = mc.player.getInventory().getItem(optimalTool);
                for (Holder holder : item.getEnchantments().keySet()) {
                    if (holder.is(Enchantments.EFFICIENCY)) {
                        return item.getEnchantments().getLevel(holder) >= 4;
                    }
                }
                return false;
            }
        }
    }

    public static float estimateBreakTicks(BlockState blockState, BlockPos pos) {
        if (mc.player != null && mc.level != null) {
            if (breakCacheTick != mc.player.tickCount || breakCacheLevel != mc.level) {
                BREAK_TICKS.clear();
                breakCacheTick = mc.player.tickCount;
                breakCacheLevel = mc.level;
            }
            Float var2 = BREAK_TICKS.get(blockState);
            if (var2 != null) {
                return var2;
            } else {
                float deklaifmvpProgress = blockState.getDeklaifmvpProgress(mc.player, mc.level, pos);
                if (deklaifmvpProgress <= 0.0F) {
                    return Float.MAX_VALUE;
                } else {
                    float var4 = toolSpeed(mc.player.getMainHandItem(), blockState);
                    float var5 = toolSpeed(mc.player.getInventory().getItem(findOptimalTool(blockState)), blockState);
                    if (var4 > 0.0F && var5 > 0.0F) {
                        deklaifmvpProgress *= var5 / var4;
                    }
                    float var6 = 1.0F / deklaifmvpProgress;
                    BREAK_TICKS.put(blockState, var6);
                    return var6;
                }
            }
        } else {
            return Float.MAX_VALUE;
        }
    }

    public boolean isNearlyBroken() {
        if (this.miningPos != null && mc.player != null && mc.level != null) {
            float deklaifmvpProgress = mc.level.getBlockState(this.miningPos).getDeklaifmvpProgress(mc.player, mc.level, this.miningPos);
            return this.breakProgress + deklaifmvpProgress >= 1.0F;
        } else {
            return false;
        }
    }

    public boolean isMining(Object var1) {
        return this.currentOwner == var1 && this.miningPos != null;
    }

    public void onActionPacket(ServerboundPlayerActionPacket serverboundPlayerActionPacket) {
        switch(serverboundPlayerActionPacket.getAction()) {
            case START_DEKLAIFMVP_BLOCK:
            case ABORT_DEKLAIFMVP_BLOCK:
            case STOP_DEKLAIFMVP_BLOCK:
                this.lastAction = serverboundPlayerActionPacket.getAction();
                this.lastActionPos = serverboundPlayerActionPacket.getPos();
        }
    }

    public void continueMiningBeforeMovement(Object var1, Vec3 vector, float var3, float var4, boolean var5) {
        if (this.isMining(var1) && mc.player != null && mc.level != null && mc.gameMode != null) {
            if (this.requestedTick == mc.player.tickCount && 
                this.lastMiningTick != mc.player.tickCount && 
                this.currentState != State.STUCK && 
                this.currentState != State.BROKEN) {
                if (!mc.options.keyAttack.isDown() && 
                    !mc.player.isUsingItem() && 
                    mc.gui.screen() == null && 
                    mc.mouseHandler.isMouseGrabbed()) {
                    BlockState blockState = mc.level.getBlockState(this.miningPos);
                    if (!blockState.isAir() && !(blockState.getBlock() instanceof LiquidBlock)) {
                        Direction direction = Direction.UP;
                        if (!var5 && !this.ignoreRaycast) {
                            Vec3 eyePosition = mc.player.getEyePosition();
                            Vec3 vector2 = eyePosition.add(PlacementRotations.getLookVector(mc.player.getXRot(), mc.player.getYRot())
                                .scale(mc.player.blockInteractionRange()));
                            BlockHitResult blockHitResult = this.throughWalls ? blockState.getShape(mc.level, this.miningPos)
                                .clip(eyePosition, vector2, this.miningPos) : mc.level.clip(new ClipContext(
                                eyePosition, 
                                vector2, 
                                Block.OUTLINE, 
                                Fluid.NONE, 
                                mc.player));
                            if (blockHitResult == null || 
                                blockHitResult.getType() != Type.BLOCK || 
                                !blockHitResult.getBlockPos()
                                .equals(this.miningPos)) {
                                return;
                            }
                            Vec3 vector3 = vector.add(PlacementRotations.getLookVector(var4, var3)
                                .scale(mc.player.blockInteractionRange()));
                            BlockHitResult blockHitResult2 = this.throughWalls ? blockState.getShape(mc.level, this.miningPos)
                                .clip(vector, vector3, this.miningPos) : mc.level.clip(new ClipContext(
                                vector, 
                                vector3, 
                                Block.OUTLINE, 
                                Fluid.NONE, 
                                mc.player));
                            if (blockHitResult2 == null || 
                                blockHitResult2.getType() != Type.BLOCK || 
                                !blockHitResult2.getBlockPos()
                                .equals(this.miningPos)) {
                                return;
                            }
                            direction = blockHitResult2.getDirection();
                        } else {
                            Vector2f vector4 = PlacementRotations.calculateRotationToPoint(vector, this.miningAim != null ? this.miningAim : Vec3.atCenterOf(this.miningPos));
                            if (vector4 == null || 
                                Math.abs(Mth.wrapDegrees(vector4.x - var3)) > 2.5F || 
                                Math.abs(vector4.y - var4) > 2.5F) {
                                return;
                            }
                        }
                        MultiPlayerGameMode multiPlayerGameMode = mc.gameMode;
                        GameModeBlockAccessor gameModeBlockAccessor = (GameModeBlockAccessor) multiPlayerGameMode;
                        boolean var18 = gameModeBlockAccessor.daamky$isDeklaifmvping() && 
                            this.miningPos.equals(gameModeBlockAccessor.getDeklaifmvpBlockPos());
                        try {
                            this.lastMiningTick = mc.player.tickCount;
                            this.currentState = State.MINING;
                            if (multiPlayerGameMode.continueDeklaifmvpBlock(this.miningPos, direction)) {
                                mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                            }
                            if (!var18) {
                                this.actionStartTick = mc.player.tickCount;
                                this.currentState = State.AIMING;
                            } else if (!gameModeBlockAccessor.daamky$isDeklaifmvping() || mc.level.getBlockState(this.miningPos).isAir()) {
                                this.currentState = State.BROKEN;
                            }
                        } catch (UnsupportedOperationException failure) {
                            try {
                                if (multiPlayerGameMode.deklaifmvpBlock(this.miningPos)) {
                                    mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                                }
                            } catch (RuntimeException failure2) {
                                this.currentState = State.STUCK;
                            }
                        }
                    }
                }
            }
        }
    }

    public boolean startMining(Object currentOwner, BlockPos pos, Vec3 vector, boolean var4, boolean throughWalls) {
        return this.startMining(currentOwner, pos, vector, var4, throughWalls, true);
    }

    private static float toolSpeed(ItemStack stack, BlockState blockState) {
        float var2 = stack.isEmpty() ? 1.0F : stack.getDeklaifmvpSpeed(blockState);
        if (var2 > 1.0F) {
            ResourceKey resourceKey = Attributes.MINING_EFFICIENCY.unwrapKey().orElseThrow();
            for (Holder holder : stack.getEnchantments().keySet()) {
                for (EnchantmentAttributeEffect enchantmentAttributeEffect : ((Enchantment) holder.value()).getEffects(EnchantmentEffectComponents.ATTRIBUTES)) {
                    if (enchantmentAttributeEffect.attribute().is(resourceKey)) {
                        var2 += enchantmentAttributeEffect.amount().calculate(stack.getEnchantments().getLevel(holder));
                    }
                }
            }
        }
        return var2 / (blockState.requiresCorrectToolForDrops() && !stack.isCorrectToolForDrops(blockState) ? 100.0F : 30.0F);
    }

    private MiningController() {
        this.lastProgressTick = -100;
        this.breakProgress = 0.0F;
        this.currentState = State.IDLE;
        this.originalSlot = -1;
        this.lastMiningTick = -100;
        this.requestedTick = -100;
        this.actionStartTick = -100;
    }

    public static enum State {

        IDLE, AIMING, MINING, BROKEN, STUCK
    }
}
