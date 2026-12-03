package klodovka.klaifmvp.mixin;

import baritone.Baritone;
import baritone.api.pathing.goals.Goal;
import baritone.api.process.PathingCommand;
import baritone.api.process.PathingCommandType;
import baritone.api.utils.BetterBlockPos;
import baritone.api.utils.BlockOptionalMetaLookup;
import baritone.api.utils.Rotation;
import baritone.api.utils.RotationUtils;
import baritone.api.utils.input.Input;
import baritone.pathing.movement.CalculationContext;
import baritone.pathing.movement.MovementHelper;
import baritone.utils.BaritoneProcessHelper;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "baritone.process.MineProcess", remap = false)
public abstract class MineProcessMixin extends BaritoneProcessHelper {

    @Shadow
    private BlockOptionalMetaLookup filter;

    @Shadow
    private List<BlockPos> blacklist;

    protected MineProcessMixin(Baritone baritone) {
        super(baritone);
    }

    @Inject(method = "onTick", at = @At(value = "INVOKE", target = "Lbaritone/process/MineProcess;updateGoal()Lbaritone/api/process/PathingCommand;"), cancellable = true, remap = false)
    private void daamky$mineReachable(boolean var1, boolean var2, CallbackInfoReturnable<PathingCommand> callback) {
        if (var2 && this.filter != null && this.ctx.player() != null && this.ctx.player().onGround()) {
            double var4 = this.ctx.playerController().getBlockReachDistance() - 0.1;
            BetterBlockPos betterBlockPos = this.ctx.playerFeet();
            ArrayList<BlockPos> posList = new ArrayList();
            int var8 = (int) Math.ceil(var4);
            for (BlockPos pos : BlockPos.betweenClosed(betterBlockPos.offset(-var8, -var8, -var8), betterBlockPos.offset(var8, var8, var8))) {
                if (this.ctx.world()
                    .hasChunkAt(pos) && 
                    !(this.ctx.playerHead()
                    .distanceToSqr(Vec3.atCenterOf(pos)) > (var4 + 0.7) * (var4 + 0.7)) && 
                    this.filter.has(this.ctx.world()
                    .getBlockState(pos)) && 
                    !this.blacklist.contains(pos)) {
                    posList.add(pos.immutable());
                }
            }
            if (!posList.isEmpty()) {
                posList.sort(Comparator.comparingDouble(pos2 -> pos2.distSqr(betterBlockPos)));
                CalculationContext calculationContext = new CalculationContext(this.baritone);
                for (BlockPos pos3 : posList) {
                    BlockState blockState = this.ctx.world().getBlockState(pos3);
                    if (!(MovementHelper.getMiningDurationTicks(
                        calculationContext, 
                        pos3.getX(), 
                        pos3.getY(), 
                        pos3.getZ(), 
                        blockState, 
                        true) >= 1000000.0)) {
                        var optional = RotationUtils.reachable(this.ctx, pos3, var4);
                        if (!optional.isEmpty()) {
                            this.baritone.getLookBehavior().updateTarget((Rotation) optional.get(), true);
                            MovementHelper.switchToBestToolFor(this.ctx, blockState);
                            if (this.ctx.isLookingAt(pos3) || this.ctx.playerRotations().isReallyCloseTo((Rotation) optional.get())) {
                                this.baritone.getInputOverrideHandler().setInputForceState(Input.CLICK_LEFT, true);
                            }
                            callback.setReturnValue(new PathingCommand((Goal) null, PathingCommandType.REQUEST_PAUSE));
                            return;
                        }
                    }
                }
            }
        }
    }
}
