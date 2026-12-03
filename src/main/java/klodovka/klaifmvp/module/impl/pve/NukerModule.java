package klodovka.klaifmvp.module.impl.pve;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import klodovka.klaifmvp.automation.AutomationCoordinator.RevocationReason;
import klodovka.klaifmvp.automation.AutomationModule;
import klodovka.klaifmvp.automation.AutomationPriority;
import klodovka.klaifmvp.automation.AutomationResource;
import klodovka.klaifmvp.automation.mining.MiningConfiguration;
import klodovka.klaifmvp.automation.mining.MiningInventory;
import klodovka.klaifmvp.automation.mining.MiningTargetRank;
import klodovka.klaifmvp.automation.mining.MiningTargetRank.Candidate;
import klodovka.klaifmvp.automation.mining.MiningTargetRank.DiggingMode;
import klodovka.klaifmvp.automation.mining.SavedViewRotation;
import klodovka.klaifmvp.event.Subscribe;
import klodovka.klaifmvp.event.player.PlayerTickEvent;
import klodovka.klaifmvp.setting.BooleanSetting;
import klodovka.klaifmvp.setting.ModeSetting;
import klodovka.klaifmvp.setting.NumberSetting;
import klodovka.klaifmvp.setting.StringSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

public final class NukerModule extends AutomationModule {

    public final ModeSetting diggingMode;

    private static final int INSTANT_LIMIT = 8;

    public final BooleanSetting mineDown;

    public final NumberSetting radiusY;

    private final SavedViewRotation snapshot;

    public final BooleanSetting instant;

    private BlockPos currentTarget;

    public final BooleanSetting throughWalls;

    public final StringSetting mineRegion;

    public final NumberSetting yawSpeed;

    private static final double MAX_REACH_SQUARED = 25.0;

    public final NumberSetting radiusXz = this.register(new NumberSetting("Radius XZ", 3.0, 1.0, 6.0, 1.0, " blocks"));

    public final ModeSetting workMode;

    public final BooleanSetting mineNeighbor;

    public final NumberSetting pitchSpeed;

    private static double distanceToBlockSquared(Vec3 vector, BlockPos pos) {
        double var2 = vector.x - Mth.clamp(vector.x, (double) pos.getX(), pos.getX() + 1.0);
        double var4 = vector.y - Mth.clamp(vector.y, (double) pos.getY(), pos.getY() + 1.0);
        double var6 = vector.z - Mth.clamp(vector.z, (double) pos.getZ(), pos.getZ() + 1.0);
        return var2 * var2 + var4 * var4 + var6 * var6;
    }

    private void cancelBreaking(Minecraft client) {
        if (client != null && client.gameMode != null) {
            client.gameMode.stopDeklaifmvpBlock();
        }
        this.currentTarget = null;
    }

    private List<Candidate<BlockPos>> collectCandidates(ClientLevel level, LocalPlayer player) {
        int var3 = this.radiusXz.getValue().intValue();
        int var4 = this.radiusY.getValue().intValue();
        BlockPos pos = player.blockPosition();
        int var6 = this.mineDown.getValue() ? pos.getY() - var4 : pos.getY();
        ArrayList<Candidate<BlockPos>> candidates = new ArrayList();
        for (int index = pos.getX() - var3; index <= pos.getX() + var3; index++) {
            for (int index2 = var6; index2 <= pos.getY() + var4; index2++) {
                for (int index3 = pos.getZ() - var3; index3 <= pos.getZ() + var3; index3++) {
                    BlockPos pos2 = new BlockPos(index, index2, index3);
                    this.candidate(level, player, pos, pos2).ifPresent(candidates::add);
                }
            }
        }
        return candidates;
    }

    private Direction hitDirection(ClientLevel level, LocalPlayer player, BlockPos pos) {
        BlockHitResult blockHitResult = level.clip(new ClipContext(
            player.getEyePosition(), 
            Vec3.atCenterOf(pos), 
            Block.OUTLINE, 
            Fluid.NONE, 
            player));
        return blockHitResult.getType() == Type.BLOCK && 
            blockHitResult.getBlockPos()
            .equals(pos) ? blockHitResult.getDirection() : Direction.UP;
    }

    private boolean isSafe(ClientLevel level, BlockPos pos, BlockState blockState) {
        return !blockState.isAir() && 
            blockState.getFluidState()
            .isEmpty() && 
            !blockState.hasBlockEntity() && 
            MiningInventory.isSafeBreakTarget(blockState.getBlock()) && 
            blockState.getDeklaifmvpSpeed(level, pos) >= 0.0F && 
            !blockState.getCollisionShape(level, pos)
            .isEmpty();
    }

    @Subscribe
    public void onPlayerTick(PlayerTickEvent event) {
        if (event.isPre()) {
            Minecraft client = Minecraft.getInstance();
            LocalPlayer player = event.getPlayer();
            ClientLevel level = client.level;
            if (player != null && 
                level != null && 
                client.gameMode != null && 
                player.isAlive() && 
                !player.isSpectator() && 
                client.gui.screen() == null) {
                this.snapshot.capture(player);
                var candidates = this.collectCandidates(level, player);
                var optional = MiningTargetRank.select(candidates, this.resolvedDiggingMode(), this.throughWalls.getValue());
                if (optional.isEmpty()) {
                    this.cancelBreaking(client);
                } else {
                    Candidate<BlockPos> candidate = optional.get();
                    if (this.mineNeighbor.getValue()) {
                        var neighbors = this.collectNeighbors(level, player, (BlockPos) candidate.value());
                        candidate = MiningTargetRank.easierNeighbor(candidate, neighbors, this.throughWalls.getValue()).orElse(candidate);
                    }
                    if (this.instant.getValue() && this.instantBreak(client, level, player, candidates)) {
                        this.currentTarget = (BlockPos) candidate.value();
                    } else {
                        this.breakTarget(client, level, player, (BlockPos) candidate.value());
                    }
                }
            } else {
                this.cancelBreaking(client);
            }
        }
    }

    private void cleanup() {
        Minecraft client = Minecraft.getInstance();
        this.cancelBreaking(client);
        this.snapshot.restore(client);
    }

    @Override
    protected void onPveEnable() {
        this.currentTarget = null;
        this.snapshot.capture(Minecraft.getInstance().player);
    }

    public NukerModule() {
        super("Nuker", "Breaks nearby blocks using safe target filtering", -1, AutomationPriority.FEATURE, AutomationResource.ROTATION);
        this.radiusY = this.register(new NumberSetting("Radius Y", 3.0, 1.0, 6.0, 1.0, " blocks"));
        this.workMode = this.register(new ModeSetting("Work Mode", "Everywhere", "Everywhere", "Only Mine"));
        this.mineRegion = this.register(new StringSetting("Mine Region", "", 96));
        this.diggingMode = this.register(new ModeSetting("Digging Mode", "Everyone", "Everyone", "Ore Priority", "Only Ore"));
        this.yawSpeed = this.register(new NumberSetting(
            "Yaw Speed", 
            180.0, 
            1.0, 
            180.0, 
            1.0, 
            " deg/tick").visibleWhen(PveManagerModule.INSTANCE.rotate::getValue));
        this.pitchSpeed = this.register(new NumberSetting(
            "Pitch Speed", 
            180.0, 
            1.0, 
            180.0, 
            1.0, 
            " deg/tick").visibleWhen(PveManagerModule.INSTANCE.rotate::getValue));
        this.throughWalls = this.register(new BooleanSetting("Through Walls", false));
        this.mineNeighbor = this.register(new BooleanSetting("Mine Neighbor", false));
        this.mineDown = this.register(new BooleanSetting("Mine Down", false));
        this.instant = this.register(new BooleanSetting("Instant", false));
        this.snapshot = new SavedViewRotation();
    }

    private boolean isVisible(ClientLevel level, LocalPlayer player, BlockPos pos) {
        BlockHitResult blockHitResult = level.clip(new ClipContext(
            player.getEyePosition(), 
            Vec3.atCenterOf(pos), 
            Block.OUTLINE, 
            Fluid.NONE, 
            player));
        return blockHitResult.getType() == Type.MISS || blockHitResult.getBlockPos().equals(pos);
    }

    private boolean isInWorkArea(BlockPos pos) {
        return !this.workMode.is("Only Mine") ? true : MiningConfiguration.region(this.mineRegion.getValue())
            .map(region -> region.contains(pos))
            .orElse(false);
    }

    private void breakTarget(Minecraft client, ClientLevel level, LocalPlayer player, BlockPos pos) {
        if (PveManagerModule.INSTANCE.rotate.getValue()) {
            this.rotateToward(player, pos);
        }
        if (!pos.equals(this.currentTarget)) {
            this.cancelBreaking(client);
            this.currentTarget = pos.immutable();
            client.gameMode.startDeklaifmvpBlock(pos, this.hitDirection(level, player, pos));
        }
        client.gameMode.continueDeklaifmvpBlock(pos, this.hitDirection(level, player, pos));
        player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
    }

    private void rotateToward(LocalPlayer player, BlockPos pos) {
        Vec3 vector = Vec3.atCenterOf(pos).subtract(player.getEyePosition());
        double var4 = Math.sqrt(vector.x * vector.x + vector.z * vector.z);
        float var6 = (float) Math.toDegrees(Math.atan2(vector.z, vector.x)) - 90.0F;
        float var7 = (float) (-Math.toDegrees(Math.atan2(vector.y, var4)));
        float var8 = Mth.wrapDegrees(var6 - player.getYRot());
        float var9 = Mth.wrapDegrees(var7 - player.getXRot());
        player.setYRot(player.getYRot() + Mth.clamp(var8, -this.yawSpeed.getValue().floatValue(), this.yawSpeed.getValue().floatValue()));
        player.setXRot(player.getXRot() + Mth.clamp(var9, -this.pitchSpeed.getValue()
            .floatValue(), this.pitchSpeed.getValue()
            .floatValue()));
    }

    private List<Candidate<BlockPos>> collectNeighbors(ClientLevel level, LocalPlayer player, BlockPos pos) {
        ArrayList<Candidate<BlockPos>> candidates = new ArrayList();
        BlockPos pos2 = player.blockPosition();
        for (Direction direction : Direction.values()) {
            this.candidate(level, player, pos2, pos.relative(direction))
                .filter(candidate -> !this.diggingMode.is("Only Ore") || 
                candidate.ore())
                .ifPresent(candidates::add);
        }
        return candidates;
    }

    private Optional<Candidate<BlockPos>> candidate(ClientLevel level, LocalPlayer player, BlockPos pos, BlockPos pos2) {
        if (!this.mineDown.getValue() && pos2.getY() < pos.getY()) {
            return Optional.empty();
        } else {
            BlockState blockState = level.getBlockState(pos2);
            boolean inWorkArea = this.isInWorkArea(pos2);
            boolean var7 = this.isSafe(level, pos2, blockState) && distanceToBlockSquared(player.getEyePosition(), pos2) <= 25.0;
            if (!var7) {
                return Optional.empty();
            } else {
                boolean visible = this.isVisible(level, player, pos2);
                return Optional.of(new Candidate<>(
                    pos2.immutable(), 
                    true, 
                    MiningInventory.isOre(blockState.getBlock()), 
                    visible, 
                    inWorkArea, 
                    pos2.getY() - pos.getY(), 
                    player.distanceToSqr(Vec3.atCenterOf(pos2)), 
                    blockState.getDeklaifmvpSpeed(level, pos2)));
            }
        }
    }

    @Override
    protected void onPveDisable() {
        this.cleanup();
    }

    public BlockPos getCurrentTarget() {
        return this.currentTarget;
    }

    private DiggingMode resolvedDiggingMode() {
        if (this.diggingMode.is("Only Ore")) {
            return DiggingMode.ONLY_ORE;
        } else {
            return this.diggingMode.is("Ore Priority") ? DiggingMode.ORE_PRIORITY : DiggingMode.EVERYONE;
        }
    }

    private boolean instantBreak(Minecraft client, ClientLevel level, LocalPlayer player, List<Candidate<BlockPos>> candidates) {
        List<Candidate<BlockPos>> candidates2 = candidates.stream()
            .filter(Candidate::safe)
            .filter(Candidate::inWorkArea)
            .filter(candidate -> this.throughWalls.getValue() || 
            candidate.visible())
            .filter(candidate2 -> !this.diggingMode.is("Only Ore") || 
            candidate2.ore())
            .filter(candidate3 -> player.isCreative() || 
            level.getBlockState((BlockPos) candidate3.value())
            .getDeklaifmvpProgress(player, level, (BlockPos) candidate3.value()) >= 1.0F)
            .sorted(Comparator.<Candidate<BlockPos>>comparingInt(candidate4 -> this.diggingMode.is("Ore Priority") && 
            candidate4.ore() ? 0 : 1)
            .thenComparingDouble(Candidate::distanceSquared))
            .limit(8L)
            .toList();
        for (Candidate candidate5 : candidates2) {
            client.gameMode.startDeklaifmvpBlock((BlockPos) candidate5.value(), Direction.UP);
            player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
        }
        return !candidates2.isEmpty();
    }

    @Override
    protected void onPvePreempted(RevocationReason revocationReason) {
        this.cleanup();
    }
}
